package net.netzgut.eclipse.qol.internal.core;

import org.jspecify.annotations.NullMarked;

/// The kinds of block a closing brace hint can name. Each one can be switched off on its own.
@NullMarked
public enum BlockKind {

    /// class, interface, enum, record and annotation type
    TYPE,

    /// method and constructor
    METHOD,

    LAMBDA,

    ANONYMOUS_CLASS,

    /// `if` chains, with or without `else`
    IF,

    /// `for`, enhanced `for`, `while` and `do`
    LOOP,

    /// `switch` and the block of an arrow `case`
    SWITCH,

    /// `try` chains with their `catch` and `finally` blocks
    TRY,

    SYNCHRONIZED,

    /// static and instance initializers
    INITIALIZER
}
