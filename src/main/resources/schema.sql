-- Banking System database schema (aligned with the Part A class diagram)
-- Customer 1 ---- * Account 1 ---- * Transaction

CREATE TABLE customers (
    customer_id    VARCHAR(20)  PRIMARY KEY,
    customer_name  VARCHAR(100) NOT NULL,
    customer_phone VARCHAR(20)  NOT NULL,
    pin_hash       VARCHAR(64)  NOT NULL
);

CREATE TABLE accounts (
    account_number   INT          PRIMARY KEY,
    customer_id      VARCHAR(20)  NOT NULL,
    account_type     VARCHAR(20)  NOT NULL,
    balance          DOUBLE       NOT NULL,
    date_opened      DATE         NOT NULL,
    employer_name    VARCHAR(100),
    employer_address VARCHAR(150),
    FOREIGN KEY (customer_id) REFERENCES customers (customer_id)
);

CREATE TABLE transactions (
    txn_id         VARCHAR(40)  PRIMARY KEY,
    account_number INT          NOT NULL,
    txn_type       VARCHAR(20)  NOT NULL,
    amount         DOUBLE       NOT NULL,
    balance_after  DOUBLE       NOT NULL,
    created_at     TIMESTAMP    NOT NULL,
    ref_note       VARCHAR(100),
    FOREIGN KEY (account_number) REFERENCES accounts (account_number)
)
