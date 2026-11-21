package net.netzgut.eclipse.qol.internal.ui;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import org.eclipse.jface.preference.PreferenceDialog;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.dialogs.PreferencesUtil;
import org.junit.jupiter.api.Test;

import org.jspecify.annotations.NullMarked;

@NullMarked
class QolPreferencePageTest {

    @Test
    void opensUnderJavaEditor() throws Exception {
        // ARRANGE
        Shell shell = PlatformUI.getWorkbench().getActiveWorkbenchWindow().getShell();
        PreferenceDialog dialog = PreferencesUtil.createPreferenceDialogOn(shell, QolPreferencePage.ID, null, null);
        dialog.setBlockOnOpen(false);

        // ACT
        dialog.open();
        JavaEditorFixture.spin(500);
        JavaEditorFixture.screenshot("preference-page");
        Object page = dialog.getSelectedPage();
        dialog.close();

        // ASSERT
        assertInstanceOf(QolPreferencePage.class, page);
    }
}
