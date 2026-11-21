package net.netzgut.eclipse.qol.internal.core;

import org.jspecify.annotations.NullMarked;

/// String helpers shared by the hint labels.
@NullMarked
public final class Strings {

    /// Appended to a label that [#truncate(String, int)] cut.
    public static final String ELLIPSIS = "...";

    private Strings() {
        // static helpers only
    }

    /// Returns `text` unchanged when it has at most `maxLength` characters.
    /// A longer text is cut so that it ends in [#ELLIPSIS] and has exactly `maxLength` characters.
    /// A `maxLength` shorter than the ellipsis returns the ellipsis alone.
    public static String truncate(String text, int maxLength) {
        if (text.length() <= maxLength) {
            return text;
        }
        int kept = maxLength - ELLIPSIS.length();
        if (kept <= 0) {
            return ELLIPSIS;
        }
        return text.substring(0, kept) + ELLIPSIS;
    }

    /// `text` without any whitespace, so that reformatting does not change it.
    public static String withoutWhitespace(String text) {
        StringBuilder kept = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (Character.isWhitespace(c) == false) {
                kept.append(c);
            }
        }
        return kept.toString();
    }

    /// Replaces every run of whitespace, line breaks included, with one space.
    public static String collapseWhitespace(String text) {
        StringBuilder collapsed = new StringBuilder(text.length());
        boolean inWhitespace = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (Character.isWhitespace(c)) {
                if (inWhitespace == false) {
                    collapsed.append(' ');
                }
                inWhitespace = true;
            }
            else {
                collapsed.append(c);
                inWhitespace = false;
            }
        }
        return collapsed.toString();
    }
}
