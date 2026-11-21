package net.netzgut.eclipse.qol.internal.ui;

import org.eclipse.core.runtime.preferences.AbstractPreferenceInitializer;
import org.jspecify.annotations.NullMarked;

import net.netzgut.eclipse.qol.internal.Activator;

/// Sets the preference defaults, registered in `plugin.xml`.
@NullMarked
public final class PreferenceInitializer extends AbstractPreferenceInitializer {

    @Override
    public void initializeDefaultPreferences() {
        Preferences.setDefaults(Activator.preferences());
    }
}
