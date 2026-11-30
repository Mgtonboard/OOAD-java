package com.bank.controller;

import com.bank.dao.CustomerDAO;
import com.bank.model.Customer;

/** Handles customer registration plus customer and bank-admin login for the LoginView. */
public class LoginController {
    /** The bank administrator signs in with this ID (not a customer ID). */
    public static final String ADMIN_ID = "ADMIN";

    // SHA-256 of "ADMIN:" + the admin PIN (see Customer.hashPin), so the PIN itself is not in the code.
    private static final String ADMIN_PIN_HASH =
            "9103aee92e45283053eb18a2ff26a40bf9de5ec69eaa1e849cf0a2560904a8f6";

    private final CustomerDAO customers;

    public LoginController(CustomerDAO customers) {
        this.customers = customers;
    }

    /** @return true if the text typed in the ID box is the administrator's ID. */
    public boolean isAdminId(String customerId) {
        return customerId != null && ADMIN_ID.equalsIgnoreCase(customerId.trim());
    }

    /**
     * Checks the administrator's PIN.
     * @throws IllegalArgumentException with a user-friendly message if it is wrong
     */
    public void adminLogin(String adminId, String pin) {
        if (!isAdminId(adminId) || pin == null || !ADMIN_PIN_HASH.equals(Customer.hashPin(ADMIN_ID, pin))) {
            throw new IllegalArgumentException("Invalid customer ID or PIN.");
        }
    }

    /**
     * @return the logged-in customer (with accounts loaded)
     * @throws IllegalArgumentException with a user-friendly message if the login fails
     */
    public Customer login(String customerId, String pin) {
        if (customerId == null || customerId.isBlank() || pin == null || pin.isBlank()) {
            throw new IllegalArgumentException("Enter your customer ID and PIN.");
        }
        Customer customer = customers.findById(customerId.trim().toUpperCase());
        // One message for "unknown ID" and "wrong PIN" so attackers can't tell which was wrong.
        if (customer == null || !customer.matchesPin(pin)) {
            throw new IllegalArgumentException("Invalid customer ID or PIN.");
        }
        return customer;
    }

    /** Registers a customer and generates the ID automatically (for example C011). */
    public Customer register(String name, String phone, String pin, String confirmPin) {
        return register("", name, phone, pin, confirmPin);
    }

    /**
     * Registers a customer. If customerId is blank, a new ID is generated;
     * otherwise the chosen ID is used (3 to 20 letters or digits, and not already taken).
     */
    public Customer register(String customerId, String name, String phone, String pin,
                             String confirmPin) {
        String cleanName = InputParser.clean(name, 100);
        String cleanPhone = InputParser.clean(phone, 20).replace(" ", "");
        if (cleanName.length() < 2) {
            throw new IllegalArgumentException("Enter your full name.");
        }
        if (!cleanPhone.matches("\\+?\\d{7,15}")) {
            throw new IllegalArgumentException("Phone number must be 7 to 15 digits.");
        }
        if (pin == null || !pin.matches("\\d{4}")) {
            throw new IllegalArgumentException("PIN must be exactly 4 digits.");
        }
        if (!pin.equals(confirmPin)) {
            throw new IllegalArgumentException("The two PINs do not match.");
        }

        String id = InputParser.clean(customerId, 20).toUpperCase();
        if (id.isEmpty()) {
            id = customers.nextCustomerId();
        } else {
            if (!id.matches("[A-Z0-9]{3,20}")) {
                throw new IllegalArgumentException("Customer ID must be 3 to 20 letters or digits.");
            }
            if (ADMIN_ID.equals(id)) {
                throw new IllegalArgumentException("That customer ID is reserved.");
            }
            if (customers.findById(id) != null) {
                throw new IllegalArgumentException("That customer ID is already taken.");
            }
        }

        Customer customer = new Customer(id, cleanName, cleanPhone, Customer.hashPin(id, pin));
        customers.insert(customer);
        return customer;
    }
}
