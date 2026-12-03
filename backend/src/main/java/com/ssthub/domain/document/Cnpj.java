package com.ssthub.domain.document;

import com.ssthub.domain.DomainValidationException;

import java.util.regex.Pattern;

/**
 * Brazilian company identifier (CNPJ), numeric or alphanumeric (IN RFB 2.229/2024).
 *
 * <p>Twelve characters {@code [A-Z0-9]} followed by two numeric check digits. Each check digit is
 * modulo 11 over the character values (ASCII code minus 48) with weights 2..9 cycling from the
 * right. For a numeric CNPJ this is exactly the classic algorithm, so one implementation validates
 * both formats.
 */
public final class Cnpj {

    public static final String FIELD = "cnpj";
    private static final Pattern SHAPE = Pattern.compile("[0-9A-Z]{12}[0-9]{2}");
    private static final Pattern PUNCTUATION = Pattern.compile("[.\\-/\\s]");

    private final String value;

    private Cnpj(String value) {
        this.value = value;
    }

    /** Parses user input (punctuation and letter case ignored); throws if it is not a valid CNPJ. */
    public static Cnpj parse(String raw) {
        String normalized = normalize(raw);
        if (!isValidNormalized(normalized)) {
            throw DomainValidationException.of(FIELD, "CNPJ inválido.");
        }
        return new Cnpj(normalized);
    }

    /** Removes punctuation and upper-cases letters; does not validate. */
    public static String normalize(String raw) {
        return raw == null ? "" : PUNCTUATION.matcher(raw).replaceAll("").toUpperCase();
    }

    public static boolean isValid(String raw) {
        return isValidNormalized(normalize(raw));
    }

    private static boolean isValidNormalized(String cnpj) {
        if (!SHAPE.matcher(cnpj).matches() || allSameCharacter(cnpj)) {
            return false;
        }
        int first = checkDigit(cnpj, 12);
        int second = checkDigit(cnpj.substring(0, 12) + first, 13);
        return cnpj.charAt(12) - '0' == first && cnpj.charAt(13) - '0' == second;
    }

    static int checkDigit(String characters, int length) {
        int sum = 0;
        int weight = 2;
        for (int i = length - 1; i >= 0; i--) {
            sum += (characters.charAt(i) - 48) * weight;
            weight = weight == 9 ? 2 : weight + 1;
        }
        int remainder = sum % 11;
        return remainder < 2 ? 0 : 11 - remainder;
    }

    private static boolean allSameCharacter(String value) {
        return value.chars().distinct().count() == 1;
    }

    /** Normalized 14-character value, as stored. */
    public String getValue() {
        return value;
    }

    /** Display format {@code XX.XXX.XXX/XXXX-00}. */
    public String format() {
        return value.substring(0, 2) + "." + value.substring(2, 5) + "." + value.substring(5, 8)
                + "/" + value.substring(8, 12) + "-" + value.substring(12);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Cnpj && ((Cnpj) other).value.equals(value);
    }

    @Override
    public int hashCode() {
        return value.hashCode();
    }

    @Override
    public String toString() {
        return format();
    }
}
