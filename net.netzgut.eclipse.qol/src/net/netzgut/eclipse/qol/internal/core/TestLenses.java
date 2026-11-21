package net.netzgut.eclipse.qol.internal.core;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

import org.eclipse.jdt.core.dom.CompilationUnit;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import net.netzgut.eclipse.qol.internal.core.TestElements.TestClass;
import net.netzgut.eclipse.qol.internal.core.TestElements.TestMethod;
import net.netzgut.eclipse.qol.internal.core.TestElements.Tests;
import net.netzgut.eclipse.qol.internal.core.TestResults.Outcome;
import net.netzgut.eclipse.qol.internal.core.TestResults.Result;

/// `Run | Debug | Coverage` above each test method and test class, with the last result.
///
/// ```
/// ✗ Run | Debug | Coverage | 11 passed, 1 failed
/// public class ParserTest {
///
///     ✗ Run | Debug | Coverage | failed: expected <3> but was <2>
///     @Test
///     void countsLines() {
/// ```
///
/// Each action is a header hint of its own, so each has its own click. The editor joins them with ` | `.
@NullMarked
public final class TestLenses implements HintSource {

    public static final String RUN      = "run";
    public static final String DEBUG    = "debug";
    public static final String COVERAGE = "coverage";

    static final String PASSED  = "✓";
    static final String FAILED  = "✗";
    static final String SKIPPED = "○";
    static final String STALE   = "◌";

    private final TestResults     results;
    private final BooleanSupplier coverageAvailable;

    /// @param coverageAvailable whether the `coverage` launch mode exists, which EclEmma adds
    public TestLenses(TestResults results, BooleanSupplier coverageAvailable) {
        this.results = results;
        this.coverageAvailable = coverageAvailable;
    }

    @Override
    public boolean isEnabled(Settings settings) {
        return settings.testLenses();
    }

    @Override
    public List<Hint> hints(CompilationUnit ast, String source, Settings settings) {
        Tests tests = TestElements.find(ast, source);
        boolean coverage = this.coverageAvailable.getAsBoolean();
        List<Hint> hints = new ArrayList<>();
        for (TestClass testClass : tests.classes()) {
            Summary summary = summary(testClass.methods(), settings);
            hints.addAll(lens(testClass.header(), testClass.handle(), summary, coverage, settings));
        }
        for (TestMethod method : tests.methods()) {
            Summary summary = summary(List.of(method), settings);
            hints.addAll(lens(method.header(), method.handle(), summary, coverage, settings));
        }
        return hints;
    }

    /// What a line shows of the results: a symbol and a text, both empty without results.
    record Summary(String symbol, String text) {

        static final Summary NONE = new Summary("", "");
    }

    /// Sums the results of `methods`. One method with one invocation shows its failure message, more show counts.
    Summary summary(List<TestMethod> methods, Settings settings) {
        if (settings.testResults() == false) {
            return Summary.NONE;
        }
        int passed = 0;
        int failed = 0;
        int skipped = 0;
        boolean stale = false;
        String message = null;
        for (TestMethod method : methods) {
            Result result = this.results.get(method.project(), method.className(), method.name());
            if (result != null) {
                passed += result.passed();
                failed += result.failed();
                skipped += result.skipped();
                stale = stale || isStale(result, method);
                if (message == null) {
                    message = result.message();
                }
            }
        }
        int total = passed + failed + skipped;
        if (total == 0) {
            return Summary.NONE;
        }
        Result sum = new Result(passed, failed, skipped, message, 0);
        String symbol = symbol(sum.outcome());
        if (stale) {
            symbol = STALE;
        }
        String text = counts(sum);
        if (methods.size() == 1 && total == 1) {
            text = failure(sum);
        }
        return new Summary(symbol, Strings.truncate(text, settings.maxLabelLength()));
    }

    private static boolean isStale(Result result, TestMethod method) {
        return result.sourceHash() != 0 && result.sourceHash() != method.sourceHash();
    }

    private static List<Hint> lens(int header,
                                   @Nullable String handle,
                                   Summary summary,
                                   boolean coverage,
                                   Settings settings) {
        if (handle == null) {
            return List.of();
        }
        List<Hint> hints = new ArrayList<>();
        String run = "Run";
        if (summary.symbol().isEmpty() == false) {
            run = summary.symbol() + " " + run;
        }
        hints.add(action(header, run, handle, RUN));
        hints.add(action(header, "Debug", handle, DEBUG));
        if (coverage) {
            hints.add(action(header, "Coverage", handle, COVERAGE));
        }
        if (summary.text().isEmpty() == false) {
            hints.add(new Hint(header, Placement.HEADER, summary.text(), null, null));
        }
        return hints;
    }

    private static Hint action(int header, String label, String handle, String mode) {
        return new Hint(header, Placement.HEADER, label, null, new Click.Launch(handle, mode));
    }

    private static String symbol(Outcome outcome) {
        return switch (outcome) {
            case PASSED -> PASSED;
            case FAILED -> FAILED;
            case SKIPPED -> SKIPPED;
        };
    }

    /// `11 passed, 1 failed`, leaving out the zeros.
    private static String counts(Result result) {
        List<String> parts = new ArrayList<>();
        if (result.passed() > 0) {
            parts.add(result.passed() + " passed");
        }
        if (result.failed() > 0) {
            parts.add(result.failed() + " failed");
        }
        if (result.skipped() > 0) {
            parts.add(result.skipped() + " skipped");
        }
        return String.join(", ", parts);
    }

    /// `failed: <message>` for a failure, nothing otherwise.
    private static String failure(Result result) {
        String message = result.message();
        if (result.outcome() != Outcome.FAILED) {
            return "";
        }
        if (message == null || message.isBlank()) {
            return "failed";
        }
        return "failed: " + message;
    }
}
