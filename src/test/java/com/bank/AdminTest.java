package com.bank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.bank.controller.AccountController;
import com.bank.controller.AdminController;
import com.bank.controller.InterestController;
import com.bank.controller.LoginController;
import com.bank.dao.AccountDAO;
import com.bank.dao.CustomerDAO;
import com.bank.dao.Database;
import com.bank.dao.TransactionDAO;
import com.bank.model.Account;
import com.bank.model.AccountType;
import com.bank.model.ChequeAccount;
import com.bank.model.Customer;
import com.bank.model.InvestmentAccount;
import com.bank.model.SavingsAccount;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests for the Bank Admin requirements (Part A):
 * (i) open accounts, (ii) multiple accounts per customer, (iii) Investment needs BWP 500,
 * (iv) Cheque only for working people, (v) 5% on Investment, (vi) 0.05% on Savings,
 * (vii) Savings does not allow withdrawals.
 */
class AdminTest {
    private Database db;
    private LoginController login;
    private AdminController admin;
    private AccountDAO accountDAO;
    private CustomerDAO customerDAO;

    @BeforeEach
    void setUp() {
        db = TestSupport.newSeededDatabase();
        customerDAO = new CustomerDAO(db);
        accountDAO = new AccountDAO(db);
        TransactionDAO transactionDAO = new TransactionDAO(db);
        AccountController accountController = new AccountController(accountDAO, transactionDAO);
        InterestController interestController = new InterestController(accountDAO);
        login = new LoginController(customerDAO);
        admin = new AdminController(customerDAO, accountController, interestController);
    }

    @Test
    void adminCanLogInWithTheAdminPin() {
        assertTrue(login.isAdminId("admin"));
        assertTrue(login.isAdminId(" ADMIN "));
        assertFalse(login.isAdminId("C001"));
        login.adminLogin("ADMIN", "admin1234");     // no exception
    }

    @Test
    void adminLoginRejectsWrongPinAndWrongId() {
        assertThrows(IllegalArgumentException.class, () -> login.adminLogin("ADMIN", "0000"));
        assertThrows(IllegalArgumentException.class, () -> login.adminLogin("ADMIN", null));
        assertThrows(IllegalArgumentException.class, () -> login.adminLogin("C001", "admin1234"));
    }

    @Test
    void customersCannotRegisterTheAdminId() {
        assertThrows(IllegalArgumentException.class,
                () -> login.register("ADMIN", "Sneaky Person", "78888888", "1234", "1234"));
    }

    // (i) + (ii)
    @Test
    void adminOpensSeveralAccountsForTheSameCustomer() {
        int before = customerDAO.findById("C005").viewAccounts().size();   // 1 savings account
        admin.openAccount("C005", AccountType.SAVINGS, "50", "", "");
        admin.openAccount("C005", AccountType.INVESTMENT, "500", "", "");
        admin.openAccount("C005", AccountType.CHEQUE, "10", "Debswana", "Orapa");
        assertEquals(before + 3, customerDAO.findById("C005").viewAccounts().size());
    }

    @Test
    void adminMustChooseAnExistingCustomer() {
        assertThrows(IllegalArgumentException.class,
                () -> admin.openAccount(null, AccountType.SAVINGS, "50", "", ""));
        assertThrows(IllegalArgumentException.class,
                () -> admin.openAccount("NOPE", AccountType.SAVINGS, "50", "", ""));
    }

    // (iii)
    @Test
    void investmentAccountNeedsAtLeastBwp500() {
        assertThrows(IllegalArgumentException.class,
                () -> admin.openAccount("C005", AccountType.INVESTMENT, "499.99", "", ""));
        Account ok = admin.openAccount("C005", AccountType.INVESTMENT, "500", "", "");
        assertTrue(ok instanceof InvestmentAccount);
    }

    // (iv)
    @Test
    void chequeAccountNeedsEmploymentDetails() {
        assertThrows(IllegalArgumentException.class,
                () -> admin.openAccount("C005", AccountType.CHEQUE, "100", "", ""));
        assertThrows(IllegalArgumentException.class,
                () -> admin.openAccount("C005", AccountType.CHEQUE, "100", "Debswana", ""));
        Account ok = admin.openAccount("C005", AccountType.CHEQUE, "100", "Debswana", "Orapa");
        assertTrue(ok instanceof ChequeAccount);
    }

    // (v) + (vi)
    @Test
    void adminPaysFivePercentAndPointZeroFivePercent() {
        // C003 holds Savings 1200.00 (0.05% = 0.60) and Investment 3000.00 (5% = 150.00)
        assertEquals(150.60, admin.payInterestForCustomer("C003"), 0.001);
        Customer c3 = customerDAO.findById("C003");
        double savings = 0;
        double investment = 0;
        for (Account a : c3.viewAccounts()) {
            if (a instanceof SavingsAccount) {
                savings = a.getBalance();
            } else if (a instanceof InvestmentAccount) {
                investment = a.getBalance();
            }
        }
        assertEquals(1200.60, savings, 0.001);
        assertEquals(3150.00, investment, 0.001);
    }

    @Test
    void payingInterestForEveryoneCoversAllSavingsAndInvestmentAccounts() {
        // Seed data: savings interest 12.15 + investment interest 1037.50
        assertEquals(1049.65, admin.payInterestForAllCustomers(), 0.001);
    }

    @Test
    void interestIsPaidOnlyOncePerMonth() {
        assertEquals(1049.65, admin.payInterestForAllCustomers(), 0.001);
        assertEquals(0.0, admin.payInterestForAllCustomers(), 0.001);       // second run pays nothing
        assertEquals(0.0, admin.payInterestForCustomer("C003"), 0.001);
        InterestController interest = new InterestController(accountDAO);
        int savingsOfC001 = customerDAO.findById("C001").viewAccounts().get(0).getAccountNumber();
        assertThrows(IllegalStateException.class, () -> interest.payInterest("C001", savingsOfC001));
    }

    @Test
    void interestIsNotPaidOnChequeAccounts() {
        // C004 holds only a Cheque account
        assertEquals(0.0, admin.payInterestForCustomer("C004"), 0.001);
        assertEquals(15300.75, customerDAO.findById("C004").viewAccounts().get(0).getBalance(), 0.001);
    }

    // (vii)
    @Test
    void savingsAccountsNeverAllowWithdrawals() {
        Account s = admin.openAccount("C005", AccountType.SAVINGS, "100", "", "");
        assertFalse(s instanceof com.bank.model.Withdrawable);
    }
}
