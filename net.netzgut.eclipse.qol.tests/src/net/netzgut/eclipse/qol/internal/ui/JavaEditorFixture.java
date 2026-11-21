package net.netzgut.eclipse.qol.internal.ui;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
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
        javaProject.setRawClasspath(new IClasspathEntry[] { sourceEntry, jreEntry }, bin.getFullPath(), null);

        IFile file = src.getFile("p/Foo.java");
        byte[] content = source.getBytes(StandardCharsets.UTF_8);
        file.create(new ByteArrayInputStream(content), true, null);

        IWorkbenchPage page = PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage();
        IEditorPart editor = IDE.openEditor(page, file, JavaUI.ID_CU_EDITOR);
        return new JavaEditorFixture(project, editor);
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
        this.editor.getSite().getPage().closeEditor(this.editor, false);
        this.project.delete(true, true, null);
    }
}
