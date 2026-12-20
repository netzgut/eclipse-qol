package net.netzgut.eclipse.qol.internal.ui;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import org.eclipse.jface.text.ITextOperationTarget;
import org.eclipse.jface.text.source.ISourceViewerExtension5;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IPartListener2;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.IWorkbenchPartReference;
import org.eclipse.ui.PlatformUI;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import net.netzgut.eclipse.qol.internal.core.Hint;

/// Hints for the active editor only; the others keep their last hints and get new ones when they are
/// activated.
///
/// JDT keeps the AST of the active Java editor only. For any other editor, asking for the shared AST
/// parses and resolves the whole file again, every time. Restoring a workbench with several editors, or
/// refreshing them all after a test run, did that for each of them.
@NullMarked
final class DeferredMinings {

    /// The hints last computed for an editor, and the text they were computed from.
    private record Computed(String source, List<Hint> hints) {
    }

    /// Accessed from any thread.
    private static final Map<IEditorPart, Computed> LAST = Collections.synchronizedMap(new WeakHashMap<>());

    /// Editors whose minings were skipped while they were inactive. Accessed from any thread.
    private static final Set<IEditorPart> DEFERRED = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));

    private static final IPartListener2 ACTIVATION = new IPartListener2() {

        @Override
        @SuppressWarnings("null") // Eclipse API is unannotated
        public void partActivated(IWorkbenchPartReference reference) {
            activated(reference);
        }
    };

    private DeferredMinings() {
        // static helpers only
    }

    /// Whether `editor` is the active editor of its page, the one JDT keeps the AST of.
    static boolean isActive(IEditorPart editor) {
        IWorkbenchPage page = editor.getSite().getPage();
        if (page == null) {
            return false;
        }
        IEditorPart activeEditor = page.getActiveEditor();
        return activeEditor == editor;
    }

    /// Computes `editor`'s minings again once it is activated.
    static void defer(IEditorPart editor) {
        DEFERRED.add(editor);
        IWorkbenchPage page = editor.getSite().getPage();
        if (page == null || PlatformUI.isWorkbenchRunning() == false) {
            return;
        }
        Display display = PlatformUI.getWorkbench().getDisplay();
        // A page keeps a listener once, however often it is added
        display.asyncExec(() -> page.addPartListener(ACTIVATION));
    }

    private static void activated(IWorkbenchPartReference reference) {
        @Nullable IWorkbenchPart part = reference.getPart(false);
        if (part instanceof IEditorPart editor && DEFERRED.remove(editor)) {
            updateCodeMinings(editor);
        }
    }

    /// Records the hints computed for `editor` from `source`.
    static void remember(IEditorPart editor, String source, List<Hint> hints) {
        Computed computed = new Computed(source, List.copyOf(hints));
        LAST.put(editor, computed);
    }

    /// The hints last computed for `editor`, if they were computed from `source`; none otherwise, as their
    /// offsets would not fit the text.
    static List<Hint> lastHints(IEditorPart editor, String source) {
        @Nullable Computed computed = LAST.get(editor);
        if (computed == null || computed.source().equals(source) == false) {
            return List.of();
        }
        return computed.hints();
    }

    /// Asks `editor` to compute its code minings again.
    static void updateCodeMinings(IEditorPart editor) {
        ITextOperationTarget target = editor.getAdapter(ITextOperationTarget.class);
        if (target instanceof ISourceViewerExtension5 viewer) {
            viewer.updateCodeMinings();
        }
    }
}
