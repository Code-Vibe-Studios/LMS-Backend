package com.example.lms.common.util;

import java.util.Locale;

public final class InstituteCodeNormalizer {

    private InstituteCodeNormalizer() {
    }

    public static String normalize(String value) {
        return value == null ? null : value.trim().toUpperCase(Locale.ROOT);
    }
}

