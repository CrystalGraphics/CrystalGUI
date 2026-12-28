package com.crystalgui.desktop.launcher;

import com.crystalgui.application.ApplicationKind;
import com.crystalgui.core.signal.Signal;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * How the player arranged the launcher's <em>All apps</em>: the {@link LauncherView} it is in, and which folder each
 * application is in, the one it names ({@link ApplicationKind.Builder#startFolder}) until it is moved. Players see these
 * folders as categories, and only the pinned ones as folders.
 *
 * <pre>{@code
 * LauncherFolders folders = desktop.launcherFolders();
 * folders.make("Magic");                         // empty, and there until it is deleted
 * folders.move(SPELLS, "Magic");
 * folders.rename("Magic", "Wizardry");           // everything the player moved to it follows
 * folders.delete("Wizardry");                    // and everything goes back where it said it belongs
 * folders.putBack(SPELLS.id());
 * folders.show(LauncherView.LIST);               // no folders at all, from A to Z
 * }</pre>
 *
 * <ul>
 *   <li>An application is always in exactly one. A folder nobody made is there for as long as something is in it.</li>
 *   <li>An id whose application is not installed is kept, so a mod missing for one launch is where it was.</li>
 * </ul>
 */
public final class LauncherFolders {

    /** An application moved, or a folder was made, renamed or deleted, or the view is another. */
    public final Signal.Action onDidChange = new Signal.Action();

    private final Map<String, String> moved = new LinkedHashMap<>();
    private final Set<String> made = new LinkedHashSet<>();
    private LauncherView view = LauncherView.CATEGORY;

    public LauncherView view() {
        return view;
    }

    public void show(LauncherView next) {
        if (view == next) return;
        view = next;
        onDidChange.emit();
    }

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

    /** The folders the player made, which stay when they are empty. */
    public Set<String> made() {
        return Collections.unmodifiableSet(made);
    }

    /** Makes a folder with nothing in it. Does nothing for a blank name, or one it has. */
    public void make(String folder) {
        String name = folder.trim();
        if (!name.isEmpty() && made.add(name)) onDidChange.emit();
    }

    /** Takes a folder the player made away. What they moved there goes back to where it belongs. */
    public void delete(String folder) {
        if (made.remove(folder) | moved.values().removeIf(folder::equals)) onDidChange.emit();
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

    /** Puts every application back where it belongs. The folders the player made stay. */
    public void putAllBack() {
        if (moved.isEmpty()) return;
        moved.clear();
        onDidChange.emit();
    }

    /** Renames what the player moved there with it. Given another folder's name, the two become one. */
    public void rename(String folder, String to) {
        String name = to.trim();
        if (name.isEmpty() || name.equals(folder) || !made.contains(folder) && !moved.containsValue(folder)) return;
        if (made.remove(folder)) made.add(name);
        moved.replaceAll((id, in) -> in.equals(folder) ? name : in);
        onDidChange.emit();
    }

    /** Replaces everything with what was saved. */
    public void restore(Map<String, String> saved, Collection<String> folders, LauncherView shown) {
        view = shown;
        moved.clear();
        made.clear();
        for (String folder : folders) if (!folder.isBlank()) made.add(folder);
        saved.forEach((id, folder) -> {
            if (!id.isEmpty() && !folder.isEmpty()) moved.put(id, folder);
        });
        onDidChange.emit();
    }
}
