package net.netzgut.eclipse.qol.internal.core;

import org.jspecify.annotations.NullMarked;

/// Where a [Hint] is drawn relative to its offset.
@NullMarked
public enum Placement {

    /// After the last character of the offset's line.
    LINE_END,

    /// At the offset itself, pushing the following text to the right.
    INLINE,

    /// On a line of its own, above the offset's line.
    HEADER
}
