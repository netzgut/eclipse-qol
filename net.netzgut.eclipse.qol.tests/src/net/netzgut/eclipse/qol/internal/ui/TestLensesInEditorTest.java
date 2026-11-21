package net.netzgut.eclipse.qol.internal.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.eclipse.core.resources.IFile;
import org.eclipse.jdt.core.ICompilationUnit;
import org.eclipse.jdt.core.IType;
import org.eclipse.jdt.core.JavaCore;
import org.eclipse.jdt.core.dom.CompilationUnit;
import org.eclipse.jdt.core.manipulation.SharedASTProviderCore;
import org.eclipse.jdt.junit.JUnitCore;
import org.eclipse.ui.IFileEditorInput;
import org.jspecify.annotations.NullMarked;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import net.netzgut.eclipse.qol.internal.core.Hint;
import net.netzgut.eclipse.qol.internal.core.Settings;
import net.netzgut.eclipse.qol.internal.core.TestLenses;
import net.netzgut.eclipse.qol.internal.core.TestResults;
import net.netzgut.eclipse.qol.internal.core.TestResults.Result;

/// Runs real JUnit tests in a test project and checks the recorded results and the Run lines.
@NullMarked
class TestLensesInEditorTest {

    private static final String SOURCE = """
        package p;

        import static org.junit.jupiter.api.Assertions.assertEquals;
        import static org.junit.jupiter.api.Assertions.assertTrue;

        import org.junit.jupiter.api.DisplayName;
        import org.junit.jupiter.api.Nested;
        import org.junit.jupiter.api.Test;
        import org.junit.jupiter.params.ParameterizedTest;
        import org.junit.jupiter.params.provider.ValueSource;

        class FooTest {

            @Test
            void passes() {
            }

            @Test
            @DisplayName("has a name of its own")
            void named() {
            }

            @Test
            void fails() {
                assertEquals(3, 2);
            }

            @ParameterizedTest
            @ValueSource(strings = { "a", "bb", "ccc" })
            void lengths(String text) {
                assertTrue(text.length() < 3, "too long");
            }

            @Nested
            class Inner {

                @Test
                void again() {
                }
            }
        }
        """;

    /// One annotation per Run line, FooTest, Inner and the five methods, and the brace hint of the long class.
    /// The minings of one line share an annotation, so the results add none.
    private static final int ANNOTATIONS = 7 + 1;

    @AfterEach
    void clearResults() {
        TestRunTracker.RESULTS.clear();
    }

    @Test
    void recordsTheResultsOfARunAndShowsThem() throws Exception {
        // ARRANGE
        try (JavaEditorFixture fixture = JavaEditorFixture.open("test-lenses",
                                                                "FooTest.java",
                                                                SOURCE,
                                                                Map.of(),
                                                                List.of(JavaCore.newContainerEntry(JUnitCore.JUNIT6_CONTAINER_PATH)))) {
            boolean lensesShown = JavaEditorFixture.waitUntil(() -> fixture.miningCount() == ANNOTATIONS, 15_000);
            assertTrue(lensesShown, ANNOTATIONS + " annotations expected, found " + fixture.miningCount());
            IFile file = ((IFileEditorInput) fixture.editor.getEditorInput()).getFile();
            IType type = ((ICompilationUnit) JavaCore.create(file)).findPrimaryType();

            // ACT
            TestLaunches.launch(type.getHandleIdentifier(), TestLenses.RUN);
            boolean finished = JavaEditorFixture.waitUntil(() -> TestRunTracker.RESULTS.snapshot().size() >= 5, 90_000);
            JavaEditorFixture.spin(2_000);
            JavaEditorFixture.screenshot("test-lenses");
            CompilationUnit ast = SharedASTProviderCore.getAST(type.getTypeRoot(), SharedASTProviderCore.WAIT_YES, null);
            TestLenses lenses = new TestLenses(TestRunTracker.RESULTS, () -> false);
            List<String> labels = lenses.hints(ast, SOURCE, Settings.DEFAULTS).stream().map(Hint::label).toList();

            // ASSERT
            Map<String, Result> results = TestRunTracker.RESULTS.snapshot();
            assertTrue(finished, "results after the run: " + results);
            assertEquals(1, result(results, "p.FooTest", "passes").passed(), results.toString());
            assertEquals(1, result(results, "p.FooTest", "named").passed(), results.toString());
            assertEquals("expected: <3> but was: <2>", result(results, "p.FooTest", "fails").message());
            Result lengths = result(results, "p.FooTest", "lengths");
            assertEquals(List.of(2, 1), List.of(lengths.passed(), lengths.failed()), results.toString());
            assertEquals(1, result(results, "p.FooTest$Inner", "again").passed(), results.toString());
            assertEquals(List.of("✗ Run", "Debug", "5 passed, 2 failed",
                                 "✓ Run", "Debug",
                                 "✓ Run", "Debug",
                                 "✓ Run", "Debug",
                                 "✗ Run", "Debug", "failed: expected: <3> but was: <2>",
                                 "✗ Run", "Debug", "2 passed, 1 failed",
                                 "✓ Run", "Debug"),
                         labels);
        }
    }

    private static Result result(Map<String, Result> results, String className, String method) {
        Result result = results.get(TestResults.key("test-lenses", className, method));
        if (result == null) {
            throw new AssertionError("no result for " + className + "#" + method + " in " + results);
        }
        return result;
    }
}
