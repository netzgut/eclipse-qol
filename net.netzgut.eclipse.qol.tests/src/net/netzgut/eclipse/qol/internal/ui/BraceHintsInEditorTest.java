package net.netzgut.eclipse.qol.internal.ui;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchPartReference;
import org.jspecify.annotations.NullMarked;
import org.junit.jupiter.api.Test;

/// Closing brace hints through the real provider and JDT's editor.
@NullMarked
class BraceHintsInEditorTest {

    @Test
    void showsHintsAfterLongBlocks() throws Exception {
        // ARRANGE
        String body = "            System.out.println(item);\n".repeat(20);
        String source = """
            package p;

            import java.util.List;

            public class Foo {

                void print(List<String> items) {
                    for (String item : items) {
            %s        }
                    items.forEach(item -> {
            %s        });
                }
            }
            """.formatted(body, body);

        // ACT
        try (JavaEditorFixture fixture = JavaEditorFixture.open("brace-hints", source)) {
            // the loop, the lambda, the method and the class
            boolean shown = JavaEditorFixture.waitUntil(() -> fixture.miningCount() == 4, 10_000);
            IWorkbenchPage page = fixture.editor.getSite().getPage();
            IWorkbenchPartReference reference = page.getReference(fixture.editor);
            page.setPartState(reference, IWorkbenchPage.STATE_MAXIMIZED);
            fixture.text.setTopIndex(6);
            // painting the hints after a scroll takes a moment
            JavaEditorFixture.spin(2_000);
            JavaEditorFixture.screenshot("brace-hints");

            // ASSERT
            assertTrue(shown, "4 minings expected, found " + fixture.miningCount());
        }
    }
}
