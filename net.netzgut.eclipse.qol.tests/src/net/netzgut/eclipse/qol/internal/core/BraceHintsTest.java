package net.netzgut.eclipse.qol.internal.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import org.eclipse.jdt.core.dom.CompilationUnit;
import org.jspecify.annotations.NullMarked;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@NullMarked
class BraceHintsTest {

    @Nested
    class Labels {

        @Test
        void namesTypesWithTheirKeyword() {
            // ARRANGE
            String source = """
                class Foo {
                    interface Bar {
                    }
                    enum Kind {
                    }
                    record Point(int x) {
                    }
                    @interface Marker {
                    }
                }
                """;

            // ACT
            List<String> hints = hints(source);

            // ASSERT
            assertEquals(List.of("3: interface Bar", "5: enum Kind", "7: record Point", "9: @interface Marker",
                                 "10: class Foo"),
                         hints);
        }

        @Test
        void namesMethodsWithSimpleErasedParameterTypes() {
            // ARRANGE
            String source = """
                class Foo {
                    void parse(java.util.List<String> items, int[] counts, String... rest) {
                    }
                    Foo() {
                    }
                }
                """;

            // ACT
            List<String> hints = hints(source, Set.of(BlockKind.METHOD));

            // ASSERT
            assertEquals(List.of("3: parse(List, int[], String...)", "5: Foo()"), hints);
        }

        @Test
        void namesALambdaAfterTheCallItIsPassedTo() {
            // ARRANGE
            String source = """
                class Foo {
                    void a(java.util.List<String> items) {
                        items.forEach(item -> {
                        });
                    }
                }
                """;

            // ACT
            List<String> hints = hints(source, Set.of(BlockKind.LAMBDA));

            // ASSERT
            assertEquals(List.of("4: -> in forEach(...)"), hints);
        }

        @Test
        void namesAnAnonymousClassAfterItsType() {
            // ARRANGE
            String source = """
                class Foo {
                    Runnable r = new Runnable() {
                        public void run() {}
                    };
                }
                """;

            // ACT
            List<String> hints = hints(source, Set.of(BlockKind.ANONYMOUS_CLASS));

            // ASSERT
            assertEquals(List.of("4: new Runnable()"), hints);
        }

        @ParameterizedTest
        @CsvSource(delimiter = '|', textBlock = """
            # head                              | label
            for (int i = 0; i < n; i++)         | for (int i = 0; i < n; i++)
            for (String s : items)              | for (String s : items)
            while (running)                     | while (running)
            synchronized (lock)                 | synchronized (lock)
            if (x == null)                      | if (x == null)
            """)
        void namesAStatementAfterItsHead(String head, String label) {
            // ARRANGE
            String source = """
                class Foo {
                    void a() {
                        %s {
                        }
                    }
                }
                """.formatted(head);

            // ACT
            List<String> hints = hints(source, EnumSet.of(BlockKind.LOOP, BlockKind.SYNCHRONIZED, BlockKind.IF));

            // ASSERT
            assertEquals(List.of("4: " + label), hints);
        }

        @Test
        void collapsesAHeadSpreadOverSeveralLines() {
            // ARRANGE
            String source = """
                class Foo {
                    void a() {
                        if (first
                                && second) {
                        }
                    }
                }
                """;

            // ACT
            List<String> hints = hints(source, Set.of(BlockKind.IF));

            // ASSERT
            assertEquals(List.of("5: if (first && second)"), hints);
        }

        @Test
        void namesSwitchAndArrowCaseBlocks() {
            // ARRANGE
            String source = """
                class Foo {
                    void a(int kind) {
                        switch (kind) {
                            case 1 -> {
                            }
                            default -> {
                            }
                        }
                    }
                }
                """;

            // ACT
            List<String> hints = hints(source, Set.of(BlockKind.SWITCH));

            // ASSERT
            assertEquals(List.of("5: case 1", "7: default", "8: switch (kind)"), hints);
        }

        @Test
        void namesInitializers() {
            // ARRANGE
            String source = """
                class Foo {
                    static {
                    }
                    {
                    }
                }
                """;

            // ACT
            List<String> hints = hints(source, Set.of(BlockKind.INITIALIZER));

            // ASSERT
            assertEquals(List.of("3: static {}", "5: {}"), hints);
        }
    }

    @Nested
    class Chains {

        @Test
        void givesAnIfElseChainOneHintNamingItsHead() {
            // ARRANGE
            String source = """
                class Foo {
                    void a(Object x, int y) {
                        if (x == null) {
                        } else if (y > 0) {
                        } else {
                        }
                    }
                }
                """;

            // ACT
            List<String> hints = hints(source, Set.of(BlockKind.IF));

            // ASSERT
            assertEquals(List.of("6: if (x == null) ... else"), hints);
        }

        @Test
        void namesTheLastConditionOfAChainWithoutElse() {
            // ARRANGE
            String source = """
                class Foo {
                    void a(Object x, int y) {
                        if (x == null) {
                        }
                        else if (y > 0) {
                        }
                    }
                }
                """;

            // ACT
            List<String> hints = hints(source, Set.of(BlockKind.IF));

            // ASSERT
            assertEquals(List.of("6: if (x == null) ... if (y > 0)"), hints);
        }

        @Test
        void givesATryChainOneHintNamingTheLastCatch() {
            // ARRANGE
            String source = """
                class Foo {
                    void a() {
                        try {
                        } catch (IllegalStateException e) {
                        } catch (RuntimeException e) {
                        }
                    }
                }
                """;

            // ACT
            List<String> hints = hints(source, Set.of(BlockKind.TRY));

            // ASSERT
            assertEquals(List.of("6: try ... catch (RuntimeException e)"), hints);
        }

        @Test
        void namesFinallyWhenThereIsOne() {
            // ARRANGE
            String source = """
                class Foo {
                    void a() {
                        try {
                        } catch (RuntimeException e) {
                        } finally {
                        }
                    }
                }
                """;

            // ACT
            List<String> hints = hints(source, Set.of(BlockKind.TRY));

            // ASSERT
            assertEquals(List.of("6: try ... finally"), hints);
        }
    }

    @Nested
    class Rules {

        @ParameterizedTest
        @CsvSource(delimiter = '|', textBlock = """
            # lines from { to } | hints
            19                  | 0
            20                  | 1
            """)
        void needsTheMinimumNumberOfLines(int lines, int expected) {
            // ARRANGE
            String body = "        x();\n".repeat(lines - 2);
            String source = "class Foo {\n    void a() {\n" + body + "    }\n}\n";

            // ACT
            CompilationUnit ast = Parsing.parse(source);
            List<Hint> hints = new BraceHints().hints(ast, source, settings(20, Set.of(BlockKind.METHOD)));

            // ASSERT
            assertEquals(expected, hints.size());
        }

        @ParameterizedTest
        @CsvSource(delimiter = '|', quoteCharacter = '"', textBlock = """
            # after the brace          | hint
            ""                         | true
            " // done"                 | true
            " /* done */"              | true
            ");"                       | true
            "),"                       | true
            " else {"                  | false
            ").map(x -> {"             | false
            " /* done */ else {"       | false
            """)
        void allowsOnlyClosersAndCommentsAfterTheBrace(String after, boolean expected) {
            // ARRANGE
            String source = "}" + after + "\nnext";

            // ACT
            boolean allowed = BraceHints.onlyClosersFollow(source, 0);

            // ASSERT
            assertEquals(expected, allowed);
        }

        @Test
        void skipsASwitchedOffKind() {
            // ARRANGE
            String source = """
                class Foo {
                    void a() {
                    }
                }
                """;

            // ACT
            List<String> hints = hints(source, Set.of(BlockKind.TYPE));

            // ASSERT
            assertEquals(List.of("4: class Foo"), hints);
        }

        @Test
        void cutsALongLabelAndKeepsItWholeInTheTooltip() {
            // ARRANGE
            String source = """
                class Foo {
                    void a() {
                        if (aVeryLongConditionName != anotherVeryLongConditionName) {
                        }
                    }
                }
                """;
            CompilationUnit ast = Parsing.parse(source);

            // ACT
            Hint hint = new BraceHints().hints(ast, source, settings(1, Set.of(BlockKind.IF))).getFirst();

            // ASSERT
            assertEquals(new Hint(source.indexOf("}"),
                                  Placement.LINE_END,
                                  "if (aVeryLongConditionName != another...",
                                  "if (aVeryLongConditionName != anotherVeryLongConditionName)",
                                  new Click.GoTo(source.indexOf("if"))),
                         hint);
        }

        @Test
        void goesToTheMethodNameOnClick() {
            // ARRANGE
            String source = """
                class Foo {
                    /** Docs. */
                    @Deprecated
                    void a() {
                    }
                }
                """;
            CompilationUnit ast = Parsing.parse(source);

            // ACT
            Hint hint = new BraceHints().hints(ast, source, settings(1, Set.of(BlockKind.METHOD))).getFirst();

            // ASSERT
            assertEquals(new Click.GoTo(source.indexOf("a()")), hint.click());
        }
    }

    @Nested
    class Performance {

        @Test
        void handlesAFileOf5000LinesQuickly() {
            // ARRANGE
            String method = """
                    void m%d(java.util.List<String> items) {
                        for (String item : items) {
                            if (item.isEmpty()) {
                                continue;
                            }
                            items.forEach(x -> {
                                System.out.println(x);
                            });
                        }
                    }
                """;
            StringBuilder source = new StringBuilder("class Foo {\n");
            for (int i = 0; i < 500; i++) {
                source.append(method.formatted(i));
            }
            source.append("}\n");
            String text = source.toString();
            CompilationUnit ast = Parsing.parse(text);
            BraceHints braceHints = new BraceHints();
            Settings settings = settings(1, EnumSet.allOf(BlockKind.class));
            braceHints.hints(ast, text, settings);

            // ACT
            long start = System.nanoTime();
            List<Hint> hints = braceHints.hints(ast, text, settings);
            long millis = (System.nanoTime() - start) / 1_000_000;

            // ASSERT
            assertTrue(millis < 200, "took " + millis + " ms for " + hints.size() + " hints");
        }
    }

    private static List<String> hints(String source) {
        return hints(source, EnumSet.allOf(BlockKind.class));
    }

    /// Hints with a minimum length of one line, as `line: label`.
    private static List<String> hints(String source, Set<BlockKind> kinds) {
        CompilationUnit ast = Parsing.parse(source);
        List<Hint> hints = new BraceHints().hints(ast, source, settings(1, kinds));
        List<String> lines = new ArrayList<>();
        for (Hint hint : hints) {
            lines.add(ast.getLineNumber(hint.offset()) + ": " + hint.label());
        }
        return lines;
    }

    private static Settings settings(int minBlockLines, Set<BlockKind> kinds) {
        Settings defaults = Settings.DEFAULTS;
        return new Settings(true,
                            minBlockLines,
                            kinds,
                            defaults.maxLabelLength(),
                            defaults.testLenses(),
                            defaults.testResults(),
                            defaults.chainHints(),
                            defaults.minChainLines(),
                            defaults.varHints(),
                            defaults.hideObviousVar());
    }
}
