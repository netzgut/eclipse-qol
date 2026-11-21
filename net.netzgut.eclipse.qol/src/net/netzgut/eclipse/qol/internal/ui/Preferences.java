package net.netzgut.eclipse.qol.internal.ui;

import java.util.EnumSet;
import java.util.Set;

import org.eclipse.jface.preference.IPreferenceStore;
import org.jspecify.annotations.NullMarked;

import net.netzgut.eclipse.qol.internal.core.BlockKind;
import net.netzgut.eclipse.qol.internal.core.Settings;

/// Preference keys, their defaults, and the [Settings] snapshot read from them.
@NullMarked
public final class Preferences {

    public static final String BRACE_HINTS      = "braceHints";
    public static final String MIN_BLOCK_LINES  = "braceHints.minLines";
    public static final String MAX_LABEL_LENGTH = "labels.maxLength";
    public static final String TEST_LENSES      = "testLenses";
    public static final String TEST_RESULTS     = "testLenses.results";
    public static final String CHAIN_HINTS      = "chainHints";
    public static final String MIN_CHAIN_LINES  = "chainHints.minLines";
    public static final String VAR_HINTS        = "varHints";
    public static final String HIDE_OBVIOUS_VAR = "varHints.hideObvious";

    private static final String BLOCK_KIND_PREFIX = "braceHints.kind.";

    private Preferences() {
        // static helpers only
    }

    /// The key that switches brace hints for `kind`.
    public static String blockKind(BlockKind kind) {
        return BLOCK_KIND_PREFIX + kind.name();
    }

    /// Sets the defaults in `store` to [Settings#DEFAULTS].
    public static void setDefaults(IPreferenceStore store) {
        Settings defaults = Settings.DEFAULTS;
        store.setDefault(BRACE_HINTS, defaults.braceHints());
        store.setDefault(MIN_BLOCK_LINES, defaults.minBlockLines());
        for (BlockKind kind : BlockKind.values()) {
            store.setDefault(blockKind(kind), defaults.blockKinds().contains(kind));
        }
        store.setDefault(MAX_LABEL_LENGTH, defaults.maxLabelLength());
        store.setDefault(TEST_LENSES, defaults.testLenses());
        store.setDefault(TEST_RESULTS, defaults.testResults());
        store.setDefault(CHAIN_HINTS, defaults.chainHints());
        store.setDefault(MIN_CHAIN_LINES, defaults.minChainLines());
        store.setDefault(VAR_HINTS, defaults.varHints());
        store.setDefault(HIDE_OBVIOUS_VAR, defaults.hideObviousVar());
    }

    /// The current values of `store`.
    public static Settings read(IPreferenceStore store) {
        Set<BlockKind> blockKinds = EnumSet.noneOf(BlockKind.class);
        for (BlockKind kind : BlockKind.values()) {
            if (store.getBoolean(blockKind(kind))) {
                blockKinds.add(kind);
            }
        }
        return new Settings(store.getBoolean(BRACE_HINTS),
                            store.getInt(MIN_BLOCK_LINES),
                            blockKinds,
                            store.getInt(MAX_LABEL_LENGTH),
                            store.getBoolean(TEST_LENSES),
                            store.getBoolean(TEST_RESULTS),
                            store.getBoolean(CHAIN_HINTS),
                            store.getInt(MIN_CHAIN_LINES),
                            store.getBoolean(VAR_HINTS),
                            store.getBoolean(HIDE_OBVIOUS_VAR));
    }
}
