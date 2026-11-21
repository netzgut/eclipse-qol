package net.netzgut.eclipse.qol.internal.ui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.core.runtime.ILog;
import org.eclipse.jdt.core.IJavaProject;
import org.eclipse.jdt.core.IMethod;
import org.eclipse.jdt.core.IType;
import org.eclipse.jdt.core.JavaModelException;
import org.eclipse.jdt.junit.TestRunListener;
import org.eclipse.jdt.junit.model.ITestCaseElement;
import org.eclipse.jdt.junit.model.ITestElement;
import org.eclipse.jdt.junit.model.ITestElement.FailureTrace;
import org.eclipse.jdt.junit.model.ITestElementContainer;
import org.eclipse.jdt.junit.model.ITestRunSession;
import org.eclipse.jdt.junit.model.ITestSuiteElement;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import net.netzgut.eclipse.qol.internal.core.TestResults;
import net.netzgut.eclipse.qol.internal.core.TestResults.Result;

/// Records the results of every finished JUnit run, and refreshes the editors so their Run lines show them.
@NullMarked
public final class TestRunTracker extends TestRunListener {

    /// The results of this Eclipse session.
    public static final TestResults RESULTS = new TestResults();

    private static final ILog LOG = ILog.of(TestRunTracker.class);

    @Override
    @SuppressWarnings("null") // Eclipse API is unannotated
    public void sessionFinished(ITestRunSession session) {
        record(session);
    }

    private static void record(ITestRunSession session) {
        List<ITestCaseElement> cases = new ArrayList<>();
        collectCases(session, cases);

        IJavaProject project = session.getLaunchedProject();
        String projectName = "";
        if (project != null) {
            projectName = project.getElementName();
        }

        // per method: the counts over its invocations, and the first failure
        Map<String, Counts> counts = new HashMap<>();
        for (ITestCaseElement testCase : cases) {
            String className = testCase.getTestClassName();
            String methodName = methodName(testCase);
            String key = TestResults.key(projectName, className, methodName);
            Counts methodCounts = counts.computeIfAbsent(key, k -> new Counts(className, methodName));
            methodCounts.add(testCase);
        }

        Map<String, Result> results = new HashMap<>();
        for (var entry : counts.entrySet()) {
            Counts methodCounts = entry.getValue();
            int hash = sourceHash(project, methodCounts.className, methodCounts.methodName);
            results.put(entry.getKey(), methodCounts.toResult(hash));
        }
        RESULTS.replace(results);
        MiningRefresher.refreshOpenEditors();
    }

    private static void collectCases(ITestElementContainer container, List<ITestCaseElement> cases) {
        for (ITestElement child : container.getChildren()) {
            if (child instanceof ITestCaseElement testCase) {
                cases.add(testCase);
            }
            else if (child instanceof ITestElementContainer childContainer) {
                collectCases(childContainer, cases);
            }
        }
    }

    /// The method a case belongs to, see [TestResults#methodName(String, List)].
    static String methodName(ITestCaseElement testCase) {
        List<String> enclosingSuites = new ArrayList<>();
        ITestElementContainer parent = testCase.getParentContainer();
        while (parent instanceof ITestSuiteElement suite) {
            enclosingSuites.add(suite.getSuiteTypeName());
            parent = suite.getParentContainer();
        }
        String caseName = testCase.getTestMethodName();
        if (caseName == null) {
            caseName = "";
        }
        return TestResults.methodName(caseName, enclosingSuites);
    }

    /// The hash of the method's current source, or `0` when it cannot be found.
    private static int sourceHash(@Nullable IJavaProject project, String className, String methodName) {
        if (project == null) {
            return 0;
        }
        try {
            IType type = project.findType(className.replace('$', '.'));
            if (type == null) {
                return 0;
            }
            for (IMethod method : type.getMethods()) {
                String source = method.getSource();
                if (method.getElementName().equals(methodName) && source != null) {
                    return TestResults.hash(source);
                }
            }
        }
        catch (JavaModelException e) {
            LOG.warn("Cannot read the source of " + className + "#" + methodName, e);
        }
        return 0;
    }

    /// Counts the invocations of one method while the cases are walked.
    private static final class Counts {

        private final String className;
        private final String methodName;
        private int              passed;
        private int              failed;
        private int              skipped;
        private @Nullable String message;

        Counts(String className, String methodName) {
            this.className = className;
            this.methodName = methodName;
        }

        void add(ITestCaseElement testCase) {
            ITestElement.Result result = testCase.getTestResult(false);
            if (result == ITestElement.Result.OK) {
                this.passed++;
            }
            else if (result == ITestElement.Result.FAILURE || result == ITestElement.Result.ERROR) {
                this.failed++;
                if (this.message == null) {
                    FailureTrace trace = testCase.getFailureTrace();
                    if (trace != null) {
                        this.message = TestResults.failureMessage(trace.getTrace());
                    }
                }
            }
            else if (result == ITestElement.Result.IGNORED) {
                this.skipped++;
            }
        }

        Result toResult(int sourceHash) {
            return new Result(this.passed, this.failed, this.skipped, this.message, sourceHash);
        }
    }
}
