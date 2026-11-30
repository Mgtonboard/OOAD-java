package com.bank.model;

import java.time.LocalDateTime;
import java.util.UUID;

/** One line of an account statement. Immutable. */
public class Transaction {

    public enum Type { OPENING, DEPOSIT, WITHDRAWAL, INTEREST }

    private final String transactionId;
    private final int accountNumber;
    private final Type type;
    private final double amount;
    private final double balanceAfter;
    private final LocalDateTime createdAt;
    private final String reference;

    public Transaction(String transactionId, int accountNumber, Type type, double amount,
                       double balanceAfter, LocalDateTime createdAt, String reference) {
        this.transactionId = transactionId;
        this.accountNumber = accountNumber;
        this.type = type;
        this.amount = amount;
        this.balanceAfter = balanceAfter;
        this.createdAt = createdAt;
        this.reference = reference == null ? "" : reference;
    }

    /** Creates a new transaction stamped with a fresh ID and the current time. */
    public static Transaction create(int accountNumber, Type type, double amount,
                                     double balanceAfter, String reference) {
        return new Transaction(UUID.randomUUID().toString(), accountNumber, type, amount,
                balanceAfter, LocalDateTime.now(), reference);
    }

    public String getTransactionId()    { return transactionId; }
    public int getAccountNumber()       { return accountNumber; }
    public Type getType()               { return type; }
    public double getAmount()           { return amount; }
    public double getBalanceAfter()     { return balanceAfter; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public String getReference()        { return reference; }

    @Override
    public String toString() {
        return type + " BWP " + String.format("%.2f", amount) + " on account " + accountNumber;
    }
}
