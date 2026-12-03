package com.ssthub.domain.document;

import com.ssthub.domain.DomainValidationException;

import java.util.regex.Pattern;

/**
 * Brazilian individual taxpayer identifier (CPF): 11 digits, the last two being modulo-11 check digits.
 *
 * <p>The CPF is personal data: {@link #toString()} returns the masked form so it never leaks into
 * logs by accident; use {@link #format()} only where the full value must be shown.
 */
public final class Cpf {

    public static final String FIELD = "cpf";
    private static final Pattern SHAPE = Pattern.compile("[0-9]{11}");
    private static final Pattern PUNCTUATION = Pattern.compile("[.\\-\\s]");

    private final String value;

    private Cpf(String value) {
        this.value = value;
    }

    /** Parses user input (punctuation ignored); throws if it is not a valid CPF. */
    public static Cpf parse(String raw) {
        String normalized = normalize(raw);
        if (!isValidNormalized(normalized)) {
            throw DomainValidationException.of(FIELD, "CPF inválido.");
        }
        return new Cpf(normalized);
    }

    public static String normalize(String raw) {
        return raw == null ? "" : PUNCTUATION.matcher(raw).replaceAll("");
    }

    public static boolean isValid(String raw) {
        return isValidNormalized(normalize(raw));
    }

    private static boolean isValidNormalized(String cpf) {
        if (!SHAPE.matcher(cpf).matches() || cpf.chars().distinct().count() == 1) {
            return false;
        }
        return cpf.charAt(9) - '0' == checkDigit(cpf, 9) && cpf.charAt(10) - '0' == checkDigit(cpf, 10);
    }

    static int checkDigit(String digits, int length) {
        int sum = 0;
        for (int i = 0; i < length; i++) {
            sum += (digits.charAt(i) - '0') * (length + 1 - i);
        }
        int remainder = (sum * 10) % 11;
        return remainder == 10 ? 0 : remainder;
    }

    /** Normalized 11-digit value, as stored. */
    public String getValue() {
        return value;
    }

    /** Full display format {@code 000.000.000-00}. */
    public String format() {
        return value.substring(0, 3) + "." + value.substring(3, 6) + "." + value.substring(6, 9) + "-" + value.substring(9);
    }

    /** Masked display format {@code ***.000.000-**}, used in lists. */
    public String masked() {
        return "***." + value.substring(3, 6) + "." + value.substring(6, 9) + "-**";
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Cpf && ((Cpf) other).value.equals(value);
    }

    @Override
    public int hashCode() {
        return value.hashCode();
    }

    @Override
    public String toString() {
        return masked();
    }
}
