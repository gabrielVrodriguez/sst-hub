package com.ssthub.adapters.outbound.persistence;

/**
 * Builds LIKE patterns from user input, escaping the wildcard characters it may contain.
 * The escape character is {@code !}: a backslash would itself need escaping inside MySQL string literals.
 */
final class LikePatterns {

    static final char ESCAPE = '!';

    private LikePatterns() {
    }

    /** {@code %term%}, lower-cased, with {@code %}, {@code _} and the escape character escaped. */
    static String contains(String term) {
        return "%" + escape(term.toLowerCase()) + "%";
    }

    /** {@code term%} with wildcards escaped. */
    static String startsWith(String term) {
        return escape(term) + "%";
    }

    private static String escape(String value) {
        StringBuilder escaped = new StringBuilder(value.length());
        for (char c : value.toCharArray()) {
            if (c == '%' || c == '_' || c == ESCAPE) {
                escaped.append(ESCAPE);
            }
            escaped.append(c);
        }
        return escaped.toString();
    }
}
