package com.bank.dao;

import com.bank.model.Account;
import com.bank.model.AccountType;
import com.bank.model.ChequeAccount;
import com.bank.model.InvestmentAccount;
import com.bank.model.SavingsAccount;
import com.bank.model.Transaction;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** CRUD operations for the accounts table. */
public class AccountDAO {
    public static final int FIRST_ACCOUNT_NUMBER = 1001;

    private final Database db;

    public AccountDAO(Database db) {
        this.db = db;
    }

    // ---------- Create ----------

    /** Saves a new account and its opening transaction together (all or nothing). */
    public void insertWithTransaction(String customerId, Account account, Transaction opening) {
        db.inTransaction(c -> {
            insert(c, customerId, account);
            TransactionDAO.insert(c, opening);
        });
    }

    /** Saves a new account without a transaction. */
    public void insert(String customerId, Account account) {
        db.inTransaction(c -> insert(c, customerId, account));
    }

    private void insert(Connection c, String customerId, Account a) throws SQLException {
        String sql = "INSERT INTO accounts (account_number, customer_id, account_type, balance, "
                + "date_opened, employer_name, employer_address) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, a.getAccountNumber());
            ps.setString(2, customerId);
            ps.setString(3, a.getAccountType().toUpperCase());
            ps.setDouble(4, a.getBalance());
            ps.setDate(5, Date.valueOf(a.getDateOpened()));
            if (a instanceof ChequeAccount) {
                ChequeAccount cheque = (ChequeAccount) a;
                ps.setString(6, cheque.getEmployerName());
                ps.setString(7, cheque.getEmployerAddress());
            } else {
                ps.setString(6, null);
                ps.setString(7, null);
            }
            ps.executeUpdate();
        }
    }

    // ---------- Read ----------

    public Account findByNumber(int accountNumber) {
        List<Account> found = query("SELECT * FROM accounts WHERE account_number = ?",
                ps -> ps.setInt(1, accountNumber));
        return found.isEmpty() ? null : found.get(0);
    }

    /** Finds an account only if it belongs to the given customer. */
    public Account findOwned(String customerId, int accountNumber) {
        List<Account> found = query(
                "SELECT * FROM accounts WHERE account_number = ? AND customer_id = ?",
                ps -> {
                    ps.setInt(1, accountNumber);
                    ps.setString(2, customerId);
                });
        return found.isEmpty() ? null : found.get(0);
    }

    public List<Account> findByCustomer(String customerId) {
        return query("SELECT * FROM accounts WHERE customer_id = ? ORDER BY account_number",
                ps -> ps.setString(1, customerId));
    }

    /** The next unused account number (starts at 1001). */
    public int nextAccountNumber() {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT MAX(account_number) FROM accounts");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            int max = rs.getInt(1);
            return rs.wasNull() || max < FIRST_ACCOUNT_NUMBER ? FIRST_ACCOUNT_NUMBER : max + 1;
        } catch (SQLException e) {
            throw new DataAccessException("Could not generate an account number", e);
        }
    }

    /** @return true if an INTEREST transaction was already recorded for this account this calendar month. */
    public boolean interestPaidThisMonth(int accountNumber) {
        LocalDate firstOfMonth = LocalDate.now().withDayOfMonth(1);
        String sql = "SELECT COUNT(*) FROM transactions "
                + "WHERE account_number = ? AND txn_type = 'INTEREST' AND created_at >= ?";
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, accountNumber);
            ps.setTimestamp(2, Timestamp.valueOf(firstOfMonth.atStartOfDay()));
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not check interest payments", e);
        }
    }

    // ---------- Update ----------

    /** Saves the new balance and the transaction that caused it (all or nothing). */
    public void updateWithTransaction(Account account, Transaction txn) {
        db.inTransaction(c -> {
            updateBalance(c, account);
            TransactionDAO.insert(c, txn);
        });
    }

    public void updateBalance(Account account) {
        db.inTransaction(c -> updateBalance(c, account));
    }

    private void updateBalance(Connection c, Account a) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "UPDATE accounts SET balance = ? WHERE account_number = ?")) {
            ps.setDouble(1, a.getBalance());
            ps.setInt(2, a.getAccountNumber());
            if (ps.executeUpdate() != 1) {
                throw new SQLException("Account " + a.getAccountNumber() + " does not exist");
            }
        }
    }

    // ---------- Delete ----------

    /** Deletes an account and its transactions. */
    public void delete(int accountNumber) {
        db.inTransaction(c -> {
            try (PreparedStatement ps = c.prepareStatement(
                    "DELETE FROM transactions WHERE account_number = ?")) {
                ps.setInt(1, accountNumber);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "DELETE FROM accounts WHERE account_number = ?")) {
                ps.setInt(1, accountNumber);
                ps.executeUpdate();
            }
        });
    }

    // ---------- helpers ----------

    private interface Binder {
        void bind(PreparedStatement ps) throws SQLException;
    }

    private List<Account> query(String sql, Binder binder) {
        List<Account> result = new ArrayList<>();
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            binder.bind(ps);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(map(rs));
                }
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read accounts", e);
        }
        return result;
    }

    /** Turns a database row into the right Account subclass (polymorphism). */
    private Account map(ResultSet rs) throws SQLException {
        int number = rs.getInt("account_number");
        double balance = rs.getDouble("balance");
        LocalDate opened = rs.getDate("date_opened").toLocalDate();
        AccountType type = AccountType.valueOf(rs.getString("account_type"));
        switch (type) {
            case SAVINGS:
                return new SavingsAccount(number, balance, opened);
            case INVESTMENT:
                return new InvestmentAccount(number, balance, opened);
            case CHEQUE:
                return new ChequeAccount(number, balance, opened,
                        rs.getString("employer_name"), rs.getString("employer_address"));
            default:
                throw new SQLException("Unknown account type: " + type);
        }
    }
}
