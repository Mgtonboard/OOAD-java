package com.bank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.bank.controller.AccountController;
import com.bank.controller.InterestController;
import com.bank.controller.LoginController;
import com.bank.controller.TransactionController;
import com.bank.dao.AccountDAO;
import com.bank.dao.CustomerDAO;
import com.bank.dao.Database;
import com.bank.dao.TransactionDAO;
import com.bank.model.Account;
import com.bank.model.AccountType;
import com.bank.model.Customer;
import com.bank.model.Transaction;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Integration tests (Part B, section 8). Each test follows a full user flow through the layers:
 * controller (what the GUI calls) -> model (business rules) -> DAO/JDBC -> database,
 * then reads the database back to prove the change was really saved.
 *
 * Seed data used: C001 = Tebogo Molefe (PIN 1234) with Savings 1001 (BWP 2500.00)
 * and Cheque 1002 (BWP 8200.50); C002 has Investment 1003 (BWP 5000.00).
 */
class IntegrationTest {
    private Database db;
    private LoginController login;
    private AccountController accountController;
    private TransactionController transactionController;
    private InterestController interestController;
    private AccountDAO accountDAO;
    private TransactionDAO transactionDAO;
    private CustomerDAO customerDAO;

    @BeforeEach
    void setUp() {
        db = TestSupport.newSeededDatabase();
        customerDAO = new CustomerDAO(db);
        accountDAO = new AccountDAO(db);
        transactionDAO = new TransactionDAO(db);
        login = new LoginController(customerDAO);
        accountController = new AccountController(accountDAO, transactionDAO);
        transactionController = new TransactionController(accountDAO);
        interestController = new InterestController(accountDAO);
    }

    // IT-1
    @Test
    void loginWithCorrectDetailsSucceeds() {
        Customer c = login.login("c001", "1234");          // ID is not case sensitive
        assertEquals("Tebogo Molefe", c.getCustomerName());
        assertEquals(2, c.viewAccounts().size());
    }

    // IT-2
    @Test
    void loginWithWrongPinOrUnknownIdFails() {
        assertThrows(IllegalArgumentException.class, () -> login.login("C001", "0000"));
        assertThrows(IllegalArgumentException.class, () -> login.login("C999", "1234"));
        assertThrows(IllegalArgumentException.class, () -> login.login("", ""));
    }

    // IT-3: the full flow from the brief: login -> controller -> model -> database
    @Test
    void depositFlowUpdatesTheDatabase() {
        Customer c = login.login("C001", "1234");
        int savings = c.viewAccounts().get(0).getAccountNumber();

        transactionController.deposit(c.getCustomerId(), savings, "500.00", "Gift");

        assertEquals(3000.00, accountDAO.findByNumber(savings).getBalance(), 0.001);
        List<Transaction> statement = accountController.getStatement(c.getCustomerId(), savings);
        assertEquals(Transaction.Type.DEPOSIT, statement.get(0).getType());
        assertEquals(500.00, statement.get(0).getAmount(), 0.001);
        assertEquals("Gift", statement.get(0).getReference());
    }

    // IT-4
    @Test
    void withdrawFromChequeAccountUpdatesTheDatabase() {
        Customer c = login.login("C001", "1234");
        int cheque = c.viewAccounts().get(1).getAccountNumber();

        transactionController.withdraw(c.getCustomerId(), cheque, "200.50", "ATM");

        assertEquals(8000.00, accountDAO.findByNumber(cheque).getBalance(), 0.001);
    }

    // IT-5
    @Test
    void savingsAccountRefusesWithdrawalsAndBalanceIsUnchanged() {
        Customer c = login.login("C001", "1234");
        int savings = c.viewAccounts().get(0).getAccountNumber();

        assertThrows(IllegalStateException.class,
                () -> transactionController.withdraw(c.getCustomerId(), savings, "10", ""));
        assertEquals(2500.00, accountDAO.findByNumber(savings).getBalance(), 0.001);
    }

    // IT-6
    @Test
    void overdrawIsRefusedAndNothingIsSaved() {
        Customer c = login.login("C001", "1234");
        int cheque = c.viewAccounts().get(1).getAccountNumber();
        int before = transactionDAO.findByAccount(cheque).size();

        assertThrows(IllegalArgumentException.class,
                () -> transactionController.withdraw(c.getCustomerId(), cheque, "99999", ""));

        assertEquals(8200.50, accountDAO.findByNumber(cheque).getBalance(), 0.001);
        assertEquals(before, transactionDAO.findByAccount(cheque).size());
    }

    // IT-7
    @Test
    void invalidAmountsAreRejectedByTheController() {
        Customer c = login.login("C001", "1234");
        int savings = c.viewAccounts().get(0).getAccountNumber();
        for (String bad : new String[] {"", "abc", "-5", "0", "10.999"}) {
            assertThrows(IllegalArgumentException.class,
                    () -> transactionController.deposit(c.getCustomerId(), savings, bad, ""));
        }
        assertEquals(2500.00, accountDAO.findByNumber(savings).getBalance(), 0.001);
    }

    // IT-8
    @Test
    void customerCannotUseSomeoneElsesAccount() {
        Customer c = login.login("C001", "1234");
        int othersInvestment = customerDAO.findById("C002").viewAccounts().get(0).getAccountNumber();

        assertThrows(IllegalArgumentException.class,
                () -> transactionController.deposit(c.getCustomerId(), othersInvestment, "10", ""));
        assertThrows(IllegalArgumentException.class,
                () -> accountController.getStatement(c.getCustomerId(), othersInvestment));
        assertEquals(5000.00, accountDAO.findByNumber(othersInvestment).getBalance(), 0.001);
    }

    // IT-9
    @Test
    void interestIsPaidAtTheCorrectRatesAndRecorded() {
        Customer c1 = login.login("C001", "1234");
        int savings = c1.viewAccounts().get(0).getAccountNumber();
        Customer c2 = login.login("C002", "1234");
        int investment = c2.viewAccounts().get(0).getAccountNumber();

        assertEquals(1.25, interestController.payInterest("C001", savings), 0.001);        // 0.05% of 2500
        assertEquals(250.00, interestController.payInterest("C002", investment), 0.001);   // 5% of 5000

        assertEquals(2501.25, accountDAO.findByNumber(savings).getBalance(), 0.001);
        assertEquals(5250.00, accountDAO.findByNumber(investment).getBalance(), 0.001);
        assertEquals(Transaction.Type.INTEREST,
                transactionDAO.findByAccount(investment).get(0).getType());
    }

    // IT-10
    @Test
    void chequeAccountsDoNotEarnInterest() {
        Customer c = login.login("C001", "1234");
        int cheque = c.viewAccounts().get(1).getAccountNumber();
        assertThrows(IllegalStateException.class, () -> interestController.payInterest("C001", cheque));
        // paying "all" skips the cheque account and pays only the savings interest
        assertEquals(1.25, interestController.payInterestForCustomer("C001"), 0.001);
        assertEquals(8200.50, accountDAO.findByNumber(cheque).getBalance(), 0.001);
    }

    // IT-11
    @Test
    void openAllThreeAccountTypesForANewCustomer() {
        Customer nc = login.register("New Person", "78888888", "4321", "4321");
        assertEquals("C011", nc.getCustomerId());

        Account s = accountController.openAccount("C011", AccountType.SAVINGS, "100", "", "");
        Account i = accountController.openAccount("C011", AccountType.INVESTMENT, "500", "", "");
        Account ch = accountController.openAccount("C011", AccountType.CHEQUE, "50", "Debswana", "Orapa");

        Customer reloaded = login.login("C011", "4321");
        assertEquals(3, reloaded.viewAccounts().size());
        assertEquals(s.getAccountNumber(), reloaded.viewAccounts().get(0).getAccountNumber());
        assertEquals("Investment", reloaded.viewAccounts().get(1).getAccountType());
        assertEquals(ch.getAccountNumber(), reloaded.viewAccounts().get(2).getAccountNumber());
        assertEquals(1, accountController.getStatement("C011", i.getAccountNumber()).size());
    }

    // IT-12
    @Test
    void accountOpeningRulesAreEnforced() {
        login.register("New Person", "78888888", "4321", "4321");
        assertThrows(IllegalArgumentException.class,
                () -> accountController.openAccount("C011", AccountType.INVESTMENT, "499", "", ""));
        assertThrows(IllegalArgumentException.class,
                () -> accountController.openAccount("C011", AccountType.CHEQUE, "100", "", ""));
        assertEquals(0, accountController.getAccounts("C011").size());
    }

    // IT-13
    @Test
    void registrationValidatesInput() {
        assertThrows(IllegalArgumentException.class, () -> login.register("A", "78888888", "1234", "1234"));
        assertThrows(IllegalArgumentException.class, () -> login.register("Valid Name", "12", "1234", "1234"));
        assertThrows(IllegalArgumentException.class, () -> login.register("Valid Name", "78888888", "12", "12"));
        assertThrows(IllegalArgumentException.class, () -> login.register("Valid Name", "78888888", "1234", "9999"));
        assertNull(customerDAO.findById("C011"));
    }

    // IT-14: data really lives in the database, not in memory
    @Test
    void changesSurviveCreatingBrandNewControllersAndDaos() {
        Customer c = login.login("C001", "1234");
        int savings = c.viewAccounts().get(0).getAccountNumber();
        transactionController.deposit("C001", savings, "100", "");

        AccountController freshController = new AccountController(new AccountDAO(db), new TransactionDAO(db));
        assertEquals(2600.00, freshController.getAccounts("C001").get(0).getBalance(), 0.001);
        assertEquals(10800.50, freshController.getTotalBalance("C001"), 0.001);
        assertNotNull(freshController.getStatement("C001", savings));
        assertTrue(freshController.getStatement("C001", savings).size() >= 2);   // opening + deposit
    }
}
