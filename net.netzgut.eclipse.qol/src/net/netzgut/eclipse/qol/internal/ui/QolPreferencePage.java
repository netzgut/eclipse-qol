package net.netzgut.eclipse.qol.internal.ui;

import org.eclipse.jface.layout.GridDataFactory;
import org.eclipse.jface.layout.GridLayoutFactory;
import org.eclipse.jface.preference.BooleanFieldEditor;
import org.eclipse.jface.preference.FieldEditorPreferencePage;
import org.eclipse.jface.preference.IntegerFieldEditor;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Group;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchPreferencePage;
import org.eclipse.ui.dialogs.PreferenceLinkArea;
import org.eclipse.ui.preferences.IWorkbenchPreferenceContainer;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import net.netzgut.eclipse.qol.internal.Activator;
import net.netzgut.eclipse.qol.internal.core.BlockKind;

/// Java > Editor > Quality of Life.
@NullMarked
public final class QolPreferencePage extends FieldEditorPreferencePage implements IWorkbenchPreferencePage {

    public static final String ID = "net.netzgut.eclipse.qol.preferences";

    static final String JDT_CODE_MINING_PAGE_ID = "org.eclipse.jdt.ui.preferences.JavaEditorCodeMiningPreferencePage";

    private static final int COLUMNS = 2;

    public QolPreferencePage() {
        super(GRID);
        setDescription("Hints and test actions in the Java editor.");
    }

    @Override
    public void init(@Nullable IWorkbench workbench) {
        setPreferenceStore(Activator.preferences());
    }

    @Override
    protected void createFieldEditors() {
        Composite parent = getFieldEditorParent();
        createJdtLink(parent);

        Group braces = group(parent, "Closing brace hints");
        addField(new BooleanFieldEditor(Preferences.BRACE_HINTS, "Show the block's origin after a long block's '}'", braces));
        IntegerFieldEditor minBlockLines = new IntegerFieldEditor(Preferences.MIN_BLOCK_LINES,
                                                                  "Minimum block length in lines:",
                                                                  braces);
        minBlockLines.setValidRange(2, 10_000);
        addField(minBlockLines);
        for (BlockKind kind : BlockKind.values()) {
            String key = Preferences.blockKind(kind);
            addField(new BooleanFieldEditor(key, label(kind), braces));
        }
        finish(braces);

        Group tests = group(parent, "Tests");
        addField(new BooleanFieldEditor(Preferences.TEST_LENSES, "Show 'Run | Debug' above JUnit tests", tests));
        addField(new BooleanFieldEditor(Preferences.TEST_RESULTS, "Show the last result on that line", tests));
        finish(tests);

        Group types = group(parent, "Type hints");
        addField(new BooleanFieldEditor(Preferences.CHAIN_HINTS, "Show types in call chains over several lines", types));
        IntegerFieldEditor minChainLines = new IntegerFieldEditor(Preferences.MIN_CHAIN_LINES,
                                                                  "Minimum chain length in lines:",
                                                                  types);
        minChainLines.setValidRange(2, 1_000);
        addField(minChainLines);
        addField(new BooleanFieldEditor(Preferences.VAR_HINTS, "Show inferred types after 'var'", types));
        addField(new BooleanFieldEditor(Preferences.HIDE_OBVIOUS_VAR,
                                        "Hide when the type is visible on the line",
                                        types));
        finish(types);

        IntegerFieldEditor maxLabelLength = new IntegerFieldEditor(Preferences.MAX_LABEL_LENGTH,
                                                                   "Maximum label length:",
                                                                   parent);
        maxLabelLength.setValidRange(10, 500);
        addField(maxLabelLength);
    }

    private void createJdtLink(Composite parent) {
        IWorkbenchPreferenceContainer container = null;
        if (getContainer() instanceof IWorkbenchPreferenceContainer workbenchContainer) {
            container = workbenchContainer;
        }
        PreferenceLinkArea link = new PreferenceLinkArea(parent,
                                                         SWT.WRAP,
                                                         JDT_CODE_MINING_PAGE_ID,
                                                         // MessageFormat: '' is one quote
                                                         "The hints need ''Enable code minings'' on the <a>''{0}''</a> page.",
                                                         container,
                                                         null);
        GridDataFactory.fillDefaults().span(COLUMNS, 1).grab(true, false).applyTo(link.getControl());
    }

    private static Group group(Composite parent, String title) {
        Group group = new Group(parent, SWT.NONE);
        group.setText(title);
        GridDataFactory.fillDefaults().span(COLUMNS, 1).grab(true, false).indent(0, 5).applyTo(group);
        return group;
    }

    /// Field editors reset their parent's layout while they are created, so the group gets its layout last.
    private static void finish(Group group) {
        GridLayoutFactory.swtDefaults().numColumns(COLUMNS).applyTo(group);
    }

    private static String label(BlockKind kind) {
        return switch (kind) {
            case TYPE -> "Classes, interfaces, enums and records";
            case METHOD -> "Methods and constructors";
            case LAMBDA -> "Lambdas";
            case ANONYMOUS_CLASS -> "Anonymous classes";
            case IF -> "if and else";
            case LOOP -> "for, while and do";
            case SWITCH -> "switch and case blocks";
            case TRY -> "try, catch and finally";
            case SYNCHRONIZED -> "synchronized";
            case INITIALIZER -> "Initializers";
        };
    }
}
