package com.bank.model;

import java.time.LocalDate;

/**
 * Investment account: earns 5% monthly interest, allows deposits and withdrawals,
 * and can only be OPENED with at least BWP 500.00.
 */
public class InvestmentAccount extends Account implements InterestBearing, Withdrawable {
    public static final double MONTHLY_RATE = 0.05; // 5%
    public static final double MIN_OPENING_DEPOSIT = 500.00;

    /**
     * Used when loading an existing account. No minimum check here, because after
     * withdrawals the balance may legitimately be below BWP 500.
     */
    public InvestmentAccount(int accountNumber, double balance, LocalDate dateOpened) {
        super(accountNumber, balance, dateOpened);
    }

    /** Overloaded constructor for opening a NEW account: enforces the BWP 500 minimum. */
    public InvestmentAccount(int accountNumber, double openingDeposit) {
        this(accountNumber, requireMinimum(openingDeposit), LocalDate.now());
    }

    private static double requireMinimum(double openingDeposit) {
        if (openingDeposit < MIN_OPENING_DEPOSIT) {
            throw new IllegalArgumentException(
                    "An investment account needs an opening deposit of at least BWP 500.00.");
        }
        return openingDeposit;
    }

    @Override
    public boolean withdraw(double amount) {
        return debit(amount);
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
        return "Investment";
    }
}
