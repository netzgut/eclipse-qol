package net.netzgut.eclipse.qol.internal.ui;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IFolder;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IProjectDescription;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.jdt.core.IClasspathEntry;
import org.eclipse.jdt.core.IJavaProject;
import org.eclipse.jdt.core.JavaCore;
import org.eclipse.jdt.launching.JavaRuntime;
import org.eclipse.jdt.ui.JavaUI;
import org.eclipse.jface.text.ITextOperationTarget;
import org.eclipse.jface.text.source.Annotation;
import org.eclipse.jface.text.source.IAnnotationModel;
import org.eclipse.jface.text.source.SourceViewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.ImageData;
import org.eclipse.swt.graphics.ImageLoader;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.ide.IDE;

import org.jspecify.annotations.NullMarked;

/// A Java project with one source file, open in JDT's Java editor. Runs on the UI thread.
@NullMarked
final class JavaEditorFixture implements AutoCloseable {

    final IProject     project;
    final IEditorPart  editor;
    final SourceViewer viewer;
    final StyledText   text;

    private JavaEditorFixture(IProject project, IEditorPart editor) {
        this.project = project;
        this.editor = editor;
        this.viewer = (SourceViewer) editor.getAdapter(ITextOperationTarget.class);
        this.text = this.viewer.getTextWidget();
    }

    /// Creates project `name` with `src/p/Foo.java` holding `source`, and opens it.
    static JavaEditorFixture open(String name, String source) throws CoreException {
        return open(name, source, Map.of());
    }

    /// As [#open(String, String)], with more files in package `p`, by simple file name.
    static JavaEditorFixture open(String name, String source, Map<String, String> moreFiles) throws CoreException {
        return open(name, "Foo.java", source, moreFiles, List.of());
    }

    /// Creates project `name` with `src/p/<fileName>` holding `source`, more files in package `p`, and
    /// `extraEntries` on the classpath, and opens the main file.
    static JavaEditorFixture open(String name,
                                  String fileName,
                                  String source,
                                  Map<String, String> moreFiles,
                                  List<IClasspathEntry> extraEntries) throws CoreException {
        Map<String, String> files = new LinkedHashMap<>(moreFiles);
        files.put(fileName, source);
        IProject project = createProject(name, files, extraEntries);
        IFile file = project.getFile("src/p/" + fileName);

        IWorkbenchPage page = PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage();
        IEditorPart editor = IDE.openEditor(page, file, JavaUI.ID_CU_EDITOR);
        return new JavaEditorFixture(project, editor);
    }

    /// Creates Java project `name` with `files` in `src/p`, by simple file name, and `extraEntries` on the classpath.
    static IProject createProject(String name, Map<String, String> files, List<IClasspathEntry> extraEntries)
        throws CoreException {
        IProject project = ResourcesPlugin.getWorkspace().getRoot().getProject(name);
        project.create(null);
        project.open(null);
        IProjectDescription description = project.getDescription();
        description.setNatureIds(new String[] { JavaCore.NATURE_ID });
        project.setDescription(description, null);

        IJavaProject javaProject = JavaCore.create(project);
        IFolder src = project.getFolder("src");
        src.create(true, true, null);
        src.getFolder("p").create(true, true, null);
        IClasspathEntry sourceEntry = JavaCore.newSourceEntry(src.getFullPath());
        IClasspathEntry jreEntry = JavaRuntime.getDefaultJREContainerEntry();
        IFolder bin = project.getFolder("bin");
        List<IClasspathEntry> entries = new ArrayList<>(List.of(sourceEntry, jreEntry));
        entries.addAll(extraEntries);
        javaProject.setRawClasspath(entries.toArray(IClasspathEntry[]::new), bin.getFullPath(), null);

        for (var file : files.entrySet()) {
            IFile created = src.getFile("p/" + file.getKey());
            byte[] content = file.getValue().getBytes(StandardCharsets.UTF_8);
            created.create(new ByteArrayInputStream(content), true, null);
        }
        return project;
    }

    /// The number of code mining annotations in the viewer, from every provider.
    int miningCount() {
        IAnnotationModel model = this.viewer.getVisualAnnotationModel();
        if (model == null) {
            return 0;
        }
        int count = 0;
        Iterator<Annotation> annotations = model.getAnnotationIterator();
        while (annotations.hasNext()) {
            Annotation annotation = annotations.next();
            String className = annotation.getClass().getSimpleName();
            if (className.contains("CodeMining")) {
                count++;
            }
        }
        return count;
    }

    /// Runs the event loop until `condition` holds or `millis` pass. Returns whether it holds.
    static boolean waitUntil(BooleanSupplier condition, long millis) throws InterruptedException {
        Display display = Display.getCurrent();
        long deadline = System.currentTimeMillis() + millis;
        while (System.currentTimeMillis() < deadline) {
            while (display.readAndDispatch()) {
                // drain the queue
            }
            if (condition.getAsBoolean()) {
                return true;
            }
            Thread.sleep(50);
        }
        return condition.getAsBoolean();
    }

    /// Runs the event loop for `millis`.
    static void spin(long millis) throws InterruptedException {
        waitUntil(() -> false, millis);
    }

    /// Moves the mouse to `x`, `y` in display coordinates, coming from two pixels to the left.
    static void moveMouse(int x, int y) {
        post(SWT.MouseMove, x - 2, y, 0);
        post(SWT.MouseMove, x, y, 0);
    }

    /// Clicks the left button where the mouse is.
    static void click() {
        post(SWT.MouseDown, 0, 0, 1);
        post(SWT.MouseUp, 0, 0, 1);
    }

    private static void post(int type, int x, int y, int button) {
        Event event = new Event();
        event.type = type;
        event.x = x;
        event.y = y;
        event.button = button;
        Display.getCurrent().post(event);
    }

    /// Saves the whole screen as PNG under `target/`, for a look by eye.
    static void screenshot(String name) {
        Display display = Display.getCurrent();
        Rectangle bounds = display.getBounds();
        Image image = new Image(display, bounds.width, bounds.height);
        GC gc = new GC(display);
        gc.copyArea(image, 0, 0);
        gc.dispose();
        ImageLoader loader = new ImageLoader();
        loader.data = new ImageData[] { image.getImageData() };
        loader.save("target/" + name + ".png", SWT.IMAGE_PNG);
        image.dispose();
    }

    @Override
    public void close() throws CoreException {
        IWorkbenchPage page = this.editor.getSite().getPage();
        if (page != null) { // null once another fixture closed all editors
            page.closeAllEditors(false);
        }
        this.project.delete(true, true, null);
    }
}
