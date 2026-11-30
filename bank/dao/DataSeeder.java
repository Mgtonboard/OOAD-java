package com.bank.dao;

import com.bank.model.Account;
import com.bank.model.ChequeAccount;
import com.bank.model.Customer;
import com.bank.model.InvestmentAccount;
import com.bank.model.SavingsAccount;
import com.bank.model.Transaction;

/**
 * Inserts the 10 sample customers required for the presentation.
 * Runs only when the database is empty. Every sample customer has the PIN 1234.
 */
public final class DataSeeder {
    public static final String SAMPLE_PIN = "1234";

    private DataSeeder() { }

    /** @return true if sample data was inserted. */
    public static boolean seedIfEmpty(Database db) {
        CustomerDAO customers = new CustomerDAO(db);
        if (customers.count() > 0) {
            return false;
        }
        AccountDAO accounts = new AccountDAO(db);

        String[][] people = {
            {"C001", "Tebogo Molefe",     "71234567"},
            {"C002", "Neo Kgosi",         "72345678"},
            {"C003", "Lesedi Mothibi",    "73456789"},
            {"C004", "Kabelo Sebego",     "74567890"},
            {"C005", "Boitumelo Dube",    "75678901"},
            {"C006", "Thabo Mokgosi",     "76789012"},
            {"C007", "Naledi Phiri",      "77890123"},
            {"C008", "Onkabetse Seleka",  "71122334"},
            {"C009", "Mpho Ramotswe",     "72233445"},
            {"C010", "Keabetswe Tau",     "73344556"}
        };
        for (String[] p : people) {
            customers.insert(new Customer(p[0], p[1], p[2], Customer.hashPin(p[0], SAMPLE_PIN)));
        }

        savings(accounts, "C001", 2500.00);
        cheque(accounts, "C001", 8200.50, "Debswana", "Orapa Mine Road, Orapa");
        investment(accounts, "C002", 5000.00);
        savings(accounts, "C003", 1200.00);
        investment(accounts, "C003", 3000.00);
        cheque(accounts, "C004", 15300.75, "Botswana Power Corporation", "Plot 1234, Gaborone");
        savings(accounts, "C005", 800.00);
        investment(accounts, "C006", 10000.00);
        cheque(accounts, "C006", 4100.00, "Choppies Enterprises", "Broadhurst, Gaborone");
        savings(accounts, "C007", 4500.00);
        cheque(accounts, "C008", 6900.00, "Botswana Railways", "Gaborone Station, Gaborone");
        investment(accounts, "C009", 750.00);
        savings(accounts, "C009", 300.00);
        savings(accounts, "C010", 15000.00);
        investment(accounts, "C010", 2000.00);
        return true;
    }

    private static void savings(AccountDAO dao, String customerId, double deposit) {
        save(dao, customerId, new SavingsAccount(dao.nextAccountNumber(), deposit));
    }

    private static void investment(AccountDAO dao, String customerId, double deposit) {
        save(dao, customerId, new InvestmentAccount(dao.nextAccountNumber(), deposit));
    }

    private static void cheque(AccountDAO dao, String customerId, double deposit,
                               String employer, String address) {
        save(dao, customerId, new ChequeAccount(dao.nextAccountNumber(), deposit, employer, address));
    }

    private static void save(AccountDAO dao, String customerId, Account account) {
        Transaction opening = Transaction.create(account.getAccountNumber(),
                Transaction.Type.OPENING, account.getBalance(), account.getBalance(),
                "Opening deposit (sample data)");
        dao.insertWithTransaction(customerId, account, opening);
    }
}
