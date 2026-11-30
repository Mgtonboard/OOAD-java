package com.bank.dao;

import com.bank.model.Transaction;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/** Data access for the transactions table (create + read; statements are never edited). */
public class TransactionDAO {
    private final Database db;

    public TransactionDAO(Database db) {
        this.db = db;
    }

    /** Insert using an existing connection, so it can join a larger transaction. */
    static void insert(Connection c, Transaction t) throws SQLException {
        String sql = "INSERT INTO transactions "
                + "(txn_id, account_number, txn_type, amount, balance_after, created_at, ref_note) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, t.getTransactionId());
            ps.setInt(2, t.getAccountNumber());
            ps.setString(3, t.getType().name());
            ps.setDouble(4, t.getAmount());
            ps.setDouble(5, t.getBalanceAfter());
            ps.setTimestamp(6, Timestamp.valueOf(t.getCreatedAt()));
            ps.setString(7, t.getReference());
            ps.executeUpdate();
        }
    }

    public void insert(Transaction t) {
        try (Connection c = db.getConnection()) {
            insert(c, t);
        } catch (SQLException e) {
            throw new DataAccessException("Could not save the transaction", e);
        }
    }

    /** Newest first. */
    public List<Transaction> findByAccount(int accountNumber) {
        String sql = "SELECT * FROM transactions WHERE account_number = ? "
                + "ORDER BY created_at DESC, txn_id";
        List<Transaction> result = new ArrayList<>();
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, accountNumber);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(new Transaction(
                            rs.getString("txn_id"),
                            rs.getInt("account_number"),
                            Transaction.Type.valueOf(rs.getString("txn_type")),
                            rs.getDouble("amount"),
                            rs.getDouble("balance_after"),
                            rs.getTimestamp("created_at").toLocalDateTime(),
                            rs.getString("ref_note")));
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read the statement", e);
        }
        return result;
    }
}
