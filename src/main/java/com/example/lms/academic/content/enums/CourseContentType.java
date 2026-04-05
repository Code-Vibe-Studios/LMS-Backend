package com.example.lms.academic.content.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import java.util.Locale;

public enum CourseContentType {
    VIDEO,
    IMAGE,
    DOCUMENT,
    OTHER;

    @JsonCreator
    public static CourseContentType fromValue(String value) {
        if (value == null) {
            return null;
        }

        String normalized = value.trim().toUpperCase(Locale.ROOT);
        return switch (normalized) {
            case "VIDEO" -> VIDEO;
            case "IMAGE" -> IMAGE;
            case "DOCUMENT", "PDF" -> DOCUMENT;
            case "OTHER", "LINK" -> OTHER;
            default -> throw new IllegalArgumentException("Unsupported content type: " + value);
        };
    }
}
