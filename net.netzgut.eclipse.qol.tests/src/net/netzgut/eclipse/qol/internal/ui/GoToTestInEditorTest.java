package net.netzgut.eclipse.qol.internal.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IPath;
import org.eclipse.jdt.core.IClasspathEntry;
import org.eclipse.jdt.core.IJavaElement;
import org.eclipse.jdt.core.IMember;
import org.eclipse.jdt.core.ITypeRoot;
import org.eclipse.jdt.core.JavaCore;
import org.eclipse.jdt.junit.JUnitCore;
import org.eclipse.jdt.ui.JavaUI;
import org.eclipse.jface.bindings.TriggerSequence;
import org.eclipse.jface.bindings.keys.KeySequence;
import org.eclipse.jface.text.ITextSelection;
import org.eclipse.ui.IEditorInput;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.handlers.IHandlerService;
import org.eclipse.ui.keys.IBindingService;
import org.eclipse.ui.wizards.IWizardDescriptor;
import org.jspecify.annotations.NullMarked;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/// Go to test across a main project and a test project that depends on it, as a Tycho test fragment does.
@NullMarked
class GoToTestInEditorTest {

    private static final String FOO = """
        package p;

        public class Foo {

            public Foo() {
            }

            int parse(String text) {
                return text.length();
            }

            String format(int value) {
                return String.valueOf(value);
            }
        }
        """;

    private static final String FOO_TEST = """
        package p;

        class FooTest {

            void setUp() {
            }

            void formatsZero() {
            }

            void parsesEmptyInput() {
                Runnable check = new Runnable() {
                    public void run() {
                    }
                };
            }
        }
        """;

    private static final String FOO_IT = """
        package p;

        class FooIT {

            void parsesAFile() {
            }
        }
        """;

    private final List<IProject> projects = new ArrayList<>();

    @AfterEach
    void deleteProjects() throws CoreException {
        for (IProject project : this.projects) {
            project.delete(true, true, null);
        }
    }

    @Test
    void opensTheTestMethodInTheDependentProject() throws Exception {
        // ARRANGE
        try (JavaEditorFixture fixture = JavaEditorFixture.open("goto-app", FOO)) {
            testProject(fixture, "goto-app.tests", Map.of("FooTest.java", FOO_TEST));
            int inParse = FOO.indexOf("return text");
            fixture.viewer.setSelectedRange(inParse, 0);

            // ACT
            IHandlerService handlers = PlatformUI.getWorkbench().getService(IHandlerService.class);
            handlers.executeCommand(GoToTestHandler.COMMAND_ID, null);

            // ASSERT
            IEditorPart active = activePage().getActiveEditor();
            assertNotNull(active);
            IEditorInput input = active.getEditorInput();
            assertEquals("FooTest.java", input.getName());
            ITextSelection selection = (ITextSelection) active.getSite().getSelectionProvider().getSelection();
            assertEquals("parsesEmptyInput", selection.getText());
        }
    }

    @Test
    void goesBackToTheLongestMethodNameInTheTestMethod() throws Exception {
        // ARRANGE
        try (JavaEditorFixture fixture = JavaEditorFixture.open("goto-back", FOO)) {
            testProject(fixture, "goto-back.tests", Map.of("FooTest.java", FOO_TEST));
            IProject tests = this.projects.getFirst();
            IFile testFile = tests.getFile("src/p/FooTest.java");
            ITypeRoot testRoot = (ITypeRoot) JavaCore.create(testFile);
            // inside the anonymous class: its run() says nothing, so the enclosing test method counts
            int inRun = FOO_TEST.indexOf("public void run");
            GoToTest.Origin origin = origin(testRoot, inRun);

            // ACT
            List<IMember> targets = GoToTest.targets(origin);

            // ASSERT
            IMember member = origin.member();
            assertNotNull(member);
            assertEquals("parsesEmptyInput", member.getElementName());
            assertEquals(List.of("parse"), names(targets));
            assertEquals(IJavaElement.METHOD, targets.getFirst().getElementType());
        }
    }

    @Test
    void listsEveryTestInSuffixOrder() throws Exception {
        // ARRANGE
        try (JavaEditorFixture fixture = JavaEditorFixture.open("goto-several", FOO)) {
            testProject(fixture, "goto-several.tests", Map.of("FooTest.java", FOO_TEST, "FooIT.java", FOO_IT));
            GoToTest.Origin origin = originInEditor(fixture, FOO.indexOf("return text"));

            // ACT
            List<IMember> targets = GoToTest.targets(origin);

            // ASSERT
            assertEquals(List.of("parsesEmptyInput", "parsesAFile"), names(targets));
        }
    }

    @Test
    void opensTheTestClassWhenNoMethodMatches() throws Exception {
        // ARRANGE
        String noMatch = FOO.replace("parse", "count");
        try (JavaEditorFixture fixture = JavaEditorFixture.open("goto-class", noMatch)) {
            testProject(fixture, "goto-class.tests", Map.of("FooTest.java", FOO_TEST));
            GoToTest.Origin origin = originInEditor(fixture, noMatch.indexOf("return text"));

            // ACT
            List<IMember> targets = GoToTest.targets(origin);

            // ASSERT
            assertEquals(List.of("FooTest"), names(targets));
        }
    }

    @Test
    void findsNothingWithoutATest() throws Exception {
        // ARRANGE
        try (JavaEditorFixture fixture = JavaEditorFixture.open("goto-none", FOO)) {
            GoToTest.Origin origin = originInEditor(fixture, 0);

            // ACT
            List<IMember> targets = GoToTest.targets(origin);

            // ASSERT
            assertTrue(targets.isEmpty());
            assertNull(origin.member());
        }
    }

    @Test
    void ignoresAProjectThatDoesNotDependOnTheClass() throws Exception {
        // ARRANGE
        try (JavaEditorFixture fixture = JavaEditorFixture.open("goto-unrelated", FOO)) {
            IProject unrelated = JavaEditorFixture.createProject("goto-other",
                                                                 Map.of("FooTest.java", FOO_TEST),
                                                                 List.of());
            this.projects.add(unrelated);
            GoToTest.Origin origin = originInEditor(fixture, 0);

            // ACT
            List<IMember> targets = GoToTest.targets(origin);

            // ASSERT
            assertTrue(targets.isEmpty());
        }
    }

    @Test
    void findsTheTestInTheDefaultPackage() throws Exception {
        // ARRANGE
        IProject main = JavaEditorFixture.createProject("goto-default", Map.of(), List.of());
        this.projects.add(main);
        IFile foo = createInDefaultPackage(main, "Foo.java", FOO.replace("package p;", ""));
        IPath mainPath = main.getFullPath();
        IClasspathEntry onMain = JavaCore.newProjectEntry(mainPath);
        IProject tests = JavaEditorFixture.createProject("goto-default.tests", Map.of(), List.of(onMain));
        this.projects.add(tests);
        createInDefaultPackage(tests, "FooTest.java", FOO_TEST.replace("package p;", ""));
        ITypeRoot root = (ITypeRoot) JavaCore.create(foo);
        GoToTest.Origin origin = origin(root, 0);

        // ACT
        List<IMember> targets = GoToTest.targets(origin);

        // ASSERT
        assertEquals(List.of("FooTest"), names(targets));
    }

    @Test
    void seesJUnitOnTheProjectsClasspath() throws Exception {
        // ARRANGE
        IClasspathEntry junit = JavaCore.newContainerEntry(JUnitCore.JUNIT6_CONTAINER_PATH);
        try (JavaEditorFixture fixture = JavaEditorFixture.open("goto-junit", "Foo.java", FOO, Map.of(), List.of(junit))) {
            GoToTest.Origin origin = originInEditor(fixture, 0);

            // ACT
            boolean hasJUnit = GoToTest.hasJUnit(origin.type());

            // ASSERT
            assertTrue(hasJUnit);
        }
    }

    @Test
    void seesJUnitInADependentProject() throws Exception {
        // ARRANGE
        try (JavaEditorFixture fixture = JavaEditorFixture.open("goto-junit-dep", FOO)) {
            IPath mainPath = fixture.project.getFullPath();
            IClasspathEntry onMain = JavaCore.newProjectEntry(mainPath);
            IClasspathEntry junit = JavaCore.newContainerEntry(JUnitCore.JUNIT6_CONTAINER_PATH);
            IProject tests = JavaEditorFixture.createProject("goto-junit-dep.tests", Map.of(), List.of(onMain, junit));
            this.projects.add(tests);
            GoToTest.Origin origin = originInEditor(fixture, 0);

            // ACT
            boolean hasJUnit = GoToTest.hasJUnit(origin.type());

            // ASSERT
            assertTrue(hasJUnit);
        }
    }

    @Test
    void seesNoJUnitWithoutIt() throws Exception {
        // ARRANGE
        try (JavaEditorFixture fixture = JavaEditorFixture.open("goto-no-junit", FOO)) {
            GoToTest.Origin origin = originInEditor(fixture, 0);

            // ACT
            boolean hasJUnit = GoToTest.hasJUnit(origin.type());

            // ASSERT
            assertFalse(hasJUnit);
        }
    }

    private static IFile createInDefaultPackage(IProject project, String name, String source) throws CoreException {
        IFile file = project.getFile("src/" + name);
        byte[] content = source.getBytes(StandardCharsets.UTF_8);
        file.create(new ByteArrayInputStream(content), true, null);
        return file;
    }

    @Test
    void bindsCtrlAltTInTheJavaEditor() throws Exception {
        // ARRANGE
        // the open Java editor activates the Java editor context
        try (JavaEditorFixture fixture = JavaEditorFixture.open("goto-key", FOO)) {
            IBindingService bindings = fixture.editor.getSite().getService(IBindingService.class);
            KeySequence ctrlAltT = KeySequence.getInstance("M1+M3+T");

            // ACT
            TriggerSequence[] sequences = bindings.getActiveBindingsFor(GoToTestHandler.COMMAND_ID);

            // ASSERT
            assertTrue(List.of(sequences).contains(ctrlAltT), "bound to " + List.of(sequences));
        }
    }

    @Test
    void findsJdtsNewTestWizard() {
        // ARRANGE
        IWorkbench workbench = PlatformUI.getWorkbench();

        // ACT
        IWizardDescriptor wizard = workbench.getNewWizardRegistry().findWizard(GoToTestHandler.NEW_TEST_WIZARD_ID);

        // ASSERT
        assertNotNull(wizard);
    }

    /// Creates project `name` with `files` in package `p`, with the fixture's project on its classpath.
    private void testProject(JavaEditorFixture fixture, String name, Map<String, String> files) throws CoreException {
        IPath mainPath = fixture.project.getFullPath();
        IClasspathEntry onMain = JavaCore.newProjectEntry(mainPath);
        IProject project = JavaEditorFixture.createProject(name, files, List.of(onMain));
        this.projects.add(project);
    }

    private static GoToTest.Origin originInEditor(JavaEditorFixture fixture, int offset) throws Exception {
        IEditorInput input = fixture.editor.getEditorInput();
        ITypeRoot root = JavaUI.getEditorInputTypeRoot(input);
        assertNotNull(root);
        return origin(root, offset);
    }

    private static GoToTest.Origin origin(ITypeRoot root, int offset) throws Exception {
        GoToTest.Origin origin = GoToTest.origin(root, offset);
        assertNotNull(origin);
        return origin;
    }

    private static List<String> names(List<IMember> members) {
        List<String> names = new ArrayList<>();
        for (IMember member : members) {
            names.add(member.getElementName());
        }
        return names;
    }

    private static IWorkbenchPage activePage() {
        return PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage();
    }
}
