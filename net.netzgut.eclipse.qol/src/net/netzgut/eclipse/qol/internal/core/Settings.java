package net.netzgut.eclipse.qol.internal.core;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

import org.jspecify.annotations.NullMarked;

/// A snapshot of the preferences, taken once per hint computation.
///
/// @param braceHints      closing brace hints on
/// @param minBlockLines   physical lines from `{` to `}` a block needs for a hint
/// @param blockKinds      block kinds that get a hint
/// @param maxLabelLength  length at which a label is cut
/// @param testLenses      Run, Debug and Coverage above tests on
/// @param testResults     last test result shown on those lines
/// @param chainHints      type hints in call chains on
/// @param minChainLines   lines a call chain needs for hints
/// @param varHints        type hints after `var` on
/// @param hideObviousVar  no `var` hint when the line already shows the type
@NullMarked
public record Settings(boolean braceHints,
                       int minBlockLines,
                       Set<BlockKind> blockKinds,
                       int maxLabelLength,
                       boolean testLenses,
                       boolean testResults,
                       boolean chainHints,
                       int minChainLines,
                       boolean varHints,
                       boolean hideObviousVar) {

    /// The defaults from the spec.
    public static final Settings DEFAULTS = new Settings(true,
                                                         20,
                                                         EnumSet.allOf(BlockKind.class),
                                                         40,
                                                         true,
                                                         true,
                                                         true,
                                                         3,
                                                         true,
                                                         true);

    public Settings {
        Objects.requireNonNull(blockKinds);
        blockKinds = Set.copyOf(blockKinds);
    }
}
