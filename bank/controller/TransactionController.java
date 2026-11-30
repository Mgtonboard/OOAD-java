package com.bank.controller;

import com.bank.dao.AccountDAO;
import com.bank.model.Account;
import com.bank.model.Transaction;
import com.bank.model.Withdrawable;

/** Deposits and withdrawals. Validates input, applies the model's rules, then saves via the DAO. */
public class TransactionController {
    private final AccountDAO accounts;

    public TransactionController(AccountDAO accounts) {
        this.accounts = accounts;
    }

    public Transaction deposit(String customerId, int accountNumber, String amountText,
                               String reference) {
        double amount = InputParser.parseAmount(amountText);
        Account account = requireOwned(customerId, accountNumber);
        String ref = InputParser.clean(reference, 100);

        account.deposit(amount, ref);   // overloaded method in the model

        Transaction txn = Transaction.create(accountNumber, Transaction.Type.DEPOSIT,
                amount, account.getBalance(), ref);
        accounts.updateWithTransaction(account, txn);
        return txn;
    }

    public Transaction withdraw(String customerId, int accountNumber, String amountText,
                                String reference) {
        double amount = InputParser.parseAmount(amountText);
        Account account = requireOwned(customerId, accountNumber);

        // Savings accounts do not implement Withdrawable, so the model itself forbids this.
        if (!(account instanceof Withdrawable)) {
            throw new IllegalStateException(
                    account.getAccountType() + " accounts do not allow withdrawals.");
        }
        if (!((Withdrawable) account).withdraw(amount)) {
            throw new IllegalArgumentException("Insufficient funds. Balance is BWP "
                    + String.format("%.2f", account.getBalance()) + ".");
        }
        Transaction txn = Transaction.create(accountNumber, Transaction.Type.WITHDRAWAL,
                amount, account.getBalance(), InputParser.clean(reference, 100));
        accounts.updateWithTransaction(account, txn);
        return txn;
    }

    private Account requireOwned(String customerId, int accountNumber) {
        Account account = accounts.findOwned(customerId, accountNumber);
        if (account == null) {
            throw new IllegalArgumentException("Account not found.");
        }
        return account;
    }
}
