package com.example.atmbankingsimulator.service;

import com.example.atmbankingsimulator.dao.AccountDao;
import com.example.atmbankingsimulator.dao.DatabaseConnection;
import com.example.atmbankingsimulator.dao.TransactionDao;
import com.example.atmbankingsimulator.model.Account;
import com.example.atmbankingsimulator.model.BankTransaction;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public class AtmService {
    public static final String DEPOSIT = "DEPOSIT";
    public static final String WITHDRAW = "WITHDRAW";

    private final AccountDao accountDao = new AccountDao();
    private final TransactionDao transactionDao = new TransactionDao();

    // VALIDATIONS

    public static BigDecimal parseAmount(String text) throws AtmException {
        if (text == null || text.trim().isEmpty()) {
            throw new AtmException("Please enter an amount");
        }
        String t = text.trim();
        if (!t.matches("\\d+(\\.\\d{1,2})?")) {
            throw new AtmException("Enter a valid amount with at most two decimal places.");
        }
        BigDecimal amount = new BigDecimal(t).setScale(2);
        if (amount.signum() <= 0) {
            throw new AtmException("Amount must be greater than zero.");
        }
        return amount;
    }

    public Account login(String accountNumber, String pin) throws AtmException {
        if (accountNumber == null || accountNumber.trim().isEmpty() ||
                pin == null || pin.isEmpty()) {
            throw new AtmException("Please enter both account number and PIN.");
        }
        try {
            Account account = accountDao.findByCredentials(accountNumber.trim(), pin);
            if (account == null) {
                throw new AtmException("Invalid account number or PIN.");
            }
            return account;
        } catch (SQLException e) {
            throw new AtmException("Cannot reach the database connection. Please try again later.", e);
        }
    }

    public Account refreshAccount(int accountId) throws AtmException {
        try {
            Account account = accountDao.findById(accountId);
            if (account == null) throw new AtmException("Account not found.");
            return account;
        } catch (SQLException e) {
            throw new AtmException("Cannot reach the database connection. Please try again later.", e);
        }
    }

    public List<BankTransaction> getHistory(int accountId) throws AtmException {
        try {
            return transactionDao.findByAccountId(accountId);
        } catch (SQLException e) {
            throw new AtmException("Could not load transaction history.", e);
        }
    }

    public BigDecimal deposit(int accountId, BigDecimal amount) throws AtmException {
        return processTransaction(accountId, DEPOSIT, amount);
    }

    public BigDecimal withdraw(int accountId, BigDecimal amount) throws AtmException {
        return processTransaction(accountId, WITHDRAW, amount);
    }

    private BigDecimal processTransaction(int accountId, String type, BigDecimal amount) throws AtmException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                BigDecimal balance = accountDao.lockAndGetBalance(conn, accountId);
                if (balance == null) {
                    throw new AtmException("Account not found.");
                }

                BigDecimal newBalance;
                if (WITHDRAW.equals(type)) {
                    if (balance.compareTo(amount) < 0) {
                        throw new AtmException("Insufficient funds.");
                    }
                    newBalance = balance.subtract(amount);
                } else {
                    newBalance = balance.add(amount);
                }

                accountDao.updateBalance(conn, accountId, newBalance);
                transactionDao.insert(conn, accountId, type, amount, newBalance);
                conn.commit();
                return newBalance;
            } catch (AtmException | SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new AtmException("Database error. The transaction was not completed and therefore cancelled.", e);
        }
    }
}
