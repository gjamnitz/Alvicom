package com.jg;

import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.io.StringReader;
import java.math.BigDecimal;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TransactionHandlerTest {

    private static final String HUF_ACCOUNT = "11111111-22222222";
    private static final String USD_ACCOUNT = "22222222-33333333";
    private static final String VALID_LINE = HUF_ACCOUNT + ",HUF,1";

    private final ByteArrayOutputStream buffer = new ByteArrayOutputStream();
    private final TransactionHandler handler = new TransactionHandler(new PrintStream(buffer, true));

    private String process(String... lines) throws IOException {
        handler.process(new BufferedReader(new StringReader(String.join("\n", lines))));
        return buffer.toString();
    }

    private static String[] validLines(int count) {
        return Collections.nCopies(count, VALID_LINE).toArray(new String[0]);
    }

    private static int count(String text, String part) {
        return text.split(java.util.regex.Pattern.quote(part), -1).length - 1;
    }

    private void assertBalance(String expected, String accountNo) {
        assertEquals(new BigDecimal(expected), handler.getAccount(accountNo).getBalance());
    }

    private String processResource(String name) throws IOException {
        try (BufferedReader br = new BufferedReader(new InputStreamReader(
                getClass().getResourceAsStream(name)))) {
            handler.process(br);
        }
        return buffer.toString();
    }

    @Test
    void processesSampleFile() throws IOException {
        String output = processResource("/transactions.csv");
        assertBalance("402642.07", HUF_ACCOUNT);
        assertBalance("1658.38", USD_ACCOUNT);
        assertEquals(1, count(output, "***************"));
        assertEquals(10, count(output, " * Transaction;"));
    }

    @Test
    void processesEdgeCasesFile() throws IOException {
        String output = processResource("/transactions-edge-cases.csv");
        assertBalance("-1347.50", HUF_ACCOUNT);
        assertBalance("1400.00", USD_ACCOUNT);
        assertEquals(2, count(output, "***************"));
        // 8 applied transactions in the first report, all 10 in the final one
        assertEquals(18, count(output, " * Transaction;"));
        assertEquals(4, count(output, "Warning: skipping line"));
        assertEquals(1, count(output, "Warning: rate not found!"));
        assertEquals(1, count(output, "Warning: non-existing account"));
    }

    @Test
    void processesMultipleReportsFile() throws IOException {
        String output = processResource("/transactions-multiple-reports.csv");
        assertBalance("230842.35", HUF_ACCOUNT);
        assertBalance("1687.71", USD_ACCOUNT);
        assertEquals(3, count(output, "***************"));
        // reports are cumulative: 10 + 20 + 25
        assertEquals(55, count(output, " * Transaction;"));
        assertEquals(0, count(output, "Warning:"));
    }

    @Test
    void sameCurrencyNeedsNoRate() throws IOException {
        process(HUF_ACCOUNT + ",HUF,-30000");
        assertBalance("120000", HUF_ACCOUNT);
    }

    @Test
    void decimalAmountsAddUpExactly() throws IOException {
        process(USD_ACCOUNT + ",USD,0.1", USD_ACCOUNT + ",USD,0.2");
        assertBalance("1230.3", USD_ACCOUNT);
    }

    @Test
    void convertedAmountIsRoundedHalfUp() throws IOException {
        // 0.01 * 0.5 = 0.005
        process(USD_ACCOUNT + ",CAD,0.01,0.5");
        assertBalance("1230.01", USD_ACCOUNT);
    }

    @Test
    void reportsFewerThanTenTransactions() throws IOException {
        String output = process(validLines(9));
        assertEquals(1, count(output, "***************"));
        assertEquals(9, count(output, " * Transaction;"));
    }

    @Test
    void reportsOnceForExactlyTenTransactions() throws IOException {
        assertEquals(1, count(process(validLines(10)), "***************"));
    }

    @Test
    void reportsLeftoverTransactions() throws IOException {
        String output = process(validLines(15));
        assertEquals(2, count(output, "***************"));
        assertTrue(output.contains("balance:150015"), output);
    }

    @Test
    void emptyInputPrintsNothing() throws IOException {
        assertEquals("", process());
    }

    @Test
    void malformedLinesAreSkippedWithLineNumber() throws IOException {
        String output = process(
                "account,currency,amount",
                VALID_LINE,
                "",
                HUF_ACCOUNT + ",HUF",
                HUF_ACCOUNT + ",USD,1,abc",
                HUF_ACCOUNT + ",USD,1,2,3",
                VALID_LINE);
        for (int line : new int[]{1, 3, 4, 5, 6}) {
            assertTrue(output.contains("Warning: skipping line " + line + ":"), output);
        }
        assertEquals(5, count(output, "Warning:"));
        assertBalance("150002", HUF_ACCOUNT);
    }

    @Test
    void missingRateIsRejectedAndNotReported() throws IOException {
        String output = process(HUF_ACCOUNT + ",USD,100");
        assertTrue(output.contains("Warning: rate not found!"), output);
        assertFalse(output.contains("Transaction;"), output);
        assertBalance("150000", HUF_ACCOUNT);
    }

    @Test
    void unknownAccountIsWarnedAboutAndNotReported() throws IOException {
        String output = process("99999999-99999999,HUF,100");
        assertTrue(output.contains("Warning: non-existing account"), output);
        assertFalse(output.contains("Transaction;"), output);
    }
}
