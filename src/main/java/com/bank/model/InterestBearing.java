package com.bank.model;

/**
 * Implemented by account types that earn monthly interest
 * (SavingsAccount and InvestmentAccount).
 */
public interface InterestBearing {

    /** @return the interest for one month on the current balance, rounded to 2 decimals. */
    double calculateMonthlyInterest();

    /** Adds one month of interest to the balance. */
    void payInterest();
}
