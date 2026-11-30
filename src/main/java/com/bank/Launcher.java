package com.bank;

import javafx.application.Application;

/**
 * Entry point for F5 / "Run" in VS Code. It is a separate class that does NOT extend
 * Application, because JavaFX apps started from the classpath need a plain main class.
 */
public class Launcher {
    public static void main(String[] args) {
        Application.launch(BankApp.class, args);
    }
}
