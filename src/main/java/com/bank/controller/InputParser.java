package com.bank.controller;

import java.math.BigDecimal;

/** Validates and converts the raw text typed into the GUI. Lives in the controller layer, not the views. */
public final class InputParser {
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("1000000000");

    private InputParser() { }

    /** Converts text such as "1,250.50" or "BWP 250" into a positive amount with at most 2 decimals. */
    public static double parseAmount(String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Enter an amount.");
        }
        String cleaned = text.trim().replace(",", "").replace("BWP", "").replace("bwp", "").trim();
        BigDecimal value;
        try {
            value = new BigDecimal(cleaned);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Enter a valid amount, for example 250.00.");
        }
        if (value.signum() <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero.");
        }
        if (value.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("Amount can have at most 2 decimal places.");
        }
        if (value.compareTo(MAX_AMOUNT) > 0) {
            throw new IllegalArgumentException("Amount is too large.");
        }
        return value.doubleValue();
    }

    /** Trims text and limits its length; returns "" for null. */
    public static String clean(String text, int maxLength) {
        if (text == null) {
            return "";
        }
        String t = text.trim();
        return t.length() > maxLength ? t.substring(0, maxLength) : t;
    }
}
