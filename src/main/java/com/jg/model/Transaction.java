package com.jg.model;

import java.math.BigDecimal;

/**
 * Created by Gabor on 2019.03.30..
 */
public class Transaction {
    private String accountNo;
    private String currency;
    private BigDecimal amount;
    private BigDecimal rate;

    public Transaction(String accountNo, String currency, BigDecimal amount, BigDecimal rate) {
        this.accountNo = accountNo;
        this.currency = currency;
        this.amount = amount;
        this.rate = rate;
    }

    public String getCurrency() {
        return currency;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public BigDecimal getRate() {
        return rate;
    }

    public String getAccountNo() {
        return accountNo;
    }

    @Override
    public String toString() {
        return "Transaction; AccountNo:" + accountNo +
                " currency:" + currency +
                " amount:" + amount.toPlainString() +
                " rate:" + (rate == null ? null : rate.toPlainString());
    }
}
