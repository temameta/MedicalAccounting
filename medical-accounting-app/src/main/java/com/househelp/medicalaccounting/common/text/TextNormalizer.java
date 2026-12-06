package com.househelp.medicalaccounting.common.text;

import lombok.experimental.UtilityClass;

import java.util.Locale;

/**
 * Normalizes user-provided text for display and for case-insensitive search.
 * <p>
 * Search works against pre-normalized database columns instead of SQL {@code lower()} so that
 * Cyrillic (and any other non-ASCII) text is matched consistently regardless of the PostgreSQL
 * locale installed on the server.
 */
@UtilityClass
public class TextNormalizer {

    public static String collapseWhitespace(String value) {
        if (value == null) {
            return "";
        }
        return value.strip().replaceAll("[\\p{Z}\\s]+", " ");
    }

    public static String normalizeForSearch(String value) {
        return collapseWhitespace(value).toLowerCase(Locale.ROOT);
    }

    public static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    public static String likePattern(String value) {
        String normalized = normalizeForSearch(value);
        String escaped = normalized
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        return "%" + escaped + "%";
    }
}
