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
}
