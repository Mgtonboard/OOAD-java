package com.bank.model;

/**
 * Implemented only by account types that allow withdrawals
 * (ChequeAccount and InvestmentAccount). SavingsAccount does NOT implement it.
 */
public interface Withdrawable {

    /** @return true if the withdrawal succeeded, false if it was refused. */
    boolean withdraw(double amount);
}
