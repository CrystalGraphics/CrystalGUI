package com.crystalgui.desktop.launcher;

import com.crystalgui.application.ApplicationKind;
import com.crystalgui.core.signal.Signal;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Which folder of the launcher's <em>All apps</em> each application is in: the one it names
 * ({@link ApplicationKind.Builder#startFolder}), until the player moves it.
 *
 * <pre>{@code
 * LauncherFolders folders = desktop.launcherFolders();
 * folders.move(SPELLS, "Magic");                 // makes the folder when it is the first there
 * folders.rename("Magic", "Wizardry");           // everything the player moved to it follows
 * folders.putBack(SPELLS.id());                  // where it said it belongs
 * }</pre>
 *
 * <ul>
 *   <li>An application is always in exactly one, and a folder is there for as long as something is in it.</li>
 *   <li>An id whose application is not installed is kept, so a mod missing for one launch is where it was.</li>
 * </ul>
 */
public final class LauncherFolders {

    /** An application moved, or a folder was renamed. */
    public final Signal.Action onDidChange = new Signal.Action();

    private final Map<String, String> moved = new LinkedHashMap<>();

    public String folderOf(ApplicationKind kind) {
        return moved.getOrDefault(kind.id(), kind.startFolder());
    }

    /** Whether the player put it where it is. */
    public boolean isMoved(ApplicationKind kind) {
        return moved.containsKey(kind.id());
    }

    /** Every application the player moved, by id, and the folder it is in. What is saved. */
    public Map<String, String> moved() {
        return Collections.unmodifiableMap(moved);
    }

    /** Does nothing for a blank name. */
    public void move(ApplicationKind kind, String folder) {
        String name = folder.trim();
        if (name.isEmpty() || name.equals(folderOf(kind))) return;
        if (name.equals(kind.startFolder())) moved.remove(kind.id());
        else moved.put(kind.id(), name);
        onDidChange.emit();
    }

    public void putBack(String id) {
        if (moved.remove(id) != null) onDidChange.emit();
    }

    /** Renames what the player moved there with it. Given another folder's name, the two become one. */
    public void rename(String folder, String to) {
        String name = to.trim();
        if (name.isEmpty() || name.equals(folder) || !moved.containsValue(folder)) return;
        moved.replaceAll((id, in) -> in.equals(folder) ? name : in);
        onDidChange.emit();
    }

    /** Replaces everything with what was saved. */
    public void restore(Map<String, String> saved) {
        moved.clear();
        saved.forEach((id, folder) -> {
            if (!id.isEmpty() && !folder.isEmpty()) moved.put(id, folder);
        });
        onDidChange.emit();
    }
}
