package com.ecoloop.util;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Shared text normalization for the deterministic AI engine. */
public final class TextUtil {

    private TextUtil() {
    }

    /** Lowercase + strip non-alphanumeric characters. */
    public static String normalize(String text) {
        if (text == null) {
            return "";
        }
        return text.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9\\s]", " ").trim();
    }

    public static List<String> tokens(String text) {
        String n = normalize(text);
        if (n.isEmpty()) {
            return List.of();
        }
        return Arrays.asList(n.split("\\s+"));
    }
}
