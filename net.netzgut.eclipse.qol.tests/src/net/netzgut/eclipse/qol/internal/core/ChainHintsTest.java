package net.netzgut.eclipse.qol.internal.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.jdt.core.dom.CompilationUnit;
import org.jspecify.annotations.NullMarked;
import org.junit.jupiter.api.Test;

@NullMarked
class ChainHintsTest {

    @Test
    void endsEachLineWithTheTypeOfItsCall() {
        // ARRANGE
        String source = """
            import java.util.*;
            class Foo {
                Object a(List<String> names) {
                    return names.stream()
                            .map(String::length)
                            .filter(n -> n > 2)
                            .findFirst();
                }
            }
            """;

        // ACT
        List<String> hints = hints(source, Settings.DEFAULTS);

        // ASSERT
        assertEquals(List.of("4: Stream<String>", "5: Stream<Integer>", "6: Stream<Integer>", "7: Optional<Integer>"),
                     hints);
    }

    @Test
    void leavesTheLastLineToADeclaredType() {
        // ARRANGE
        String source = """
            import java.util.*;
            class Foo {
                void a(List<String> names) {
                    List<Integer> lengths = names.stream()
                            .map(String::length)
                            .toList();
                }
            }
            """;

        // ACT
        List<String> hints = hints(source, Settings.DEFAULTS);

        // ASSERT
        assertEquals(List.of("4: Stream<String>", "5: Stream<Integer>"), hints);
    }

    @Test
    void leavesTheLastLineToADeclaredField() {
        // ARRANGE
        String source = """
            import java.util.*;
            class Foo {
                List<String> names = List.of("a");
                List<Integer> lengths = names.stream()
                        .map(String::length)
                        .toList();
            }
            """;

        // ACT
        List<String> hints = hints(source, Settings.DEFAULTS);

        // ASSERT
        assertEquals(List.of("4: Stream<String>", "5: Stream<Integer>"), hints);
    }

    @Test
    void leavesTheLastLineToADeclaredLoopVariable() {
        // ARRANGE
        String source = """
            import java.util.*;
            class Foo {
                void a(List<String> names) {
                    for (Iterator<Integer> lengths = names.stream()
                            .map(String::length)
                            .iterator(); lengths.hasNext();) {
                    }
                }
            }
            """;

        // ACT
        List<String> hints = hints(source, Settings.DEFAULTS);

        // ASSERT
        assertEquals(List.of("4: Stream<String>", "5: Stream<Integer>"), hints);
    }

    @Test
    void showsTheChainWhenOnlyItsLastTypeDiffers() {
        // ARRANGE
        String source = """
            class Foo {
                String a(StringBuilder builder) {
                    return builder.append("a")
                            .append("b")
                            .append("c")
                            .toString();
                }
            }
            """;

        // ACT
        List<String> hints = hints(source, Settings.DEFAULTS);

        // ASSERT
        assertEquals(List.of("3: StringBuilder", "4: StringBuilder", "5: StringBuilder", "6: String"), hints);
    }

    @Test
    void showsNothingForASingleTypeOnEveryHintedLine() {
        // ARRANGE
        String source = """
            class Foo {
                void a(StringBuilder builder) {
                    StringBuilder result = builder.append("a")
                            .append("b")
                            .append("c");
                }
            }
            """;

        // ACT
        List<String> hints = hints(source, Settings.DEFAULTS);

        // ASSERT
        assertEquals(List.of(), hints);
    }

    @Test
    void ignoresOneCallWithArgumentsOverSeveralLines() {
        // ARRANGE
        String source = """
            import java.util.*;
            class Foo {
                void a(List<String> names) {
                    names.add(
                            "a"
                            );
                }
            }
            """;

        // ACT
        List<String> hints = hints(source, Settings.DEFAULTS);

        // ASSERT
        assertEquals(List.of(), hints);
    }

    @Test
    void needsTheMinimumNumberOfLines() {
        // ARRANGE
        String source = """
            import java.util.*;
            class Foo {
                Object a(List<String> names) {
                    return names.stream()
                            .map(String::length);
                }
            }
            """;

        // ACT
        List<String> twoLinesAtThree = hints(source, Settings.DEFAULTS);
        List<String> twoLinesAtTwo = hints(source, TestSettings.minChainLines(2));

        // ASSERT
        assertEquals(List.of(), twoLinesAtThree);
        assertEquals(List.of("4: Stream<String>", "5: Stream<Integer>"), twoLinesAtTwo);
    }

    /// The hints as `line: label`.
    private static List<String> hints(String source, Settings settings) {
        CompilationUnit ast = Parsing.parseWithBindings(source);
        List<String> lines = new ArrayList<>();
        for (Hint hint : new ChainHints().hints(ast, source, settings)) {
            lines.add(ast.getLineNumber(hint.offset()) + ": " + hint.label());
        }
        return lines;
    }
}
