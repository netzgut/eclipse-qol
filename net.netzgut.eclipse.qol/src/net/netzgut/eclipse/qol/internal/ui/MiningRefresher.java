package net.netzgut.eclipse.qol.internal.ui;

import java.util.concurrent.atomic.AtomicBoolean;

import org.eclipse.jdt.core.ITypeRoot;
import org.eclipse.jdt.ui.JavaUI;
import org.eclipse.jface.text.ITextOperationTarget;
import org.eclipse.jface.text.source.ISourceViewerExtension5;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.IEditorInput;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IEditorReference;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;
import org.jspecify.annotations.NullMarked;

/// Asks the open Java editors to compute their code minings again.
@NullMarked
public final class MiningRefresher {

    /// One Apply on the preference page changes many keys; they share one refresh.
    private static final AtomicBoolean PENDING = new AtomicBoolean();

    private MiningRefresher() {
        // static helpers only
    }

    /// Schedules a refresh on the UI thread. Calls before it runs are merged into it.
    public static void refreshOpenEditors() {
        if (PlatformUI.isWorkbenchRunning() == false) {
            return;
        }
        if (PENDING.compareAndSet(false, true) == false) {
            return;
        }
        Display display = PlatformUI.getWorkbench().getDisplay();
        display.asyncExec(() -> {
            PENDING.set(false);
            refreshNow();
        });
    }

    private static void refreshNow() {
        IWorkbench workbench = PlatformUI.getWorkbench();
        for (IWorkbenchWindow window : workbench.getWorkbenchWindows()) {
            for (IWorkbenchPage page : window.getPages()) {
                for (IEditorReference reference : page.getEditorReferences()) {
                    // false: an editor that was never shown is not restored for this
                    IEditorPart editor = reference.getEditor(false);
                    if (editor != null) {
                        refresh(editor);
                    }
                }
            }
        }
    }

    private static void refresh(IEditorPart editor) {
        IEditorInput input = editor.getEditorInput();
        if (input == null) {
            return;
        }
        ITypeRoot root = JavaUI.getEditorInputTypeRoot(input);
        if (root == null) {
            return;
        }
        ITextOperationTarget target = editor.getAdapter(ITextOperationTarget.class);
        if (target instanceof ISourceViewerExtension5 viewer) {
            viewer.updateCodeMinings();
        }
    }
}
