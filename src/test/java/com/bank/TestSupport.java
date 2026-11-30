package com.bank;

import com.bank.dao.DataSeeder;
import com.bank.dao.Database;

import java.util.UUID;

/** Helpers shared by the tests: a fresh in-memory database for every test. */
public final class TestSupport {
    private TestSupport() { }

    /** An empty database with the schema created. */
    public static Database newDatabase() {
        String override = System.getProperty("bank.test.url");   // optional override
        Database db = override != null
                ? new Database(override.replace("{id}", UUID.randomUUID().toString().replace("-", "")))
                : Database.inMemory("test_" + UUID.randomUUID().toString().replace("-", ""));
        db.initSchema();
        return db;
    }

    /** A database with the 10 sample customers (PIN 1234) already inserted. */
    public static Database newSeededDatabase() {
        Database db = newDatabase();
        DataSeeder.seedIfEmpty(db);
        return db;
    }
}
