package net.netzgut.eclipse.qol.internal.core;

import org.jspecify.annotations.NullMarked;

/// What a click on a [Hint] does.
@NullMarked
public sealed interface Click {

    /// Moves the caret to `offset` and reveals it.
    record GoTo(int offset) implements Click {}

    /// Opens the Java element with the handle identifier `handle`, a type.
    record OpenType(String handle) implements Click {}
}
