package com.kdbank.util;

public final class Text {
    private Text() { }

    /**
     * Tidies text typed by a person into one line. Control characters go, and so do the invisible
     * ones that can reverse or hide text, so a name always reads the way it is stored. The joiners
     * U+200C and U+200D stay, because Indian scripts and emoji need them.
     */
    public static String oneLine(String text) {
        if (text == null) return "";
        return text.replaceAll("[\\p{Cc}\\s\\u2028\\u2029]+", " ")
                .replaceAll("[\\p{Cf}&&[^\\u200C\\u200D]]", "")
                .strip();
    }
}
