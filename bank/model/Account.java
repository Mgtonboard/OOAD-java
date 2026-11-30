package com.bank.model;

import java.time.LocalDate;

/**
 * Abstract parent of every account (abstraction + inheritance).
 * Fields are private (encapsulation); subclasses use the protected debit() method.
 */
public abstract class Account {
    private final int accountNumber;
    private double balance;
    private final LocalDate dateOpened;
    private String lastReference;

    protected Account(int accountNumber, double balance, LocalDate dateOpened) {
        if (accountNumber <= 0) {
            throw new IllegalArgumentException("Account number must be positive.");
        }
        if (Double.isNaN(balance) || Double.isInfinite(balance) || balance < 0) {
            throw new IllegalArgumentException("Balance cannot be negative.");
        }
        if (dateOpened == null) {
            throw new IllegalArgumentException("Date opened is required.");
        }
        this.accountNumber = accountNumber;
        this.balance = round2(balance);
        this.dateOpened = dateOpened;
    }

    /** Deposit an amount. */
    public void deposit(double amount) {
        if (Double.isNaN(amount) || Double.isInfinite(amount) || amount <= 0) {
            throw new IllegalArgumentException("Deposit must be greater than zero.");
        }
        balance = round2(balance + amount);
    }

    /** Overloaded: deposit with a reference (same name, different parameters). */
    public void deposit(double amount, String reference) {
        deposit(amount);
        this.lastReference = reference;
    }

    /** Used by subclasses that implement Withdrawable. */
    protected boolean debit(double amount) {
        if (Double.isNaN(amount) || Double.isInfinite(amount) || amount <= 0 || amount > balance) {
            return false;
        }
        balance = round2(balance - amount);
        return true;
    }

    /** Each subclass overrides this (polymorphism). */
    public abstract String getAccountType();

    public int getAccountNumber()    { return accountNumber; }
    public double getBalance()       { return balance; }
    public LocalDate getDateOpened() { return dateOpened; }
    public String getLastReference() { return lastReference; }

    protected static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    @Override
    public String toString() {
        return getAccountType() + " " + accountNumber
                + " | Balance: BWP " + String.format("%.2f", balance);
    }
}
