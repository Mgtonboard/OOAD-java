package com.bank.controller;

import com.bank.dao.AccountDAO;
import com.bank.model.Account;
import com.bank.model.AccountType;
import com.bank.model.ChequeAccount;
import com.bank.model.InvestmentAccount;
import com.bank.model.SavingsAccount;
import com.bank.model.Transaction;
import com.bank.dao.TransactionDAO;

import java.util.List;

/** Opens accounts and supplies account data to the AccountView. */
public class AccountController {
    private final AccountDAO accounts;
    private final TransactionDAO transactions;

    public AccountController(AccountDAO accounts, TransactionDAO transactions) {
        this.accounts = accounts;
        this.transactions = transactions;
    }

    public List<Account> getAccounts(String customerId) {
        return accounts.findByCustomer(customerId);
    }

    public double getTotalBalance(String customerId) {
        double total = 0;
        for (Account a : accounts.findByCustomer(customerId)) {
            total += a.getBalance();
        }
        return Math.round(total * 100.0) / 100.0;
    }

    /** Newest transaction first. Only works for accounts the customer owns. */
    public List<Transaction> getStatement(String customerId, int accountNumber) {
        if (accounts.findOwned(customerId, accountNumber) == null) {
            throw new IllegalArgumentException("Account not found.");
        }
        return transactions.findByAccount(accountNumber);
    }

    /**
     * Opens a new account for the customer.
     *
     * @param employerName    required for CHEQUE accounts, ignored otherwise
     * @param employerAddress required for CHEQUE accounts, ignored otherwise
     */
    public Account openAccount(String customerId, AccountType type, String depositText,
                               String employerName, String employerAddress) {
        if (type == null) {
            throw new IllegalArgumentException("Choose an account type.");
        }
        double deposit = InputParser.parseAmount(depositText);
        int number = accounts.nextAccountNumber();

        Account account;
        switch (type) {
            case SAVINGS:
                account = new SavingsAccount(number, deposit);
                break;
            case INVESTMENT:
                account = new InvestmentAccount(number, deposit); // enforces the BWP 500 minimum
                break;
            case CHEQUE:
                account = new ChequeAccount(number, deposit,
                        InputParser.clean(employerName, 100), InputParser.clean(employerAddress, 150));
                break;
            default:
                throw new IllegalArgumentException("Unknown account type.");
        }
        Transaction opening = Transaction.create(number, Transaction.Type.OPENING,
                deposit, account.getBalance(), "Account opened");
        accounts.insertWithTransaction(customerId, account, opening);
        return account;
    }
}
