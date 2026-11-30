# Integration Test Report (template)

Module: CSE202 Object Oriented Analysis & Design with Java
Test class: `src/test/java/com/bank/IntegrationTest.java`
How to run: `mvn test` (each test starts from a fresh database containing the 10 sample customers).

Each test drives the same controller calls the GUI makes, passes through the model rules and the JDBC
data access layer, and then reads the database back to confirm the result was saved.

After you run `mvn test` in your Codespace, copy the real outcome into the last column and paste the
Maven summary (`Tests run: ..., Failures: 0`) under the table, with a screenshot.

| ID | Scenario | Layers exercised | Expected outcome | Actual |
|----|----------|------------------|------------------|--------|
| IT-1 | Log in as C001 with PIN 1234 (lower-case id) | Login -> Controller -> DAO | Login succeeds; customer has 2 accounts | |
| IT-2 | Wrong PIN, unknown ID, blank fields | Login -> Controller -> DAO | Rejected with a single generic message | |
| IT-3 | Deposit BWP 500 into Savings 1001 | Controller -> Model -> DAO -> DB | Balance 2 500.00 becomes 3 000.00; a DEPOSIT row appears on the statement | |
| IT-4 | Withdraw BWP 200.50 from Cheque 1002 | Controller -> Model -> DAO -> DB | Balance 8 200.50 becomes 8 000.00 | |
| IT-5 | Withdraw from a Savings account | Controller -> Model | Refused (savings does not allow withdrawals); balance unchanged | |
| IT-6 | Withdraw more than the balance | Controller -> Model -> DB | Refused; balance and statement unchanged | |
| IT-7 | Invalid amounts: empty, text, negative, zero, 3 decimals | Controller validation | All rejected; balance unchanged | |
| IT-8 | C001 tries to use C002's account | Controller -> DAO | Rejected ("Account not found"); other customer's balance unchanged | |
| IT-9 | Pay monthly interest on Savings (C001) and Investment (C002) | Controller -> Model -> DB | Savings +1.25 (0.05%); Investment +250.00 (5%); INTEREST rows recorded | |
| IT-10 | Pay interest on a Cheque account | Controller -> Model | Refused for Cheque; "pay all" pays Savings only | |
| IT-11 | Register a new customer and open Savings, Investment and Cheque accounts | Controller -> Model -> DAO -> DB | New ID C011; 3 accounts stored as the correct subclasses; opening transactions recorded | |
| IT-12 | Open Investment with BWP 499; open Cheque without employer | Controller -> Model | Both rejected; nothing saved | |
| IT-13 | Register with bad name, phone, PIN, mismatched PIN | Controller validation | All rejected; no customer saved | |
| IT-14 | Create brand-new controllers and DAOs after a deposit | Controller -> DAO -> DB | Data is read back from the database (balance 2 600.00, total 10 800.50) | |

## Results

(Paste the output of `mvn test` here and add a screenshot of the GUI.)
