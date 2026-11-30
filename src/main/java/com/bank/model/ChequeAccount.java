package com.bank.model;

import java.time.LocalDate;

/** Cheque account: deposits and withdrawals; the holder must be employed (employer details required). */
public class ChequeAccount extends Account implements Withdrawable {
    private final String employerName;
    private final String employerAddress;

    /** Used when loading an existing account. */
    public ChequeAccount(int accountNumber, double balance, LocalDate dateOpened,
                         String employerName, String employerAddress) {
        super(accountNumber, balance, dateOpened);
        if (isBlank(employerName) || isBlank(employerAddress)) {
            throw new IllegalArgumentException(
                    "Cheque accounts require the employer's name and address.");
        }
        this.employerName = employerName.trim();
        this.employerAddress = employerAddress.trim();
    }

    /** Overloaded constructor for opening a new account today. */
    public ChequeAccount(int accountNumber, double openingDeposit,
                         String employerName, String employerAddress) {
        this(accountNumber, openingDeposit, LocalDate.now(), employerName, employerAddress);
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    @Override
    public boolean withdraw(double amount) {
        return debit(amount);
    }

    public String getEmployerName()    { return employerName; }
    public String getEmployerAddress() { return employerAddress; }

    @Override
    public String getAccountType() {
        return "Cheque";
    }
}
