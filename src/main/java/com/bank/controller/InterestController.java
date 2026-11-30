package com.bank.controller;

import com.bank.dao.AccountDAO;
import com.bank.model.Account;
import com.bank.model.InterestBearing;
import com.bank.model.Transaction;

/** Pays monthly interest: 5% on Investment accounts, 0.05% on Savings accounts. */
public class InterestController {

    /**
     * true  = an account gets interest only once per calendar month (stops accidental double clicks).
     * false = unlimited payments (handy for demos).
     */
    public static final boolean ONE_PAYMENT_PER_MONTH = true;

    private final AccountDAO accounts;

    public InterestController(AccountDAO accounts) {
        this.accounts = accounts;
    }

    /** Pays one month of interest into one account and returns the amount paid. */
    public double payInterest(String customerId, int accountNumber) {
        Account account = accounts.findOwned(customerId, accountNumber);
        if (account == null) {
            throw new IllegalArgumentException("Account not found.");
        }
        if (!(account instanceof InterestBearing)) {
            throw new IllegalStateException(
                    account.getAccountType() + " accounts do not earn interest.");
        }
        if (alreadyPaidThisMonth(account)) {
            throw new IllegalStateException("Interest has already been paid on account "
                    + accountNumber + " this month.");
        }
        return pay(account);
    }

    /**
     * Pays interest into every interest-bearing account the customer holds (skipping accounts
     * already paid this month); returns the total paid.
     */
    public double payInterestForCustomer(String customerId) {
        double total = 0;
        for (Account account : accounts.findByCustomer(customerId)) {
            if (account instanceof InterestBearing && !alreadyPaidThisMonth(account)) {
                total += pay(account);
            }
        }
        return Math.round(total * 100.0) / 100.0;
    }

    private boolean alreadyPaidThisMonth(Account account) {
        return ONE_PAYMENT_PER_MONTH && accounts.interestPaidThisMonth(account.getAccountNumber());
    }

    private double pay(Account account) {
        InterestBearing bearing = (InterestBearing) account;   // polymorphism via the interface
        double interest = bearing.calculateMonthlyInterest();
        if (interest <= 0) {
            return 0;
        }
        bearing.payInterest();
        Transaction txn = Transaction.create(account.getAccountNumber(), Transaction.Type.INTEREST,
                interest, account.getBalance(), "Monthly interest");
        accounts.updateWithTransaction(account, txn);
        return interest;
    }
}
