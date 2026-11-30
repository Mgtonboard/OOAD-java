package com.bank.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.bank.TestSupport;
import com.bank.model.Account;
import com.bank.model.ChequeAccount;
import com.bank.model.Customer;
import com.bank.model.InvestmentAccount;
import com.bank.model.SavingsAccount;
import com.bank.model.Transaction;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests for the JDBC data access layer: Create, Read, Update, Delete (Part B, section 7). */
class DaoTest {
    private Database db;
    private CustomerDAO customers;
    private AccountDAO accounts;
    private TransactionDAO transactions;

    @BeforeEach
    void setUp() {
        db = TestSupport.newDatabase();
        customers = new CustomerDAO(db);
        accounts = new AccountDAO(db);
        transactions = new TransactionDAO(db);
    }

    private Customer newCustomer(String id) {
        return new Customer(id, "Test " + id, "71234567", Customer.hashPin(id, "1234"));
    }

    // ----- Customer CRUD -----

    @Test
    void createAndReadCustomer() {
        customers.insert(newCustomer("C001"));
        Customer found = customers.findById("C001");
        assertNotNull(found);
        assertEquals("Test C001", found.getCustomerName());
        assertEquals("71234567", found.getCustomerPhoneNumber());
        assertTrue(found.matchesPin("1234"));
    }

    @Test
    void readingUnknownCustomerGivesNull() {
        assertNull(customers.findById("NOPE"));
    }

    @Test
    void duplicateCustomerIdIsRejected() {
        customers.insert(newCustomer("C001"));
        assertThrows(DataAccessException.class, () -> customers.insert(newCustomer("C001")));
    }

    @Test
    void updateCustomer() {
        customers.insert(newCustomer("C001"));
        Customer c = customers.findById("C001");
        c.setCustomerName("New Name");
        c.setCustomerPhoneNumber("79999999");
        customers.update(c);
        Customer reloaded = customers.findById("C001");
        assertEquals("New Name", reloaded.getCustomerName());
        assertEquals("79999999", reloaded.getCustomerPhoneNumber());
    }

    @Test
    void deleteCustomerRemovesAccountsAndTransactions() {
        customers.insert(newCustomer("C001"));
        Account a = new SavingsAccount(1001, 100);
        accounts.insertWithTransaction("C001", a,
                Transaction.create(1001, Transaction.Type.OPENING, 100, 100, "open"));
        customers.delete("C001");
        assertNull(customers.findById("C001"));
        assertNull(accounts.findByNumber(1001));
        assertEquals(0, transactions.findByAccount(1001).size());
    }

    @Test
    void nextCustomerIdSkipsUsedIds() {
        customers.insert(newCustomer("C001"));
        assertEquals("C002", customers.nextCustomerId());
    }

    // ----- Account CRUD -----

    @Test
    void accountsAreSavedAsTheirOwnSubclass() {
        customers.insert(newCustomer("C001"));
        accounts.insert("C001", new SavingsAccount(1001, 100));
        accounts.insert("C001", new InvestmentAccount(1002, 600));
        accounts.insert("C001", new ChequeAccount(1003, 50, "Debswana", "Orapa"));

        Account s = accounts.findByNumber(1001);
        Account i = accounts.findByNumber(1002);
        Account c = accounts.findByNumber(1003);
        assertTrue(s instanceof SavingsAccount);
        assertTrue(i instanceof InvestmentAccount);
        assertTrue(c instanceof ChequeAccount);
        assertEquals("Debswana", ((ChequeAccount) c).getEmployerName());
        assertEquals(600.0, i.getBalance(), 0.001);
    }

    @Test
    void customerLoadsAllTheirAccounts() {
        customers.insert(newCustomer("C001"));
        accounts.insert("C001", new SavingsAccount(1001, 100));
        accounts.insert("C001", new InvestmentAccount(1002, 600));
        Customer c = customers.findById("C001");
        assertEquals(2, c.viewAccounts().size());
    }

    @Test
    void accountMustBelongToAnExistingCustomer() {
        assertThrows(DataAccessException.class, () -> accounts.insert("GHOST", new SavingsAccount(1001, 1)));
    }

    @Test
    void findOwnedOnlyReturnsTheCustomersOwnAccount() {
        customers.insert(newCustomer("C001"));
        customers.insert(newCustomer("C002"));
        accounts.insert("C001", new SavingsAccount(1001, 100));
        assertNotNull(accounts.findOwned("C001", 1001));
        assertNull(accounts.findOwned("C002", 1001));
    }

    @Test
    void nextAccountNumberStartsAt1001AndIncrements() {
        assertEquals(1001, accounts.nextAccountNumber());
        customers.insert(newCustomer("C001"));
        accounts.insert("C001", new SavingsAccount(1001, 100));
        assertEquals(1002, accounts.nextAccountNumber());
    }

    @Test
    void updateBalanceWithTransactionIsSaved() {
        customers.insert(newCustomer("C001"));
        Account a = new SavingsAccount(1001, 100);
        accounts.insert("C001", a);
        a.deposit(50);
        accounts.updateWithTransaction(a,
                Transaction.create(1001, Transaction.Type.DEPOSIT, 50, a.getBalance(), "top up"));
        assertEquals(150.0, accounts.findByNumber(1001).getBalance(), 0.001);
        List<Transaction> statement = transactions.findByAccount(1001);
        assertEquals(1, statement.size());
        assertEquals(Transaction.Type.DEPOSIT, statement.get(0).getType());
    }

    @Test
    void failedUpdateRollsBackTheTransactionToo() {
        // Account 4242 does not exist, so the whole unit of work must fail and save nothing.
        Account ghost = new SavingsAccount(4242, 10);
        Transaction t = Transaction.create(4242, Transaction.Type.DEPOSIT, 5, 15, "x");
        assertThrows(DataAccessException.class, () -> accounts.updateWithTransaction(ghost, t));
        assertEquals(0, transactions.findByAccount(4242).size());
    }

    @Test
    void deleteAccount() {
        customers.insert(newCustomer("C001"));
        accounts.insertWithTransaction("C001", new SavingsAccount(1001, 100),
                Transaction.create(1001, Transaction.Type.OPENING, 100, 100, "open"));
        accounts.delete(1001);
        assertNull(accounts.findByNumber(1001));
        assertEquals(0, transactions.findByAccount(1001).size());
    }

    // ----- Seed data -----

    @Test
    void seedInsertsTenCustomersOnlyOnce() {
        assertTrue(DataSeeder.seedIfEmpty(db));
        assertEquals(10, customers.count());
        assertTrue(!DataSeeder.seedIfEmpty(db));
        assertEquals(10, customers.count());
    }
}
