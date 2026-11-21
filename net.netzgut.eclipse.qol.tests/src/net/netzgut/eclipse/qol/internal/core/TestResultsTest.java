package net.netzgut.eclipse.qol.internal.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.util.List;
import java.util.Map;

import org.jspecify.annotations.NullMarked;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@NullMarked
class TestResultsTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '"', textBlock = """
        # first line of the trace                                              | message
        "org.opentest4j.AssertionFailedError: expected: <3> but was: <2>"     | "expected: <3> but was: <2>"
        "java.lang.IllegalStateException: broken"                              | "broken"
        "java.lang.NullPointerException"                                       | "java.lang.NullPointerException"
        "Expected: something, got: else"                                       | "Expected: something, got: else"
        """)
    void takesTheMessageFromTheFirstLineOfTheTrace(String firstLine, String expected) {
        // ARRANGE
        String trace = firstLine + "\n\tat p.FooTest.fails(FooTest.java:12)\n";

        // ACT
        String message = TestResults.failureMessage(trace);

        // ASSERT
        assertEquals(expected, message);
    }

    @Test
    void hashesIndependentlyOfWhitespace() {
        // ACT
        int compact = TestResults.hash("void a() { x(); }");
        int spread = TestResults.hash("void a() {\n    x();\n}");
        int changed = TestResults.hash("void a() { y(); }");

        // ASSERT
        assertEquals(compact, spread);
        assertNotEquals(compact, changed);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '"', textBlock = """
        # case name           | enclosing suites, innermost first, by /     | method
        "passes"              | "p.FooTest"                                  | passes
        "passes"              | "p.FooTest$Inner / p.FooTest"                | passes
        "[1] a"               | "lengths(String) / p.FooTest"                | lengths
        "repetition 1 of 3"   | "repeated() / p.FooTest"                     | repeated
        "first"               | "dynamic() / p.FooTest"                      | dynamic
        "[1] a"               | "inner / factory() / p.FooTest"              | factory
        "[1] a"               | "[1] / p.FooTest"                            | "[1] a"
        """)
    void namesTheMethodOfATestCase(String caseName, String suites, String expected) {
        // ARRANGE
        List<String> enclosingSuites = List.of(suites.split(" / "));

        // ACT
        String method = TestResults.methodName(caseName, enclosingSuites);

        // ASSERT
        assertEquals(expected, method);
    }

    @Test
    void keepsTheEarlierResultOfAMethodThatDidNotRun() {
        // ARRANGE
        TestResults results = new TestResults();
        results.replace(Map.of(TestResults.key("app", "p.FooTest", "a"), new TestResults.Result(1, 0, 0, null, 7)));

        // ACT
        // a stopped run reports its methods that never ran with no invocations
        results.replace(Map.of(TestResults.key("app", "p.FooTest", "a"), new TestResults.Result(0, 0, 0, null, 7)));

        // ASSERT
        TestResults.Result kept = results.get("app", "p.FooTest", "a");
        assertEquals(new TestResults.Result(1, 0, 0, null, 7), kept);
    }

    @Test
    void keepsTheResultsOfTwoProjectsApart() {
        // ARRANGE
        TestResults results = new TestResults();
        TestResults.Result passed = new TestResults.Result(1, 0, 0, null, 7);
        TestResults.Result failed = new TestResults.Result(0, 1, 0, "boom", 7);

        // ACT
        results.replace(Map.of(TestResults.key("app", "p.FooTest", "a"), passed));
        results.replace(Map.of(TestResults.key("other", "p.FooTest", "a"), failed));

        // ASSERT
        assertEquals(passed, results.get("app", "p.FooTest", "a"));
        assertEquals(failed, results.get("other", "p.FooTest", "a"));
    }
}
