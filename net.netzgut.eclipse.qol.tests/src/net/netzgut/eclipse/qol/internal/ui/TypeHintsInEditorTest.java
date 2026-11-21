package net.netzgut.eclipse.qol.internal.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.eclipse.swt.graphics.Point;
import org.eclipse.ui.IEditorPart;
import org.jspecify.annotations.NullMarked;
import org.junit.jupiter.api.Test;

/// Chain and `var` type hints through the real provider and JDT's editor.
@NullMarked
class TypeHintsInEditorTest {

    private static final String PERSON = """
        package p;

        public record Person(String name, boolean active) {

            public static Person create() {
                return new Person("x", true);
            }
        }
        """;

    private static final String SOURCE = """
        package p;

        import java.util.List;

        public class Foo {

            List<String> names(List<Person> people) {
                var someone = Person.create();
                return people.stream()
                        .filter(Person::active)
                        .map(Person::name)
                        .toList();
            }
        }
        """;

    @Test
    void showsChainAndVarHints() throws Exception {
        // ARRANGE
        try (JavaEditorFixture fixture = JavaEditorFixture.open("type-hints", SOURCE, Map.of("Person.java", PERSON))) {

            // ACT
            // someone: Person, and four chain lines
            boolean shown = JavaEditorFixture.waitUntil(() -> fixture.miningCount() == 5, 10_000);
            JavaEditorFixture.spin(2_000);
            JavaEditorFixture.screenshot("type-hints");

            // ASSERT
            assertTrue(shown, "5 minings expected, found " + fixture.miningCount());
        }
    }

    @Test
    void opensTheTypeWhenAVarHintIsClicked() throws Exception {
        // ARRANGE
        try (JavaEditorFixture fixture = JavaEditorFixture.open("open-type", SOURCE, Map.of("Person.java", PERSON))) {
            JavaEditorFixture.waitUntil(() -> fixture.miningCount() == 5, 10_000);
            JavaEditorFixture.spin(1_000);
            fixture.text.forceFocus();
            // from the name's last letter: the hint widens the character it sits on, so that one's location is
            // the hint's end
            int lastLetter = SOURCE.indexOf("someone") + "someone".length() - 1;
            Point letter = fixture.text.getLocationAtOffset(lastLetter);
            Point beforeLetter = fixture.text.getLocationAtOffset(lastLetter - 1);
            int charWidth = letter.x - beforeLetter.x;
            int lineHeight = fixture.text.getLineHeight();
            Point overHint = fixture.text.toDisplay(letter.x + 3 * charWidth, letter.y + lineHeight / 2);
            JavaEditorFixture.moveMouse(overHint.x, overHint.y);
            JavaEditorFixture.spin(300);

            // ACT
            JavaEditorFixture.click();
            IEditorPart[] active = new IEditorPart[1];
            boolean opened = JavaEditorFixture.waitUntil(() -> {
                active[0] = fixture.editor.getSite().getPage().getActiveEditor();
                return active[0] != fixture.editor;
            }, 5_000);

            // ASSERT
            assertTrue(opened, "no other editor opened");
            assertEquals("Person.java", active[0].getEditorInput().getName());
        }
    }
}
