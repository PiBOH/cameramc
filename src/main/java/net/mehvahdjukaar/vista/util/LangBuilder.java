package net.mehvahdjukaar.vista.util;

import java.util.Locale;

/** Turns a registry path into something a player can read. */
public final class LangBuilder {

    private LangBuilder() {
    }

    /** {@code light_blue_cassette} becomes {@code Light Blue Cassette}. */
    public static String getReadableName(String path) {
        if (path == null || path.isEmpty()) return "";
        String[] words = path.split("[_./]");
        StringBuilder out = new StringBuilder(path.length());
        for (String word : words) {
            if (word.isEmpty()) continue;
            if (!out.isEmpty()) out.append(' ');
            out.append(Character.toUpperCase(word.charAt(0)))
                    .append(word.substring(1).toLowerCase(Locale.ROOT));
        }
        return out.toString();
    }
}
