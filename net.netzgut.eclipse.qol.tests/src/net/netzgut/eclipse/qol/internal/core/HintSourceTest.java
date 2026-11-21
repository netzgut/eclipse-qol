package net.netzgut.eclipse.qol.internal.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.eclipse.jdt.core.dom.CompilationUnit;
import org.jspecify.annotations.NullMarked;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@NullMarked
class HintSourceTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', quoteCharacter = '"', textBlock = """
        # parsed text                                  | text handed in                                     | matches
        "class Foo {}"                                 | "class Foo {}"                                     | true
        "class Foo {}\\n\\n  "                         | "class Foo {}\\n\\n  "                             | true
        "class Foo {} // end"                          | "class Foo {} // end"                              | true
        "/** doc */\\nclass Foo {}\\n/* tail */\\n"    | "/** doc */\\nclass Foo {}\\n/* tail */\\n"        | true
        "class Foo {}"                                 | "class Foo {} "                                    | false
        "class Foo { void a() {} }"                    | "class Foo { }"                                    | false
        """)
    void tellsWhetherTheAstWasBuiltFromTheText(String parsed, String handedIn, boolean expected) {
        // ARRANGE
        CompilationUnit ast = Parsing.parse(unescape(parsed));

        // ACT
        boolean matches = HintSource.isBuiltFrom(ast, unescape(handedIn));

        // ASSERT
        assertEquals(expected, matches);
    }

    private static String unescape(String text) {
        return text.replace("\\n", "\n");
    }
}
