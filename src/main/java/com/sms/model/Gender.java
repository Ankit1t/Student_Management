package com.sms.model;

import java.util.Arrays;

/**
 * Student gender, backed by the single-character codes stored in the
 * {@code students.gender} ENUM column.
 */
public enum Gender {
    MALE("M", "Male"),
    FEMALE("F", "Female"),
    OTHER("O", "Other");

    private final String code;
    private final String label;

    Gender(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public String code() {
        return code;
    }

    public String label() {
        return label;
    }

    /**
     * Resolves a {@link Gender} from its stored DB code ({@code M}/{@code F}/{@code O}).
     *
     * @throws IllegalArgumentException if the code does not match a known value
     */
    public static Gender fromCode(String code) {
        return Arrays.stream(values())
                .filter(g -> g.code.equalsIgnoreCase(code))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown gender code: " + code));
    }

    @Override
    public String toString() {
        return label;
    }
}
