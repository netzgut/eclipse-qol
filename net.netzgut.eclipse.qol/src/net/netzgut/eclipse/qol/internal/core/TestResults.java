package net.netzgut.eclipse.qol.internal.core;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

/// The last result of each test method, for the running Eclipse session.
///
/// A run replaces the results of the methods it ran and keeps all others.
@NullMarked
public final class TestResults {

    /// The outcome of a method or a class, from best to worst.
    public enum Outcome {
        PASSED,
        SKIPPED,
        FAILED
    }

    /// The result of one method, summed over its invocations.
    ///
    /// @param passed     invocations that passed
    /// @param failed     invocations that failed or broke with an error
    /// @param skipped    invocations that were skipped
    /// @param message    the first line of the first failure, or `null`
    /// @param sourceHash [#hash(String)] of the method's source when it ran, or `0` when it is unknown
    public record Result(int passed, int failed, int skipped, @Nullable String message, int sourceHash) {

        public Outcome outcome() {
            if (this.failed > 0) {
                return Outcome.FAILED;
            }
            if (this.passed > 0) {
                return Outcome.PASSED;
            }
            return Outcome.SKIPPED;
        }

        public int invocations() {
            return this.passed + this.failed + this.skipped;
        }
    }

    private final Map<String, Result> results = new ConcurrentHashMap<>();

    /// Stores `newResults`, keyed by [#key(String, String, String)], over the earlier results of the same methods.
    /// A result without invocations is left out: the method did not run, such as in a stopped run.
    public void replace(Map<String, Result> newResults) {
        for (var entry : newResults.entrySet()) {
            Result result = entry.getValue();
            if (result.invocations() > 0) {
                this.results.put(entry.getKey(), result);
            }
        }
    }

    public @Nullable Result get(String project, String className, String methodName) {
        String key = key(project, className, methodName);
        return this.results.get(key);
    }

    public void clear() {
        this.results.clear();
    }

    /// A copy of all results, by key.
    public Map<String, Result> snapshot() {
        return Map.copyOf(this.results);
    }

    /// The key of a method: the project, the class name and the method name.
    /// Two projects with the same test class keep their results apart.
    /// A nested class is `p.FooTest.Nested` in it, because JUnit reports it so and the AST says `p.FooTest$Nested`.
    public static String key(String project, String className, String methodName) {
        String dotted = Objects.requireNonNull(className).replace('$', '.');
        return Objects.requireNonNull(project) + "/" + dotted + "#" + Objects.requireNonNull(methodName);
    }

    /// The method a test case belongs to, given its name and the names of its enclosing suites, innermost first.
    ///
    /// JUnit 5 and later report the invocations of a parameterized, repeated or dynamic test inside a suite named
    /// after the method, such as `lengths(String)`; the outermost such suite names the method. Otherwise the case
    /// name is the method name.
    public static String methodName(String caseName, List<String> enclosingSuites) {
        for (String suite : enclosingSuites.reversed()) {
            int parenthesis = suite.indexOf('(');
            if (parenthesis > 0) {
                String name = suite.substring(0, parenthesis);
                if (isIdentifier(name)) {
                    return name;
                }
            }
        }
        return caseName;
    }

    private static boolean isIdentifier(String name) {
        if (name.isEmpty() || Character.isJavaIdentifierStart(name.charAt(0)) == false) {
            return false;
        }
        for (int i = 1; i < name.length(); i++) {
            if (Character.isJavaIdentifierPart(name.charAt(i)) == false) {
                return false;
            }
        }
        return true;
    }

    /// The first line of a failure trace without the exception's class, such as `expected <3> but was <2>`.
    /// Returns `null` for a blank trace.
    public static @Nullable String failureMessage(@Nullable String trace) {
        if (trace == null || trace.isBlank()) {
            return null;
        }
        String firstLine = trace.strip().lines().findFirst().orElse("");
        int colon = firstLine.indexOf(": ");
        if (colon > 0) {
            String prefix = firstLine.substring(0, colon);
            boolean isClassName = prefix.indexOf(' ') < 0 && prefix.indexOf('.') > 0;
            if (isClassName) {
                return firstLine.substring(colon + 2).strip();
            }
        }
        return firstLine.strip();
    }

    /// A hash of a method's source that ignores whitespace, so reformatting does not make a result stale.
    public static int hash(String methodSource) {
        int hash = Strings.withoutWhitespace(methodSource).hashCode();
        if (hash == 0) {
            // 0 means "unknown"
            return 1;
        }
        return hash;
    }
}
