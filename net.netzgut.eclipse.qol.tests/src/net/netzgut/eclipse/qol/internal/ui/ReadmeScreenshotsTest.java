package net.netzgut.eclipse.qol.internal.ui;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.eclipse.core.resources.IFile;
import org.eclipse.jdt.core.ICompilationUnit;
import org.eclipse.jdt.core.IClasspathEntry;
import org.eclipse.jdt.core.IType;
import org.eclipse.jdt.core.JavaCore;
import org.eclipse.jdt.junit.JUnitCore;
import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.ImageData;
import org.eclipse.swt.graphics.ImageLoader;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.IFileEditorInput;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchPartReference;
import org.jspecify.annotations.NullMarked;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import net.netzgut.eclipse.qol.internal.Activator;
import net.netzgut.eclipse.qol.internal.core.TestLenses;

/// Takes the screenshots in `docs/images` from sample code. Runs only with `QOL_SCREENSHOTS=true`, see `just screenshots`.
@NullMarked
@EnabledIfEnvironmentVariable(named = "QOL_SCREENSHOTS", matches = "true")
class ReadmeScreenshotsTest {

    /// Relative to the test bundle, which is the working directory of the test runtime.
    private static final String IMAGES = "../docs/images/";

    private static final String ORDER = """
        package p;

        import java.time.LocalDate;

        public record Order(String customer, String item, int quantity, LocalDate date) {}
        """;

    private static final String IMPORTER = """
        package p;

        import java.time.LocalDate;
        import java.util.ArrayList;
        import java.util.List;

        public class OrderImporter {

            private final List<String> errors = new ArrayList<>();

            public List<Order> importLines(List<String> lines, int firstLine) {
                List<Order> orders = new ArrayList<>();
                for (int i = 0; i < lines.size(); i++) {
                    String line = lines.get(i).strip();
                    if (line.isEmpty() || line.startsWith("#")) {
                        continue;
                    }
                    String[] fields = line.split(";");
                    if (fields.length != 4) {
                        errors.add("line " + (firstLine + i) + ": expected 4 fields");
                        continue;
                    }
                    try {
                        int quantity = Integer.parseInt(fields[2]);
                        LocalDate date = LocalDate.parse(fields[3]);
                        orders.add(new Order(fields[0], fields[1], quantity, date));
                    }
                    catch (RuntimeException e) {
                        errors.add("line " + (firstLine + i) + ": " + e.getMessage());
                    }
                }
                return orders;
            }

            public List<String> errors() {
                return List.copyOf(errors);
            }
        }
        """;

    private static final String REPORT = """
        package p;

        import java.time.LocalDate;
        import java.util.List;
        import java.util.Map;
        import java.util.stream.Collectors;

        public class Report {

            public void print(List<String> lines) {
                var importer = new OrderImporter();
                var orders = importer.importLines(lines, 1);
                var since = LocalDate.now().minusDays(30);

                var customers = orders.stream()
                        .filter(order -> order.date().isAfter(since))
                        .map(Order::customer)
                        .distinct()
                        .sorted()
                        .toList();

                Map<String, Integer> quantities = orders.stream()
                        .collect(Collectors.groupingBy(Order::item, Collectors.summingInt(Order::quantity)));
                for (var entry : quantities.entrySet()) {
                    System.out.println(entry.getKey() + ": " + entry.getValue());
                }
                System.out.println(customers);
            }
        }
        """;

    private static final String IMPORTER_TEST = """
        package p;

        import static org.junit.jupiter.api.Assertions.assertEquals;

        import java.util.List;

        import org.junit.jupiter.api.Test;
        import org.junit.jupiter.params.ParameterizedTest;
        import org.junit.jupiter.params.provider.ValueSource;

        class OrderImporterTest {

            private final OrderImporter importer = new OrderImporter();

            @Test
            void importsAValidLine() {
                List<Order> orders = importer.importLines(List.of("ACME;bolts;12;2026-11-02"), 1);
                assertEquals(12, orders.getFirst().quantity());
            }

            @Test
            void skipsComments() {
                List<Order> orders = importer.importLines(List.of("# header"), 1);
                assertEquals(List.of(), orders);
            }

            @Test
            void reportsTheLineOfABadQuantity() {
                importer.importLines(List.of("ACME;bolts;twelve;2026-11-02"), 7);
                assertEquals("line 7: expected a number", importer.errors().getFirst());
            }

            @ParameterizedTest
            @ValueSource(strings = { "ACME", "ACME;bolts", "ACME;bolts;12" })
            void rejectsMissingFields(String line) {
                importer.importLines(List.of(line), 1);
                assertEquals(1, importer.errors().size());
            }
        }
        """;

    @AfterEach
    void resetPreferences() {
        Activator.preferences().setToDefault(Preferences.MIN_BLOCK_LINES);
        TestRunTracker.RESULTS.clear();
    }

    @Test
    void braceHints() throws Exception {
        // ARRANGE
        // a lower threshold keeps the picture small
        IPreferenceStore store = Activator.preferences();
        store.setValue(Preferences.MIN_BLOCK_LINES, 10);
        try (JavaEditorFixture fixture = JavaEditorFixture.open("screenshot-braces",
                                                                "OrderImporter.java",
                                                                IMPORTER,
                                                                Map.of("Order.java", ORDER),
                                                                List.of())) {
            prepare(fixture, 3);

            // ACT & ASSERT
            capture(fixture, "brace-hints");
        }
    }

    @Test
    void typeHints() throws Exception {
        // ARRANGE
        Map<String, String> files = Map.of("Order.java", ORDER, "OrderImporter.java", IMPORTER);
        try (JavaEditorFixture fixture = JavaEditorFixture.open("screenshot-types",
                                                                "Report.java",
                                                                REPORT,
                                                                files,
                                                                List.of())) {
            prepare(fixture, 1);

            // ACT & ASSERT
            capture(fixture, "type-hints");
        }
    }

    @Test
    void testLenses() throws Exception {
        // ARRANGE
        Map<String, String> files = Map.of("Order.java", ORDER, "OrderImporter.java", IMPORTER);
        IClasspathEntry junit = JavaCore.newContainerEntry(JUnitCore.JUNIT6_CONTAINER_PATH);
        try (JavaEditorFixture fixture = JavaEditorFixture.open("screenshot-tests",
                                                                "OrderImporterTest.java",
                                                                IMPORTER_TEST,
                                                                files,
                                                                List.of(junit))) {
            prepare(fixture, 5);
            IFile file = ((IFileEditorInput) fixture.editor.getEditorInput()).getFile();
            ICompilationUnit unit = (ICompilationUnit) JavaCore.create(file);
            IType type = unit.findPrimaryType();
            assertNotNull(type);
            String handle = type.getHandleIdentifier();
            TestLaunches.launch(handle, TestLenses.RUN);
            boolean finished = JavaEditorFixture.waitUntil(() -> TestRunTracker.RESULTS.snapshot().size() >= 4, 90_000);
            assertTrue(finished, "no results after the run");

            // ACT & ASSERT
            capture(fixture, "test-lenses");
        }
    }

    /// Waits for at least `minings` code mining annotations.
    private static void prepare(JavaEditorFixture fixture, int minings) throws InterruptedException {
        boolean shown = JavaEditorFixture.waitUntil(() -> fixture.miningCount() >= minings, 15_000);
        assertTrue(shown, minings + " annotations expected, found " + fixture.miningCount());
    }

    /// Saves the editor's text and rulers, cut below the last line, as `docs/images/<name>.png`.
    private static void capture(JavaEditorFixture fixture, String name) throws InterruptedException {
        Shell shell = fixture.editor.getSite().getShell();
        shell.setBounds(0, 0, 1000, 900);
        IWorkbenchPage page = fixture.editor.getSite().getPage();
        page.activate(fixture.editor);
        IWorkbenchPartReference reference = page.getReference(fixture.editor);
        page.setPartState(reference, IWorkbenchPage.STATE_MAXIMIZED);
        fixture.viewer.setSelectedRange(0, 0);
        fixture.text.setTopIndex(0);
        JavaEditorFixture.spin(2_000);

        Control editorArea = fixture.text.getParent();
        Point topLeft = editorArea.toDisplay(0, 0);
        Point size = editorArea.getSize();
        int lineCount = fixture.text.getLineCount();
        int endOffset = fixture.text.getOffsetAtLine(lineCount - 1);
        int bottom = fixture.text.getLocationAtOffset(endOffset).y + fixture.text.getLineHeight();
        int height = Math.min(size.y, bottom + 8);

        Display display = Display.getCurrent();
        Image image = new Image(display, size.x, height);
        GC gc = new GC(display);
        gc.copyArea(image, topLeft.x, topLeft.y);
        gc.dispose();
        ImageLoader loader = new ImageLoader();
        loader.data = new ImageData[] { image.getImageData() };
        loader.save(IMAGES + name + ".png", SWT.IMAGE_PNG);
        image.dispose();
    }
}
