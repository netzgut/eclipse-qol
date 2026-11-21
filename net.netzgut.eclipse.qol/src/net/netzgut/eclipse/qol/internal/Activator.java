package net.netzgut.eclipse.qol.internal;

import org.eclipse.jdt.junit.JUnitCore;
import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.jface.util.IPropertyChangeListener;
import org.eclipse.ui.plugin.AbstractUIPlugin;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.osgi.framework.BundleContext;

import net.netzgut.eclipse.qol.internal.ui.MiningRefresher;
import net.netzgut.eclipse.qol.internal.ui.TestRunTracker;

/// Holds the preference store, refreshes the open editors' hints when a preference changes, and tracks JUnit runs.
@NullMarked
public final class Activator extends AbstractUIPlugin {

    public static final String PLUGIN_ID = "net.netzgut.eclipse.qol";

    private static @Nullable Activator instance;

    private final IPropertyChangeListener preferenceListener = event -> MiningRefresher.refreshOpenEditors();

    private final TestRunTracker testRunTracker = new TestRunTracker();

    @Override
    @SuppressWarnings("null") // Eclipse API is unannotated
    public void start(BundleContext context) throws Exception {
        super.start(context);
        instance = this;
        getPreferenceStore().addPropertyChangeListener(this.preferenceListener);
        JUnitCore.addTestRunListener(this.testRunTracker);
    }

    @Override
    @SuppressWarnings("null") // Eclipse API is unannotated
    public void stop(BundleContext context) throws Exception {
        JUnitCore.removeTestRunListener(this.testRunTracker);
        getPreferenceStore().removePropertyChangeListener(this.preferenceListener);
        instance = null;
        super.stop(context);
    }

    /// The plugin's preference store. Fails when the plugin is not started.
    public static IPreferenceStore preferences() {
        Activator activator = instance;
        if (activator == null) {
            throw new IllegalStateException(PLUGIN_ID + " is not started");
        }
        return activator.getPreferenceStore();
    }
}
