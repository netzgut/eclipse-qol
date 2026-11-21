package net.netzgut.eclipse.qol.internal.core;

import java.util.List;

import org.eclipse.jdt.core.dom.CompilationUnit;
import org.jspecify.annotations.NullMarked;

/// One feature's hints for a compilation unit.
@NullMarked
public interface HintSource {

    /// Whether the feature is switched on. A source that is off is never asked for hints.
    boolean isEnabled(Settings settings);

    /// The hints for `ast`, which has resolved bindings.
    List<Hint> hints(CompilationUnit ast, Settings settings);
}
