package com.example.lms.common.util;

public final class ValidationPatterns {

    public static final String PHONE = "^[+]?[0-9\\-\\s]{7,20}$";
    public static final String PASSWORD = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z\\d]).{8,64}$";

    private ValidationPatterns() {
    }
}

