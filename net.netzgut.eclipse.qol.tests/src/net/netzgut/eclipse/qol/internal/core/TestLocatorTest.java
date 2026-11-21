package net.netzgut.eclipse.qol.internal.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@NullMarked
class TestLocatorTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
        # test name      | class under test
        FooTest          | Foo
        FooTests         | Foo
        FooIT            | Foo
        FooTestTest      | FooTest
        Test             |
        IT               |
        Foo              |
        Contest          |
        Tests            |
        FooIt            |
        """)
    void findsTheClassUnderTestByName(String testName, @Nullable String expected) {
        // ACT
        String classUnderTest = TestLocator.classUnderTest(testName);

        // ASSERT
        assertEquals(expected, classUnderTest);
    }

    @Test
    void namesTheTestsInSuffixOrder() {
        // ACT
        List<String> names = TestLocator.testNames("Foo");

        // ASSERT
        assertEquals(List.of("FooTest", "FooTests", "FooIT"), names);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
        # method | test members                                  | index
        parse    | setUp, parsesEmptyInput, parsesTwoLines       | 1
        parse    | setUp, Parse, parsesEmptyInput                | 1
        PARSE    | setUp, reparsesAfterEdit                      | 1
        parse    | setUp, formats                                | -1
        count    |                                               | -1
        """)
    void findsTheFirstTestMemberContainingTheMethodName(String method, @Nullable String members, int expected) {
        // ARRANGE
        List<String> testMembers = split(members);

        // ACT
        int index = TestLocator.testMemberFor(method, testMembers);

        // ASSERT
        assertEquals(expected, index);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
        # test member          | methods                       | index
        parseInputTrimsSpaces  | parse, parseInput, format     | 1
        parsesEmptyInput       | format, parse                 | 1
        formatsAndParses       | parse, format                 | 1
        Parse                  | format, parse                 | 1
        countsLines            | parse, format                 | -1
        countsLines            |                               | -1
        sameLength             | same, Leng, ngth              | 0
        """)
    void findsTheLongestMethodNameInTheTestMember(String testMember, @Nullable String methods, int expected) {
        // ARRANGE
        List<String> methodNames = split(methods);

        // ACT
        int index = TestLocator.methodUnderTest(testMember, methodNames);

        // ASSERT
        assertEquals(expected, index);
    }

    private static List<String> split(@Nullable String names) {
        if (names == null) {
            return List.of();
        }
        return List.of(names.split(",\\s*"));
    }
}
