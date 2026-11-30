package com.bank.model;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A bank customer. A customer can hold several accounts; an account always belongs to a customer. */
public class Customer {
    private final String customerId;
    private String customerName;
    private String customerPhoneNumber;
    private final String pinHash;
    private final List<Account> accounts = new ArrayList<>();

    /** Customer without a PIN (used in unit tests). */
    public Customer(String customerId, String customerName, String customerPhoneNumber) {
        this(customerId, customerName, customerPhoneNumber, null);
    }

    public Customer(String customerId, String customerName, String customerPhoneNumber,
                    String pinHash) {
        if (customerId == null || customerId.isBlank()) {
            throw new IllegalArgumentException("Customer ID is required.");
        }
        if (customerName == null || customerName.isBlank()) {
            throw new IllegalArgumentException("Customer name is required.");
        }
        if (customerPhoneNumber == null || !customerPhoneNumber.matches("\\+?\\d{7,15}")) {
            throw new IllegalArgumentException("Phone number must be 7 to 15 digits.");
        }
        this.customerId = customerId.trim();
        this.customerName = customerName.trim();
        this.customerPhoneNumber = customerPhoneNumber;
        this.pinHash = pinHash;
    }

    public void addAccount(Account account) {
        if (account == null) {
            throw new IllegalArgumentException("Account is required.");
        }
        if (getAccount(account.getAccountNumber()) != null) {
            throw new IllegalArgumentException("Customer already holds this account.");
        }
        accounts.add(account);
    }

    /** @return the account with this number, or null if this customer does not hold it. */
    public Account getAccount(int accountNumber) {
        for (Account a : accounts) {
            if (a.getAccountNumber() == accountNumber) {
                return a;
            }
        }
        return null;
    }

    public List<Account> viewAccounts() {
        return Collections.unmodifiableList(accounts);
    }

    public double getTotalBalance() {
        double total = 0;
        for (Account a : accounts) {
            total += a.getBalance();
        }
        return Math.round(total * 100.0) / 100.0;
    }

    /** @return true if the given PIN matches the stored hash. */
    public boolean matchesPin(String pin) {
        return pinHash != null && pin != null && pinHash.equals(hashPin(customerId, pin));
    }

    /** SHA-256 of "customerId:pin" so two customers with the same PIN get different hashes. */
    public static String hashPin(String customerId, String pin) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest((customerId + ":" + pin).getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }

    public String getCustomerId()          { return customerId; }
    public String getCustomerName()        { return customerName; }
    public String getCustomerPhoneNumber() { return customerPhoneNumber; }
    public String getPinHash()             { return pinHash; }

    public void setCustomerName(String customerName) {
        if (customerName == null || customerName.isBlank()) {
            throw new IllegalArgumentException("Customer name is required.");
        }
        this.customerName = customerName.trim();
    }

    public void setCustomerPhoneNumber(String phone) {
        if (phone == null || !phone.matches("\\+?\\d{7,15}")) {
            throw new IllegalArgumentException("Phone number must be 7 to 15 digits.");
        }
        this.customerPhoneNumber = phone;
    }

    @Override
    public String toString() {
        return customerId + " - " + customerName;
    }
}
