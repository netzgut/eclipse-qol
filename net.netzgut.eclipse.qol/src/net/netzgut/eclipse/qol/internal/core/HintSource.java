package net.netzgut.eclipse.qol.internal.core;

import java.util.List;

import org.eclipse.jdt.core.dom.CompilationUnit;
import org.jspecify.annotations.NullMarked;

/// One feature's hints for a compilation unit.
@NullMarked
public interface HintSource {

    /// Whether the feature is switched on. A source that is off is never asked for hints.
    boolean isEnabled(Settings settings);

    /// The hints for `ast`, which has resolved bindings. `source` is the text `ast` was built from.
    List<Hint> hints(CompilationUnit ast, String source, Settings settings);

    /// Whether `ast` covers exactly `source`. When the editor's text changed while the AST was built, the AST's
    /// offsets no longer fit the text, and a new request is on its way.
    static boolean isBuiltFrom(CompilationUnit ast, String source) {
        return ast.getStartPosition() == 0 && ast.getLength() == source.length();
    }
}
