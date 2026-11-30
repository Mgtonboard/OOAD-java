package com.bank.dao;

import com.bank.model.Account;
import com.bank.model.Customer;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** CRUD operations for the customers table. */
public class CustomerDAO {
    private final Database db;
    private final AccountDAO accountDAO;

    public CustomerDAO(Database db) {
        this.db = db;
        this.accountDAO = new AccountDAO(db);
    }

    // ---------- Create ----------

    public void insert(Customer customer) {
        if (customer.getPinHash() == null) {
            throw new IllegalArgumentException("A customer needs a PIN before it can be saved.");
        }
        String sql = "INSERT INTO customers (customer_id, customer_name, customer_phone, pin_hash) "
                + "VALUES (?, ?, ?, ?)";
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, customer.getCustomerId());
            ps.setString(2, customer.getCustomerName());
            ps.setString(3, customer.getCustomerPhoneNumber());
            ps.setString(4, customer.getPinHash());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Could not save the customer", e);
        }
    }

    // ---------- Read ----------

    /** @return the customer with all their accounts loaded, or null if not found. */
    public Customer findById(String customerId) {
        String sql = "SELECT * FROM customers WHERE customer_id = ?";
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, customerId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                Customer customer = map(rs);
                for (Account a : accountDAO.findByCustomer(customerId)) {
                    customer.addAccount(a);
                }
                return customer;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not read the customer", e);
        }
    }

    public List<Customer> findAll() {
        List<String> ids = new ArrayList<>();
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT customer_id FROM customers ORDER BY customer_id");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                ids.add(rs.getString(1));
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not list customers", e);
        }
        List<Customer> result = new ArrayList<>();
        for (String id : ids) {
            result.add(findById(id));
        }
        return result;
    }

    public int count() {
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM customers");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        } catch (SQLException e) {
            throw new DataAccessException("Could not count customers", e);
        }
    }

    /** The next unused ID in the form C001, C002, ... */
    public String nextCustomerId() {
        int n = count() + 1;
        String id = String.format("C%03d", n);
        while (findById(id) != null) {
            n++;
            id = String.format("C%03d", n);
        }
        return id;
    }

    // ---------- Update ----------

    public void update(Customer customer) {
        String sql = "UPDATE customers SET customer_name = ?, customer_phone = ? "
                + "WHERE customer_id = ?";
        try (Connection c = db.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, customer.getCustomerName());
            ps.setString(2, customer.getCustomerPhoneNumber());
            ps.setString(3, customer.getCustomerId());
            if (ps.executeUpdate() != 1) {
                throw new DataAccessException("Customer not found: " + customer.getCustomerId(), null);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not update the customer", e);
        }
    }

    // ---------- Delete ----------

    /** Deletes a customer together with their accounts and transactions. */
    public void delete(String customerId) {
        db.inTransaction(c -> {
            run(c, "DELETE FROM transactions WHERE account_number IN "
                    + "(SELECT account_number FROM accounts WHERE customer_id = ?)", customerId);
            run(c, "DELETE FROM accounts WHERE customer_id = ?", customerId);
            run(c, "DELETE FROM customers WHERE customer_id = ?", customerId);
        });
    }

    private void run(Connection c, String sql, String param) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, param);
            ps.executeUpdate();
        }
    }

    private Customer map(ResultSet rs) throws SQLException {
        return new Customer(
                rs.getString("customer_id"),
                rs.getString("customer_name"),
                rs.getString("customer_phone"),
                rs.getString("pin_hash"));
    }
}
