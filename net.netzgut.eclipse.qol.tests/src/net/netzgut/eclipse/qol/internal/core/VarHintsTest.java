package net.netzgut.eclipse.qol.internal.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.jdt.core.dom.CompilationUnit;
import org.jspecify.annotations.NullMarked;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@NullMarked
class VarHintsTest {

    @Test
    void showsTheTypeAfterTheNameOfLocalsLoopVariablesAndResources() {
        // ARRANGE
        String source = """
            import java.util.*;
            class Foo {
                void a(List<String> names) throws Exception {
                    var copy = List.copyOf(names);
                    for (var name : names) {}
                    for (var i = names.size(); i > 0; i--) {}
                    try (var in = System.in) {}
                }
            }
            """;

        // ACT
        List<String> hints = hints(source, Settings.DEFAULTS);

        // ASSERT
        assertEquals(List.of("copy: List<String>", "name: String", "i: int", "in: InputStream"), hints);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
        # initializer             | hidden
        new ArrayList<String>()   | true
        (Object) names            | true
        "text"                    | true
        42                        | true
        new int[3]                | true
        (new ArrayList<String>()) | true
        names.size()              | false
        """)
    void hidesTheHintWhenTheLineShowsTheType(String initializer, boolean hidden) {
        // ARRANGE
        String source = """
            import java.util.*;
            class Foo {
                void a(List<String> names) {
                    var value = %s;
                }
            }
            """.formatted(initializer);

        // ACT
        List<String> hints = hints(source, Settings.DEFAULTS);

        // ASSERT
        assertEquals(hidden, hints.isEmpty(), hints.toString());
    }

    @Test
    void showsObviousTypesWhenHidingIsSwitchedOff() {
        // ARRANGE
        String source = """
            class Foo {
                void a() {
                    var text = "x";
                }
            }
            """;

        // ACT
        List<String> hints = hints(source, TestSettings.hideObviousVar(false));

        // ASSERT
        assertEquals(List.of("text: String"), hints);
    }

    @Test
    void placesTheHintRightAfterTheName() {
        // ARRANGE
        String source = """
            class Foo {
                void a() {
                    var size = Integer.valueOf(1);
                }
            }
            """;
        CompilationUnit ast = Parsing.parseWithBindings(source);

        // ACT
        Hint hint = new VarHints().hints(ast, source, Settings.DEFAULTS).getFirst();

        // ASSERT
        assertEquals(source.indexOf("size") + "size".length(), hint.offset());
    }

    /// The hints as `name: Type`, taking the name from the source before each hint.
    private static List<String> hints(String source, Settings settings) {
        CompilationUnit ast = Parsing.parseWithBindings(source);
        List<String> named = new ArrayList<>();
        for (Hint hint : new VarHints().hints(ast, source, settings)) {
            int nameStart = hint.offset();
            while (nameStart > 0 && Character.isJavaIdentifierPart(source.charAt(nameStart - 1))) {
                nameStart--;
            }
            named.add(source.substring(nameStart, hint.offset()) + hint.label());
        }
        return named;
    }
}
