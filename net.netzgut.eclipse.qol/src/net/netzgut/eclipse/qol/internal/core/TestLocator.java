package net.netzgut.eclipse.qol.internal.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

/// The name rules of Go to test: which class is the test of which, and which member to jump to.
@NullMarked
public final class TestLocator {

    /// Suffixes of a test class name, in the order they are tried.
    public static final List<String> SUFFIXES = List.of("Test", "Tests", "IT");

    private TestLocator() {
        // static helpers only
    }

    /// The name of the class `testName` tests, such as `Foo` for `FooTests`, or `null` when it is no test name.
    public static @Nullable String classUnderTest(String testName) {
        for (String suffix : SUFFIXES) {
            boolean longer = testName.length() > suffix.length();
            if (longer && testName.endsWith(suffix)) {
                return testName.substring(0, testName.length() - suffix.length());
            }
        }
        return null;
    }

    /// The names a test of `className` may have, in [#SUFFIXES] order.
    public static List<String> testNames(String className) {
        List<String> names = new ArrayList<>(SUFFIXES.size());
        for (String suffix : SUFFIXES) {
            names.add(className + suffix);
        }
        return names;
    }

    /// The index of the first test member whose name contains `methodName`, ignoring case, or `-1`.
    /// `testMembers` are the names of the test's methods and member classes, in source order.
    public static int testMemberFor(String methodName, List<String> testMembers) {
        String wanted = methodName.toLowerCase(Locale.ROOT);
        for (int i = 0; i < testMembers.size(); i++) {
            String member = testMembers.get(i).toLowerCase(Locale.ROOT);
            if (member.contains(wanted)) {
                return i;
            }
        }
        return -1;
    }

    /// The index of the longest method name that `testMember` contains, ignoring case, or `-1`.
    /// Of several equally long names, the first wins.
    public static int methodUnderTest(String testMember, List<String> methods) {
        String test = testMember.toLowerCase(Locale.ROOT);
        int best = -1;
        int bestLength = 0;
        for (int i = 0; i < methods.size(); i++) {
            String method = methods.get(i).toLowerCase(Locale.ROOT);
            boolean longer = method.length() > bestLength;
            if (longer && test.contains(method)) {
                best = i;
                bestLength = method.length();
            }
        }
        return best;
    }
}
