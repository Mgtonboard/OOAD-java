package com.bank.model;

import java.time.LocalDate;

/** Savings account: earns 0.05% monthly interest and does NOT allow withdrawals. */
public class SavingsAccount extends Account implements InterestBearing {
    public static final double MONTHLY_RATE = 0.0005; // 0.05%

    /** Used when loading an existing account (e.g. from the database). */
    public SavingsAccount(int accountNumber, double balance, LocalDate dateOpened) {
        super(accountNumber, balance, dateOpened);
    }

    /** Overloaded constructor for opening a new account today. */
    public SavingsAccount(int accountNumber, double openingDeposit) {
        this(accountNumber, openingDeposit, LocalDate.now());
    }

    @Override
    public double calculateMonthlyInterest() {
        return round2(getBalance() * MONTHLY_RATE);
    }

    @Override
    public void payInterest() {
        double interest = calculateMonthlyInterest();
        if (interest > 0) {
            deposit(interest);
        }
    }

    @Override
    public String getAccountType() {
        return "Savings";
    }
}
