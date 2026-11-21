package net.netzgut.eclipse.qol.internal.ui;

import org.eclipse.debug.core.DebugPlugin;
import org.eclipse.debug.core.ILaunchManager;
import org.eclipse.jdt.core.IJavaElement;
import org.eclipse.jdt.core.JavaCore;
import org.eclipse.jdt.junit.launcher.JUnitLaunchShortcut;
import org.eclipse.jface.viewers.StructuredSelection;
import org.jspecify.annotations.NullMarked;

import net.netzgut.eclipse.qol.internal.core.TestLenses;

/// Launches JUnit tests the way the context menu's Run As > JUnit Test does.
@NullMarked
final class TestLaunches {

    private TestLaunches() {
        // static helpers only
    }

    /// Whether the `coverage` launch mode exists. EclEmma adds it; without EclEmma there is no Coverage action.
    static boolean coverageAvailable() {
        ILaunchManager launchManager = DebugPlugin.getDefault().getLaunchManager();
        return launchManager.getLaunchMode(TestLenses.COVERAGE) != null;
    }

    /// Launches the method or class with the handle identifier `handle` in `mode`.
    /// JDT's shortcut reuses a matching launch configuration or creates one.
    static void launch(String handle, String mode) {
        IJavaElement element = JavaCore.create(handle);
        if (element == null || element.exists() == false) {
            return;
        }
        StructuredSelection selection = new StructuredSelection(element);
        new JUnitLaunchShortcut().launch(selection, mode);
    }
}
