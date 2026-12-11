package dev.jobhunt.profile.domain;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Value object: always valid, always normalized (trimmed, lower case).
 */
public record Email(String value) {

    private static final Pattern FORMAT = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    public Email {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Email must not be blank");
        }
        value = value.trim().toLowerCase(Locale.ROOT);
        if (!FORMAT.matcher(value).matches()) {
            throw new IllegalArgumentException("Invalid email: " + value);
        }
    }

    @Override
    public String toString() {
        return value;
    }
}
