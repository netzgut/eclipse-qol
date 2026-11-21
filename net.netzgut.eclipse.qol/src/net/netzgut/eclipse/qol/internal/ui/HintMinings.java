package net.netzgut.eclipse.qol.internal.ui;

import java.util.function.Consumer;

import org.eclipse.core.runtime.ILog;
import org.eclipse.jdt.core.IJavaElement;
import org.eclipse.jdt.core.JavaCore;
import org.eclipse.jdt.core.JavaModelException;
import org.eclipse.jdt.ui.JavaUI;
import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.IDocument;
import org.eclipse.jface.text.Position;
import org.eclipse.jface.text.codemining.ICodeMining;
import org.eclipse.jface.text.codemining.ICodeMiningProvider;
import org.eclipse.jface.text.codemining.LineContentCodeMining;
import org.eclipse.jface.text.codemining.LineEndCodeMining;
import org.eclipse.jface.text.codemining.LineHeaderCodeMining;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.events.MouseEvent;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.texteditor.ITextEditor;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import net.netzgut.eclipse.qol.internal.core.Click;
import net.netzgut.eclipse.qol.internal.core.Hint;

/// Turns a [Hint] into the code mining that draws it.
@NullMarked
final class HintMinings {

    private static final ILog LOG = ILog.of(HintMinings.class);

    /// Separates a line end label from the code before it.
    private static final String LINE_END_GAP = " ";

    private HintMinings() {
        // static helpers only
    }

    /// Fails with [BadLocationException] when the document changed since the hint was computed.
    /// A click needs `editor`; without one the hint is not clickable.
    static ICodeMining create(Hint hint,
                              IDocument document,
                              ICodeMiningProvider provider,
                              @Nullable ITextEditor editor) throws BadLocationException {
        int line = document.getLineOfOffset(hint.offset());
        Consumer<MouseEvent> action = action(hint.click(), editor);
        return switch (hint.placement()) {
            case LINE_END -> new LineEnd(document, line, provider, hint, action);
            case INLINE -> new Inline(new Position(hint.offset(), 1), provider, hint, action);
            case HEADER -> new Header(line, document, provider, hint, action);
        };
    }

    private static @Nullable Consumer<MouseEvent> action(@Nullable Click click, @Nullable ITextEditor editor) {
        if (click == null || editor == null) {
            return null;
        }
        return switch (click) {
            case Click.GoTo goTo -> event -> editor.selectAndReveal(goTo.offset(), 0);
            case Click.OpenType openType -> event -> openType(openType.handle());
            case Click.Launch launch -> event -> TestLaunches.launch(launch.handle(), launch.mode());
        };
    }

    private static void openType(String handle) {
        IJavaElement element = JavaCore.create(handle);
        if (element == null) {
            return;
        }
        try {
            JavaUI.openInEditor(element);
        }
        catch (PartInitException | JavaModelException e) {
            LOG.error("Cannot open " + handle, e);
        }
    }

    private static @Nullable Consumer<MouseEvent> showTooltip(Hint hint) {
        String tooltip = hint.tooltip();
        if (tooltip == null) {
            return null;
        }
        return event -> {
            if (event.widget instanceof StyledText text) {
                text.setToolTipText(tooltip);
            }
        };
    }

    private static @Nullable Consumer<MouseEvent> hideTooltip(Hint hint) {
        if (hint.tooltip() == null) {
            return null;
        }
        return event -> {
            if (event.widget instanceof StyledText text) {
                text.setToolTipText(null);
            }
        };
    }

    private static final class LineEnd extends LineEndCodeMining {

        private final Hint                           hint;
        private final @Nullable Consumer<MouseEvent> action;

        LineEnd(IDocument document,
                int line,
                ICodeMiningProvider provider,
                Hint hint,
                @Nullable Consumer<MouseEvent> action) throws BadLocationException {
            super(document, line, provider);
            this.hint = hint;
            this.action = action;
            setLabel(LINE_END_GAP + hint.label());
        }

        /// The superclass takes no action, so it is returned here.
        @Override
        public @Nullable Consumer<MouseEvent> getAction() {
            return this.action;
        }

        @Override
        public @Nullable Consumer<MouseEvent> getMouseHover() {
            return showTooltip(this.hint);
        }

        @Override
        public @Nullable Consumer<MouseEvent> getMouseOut() {
            return hideTooltip(this.hint);
        }
    }

    private static final class Inline extends LineContentCodeMining {

        private final Hint hint;

        Inline(Position position, ICodeMiningProvider provider, Hint hint, @Nullable Consumer<MouseEvent> action) {
            super(position, provider, action);
            this.hint = hint;
            setLabel(hint.label());
        }

        @Override
        public @Nullable Consumer<MouseEvent> getMouseHover() {
            return showTooltip(this.hint);
        }

        @Override
        public @Nullable Consumer<MouseEvent> getMouseOut() {
            return hideTooltip(this.hint);
        }
    }

    private static final class Header extends LineHeaderCodeMining {

        private final Hint hint;

        Header(int line,
               IDocument document,
               ICodeMiningProvider provider,
               Hint hint,
               @Nullable Consumer<MouseEvent> action) throws BadLocationException {
            super(line, document, provider, action);
            this.hint = hint;
            setLabel(hint.label());
        }

        @Override
        public @Nullable Consumer<MouseEvent> getMouseHover() {
            return showTooltip(this.hint);
        }

        @Override
        public @Nullable Consumer<MouseEvent> getMouseOut() {
            return hideTooltip(this.hint);
        }
    }
}
