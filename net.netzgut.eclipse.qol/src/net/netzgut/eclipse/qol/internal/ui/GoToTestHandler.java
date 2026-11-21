package net.netzgut.eclipse.qol.internal.ui;

import java.util.List;

import org.eclipse.core.commands.AbstractHandler;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.ILog;
import org.eclipse.jdt.core.IMember;
import org.eclipse.jdt.core.IType;
import org.eclipse.jdt.core.ITypeRoot;
import org.eclipse.jdt.ui.JavaElementLabelProvider;
import org.eclipse.jdt.ui.JavaUI;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.text.ITextSelection;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.window.Window;
import org.eclipse.jface.wizard.WizardDialog;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.IEditorInput;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchWizard;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.dialogs.ElementListSelectionDialog;
import org.eclipse.ui.handlers.HandlerUtil;
import org.eclipse.ui.wizards.IWizardDescriptor;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

/// Go to test: opens the test of the class in the editor, or the class under test of a test.
@NullMarked
public final class GoToTestHandler extends AbstractHandler {

    static final String COMMAND_ID = "net.netzgut.eclipse.qol.goToTest";

    /// JDT's "New JUnit Test Case" wizard.
    static final String NEW_TEST_WIZARD_ID = "org.eclipse.jdt.junit.wizards.NewTestCaseCreationWizard";

    private static final String TITLE = "Go to Test";

    private static final ILog LOG = ILog.of(GoToTestHandler.class);

    @Override
    @SuppressWarnings("null") // Eclipse API is unannotated
    public @Nullable Object execute(ExecutionEvent event) {
        IEditorPart editor = HandlerUtil.getActiveEditor(event);
        Shell shell = HandlerUtil.getActiveShell(event);
        if (editor != null && shell != null) {
            run(editor, shell);
        }
        return null;
    }

    private static void run(IEditorPart editor, Shell shell) {
        IEditorInput input = editor.getEditorInput();
        ITypeRoot root = JavaUI.getEditorInputTypeRoot(input);
        ISelection selection = editor.getSite().getSelectionProvider().getSelection();
        if (root != null && selection instanceof ITextSelection textSelection) {
            int offset = textSelection.getOffset();
            goFrom(root, offset, shell);
        }
    }

    private static void goFrom(ITypeRoot root, int offset, Shell shell) {
        try {
            GoToTest.Origin origin = GoToTest.origin(root, offset);
            if (origin == null) {
                return;
            }
            List<IMember> targets = GoToTest.targets(origin);
            go(origin, targets, shell);
        }
        catch (CoreException e) {
            LOG.error("Go to test failed in " + root.getElementName(), e);
        }
    }

    private static void go(GoToTest.Origin origin, List<IMember> targets, Shell shell) throws CoreException {
        if (targets.size() == 1) {
            IMember target = targets.getFirst();
            JavaUI.openInEditor(target);
            return;
        }
        if (targets.size() > 1) {
            IMember chosen = choose(targets, shell);
            if (chosen != null) {
                JavaUI.openInEditor(chosen);
            }
            return;
        }
        String typeName = origin.type().getElementName();
        String classUnderTest = origin.classUnderTest();
        if (classUnderTest != null) {
            MessageDialog.openInformation(shell, TITLE, "No class " + classUnderTest + " found for " + typeName + ".");
            return;
        }
        if (GoToTest.hasJUnit(origin.type()) == false) {
            MessageDialog.openInformation(shell, TITLE, "No test found for " + typeName + ".");
            return;
        }
        boolean create = MessageDialog.openQuestion(shell, TITLE, typeName + " has no test. Create one?");
        if (create) {
            openNewTestWizard(origin.type(), shell);
        }
    }

    private static @Nullable IMember choose(List<IMember> targets, Shell shell) {
        int flags = JavaElementLabelProvider.SHOW_DEFAULT
                    | JavaElementLabelProvider.SHOW_POST_QUALIFIED
                    | JavaElementLabelProvider.SHOW_ROOT;
        JavaElementLabelProvider labels = new JavaElementLabelProvider(flags);
        ElementListSelectionDialog dialog = new ElementListSelectionDialog(shell, labels);
        dialog.setTitle(TITLE);
        dialog.setMessage("Several matches. Choose the one to open:");
        dialog.setElements(targets.toArray());
        dialog.setMultipleSelection(false);
        if (dialog.open() != Window.OK) {
            return null;
        }
        Object chosen = dialog.getFirstResult();
        if (chosen instanceof IMember member) {
            return member;
        }
        return null;
    }

    /// Opens JDT's "New JUnit Test Case" wizard for `classUnderTest`.
    /// JDT fills in the class under test, and picks a source folder marked as test when the project has one.
    private static void openNewTestWizard(IType classUnderTest, Shell shell) throws CoreException {
        IWorkbench workbench = PlatformUI.getWorkbench();
        IWizardDescriptor descriptor = workbench.getNewWizardRegistry().findWizard(NEW_TEST_WIZARD_ID);
        if (descriptor == null) {
            return;
        }
        IWorkbenchWizard wizard = descriptor.createWizard();
        StructuredSelection selection = new StructuredSelection(classUnderTest);
        wizard.init(workbench, selection);
        WizardDialog dialog = new WizardDialog(shell, wizard);
        dialog.open();
    }
}
