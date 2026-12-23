package com.jg.model;

import java.math.BigDecimal;

/**
 * Created by Gabor on 2019.03.30..
 */
public class Account {
    private String accountNo;
    private String currency;
    private BigDecimal balance;

    public Account(String accountNo, String currency, BigDecimal balance) {
        this.accountNo = accountNo;
        this.currency = currency;
        this.balance = balance;
    }

    public String getAccountNo() {
        return accountNo;
    }

    public String getCurrency() {
        return currency;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public void setBalance(BigDecimal balance) {
        this.balance = balance;
    }

    @Override
    public String toString() {
        return "Account; No:" + accountNo +
               " currency:" + currency +
               " balance:" + balance.toPlainString();
    }
}
