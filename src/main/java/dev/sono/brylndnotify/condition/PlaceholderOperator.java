package dev.sono.brylndnotify.condition;

import java.util.Locale;

/**
 * Comparison operators for placeholder conditions.
 */
public enum PlaceholderOperator {

    EQUALS("equals") {
        @Override
        public boolean matches(String actual, String expected) {
            return actual.equals(expected);
        }
    },
    NOT_EQUALS("not-equals") {
        @Override
        public boolean matches(String actual, String expected) {
            return !actual.equals(expected);
        }
    },
    CONTAINS("contains") {
        @Override
        public boolean matches(String actual, String expected) {
            return actual.contains(expected);
        }
    },
    STARTS_WITH("starts-with") {
        @Override
        public boolean matches(String actual, String expected) {
            return actual.startsWith(expected);
        }
    },
    ENDS_WITH("ends-with") {
        @Override
        public boolean matches(String actual, String expected) {
            return actual.endsWith(expected);
        }
    },
    GREATER_THAN("greater-than") {
        @Override
        public boolean matches(String actual, String expected) {
            Double a = toNumber(actual);
            Double b = toNumber(expected);
            return a != null && b != null && Double.compare(a, b) > 0;
        }
    },
    GREATER_OR_EQUAL("greater-or-equal") {
        @Override
        public boolean matches(String actual, String expected) {
            Double a = toNumber(actual);
            Double b = toNumber(expected);
            return a != null && b != null && Double.compare(a, b) >= 0;
        }
    },
    LESS_THAN("less-than") {
        @Override
        public boolean matches(String actual, String expected) {
            Double a = toNumber(actual);
            Double b = toNumber(expected);
            return a != null && b != null && Double.compare(a, b) < 0;
        }
    },
    LESS_OR_EQUAL("less-or-equal") {
        @Override
        public boolean matches(String actual, String expected) {
            Double a = toNumber(actual);
            Double b = toNumber(expected);
            return a != null && b != null && Double.compare(a, b) <= 0;
        }
    };

    private final String configName;

    PlaceholderOperator(String configName) {
        this.configName = configName;
    }

    public String configName() {
        return configName;
    }

    public abstract boolean matches(String actual, String expected);

    /**
     * Reads an operator from its config name. Common symbol forms are accepted too.
     *
     * @return the operator, or null when the name is unknown
     */
    public static PlaceholderOperator fromConfig(String raw) {
        if (raw == null) {
            return null;
        }
        return switch (raw.trim().toLowerCase(Locale.ROOT)) {
            case "equals", "==" -> EQUALS;
            case "not-equals", "!=" -> NOT_EQUALS;
            case "contains" -> CONTAINS;
            case "starts-with", "starts_with" -> STARTS_WITH;
            case "ends-with", "ends_with" -> ENDS_WITH;
            case "greater-than", ">" -> GREATER_THAN;
            case "greater-or-equal", ">=" -> GREATER_OR_EQUAL;
            case "less-than", "<" -> LESS_THAN;
            case "less-or-equal", "<=" -> LESS_OR_EQUAL;
            default -> null;
        };
    }

    /**
     * Reads a number. A value that is not a number returns null and never matches.
     */
    private static Double toNumber(String value) {
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
