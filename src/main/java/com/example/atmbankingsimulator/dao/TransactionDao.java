package com.example.atmbankingsimulator.dao;

import com.example.atmbankingsimulator.model.BankTransaction;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class TransactionDao {

    public void insert(Connection conn, int accountId, String type,
                       BigDecimal amount, BigDecimal balanceAfter) throws SQLException {
        String sql = "INSERT INTO transactions (account_id, transaction_type, amount, balance_after) " +
                "VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, accountId);
            ps.setString(2, type);
            ps.setBigDecimal(3, amount);
            ps.setBigDecimal(4, balanceAfter);
            ps.executeUpdate();
        }
    }

    public List<BankTransaction> findByAccountId(int accountId) throws SQLException {
        String sql = "SELECT transaction_id, transaction_time, transaction_type, amount, balance_after " +
                "FROM transactions WHERE account_id = ? " +
                "ORDER BY transaction_time DESC, transaction_id DESC";
        List<BankTransaction> list = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
            PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, accountId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new BankTransaction(
                            rs.getLong("transaction_id"),
                            rs.getTimestamp("transaction_time").toLocalDateTime(),
                            rs.getString("transaction_type"),
                            rs.getBigDecimal("amount"),
                            rs.getBigDecimal("balance_after")));
                }
            }
        }
        return list;
    }
}
