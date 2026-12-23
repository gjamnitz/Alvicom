package com.jg;

import com.jg.model.Account;
import com.jg.model.Transaction;

import java.io.BufferedReader;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.IOException;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Currency;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Created by Gabor on 2019.03.30..
 */
public class TransactionHandler {

    private static final int REPORT_BY_TR = 10;

    private final Map<String, Account> accounts = new HashMap<>();
    private final Map<String, List<Transaction>> transactions = new HashMap<>();
    private final PrintStream out;

    TransactionHandler(PrintStream out) {
        this.out = out;
        // initially filling accounts
        addAccount(new Account("11111111-22222222", "HUF", new BigDecimal("150000")));
        addAccount(new Account("22222222-33333333", "USD", new BigDecimal("1230")));
    }

    private void addAccount(Account account) {
        accounts.put(account.getAccountNo(), account);
    }

    Account getAccount(String accountNo) {
        return accounts.get(accountNo);
    }

    // put transaction into transaction list for reports
    private void recordTransaction(Transaction transaction) {
        transactions.computeIfAbsent(transaction.getAccountNo(), k -> new ArrayList<>()).add(transaction);
    }

    // applying transaction on account, returns false if it was rejected
    private boolean applyTransaction(Transaction transaction) {
        Account account = accounts.get(transaction.getAccountNo());
        if(account == null) {
            out.println("Warning: non-existing account");
            return false;
        }

        BigDecimal amount = transaction.getAmount();
        if(!account.getCurrency().equals(transaction.getCurrency())) {
            if(transaction.getRate() == null) {
                out.println("Warning: rate not found!");
                return false;
            }
            // converted amounts are rounded to the precision of the account's currency
            int scale = Currency.getInstance(account.getCurrency()).getDefaultFractionDigits();
            amount = amount.multiply(transaction.getRate()).setScale(scale, RoundingMode.HALF_UP);
        }

        account.setBalance(account.getBalance().add(amount));
        return true;
    }

    // handling transaction: applying, and recording if it was applied
    private void handleTransaction(Transaction transaction) {
        if(applyTransaction(transaction)) {
            recordTransaction(transaction);
        }
    }

    // create Transaction object from CSV string
    private static Transaction createTransaction(String line) {
        String[] values = line.split(",");
        if(values.length < 3 || values.length > 4) {
            throw new IllegalArgumentException("expected 3 or 4 columns");
        }
        BigDecimal amount = parseNumber(values[2]);
        BigDecimal rate = values.length == 4 ? parseNumber(values[3]) : null;
        return new Transaction(values[0], values[1], amount, rate);
    }

    private static BigDecimal parseNumber(String value) {
        try {
            return new BigDecimal(value.trim());
        }
        catch(NumberFormatException nfe) {
            throw new IllegalArgumentException("invalid number '" + value + "'", nfe);
        }
    }

    // writes report
    private void writeReport() {
        for(String accountNo: transactions.keySet()) {
            out.println(accounts.get(accountNo));

            for(Transaction transaction: transactions.get(accountNo)) {
                out.println(" * " + transaction);
            }
        }
        out.println("***************");
    }

    // processes all lines, reporting after every REPORT_BY_TR transactions and at the end if any are left over
    void process(BufferedReader br) throws IOException {
        int lineNum = 0;
        int transactionNum = 0;
        String line;
        while ((line = br.readLine()) != null) {
            lineNum++;
            Transaction transaction;
            try {
                transaction = createTransaction(line);
            }
            catch(IllegalArgumentException iae) {
                out.println("Warning: skipping line " + lineNum + ": " + iae.getMessage());
                continue;
            }
            handleTransaction(transaction);
            if(++transactionNum % REPORT_BY_TR == 0) {
                writeReport();
            }
        }
        if(transactionNum % REPORT_BY_TR != 0) {
            writeReport();
        }
    }

    public static void main(String args[]) {
        if(args.length == 0) {
            System.out.println("Usage: TransactionHandler <path-to-file>");
            return;
        }
        try (BufferedReader br = new BufferedReader(new FileReader(args[0]))) {
            new TransactionHandler(System.out).process(br);
        }
        catch(FileNotFoundException fne) {
            System.out.println("Error: File not found");
        }
        catch(IOException fne) {
            System.out.println("Error: IO Exception");
        }
    }
}
