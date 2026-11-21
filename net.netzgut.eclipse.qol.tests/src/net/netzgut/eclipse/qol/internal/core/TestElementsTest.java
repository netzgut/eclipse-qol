package net.netzgut.eclipse.qol.internal.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.eclipse.jdt.core.dom.CompilationUnit;
import org.jspecify.annotations.NullMarked;
import org.junit.jupiter.api.Test;

import net.netzgut.eclipse.qol.internal.core.TestElements.TestClass;
import net.netzgut.eclipse.qol.internal.core.TestElements.TestMethod;
import net.netzgut.eclipse.qol.internal.core.TestElements.Tests;

@NullMarked
class TestElementsTest {

    private static final String SOURCE = """
        package p;

        import org.junit.jupiter.api.*;
        import org.junit.jupiter.params.ParameterizedTest;

        class FooTest {

            /** Docs. */
            @Test
            void passes() {}

            @ParameterizedTest
            void lengths(String text) {}

            void helper() {}

            @Nested
            class Inner {
                @RepeatedTest(2)
                void again() {}
            }
        }

        abstract class BaseTest {
            @Test
            void inherited() {}
        }
        """;

    @Test
    void findsTheTestMethodsOfLaunchableClasses() {
        // ARRANGE
        CompilationUnit ast = Parsing.parse(SOURCE);

        // ACT
        Tests tests = TestElements.find(ast, SOURCE);

        // ASSERT
        assertEquals(List.of("p.FooTest#passes", "p.FooTest#lengths", "p.FooTest$Inner#again"),
                     tests.methods().stream().map(m -> m.className() + "#" + m.name()).toList());
    }

    @Test
    void ignoresJUnit4Tests() {
        // ARRANGE
        String source = """
            package p;

            class LegacyTest {

                @org.junit.Test
                void passes() {}
            }
            """;
        CompilationUnit ast = Parsing.parse(source);

        // ACT
        Tests tests = TestElements.find(ast, source);

        // ASSERT
        assertEquals(List.of(), tests.methods());
        assertEquals(List.of(), tests.classes());
    }

    @Test
    void givesAnOuterClassTheMethodsOfItsMemberClasses() {
        // ARRANGE
        CompilationUnit ast = Parsing.parse(SOURCE);

        // ACT
        Tests tests = TestElements.find(ast, SOURCE);

        // ASSERT
        assertEquals(List.of("p.FooTest: passes, lengths, again", "p.FooTest$Inner: again"),
                     tests.classes().stream().map(TestElementsTest::describe).toList());
    }

    @Test
    void placesTheRunLineAboveTheFirstAnnotation() {
        // ARRANGE
        CompilationUnit ast = Parsing.parse(SOURCE);

        // ACT
        TestMethod passes = TestElements.find(ast, SOURCE).methods().getFirst();

        // ASSERT
        assertEquals(SOURCE.indexOf("@Test"), passes.header());
    }

    @Test
    void hashesTheSourceRegardlessOfWhitespace() {
        // ARRANGE
        String reformatted = SOURCE.replace("void passes() {}", "void passes() {\n    }");
        CompilationUnit ast = Parsing.parse(SOURCE);
        CompilationUnit reformattedAst = Parsing.parse(reformatted);

        // ACT
        int hash = TestElements.find(ast, SOURCE).methods().getFirst().sourceHash();
        int reformattedHash = TestElements.find(reformattedAst, reformatted).methods().getFirst().sourceHash();

        // ASSERT
        assertEquals(hash, reformattedHash);
    }

    private static String describe(TestClass testClass) {
        List<String> names = testClass.methods().stream().map(TestMethod::name).toList();
        return testClass.className() + ": " + String.join(", ", names);
    }
}
