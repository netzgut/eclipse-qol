package net.netzgut.eclipse.qol.internal.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;

import org.jspecify.annotations.NullMarked;
import org.junit.jupiter.api.Test;

import net.netzgut.eclipse.qol.internal.core.TestElements.TestMethod;
import net.netzgut.eclipse.qol.internal.core.TestLenses.Summary;
import net.netzgut.eclipse.qol.internal.core.TestResults.Result;

@NullMarked
class TestLensesTest {

    private static final int HASH = 42;

    private static final TestMethod PASSES = new TestMethod(0, "app", "p.FooTest", "passes", "h1", HASH);
    private static final TestMethod FAILS  = new TestMethod(0, "app", "p.FooTest", "fails", "h2", HASH);
    private static final TestMethod PARAMS = new TestMethod(0, "app", "p.FooTest", "lengths", "h3", HASH);

    private final TestResults results = new TestResults();
    private final TestLenses  lenses  = new TestLenses(this.results, () -> false);

    @Test
    void showsNothingBeforeARun() {
        // ACT
        Summary summary = this.lenses.summary(List.of(PASSES), Settings.DEFAULTS);

        // ASSERT
        assertEquals(new Summary("", ""), summary);
    }

    @Test
    void showsATickForAPassedMethod() {
        // ARRANGE
        store(PASSES, new Result(1, 0, 0, null, HASH));

        // ACT
        Summary summary = this.lenses.summary(List.of(PASSES), Settings.DEFAULTS);

        // ASSERT
        assertEquals(new Summary("✓", ""), summary);
    }

    @Test
    void showsTheMessageOfAFailedMethod() {
        // ARRANGE
        store(FAILS, new Result(0, 1, 0, "expected: <3> but was: <2>", HASH));

        // ACT
        Summary summary = this.lenses.summary(List.of(FAILS), Settings.DEFAULTS);

        // ASSERT
        assertEquals(new Summary("✗", "failed: expected: <3> but was: <2>"), summary);
    }

    @Test
    void countsTheInvocationsOfAParameterizedMethod() {
        // ARRANGE
        store(PARAMS, new Result(2, 1, 0, "too long", HASH));

        // ACT
        Summary summary = this.lenses.summary(List.of(PARAMS), Settings.DEFAULTS);

        // ASSERT
        assertEquals(new Summary("✗", "2 passed, 1 failed"), summary);
    }

    @Test
    void summarisesAClassWithTheWorstResultAndTheCounts() {
        // ARRANGE
        store(PASSES, new Result(1, 0, 0, null, HASH));
        store(FAILS, new Result(0, 1, 0, "broken", HASH));
        store(PARAMS, new Result(2, 0, 1, null, HASH));

        // ACT
        Summary summary = this.lenses.summary(List.of(PASSES, FAILS, PARAMS), Settings.DEFAULTS);

        // ASSERT
        assertEquals(new Summary("✗", "3 passed, 1 failed, 1 skipped"), summary);
    }

    @Test
    void marksAResultStaleWhenTheMethodChanged() {
        // ARRANGE
        store(PASSES, new Result(1, 0, 0, null, HASH + 1));

        // ACT
        Summary summary = this.lenses.summary(List.of(PASSES), Settings.DEFAULTS);

        // ASSERT
        assertEquals(new Summary("◌", ""), summary);
    }

    @Test
    void showsNoResultsWhenTheyAreSwitchedOff() {
        // ARRANGE
        store(FAILS, new Result(0, 1, 0, "broken", HASH));
        Settings d = Settings.DEFAULTS;
        Settings noResults = new Settings(d.braceHints(), d.minBlockLines(), d.blockKinds(), d.maxLabelLength(),
                                          d.testLenses(), false, d.chainHints(), d.minChainLines(), d.varHints(),
                                          d.hideObviousVar());

        // ACT
        Summary summary = this.lenses.summary(List.of(FAILS), noResults);

        // ASSERT
        assertEquals(new Summary("", ""), summary);
    }

    private void store(TestMethod method, Result result) {
        this.results.replace(Map.of(TestResults.key(method.project(), method.className(), method.name()), result));
    }
}
