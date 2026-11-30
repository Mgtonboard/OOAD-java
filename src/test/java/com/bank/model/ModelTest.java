package com.bank.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

/** Unit tests for the core model classes (Part B, section 4). */
class ModelTest {

    @Test
    void depositIncreasesBalance() {
        SavingsAccount s = new SavingsAccount(1001, 1000);
        s.deposit(250.50);
        assertEquals(1250.50, s.getBalance(), 0.001);
    }

    @Test
    void overloadedDepositStoresReference() {
        SavingsAccount s = new SavingsAccount(1001, 100);
        s.deposit(50, "Salary");
        assertEquals(150.0, s.getBalance(), 0.001);
        assertEquals("Salary", s.getLastReference());
    }

    @Test
    void depositMustBePositive() {
        SavingsAccount s = new SavingsAccount(1001, 100);
        assertThrows(IllegalArgumentException.class, () -> s.deposit(0));
        assertThrows(IllegalArgumentException.class, () -> s.deposit(-5));
        assertEquals(100.0, s.getBalance(), 0.001);
    }

    @Test
    void accountCannotStartWithNegativeBalance() {
        assertThrows(IllegalArgumentException.class, () -> new SavingsAccount(1001, -1));
    }

    @Test
    void savingsAccountDoesNotAllowWithdrawals() {
        Account s = new SavingsAccount(1001, 1000);
        assertFalse(s instanceof Withdrawable);
    }

    @Test
    void savingsInterestIsPointZeroFivePercent() {
        SavingsAccount s = new SavingsAccount(1001, 1000);
        assertEquals(0.50, s.calculateMonthlyInterest(), 0.001);
        s.payInterest();
        assertEquals(1000.50, s.getBalance(), 0.001);
    }

    @Test
    void investmentInterestIsFivePercent() {
        InvestmentAccount i = new InvestmentAccount(1002, 1000);
        assertEquals(50.0, i.calculateMonthlyInterest(), 0.001);
        i.payInterest();
        assertEquals(1050.0, i.getBalance(), 0.001);
    }

    @Test
    void investmentNeedsMinimumOpeningDeposit() {
        assertThrows(IllegalArgumentException.class, () -> new InvestmentAccount(1002, 499.99));
        assertEquals(500.0, new InvestmentAccount(1002, 500).getBalance(), 0.001);
    }

    @Test
    void investmentCanBeReloadedBelowTheMinimum() {
        // After withdrawals the balance may be under BWP 500; loading it from the database must work.
        InvestmentAccount i = new InvestmentAccount(1002, 100.0, LocalDate.of(2026, 1, 1));
        assertEquals(100.0, i.getBalance(), 0.001);
    }

    @Test
    void withdrawSucceedsAndFailsCorrectly() {
        InvestmentAccount i = new InvestmentAccount(1002, 500);
        assertTrue(i.withdraw(100));
        assertEquals(400.0, i.getBalance(), 0.001);
        assertFalse(i.withdraw(5000));          // more than the balance
        assertFalse(i.withdraw(0));             // not positive
        assertFalse(i.withdraw(-10));
        assertEquals(400.0, i.getBalance(), 0.001);
    }

    @Test
    void chequeAccountRequiresEmployerDetails() {
        assertThrows(IllegalArgumentException.class, () -> new ChequeAccount(1003, 100, "", "Gaborone"));
        assertThrows(IllegalArgumentException.class, () -> new ChequeAccount(1003, 100, "Debswana", null));
        ChequeAccount c = new ChequeAccount(1003, 100, "Debswana", "Orapa");
        assertEquals("Debswana", c.getEmployerName());
        assertTrue(c.withdraw(40));
        assertEquals(60.0, c.getBalance(), 0.001);
    }

    @Test
    void polymorphismEachAccountDescribesItself() {
        Account[] accounts = {
            new SavingsAccount(1, 100),
            new InvestmentAccount(2, 500),
            new ChequeAccount(3, 100, "Debswana", "Orapa")
        };
        assertEquals("Savings", accounts[0].getAccountType());
        assertEquals("Investment", accounts[1].getAccountType());
        assertEquals("Cheque", accounts[2].getAccountType());
    }

    @Test
    void customerHoldsMultipleAccountsAndCannotDuplicate() {
        Customer c = new Customer("C001", "Test Customer", "71234567");
        c.addAccount(new SavingsAccount(1001, 100));
        c.addAccount(new InvestmentAccount(1002, 500));
        assertEquals(2, c.viewAccounts().size());
        assertEquals(600.0, c.getTotalBalance(), 0.001);
        assertNotNull(c.getAccount(1001));
        assertNull(c.getAccount(9999));
        assertThrows(IllegalArgumentException.class, () -> c.addAccount(new SavingsAccount(1001, 5)));
    }

    @Test
    void customerAccountListCannotBeChangedFromOutside() {
        Customer c = new Customer("C001", "Test Customer", "71234567");
        assertThrows(UnsupportedOperationException.class,
                () -> c.viewAccounts().add(new SavingsAccount(1, 1)));
    }

    @Test
    void customerValidatesItsFields() {
        assertThrows(IllegalArgumentException.class, () -> new Customer("", "Name", "71234567"));
        assertThrows(IllegalArgumentException.class, () -> new Customer("C1", " ", "71234567"));
        assertThrows(IllegalArgumentException.class, () -> new Customer("C1", "Name", "abc"));
    }

    @Test
    void pinIsHashedAndChecked() {
        String hash = Customer.hashPin("C001", "1234");
        Customer c = new Customer("C001", "Test", "71234567", hash);
        assertTrue(c.matchesPin("1234"));
        assertFalse(c.matchesPin("4321"));
        assertFalse(hash.contains("1234"));
    }
}
