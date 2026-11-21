package net.netzgut.eclipse.qol.internal.core;

import java.util.Objects;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

/// One label to show in the editor.
///
/// @param offset    document offset the hint belongs to; for [Placement#LINE_END] and [Placement#HEADER] only its
///                  line counts
/// @param placement where the label is drawn
/// @param label     the text shown
/// @param tooltip   shown while the mouse is over the label, or `null` for none; it needs a `click`, because the
///                  editor tracks the mouse only over clickable hints
/// @param click     what a click on the label does, or `null` for nothing
@NullMarked
public record Hint(int offset, Placement placement, String label, @Nullable String tooltip, @Nullable Click click) {

    public Hint {
        Objects.requireNonNull(placement);
        Objects.requireNonNull(label);
    }
}
