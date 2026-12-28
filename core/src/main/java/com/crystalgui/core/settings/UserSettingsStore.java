package com.crystalgui.core.settings;

import com.crystalgraphics.storage.config.CgConfigStorage;
import com.crystalgui.core.CrystalGuiCore;
import javax.annotation.Nullable;

/**
 * Where {@link UserSettings} live on disk: {@code settings.json} in the desktop's config storage, written by the
 * shell that attached it.
 *
 * <pre>{@code
 * // Once, by the host that owns the installation; the file is read and every later change is written back
 * UserSettingsStore.attach(config);
 * }</pre>
 *
 * <p>Process-wide, like the settings: the first storage attached wins. Easy to get wrong: attaching publishes the
 * file's contents over whatever was set before, so attach before anything writes a setting.</p>
 */
public final class UserSettingsStore {

    public static final String FILE = "settings.json";

    @Nullable
    private static CgConfigStorage storage;

    private UserSettingsStore() {
    }

    /** Reads the file and persists every change from now on. A second call, from another desktop, does nothing. */
    public static synchronized void attach(@Nullable CgConfigStorage target) {
        if (storage != null || target == null) return;
        storage = target;
        SettingsModel loaded = SettingsCodec.fromJson(target.read(FILE));
        UserSettings.update(p -> p.withAll(UserSettings.migrated(loaded.asMap())));
    }

    /**
     * The storage attached, or null: where the player's other data goes, in a file of its own, when a change to it
     * should not republish the settings.
     */
    @Nullable
    public static synchronized CgConfigStorage storage() {
        return storage;
    }

    /** Writes {@code settings} if a storage is attached: called by {@link UserSettings#update} after each change. */
    static void save(UserSettings settings) {
        CgConfigStorage target = storage;
        if (target == null || !target.isWritable()) return;
        SettingsModel model = new SettingsModel();
        model.replaceAll(settings.asMap());
        try {
            target.write(FILE, SettingsCodec.toJson(model));
        } catch (RuntimeException unwritable) {
            CrystalGuiCore.LOGGER.warn("[cgui] settings were not saved: {}", unwritable.getMessage());
        }
    }

    /** Detaches the storage. For tests, which share one process. */
    public static synchronized void detachForTesting() {
        storage = null;
    }
}
