package com.bank.controller;

import com.bank.dao.CustomerDAO;
import com.bank.model.Account;
import com.bank.model.AccountType;
import com.bank.model.Customer;

import java.util.List;

/**
 * Everything the bank administrator does (Part A, Bank Admin requirements):
 * open accounts for customers (a customer may hold several), and pay the monthly interest.
 *
 * The rules themselves live in the model (BWP 500 minimum for Investment, employer details for
 * Cheque, Savings cannot withdraw, 5% and 0.05% interest); this controller makes sure they are
 * applied when the admin acts.
 */
public class AdminController {
    private final CustomerDAO customers;
    private final AccountController accountController;
    private final InterestController interestController;

    public AdminController(CustomerDAO customers, AccountController accountController,
                           InterestController interestController) {
        this.customers = customers;
        this.accountController = accountController;
        this.interestController = interestController;
    }

    /** Every customer with their accounts loaded. */
    public List<Customer> listCustomers() {
        return customers.findAll();
    }

    /**
     * Opens an account for an existing customer. A customer can hold any number of accounts.
     * @throws IllegalArgumentException if no customer is chosen or a rule is broken
     */
    public Account openAccount(String customerId, AccountType type, String depositText,
                               String employerName, String employerAddress) {
        if (customerId == null || customers.findById(customerId) == null) {
            throw new IllegalArgumentException("Select a customer first.");
        }
        return accountController.openAccount(customerId, type, depositText,
                employerName, employerAddress);
    }

    /** Pays this month's interest into one customer's Savings and Investment accounts. */
    public double payInterestForCustomer(String customerId) {
        if (customerId == null || customers.findById(customerId) == null) {
            throw new IllegalArgumentException("Select a customer first.");
        }
        return interestController.payInterestForCustomer(customerId);
    }

    /** Pays this month's interest into every Savings and Investment account in the bank. */
    public double payInterestForAllCustomers() {
        double total = 0;
        for (Customer c : customers.findAll()) {
            total += interestController.payInterestForCustomer(c.getCustomerId());
        }
        return Math.round(total * 100.0) / 100.0;
    }
}
