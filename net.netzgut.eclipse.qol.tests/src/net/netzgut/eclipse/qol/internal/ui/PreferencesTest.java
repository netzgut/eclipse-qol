package net.netzgut.eclipse.qol.internal.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.eclipse.jface.preference.PreferenceStore;
import org.junit.jupiter.api.Test;

import net.netzgut.eclipse.qol.internal.core.BlockKind;
import net.netzgut.eclipse.qol.internal.core.Settings;

import org.jspecify.annotations.NullMarked;

@NullMarked
class PreferencesTest {

    @Test
    void readsTheSpecDefaultsFromAFreshStore() {
        // ARRANGE
        PreferenceStore store = new PreferenceStore();
        Preferences.setDefaults(store);

        // ACT
        Settings settings = Preferences.read(store);

        // ASSERT
        assertEquals(Settings.DEFAULTS, settings);
    }

    @Test
    void dropsASwitchedOffBlockKind() {
        // ARRANGE
        PreferenceStore store = new PreferenceStore();
        Preferences.setDefaults(store);
        store.setValue(Preferences.blockKind(BlockKind.LAMBDA), false);

        // ACT
        Settings settings = Preferences.read(store);

        // ASSERT
        assertFalse(settings.blockKinds().contains(BlockKind.LAMBDA));
    }
}
