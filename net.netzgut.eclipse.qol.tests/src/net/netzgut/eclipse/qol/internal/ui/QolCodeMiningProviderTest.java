package net.netzgut.eclipse.qol.internal.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.function.Predicate;

import org.eclipse.core.runtime.ILogListener;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Platform;
import org.eclipse.jdt.core.IJavaElement;
import org.eclipse.jdt.core.dom.CompilationUnit;
import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import net.netzgut.eclipse.qol.internal.Activator;
import net.netzgut.eclipse.qol.internal.core.Click;
import net.netzgut.eclipse.qol.internal.core.Hint;
import net.netzgut.eclipse.qol.internal.core.HintSource;
import net.netzgut.eclipse.qol.internal.core.Placement;
import net.netzgut.eclipse.qol.internal.core.Settings;

@NullMarked
class QolCodeMiningProviderTest {

    private static final String SOURCE = """
        package p;

        public class Foo {

            void a() {
                var text = "x";
                System.out.println(text);
            }
        }
        """;

    private static final long TIMEOUT = 10_000;

    private static final int METHOD_OFFSET = SOURCE.indexOf("void a()");

    private static final int VAR_NAME_END = SOURCE.indexOf("text =") + "text".length();

    private static final int CLOSING_BRACE = SOURCE.indexOf("    }\n}") + 4;

    private final List<HintSource>   sources  = new ArrayList<>();
    private final List<IStatus>      logged   = new ArrayList<>();
    private final ILogListener       logListener = (status, plugin) -> this.logged.add(status);
    private @Nullable JavaEditorFixture fixture;
    private @Nullable JavaEditorFixture other;

    @AfterEach
    void cleanUp() throws Exception {
        Platform.removeLogListener(this.logListener);
        for (HintSource source : this.sources) {
            HintSources.removeForTest(source);
        }
        JavaEditorFixture opened = this.fixture;
        if (opened != null) {
            opened.close();
        }
        JavaEditorFixture openedOther = this.other;
        if (openedOther != null) {
            openedOther.close();
        }
        IPreferenceStore store = Activator.preferences();
        store.setToDefault(Preferences.CHAIN_HINTS);
    }

    @Test
    void showsHintsOfAnEnabledSourceInAllThreePlacements() throws Exception {
        // ARRANGE
        register(new FixedSource(settings -> true, ast -> allPlacements()));

        // ACT
        JavaEditorFixture fixture = open("all-placements", SOURCE);
        boolean shown = JavaEditorFixture.waitUntil(() -> fixture.miningCount() == 3, TIMEOUT);

        // ASSERT
        assertTrue(shown, "3 minings expected, found " + fixture.miningCount());
    }

    @Test
    void neverAsksASwitchedOffSource() throws Exception {
        // ARRANGE
        FixedSource source = new FixedSource(settings -> false, ast -> allPlacements());
        register(source);

        // ACT
        open("switched-off", SOURCE);
        JavaEditorFixture.spin(2_000);

        // ASSERT
        assertEquals(0, source.calls.get());
    }

    @Test
    void showsHintsInAnOpenEditorWhenAPreferenceSwitchesThemOn() throws Exception {
        // ARRANGE
        IPreferenceStore store = Activator.preferences();
        store.setValue(Preferences.CHAIN_HINTS, false);
        register(new FixedSource(Settings::chainHints, ast -> allPlacements()));
        JavaEditorFixture fixture = open("preference-change", SOURCE);
        JavaEditorFixture.spin(2_000);
        int before = fixture.miningCount();

        // ACT
        store.setValue(Preferences.CHAIN_HINTS, true);
        boolean shown = JavaEditorFixture.waitUntil(() -> fixture.miningCount() == 3, TIMEOUT);

        // ASSERT
        assertEquals(0, before);
        assertTrue(shown, "3 minings expected, found " + fixture.miningCount());
    }

    @Test
    void endsACancelledRequestWithoutLogging() throws Exception {
        // ARRANGE
        Platform.addLogListener(this.logListener);
        FixedSource cancelling = new FixedSource(settings -> true, ast -> {
            throw new CancellationException();
        });
        register(cancelling);

        // ACT
        open("cancelled", SOURCE);
        JavaEditorFixture.waitUntil(() -> cancelling.calls.get() > 0, TIMEOUT);
        JavaEditorFixture.spin(500);

        // ASSERT
        assertEquals(List.of(), this.logged);
    }

    @Test
    void logsAFailingSourceAndStillShowsTheOthers() throws Exception {
        // ARRANGE
        Platform.addLogListener(this.logListener);
        register(new FixedSource(settings -> true, ast -> {
            throw new IllegalStateException("broken source");
        }));
        register(new FixedSource(settings -> true, ast -> List.of(lineEnd(null))));

        // ACT
        JavaEditorFixture fixture = open("failing", SOURCE);
        boolean shown = JavaEditorFixture.waitUntil(() -> fixture.miningCount() == 1, TIMEOUT);

        // ASSERT
        assertTrue(shown, "1 mining expected, found " + fixture.miningCount());
        assertTrue(this.logged.stream().anyMatch(status -> status.getException() instanceof IllegalStateException),
                   "no log entry for the failing source: " + this.logged);
    }

    @Test
    void treatsASourceReadingPastTheTextAsOutdatedWithoutLogging() throws Exception {
        // ARRANGE
        Platform.addLogListener(this.logListener);
        // what a source does when the text changed after the AST was built: an offset of the AST is past its end
        FixedSource outdated = new FixedSource(settings -> true, ast -> {
            throw new StringIndexOutOfBoundsException("begin 0, end 900, length 120");
        });
        register(outdated);

        // ACT
        open("outdated", SOURCE);
        JavaEditorFixture.waitUntil(() -> outdated.calls.get() > 0, TIMEOUT);
        JavaEditorFixture.spin(500);

        // ASSERT
        assertEquals(List.of(), this.logged);
    }

    @Test
    void showsTheTooltipWhileTheMouseIsOverALineEndHint() throws Exception {
        // ARRANGE
        register(new FixedSource(settings -> true, ast -> List.of(lineEnd("the tooltip"))));
        JavaEditorFixture fixture = open("hover", SOURCE);
        JavaEditorFixture.waitUntil(() -> fixture.miningCount() == 1, TIMEOUT);
        JavaEditorFixture.spin(500);
        fixture.text.forceFocus();
        Point overHint = overLineEndHint(fixture);
        int lineHeight = fixture.text.getLineHeight();

        // ACT
        moveMouse(overHint.x - 2, overHint.y);
        moveMouse(overHint.x, overHint.y);
        boolean shown = JavaEditorFixture.waitUntil(() -> "the tooltip".equals(fixture.text.getToolTipText()),
                                                    3_000);
        JavaEditorFixture.spin(1_500);
        JavaEditorFixture.screenshot("hover-over-line-end-hint");
        moveMouse(overHint.x, overHint.y - 3 * lineHeight);
        boolean hidden = JavaEditorFixture.waitUntil(() -> fixture.text.getToolTipText() == null, 3_000);

        // ASSERT
        assertTrue(shown, "tooltip not set, it is " + fixture.text.getToolTipText());
        assertTrue(hidden, "tooltip not cleared, it is " + fixture.text.getToolTipText());
    }

    private JavaEditorFixture open(String name, String source) throws Exception {
        JavaEditorFixture opened = JavaEditorFixture.open(name, source);
        this.fixture = opened;
        return opened;
    }

    @Test
    void movesTheCaretWhenALineEndHintIsClicked() throws Exception {
        // ARRANGE
        register(new FixedSource(settings -> true, ast -> List.of(lineEnd(null))));
        JavaEditorFixture fixture = open("click", SOURCE);
        JavaEditorFixture.waitUntil(() -> fixture.miningCount() == 1, TIMEOUT);
        JavaEditorFixture.spin(500);
        fixture.text.forceFocus();
        Point overHint = overLineEndHint(fixture);
        moveMouse(overHint.x - 2, overHint.y);
        moveMouse(overHint.x, overHint.y);
        JavaEditorFixture.spin(300);

        // ACT
        click(SWT.MouseDown);
        click(SWT.MouseUp);
        boolean moved = JavaEditorFixture.waitUntil(() -> fixture.text.getCaretOffset() == METHOD_OFFSET, 3_000);

        // ASSERT
        assertTrue(moved, "caret at " + fixture.text.getCaretOffset() + ", expected " + METHOD_OFFSET);
    }

    @Test
    void keepsTheHintsOfAnInactiveEditorWithoutComputingThemOnARefresh() throws Exception {
        // ARRANGE
        ProjectCountingSource source = new ProjectCountingSource();
        register(source);
        JavaEditorFixture inactive = open("refresh-inactive", SOURCE);
        JavaEditorFixture.waitUntil(() -> inactive.miningCount() == 3, TIMEOUT);
        JavaEditorFixture active = openOther("refresh-active", SOURCE);
        JavaEditorFixture.waitUntil(() -> active.miningCount() == 3, TIMEOUT);
        int inactiveCalls = source.callsFor("refresh-inactive");
        int activeCalls = source.callsFor("refresh-active");

        // ACT
        MiningRefresher.refreshOpenEditors();
        JavaEditorFixture.waitUntil(() -> source.callsFor("refresh-active") > activeCalls, TIMEOUT);
        JavaEditorFixture.spin(1_000);

        // ASSERT
        assertEquals(List.of(inactiveCalls, 3),
                     List.of(source.callsFor("refresh-inactive"), inactive.miningCount()));
    }

    @Test
    void computesTheHintsOfAnInactiveEditorWhenItIsActivated() throws Exception {
        // ARRANGE
        ProjectCountingSource source = new ProjectCountingSource();
        register(source);
        JavaEditorFixture first = open("activate-first", SOURCE);
        JavaEditorFixture.waitUntil(() -> first.miningCount() == 3, TIMEOUT);
        JavaEditorFixture second = openOther("activate-second", SOURCE);
        JavaEditorFixture.waitUntil(() -> second.miningCount() == 3, TIMEOUT);
        MiningRefresher.refreshOpenEditors();
        JavaEditorFixture.spin(1_000);
        int callsBefore = source.callsFor("activate-first");

        // ACT
        first.editor.getSite().getPage().activate(first.editor);
        boolean computed = JavaEditorFixture.waitUntil(() -> source.callsFor("activate-first") > callsBefore, TIMEOUT);

        // ASSERT
        assertTrue(computed, "the activated editor's hints were not computed again");
    }

    private JavaEditorFixture openOther(String name, String source) throws Exception {
        JavaEditorFixture opened = JavaEditorFixture.open(name, source);
        this.other = opened;
        return opened;
    }

    private void register(HintSource source) {
        this.sources.add(source);
        HintSources.addForTest(source);
    }

    private static List<Hint> allPlacements() {
        return List.of(lineEnd(null),
                       new Hint(VAR_NAME_END, Placement.INLINE, ": String", null, null),
                       new Hint(METHOD_OFFSET, Placement.HEADER, "header", null, null));
    }

    private static Hint lineEnd(@Nullable String tooltip) {
        return new Hint(CLOSING_BRACE, Placement.LINE_END, "a()", tooltip, new Click.GoTo(METHOD_OFFSET));
    }

    /// A point on the line end hint after the method's closing brace, in display coordinates.
    /// Measured from the brace: the hint widens the line delimiter, so the delimiter's location is the hint's end.
    private static Point overLineEndHint(JavaEditorFixture fixture) {
        Point brace = fixture.text.getLocationAtOffset(CLOSING_BRACE);
        Point beforeBrace = fixture.text.getLocationAtOffset(CLOSING_BRACE - 1);
        int charWidth = brace.x - beforeBrace.x;
        int lineHeight = fixture.text.getLineHeight();
        // " a()": one brace, the gap, and into the label
        return fixture.text.toDisplay(brace.x + 3 * charWidth, brace.y + lineHeight / 2);
    }

    private static void click(int type) {
        Event event = new Event();
        event.type = type;
        event.button = 1;
        Display.getCurrent().post(event);
    }

    private static void moveMouse(int x, int y) {
        Event event = new Event();
        event.type = SWT.MouseMove;
        event.x = x;
        event.y = y;
        Display.getCurrent().post(event);
    }

    /// Returns [#allPlacements()], and counts how often it is asked per project.
    private static final class ProjectCountingSource implements HintSource {

        private final Map<String, Integer> calls = new ConcurrentHashMap<>();

        int callsFor(String project) {
            return this.calls.getOrDefault(project, 0);
        }

        @Override
        public boolean isEnabled(Settings settings) {
            return true;
        }

        @Override
        public List<Hint> hints(CompilationUnit ast, String source, Settings settings) {
            IJavaElement element = ast.getJavaElement();
            if (element != null) {
                String project = element.getJavaProject().getElementName();
                this.calls.merge(project, 1, Integer::sum);
            }
            return allPlacements();
        }
    }

    /// Returns what `hints` computes, and counts how often it is asked.
    private static final class FixedSource implements HintSource {

        final AtomicInteger calls = new AtomicInteger();

        private final Predicate<Settings>                       enabled;
        private final Function<CompilationUnit, List<Hint>>     hints;

        FixedSource(Predicate<Settings> enabled, Function<CompilationUnit, List<Hint>> hints) {
            this.enabled = enabled;
            this.hints = hints;
        }

        @Override
        public boolean isEnabled(Settings settings) {
            return this.enabled.test(settings);
        }

        @Override
        public List<Hint> hints(CompilationUnit ast, String source, Settings settings) {
            this.calls.incrementAndGet();
            return this.hints.apply(ast);
        }
    }
}
