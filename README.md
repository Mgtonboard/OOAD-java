# BAC Banking System (CSE202 OOAD with Java, Part B)

A layered Java banking application: JavaFX screens, controllers, core model classes, and a JDBC/H2 database.

## Architecture

```
View (JavaFX boundary classes)      LoginView, AccountView, StatementView, FormDialog
        |  only talks to controllers
Controller                          LoginController, AccountController,
        |                           TransactionController, InterestController, InputParser
        |  validates input, applies rules, saves via DAOs
Model (core domain classes)         Account (abstract), SavingsAccount, InvestmentAccount,
        |                           ChequeAccount, Customer, Transaction,
        |                           interfaces Withdrawable + InterestBearing
DAO (JDBC)                          Database, CustomerDAO, AccountDAO, TransactionDAO, DataSeeder
        |
H2 database (./data/bank)           schema: src/main/resources/schema.sql
```

Rules of the design: views contain no business logic; the model contains no GUI or SQL code; only the DAO classes contain SQL.

## OOP principles and where to find them

| Principle | Where |
|---|---|
| Abstraction | `Account` is abstract with abstract `getAccountType()` |
| Inheritance | `SavingsAccount`, `InvestmentAccount`, `ChequeAccount` extend `Account` |
| Interfaces | `Withdrawable` (Cheque, Investment), `InterestBearing` (Savings, Investment) |
| Polymorphism | `AccountDAO.map()` and `InterestController.pay()` treat accounts through their parent/interface types |
| Overriding | `getAccountType()`, `withdraw()`, `calculateMonthlyInterest()`, `payInterest()` |
| Overloading | `Account.deposit(amount)` / `deposit(amount, reference)`; two constructors on each account class |
| Encapsulation | private fields, getters only, `Customer.viewAccounts()` returns an unmodifiable list |

## Business rules (from the brief)

- Savings: 0.05% monthly interest, **no withdrawals**.
- Investment: 5% monthly interest, deposits and withdrawals, **opened with at least BWP 500.00**.
- Cheque: deposits and withdrawals, **employer name and address required**.
- A customer can hold any number of accounts; an account always belongs to a customer.

## Run it

Requires Java 17+ and Maven.

```bash
mvn test            # run all unit + integration tests
mvn javafx:run      # start the GUI   (or press F5 / "Banking System (GUI)")
```

The first run creates `./data/bank` and inserts **10 sample customers** (C001 to C010, PIN `1234`).
To reset the data, delete the `data` folder.

The JavaFX window needs a display. In a Codespace, enable the desktop (see `docs/devcontainer-with-desktop.json`), then open port 6080 in the browser (password: `vscode`).

## Tests

| File | What it covers |
|---|---|
| `ModelTest` | account rules, interest rates, overloading, polymorphism, customer validation |
| `DaoTest` | create/read/update/delete for customers, accounts, transactions; rollback |
| `IntegrationTest` | full flows: login -> controller -> model -> JDBC -> database (see `docs/INTEGRATION_TEST_REPORT.md`) |
