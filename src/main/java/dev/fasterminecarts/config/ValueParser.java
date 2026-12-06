package dev.fasterminecarts.config;

import java.util.ArrayList;
import java.util.List;

final class ValueParser {

    private ValueParser() {
    }

    static Object parse(Object current, String raw) {
        String text = raw.trim();
        if (current instanceof Boolean) {
            return parseBoolean(text);
        }
        if (current instanceof Integer) {
            return parseInteger(text);
        }
        if (current instanceof Number) {
            return parseDecimal(text);
        }
        if (current instanceof List<?>) {
            return parseList(text);
        }
        if (current instanceof String) {
            return raw;
        }
        return null;
    }

    static String expectationKey(Object current) {
        if (current instanceof Boolean) {
            return "expected-boolean";
        }
        if (current instanceof Integer) {
            return "expected-integer";
        }
        if (current instanceof Number) {
            return "expected-number";
        }
        if (current instanceof List<?>) {
            return "expected-list";
        }
        return "expected-text";
    }

    static String display(Object value) {
        if (value instanceof List<?> list) {
            return list.isEmpty() ? "all" : String.join(", ", list.stream().map(Object::toString).toList());
        }
        return String.valueOf(value);
    }

    private static Boolean parseBoolean(String text) {
        if (text.equalsIgnoreCase("true")) {
            return Boolean.TRUE;
        }
        if (text.equalsIgnoreCase("false")) {
            return Boolean.FALSE;
        }
        return null;
    }

    private static Integer parseInteger(String text) {
        try {
            int value = Integer.parseInt(text);
            return value >= 0 ? value : null;
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private static Double parseDecimal(String text) {
        try {
            double value = Double.parseDouble(text);
            return Double.isFinite(value) && value >= 0.0 ? value : null;
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private static List<String> parseList(String text) {
        List<String> values = new ArrayList<>();
        if (text.equalsIgnoreCase("all") || text.equalsIgnoreCase("none") || text.equals("[]")) {
            return values;
        }
        for (String part : text.split(",")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                values.add(trimmed);
            }
        }
        return values;
    }
}
