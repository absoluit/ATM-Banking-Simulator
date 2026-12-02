package com.example.atmbankingsimulator.model;

import java.math.BigDecimal;

public class Account {
    private final int accountId;
    private final String accountNumber;
    private final String customerName;
    private final BigDecimal balance;

    public Account(int accountId, String accountNumber, String customerName, BigDecimal balance) {
        this.accountId = accountId;
        this.accountNumber = accountNumber;
        this.customerName = customerName;
        this.balance = balance;
    }

    public int getAccountId() { return accountId; }
    public String getAccountNumber() { return accountNumber; }
    public String getCustomerName() { return customerName; }
    public BigDecimal getBalance() { return balance; }

    public String getMaskedAccountNumber() {
        if (accountNumber.length() <= 4) return accountNumber;
        return "*".repeat(accountNumber.length() - 4)
                + accountNumber.substring(accountNumber.length() - 4);
    }
}
