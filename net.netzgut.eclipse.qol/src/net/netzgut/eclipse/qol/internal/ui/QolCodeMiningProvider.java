package net.netzgut.eclipse.qol.internal.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;

import org.eclipse.core.runtime.ILog;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.OperationCanceledException;
import org.eclipse.jdt.core.ITypeRoot;
import org.eclipse.jdt.core.dom.CompilationUnit;
import org.eclipse.jdt.core.manipulation.SharedASTProviderCore;
import org.eclipse.jdt.ui.JavaUI;
import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.ITextViewer;
import org.eclipse.jface.text.codemining.AbstractCodeMiningProvider;
import org.eclipse.jface.text.codemining.ICodeMining;
import org.eclipse.ui.IEditorInput;
import org.eclipse.ui.texteditor.ITextEditor;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import net.netzgut.eclipse.qol.internal.Activator;
import net.netzgut.eclipse.qol.internal.core.Hint;
import net.netzgut.eclipse.qol.internal.core.HintSource;
import net.netzgut.eclipse.qol.internal.core.Settings;

/// The one code mining provider of the plugin, registered for the Java editor in `plugin.xml`.
///
/// It asks every switched-on [HintSource] for hints on JDT's shared AST, and turns them into minings.
/// A switched-off source costs nothing: with all sources off, no AST is requested.
@NullMarked
public final class QolCodeMiningProvider extends AbstractCodeMiningProvider {

    private static final ILog LOG = ILog.of(QolCodeMiningProvider.class);

    @Override
    @SuppressWarnings("null") // Eclipse API is unannotated
    public CompletableFuture<List<? extends ICodeMining>> provideCodeMinings(ITextViewer viewer,
                                                                            IProgressMonitor monitor) {
        return provide(viewer, monitor);
    }

    private CompletableFuture<List<? extends ICodeMining>> provide(ITextViewer viewer, IProgressMonitor monitor) {
        Settings settings = Preferences.read(Activator.preferences());
        List<HintSource> sources = enabledSources(settings);
        @Nullable ITextEditor editor = getAdapter(ITextEditor.class);
        ITypeRoot root = typeRoot(editor);
        IDocument document = viewer.getDocument();
        if (sources.isEmpty() || root == null || document == null) {
            return CompletableFuture.completedFuture(List.of());
        }
        // Read here, with the request: the AST is the one JDT built from this text
        String source = document.get();
        if (editor != null && DeferredMinings.isActive(editor) == false) {
            // JDT would parse the whole file for an inactive editor, see DeferredMinings. Its last hints stay
            // while its text is unchanged, as JDT asks inactive editors too, and an empty answer clears them.
            DeferredMinings.defer(editor);
            List<Hint> lastHints = DeferredMinings.lastHints(editor, source);
            List<ICodeMining> minings = new ArrayList<>();
            for (Hint hint : lastHints) {
                addMining(minings, hint, document, editor);
            }
            return CompletableFuture.completedFuture(minings);
        }
        return CompletableFuture.supplyAsync(() -> minings(root, document, source, editor, sources, settings, monitor));
    }

    private static List<HintSource> enabledSources(Settings settings) {
        List<HintSource> enabled = new ArrayList<>();
        for (HintSource source : HintSources.all()) {
            if (source.isEnabled(settings)) {
                enabled.add(source);
            }
        }
        return enabled;
    }

    private static @Nullable ITypeRoot typeRoot(@Nullable ITextEditor editor) {
        if (editor == null) {
            return null;
        }
        IEditorInput input = editor.getEditorInput();
        if (input == null) {
            return null;
        }
        return JavaUI.getEditorInputTypeRoot(input);
    }

    private List<ICodeMining> minings(ITypeRoot root,
                                      IDocument document,
                                      String source,
                                      @Nullable ITextEditor editor,
                                      List<HintSource> sources,
                                      Settings settings,
                                      IProgressMonitor monitor) {
        try {
            // Not the editor's monitor: it throws CancellationException from isCanceled(), and JDT logs that as an
            // error when it happens inside the AST creation. Cancellation is checked here instead.
            CompilationUnit ast = SharedASTProviderCore.getAST(root, SharedASTProviderCore.WAIT_YES, null);
            if (ast == null || monitor.isCanceled()) {
                return List.of();
            }
            if (HintSource.isBuiltFrom(ast, source) == false) {
                // typed while the AST was built; the editor asks again after the next reconcile
                return List.of();
            }
            List<Hint> allHints = new ArrayList<>();
            for (HintSource feature : sources) {
                List<Hint> featureHints = hints(feature, ast, source, settings);
                allHints.addAll(featureHints);
            }
            if (editor != null) {
                DeferredMinings.remember(editor, source, allHints);
            }
            List<ICodeMining> minings = new ArrayList<>();
            for (Hint hint : allHints) {
                addMining(minings, hint, document, editor);
            }
            return minings;
        }
        catch (CancellationException | OperationCanceledException e) {
            // The editor asked again in the meantime, and the new request supersedes this one
            return List.of();
        }
    }

    /// The hints of one source. A failing source is logged and skipped, so the others still show.
    private static List<Hint> hints(HintSource feature, CompilationUnit ast, String source, Settings settings) {
        try {
            return feature.hints(ast, source, settings);
        }
        catch (CancellationException | OperationCanceledException e) {
            throw e;
        }
        catch (IndexOutOfBoundsException e) {
            // An offset of the AST past the text: it changed in an edit of the same length. The next request fits.
            return List.of();
        }
        catch (RuntimeException e) {
            LOG.error("Hints of " + feature.getClass().getName() + " failed", e);
            return List.of();
        }
    }

    private void addMining(List<ICodeMining> minings, Hint hint, IDocument document, @Nullable ITextEditor editor) {
        try {
            ICodeMining mining = HintMinings.create(hint, document, this, editor);
            minings.add(mining);
        }
        catch (BadLocationException e) {
            // The document changed since the AST was built; the next request brings fresh hints
        }
    }
}
