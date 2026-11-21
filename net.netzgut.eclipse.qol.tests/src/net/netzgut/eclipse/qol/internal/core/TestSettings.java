package net.netzgut.eclipse.qol.internal.core;

import org.jspecify.annotations.NullMarked;

/// [Settings] for tests, from the defaults with one change.
@NullMarked
final class TestSettings {

    private TestSettings() {
        // static helpers only
    }

    static Settings hideObviousVar(boolean hide) {
        Settings d = Settings.DEFAULTS;
        return new Settings(d.braceHints(), d.minBlockLines(), d.blockKinds(), d.maxLabelLength(), d.testLenses(),
                            d.testResults(), d.chainHints(), d.minChainLines(), d.varHints(), hide);
    }

    static Settings minChainLines(int lines) {
        Settings d = Settings.DEFAULTS;
        return new Settings(d.braceHints(), d.minBlockLines(), d.blockKinds(), d.maxLabelLength(), d.testLenses(),
                            d.testResults(), d.chainHints(), lines, d.varHints(), d.hideObviousVar());
    }
}
