package com.example.notes.logging;

public final class LogSanitizer {

    public static final int MAX_CODE_POINTS = 64;
    private static final int REPLACEMENT = '?';

    private LogSanitizer() {
    }

    public static String sanitize(String value) {
        if (value == null) {
            return "null";
        }
        return value.codePoints()
                .limit(MAX_CODE_POINTS)
                .map(codePoint -> isUnsafe(codePoint) ? REPLACEMENT : codePoint)
                .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append)
                .toString();
    }

    private static boolean isUnsafe(int codePoint) {
        int type = Character.getType(codePoint);
        return Character.isISOControl(codePoint)
                || type == Character.FORMAT
                || type == Character.LINE_SEPARATOR
                || type == Character.PARAGRAPH_SEPARATOR;
    }
}
