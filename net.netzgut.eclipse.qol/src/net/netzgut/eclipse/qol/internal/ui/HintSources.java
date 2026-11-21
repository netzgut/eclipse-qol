package net.netzgut.eclipse.qol.internal.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.jspecify.annotations.NullMarked;

import net.netzgut.eclipse.qol.internal.core.BraceHints;
import net.netzgut.eclipse.qol.internal.core.ChainHints;
import net.netzgut.eclipse.qol.internal.core.HintSource;
import net.netzgut.eclipse.qol.internal.core.TestLenses;
import net.netzgut.eclipse.qol.internal.core.VarHints;

/// The features that produce hints, in the order their hints are drawn at one place.
@NullMarked
final class HintSources {

    private static final List<HintSource> FEATURES = List.of(new BraceHints(),
                                                              new ChainHints(),
                                                              new VarHints(),
                                                              new TestLenses(TestRunTracker.RESULTS,
                                                                             TestLaunches::coverageAvailable));

    /// Sources a test adds, so the provider can be checked without a real feature.
    private static final List<HintSource> TEST_SOURCES = new CopyOnWriteArrayList<>();

    private HintSources() {
        // static helpers only
    }

    static List<HintSource> all() {
        List<HintSource> all = new ArrayList<>(FEATURES);
        all.addAll(TEST_SOURCES);
        return all;
    }

    static void addForTest(HintSource source) {
        TEST_SOURCES.add(source);
    }

    static void removeForTest(HintSource source) {
        TEST_SOURCES.remove(source);
    }
}
