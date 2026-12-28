package com.crystalgui.desktop.launcher;

import com.crystalgui.application.ApplicationKind;
import com.crystalgui.core.signal.Signal;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.function.Supplier;

/**
 * What the player pinned to the launcher, in their order: applications, and groups of them. Saved with the desktop's
 * arrangement, apart from the taskbar's pins.
 *
 * <pre>{@code
 * LauncherPins pins = desktop.launcherPins();
 * pins.pin(VfxLab.KIND.id());                              // at the end
 * pins.group(Cues.KIND.id(), VfxLab.KIND.id());             // VFX Lab dropped on Cues: the two become a group, in Cues' place
 * pins.rename("group-1", "Effects");
 * pins.place(VfxLab.KIND.id(), null);                       // back on the board, last. One left is a group no more
 * pins.onDidChange.connect(this::redraw);
 * }</pre>
 *
 * <ul>
 *   <li>An application is in one place at most: pinning or grouping it again moves it.</li>
 *   <li>Until the player changes anything it shows what applications ask for
 *       ({@link ApplicationKind.Builder#pinnedToStart}). After that it is theirs, an empty one too.</li>
 *   <li>An id whose application is not installed is kept and not drawn, so a mod missing for one launch gets its place
 *       back.</li>
 * </ul>
 */
public final class LauncherPins {

    /** One place on the board. */
    public sealed interface Item permits App, Group {

        /** Names it on the board: an application's id, or a group's. */
        String key();
    }

    public record App(String key) implements Item {
    }

    /**
     * @param key  names the group while this desktop runs; not saved, as nothing outside the board refers to one
     * @param apps its applications' ids, in order
     */
    public record Group(String key, String name, List<String> apps) implements Item {

        public Group {
            apps = List.copyOf(apps);
        }

        Group with(List<String> changed) {
            return new Group(key, name, changed);
        }
    }

    public static final String NEW_GROUP_NAME = "New folder";

    /** Something was pinned, moved, grouped or named. */
    public final Signal.Action onDidChange = new Signal.Action();

    private final Supplier<List<Item>> defaults;
    private final List<Item> items = new ArrayList<>();
    private boolean arranged;
    private int groups;

    /** @param defaults what it shows until the player arranges it, asked each time */
    public LauncherPins(Supplier<List<Item>> defaults) {
        this.defaults = defaults;
    }

    /** Every item, in the board's order. */
    public List<Item> items() {
        return arranged ? Collections.unmodifiableList(items) : defaults.get();
    }

    /** Whether the player has changed it, so it is saved. */
    public boolean isArranged() {
        return arranged;
    }

    public boolean isPinned(String app) {
        for (Item item : items()) {
            if (item.key().equals(app) || item instanceof Group group && group.apps().contains(app)) return true;
        }
        return false;
    }

    /** The group {@code app} is in, or null. */
    @Nullable
    public Group groupOf(String app) {
        for (Item item : items()) {
            if (item instanceof Group group && group.apps().contains(app)) return group;
        }
        return null;
    }

    @Nullable
    public Group group(String key) {
        for (Item item : items()) {
            if (item instanceof Group group && group.key().equals(key)) return group;
        }
        return null;
    }

    public List<Group> groups() {
        List<Group> out = new ArrayList<>();
        for (Item item : items()) if (item instanceof Group group) out.add(group);
        return out;
    }

    /** Pins {@code app} at the end; already pinned, nothing changes. */
    public void pin(String app) {
        if (!isPinned(app)) place(app, null);
    }

    /** Takes {@code app} off the board, or out of its group and off it. */
    public void unpin(String app) {
        if (!isPinned(app)) return;
        edit();
        remove(app);
        onDidChange.emit();
    }

    /**
     * Puts an application or a group just before {@code before}, or at the end when that is null: pinned when it was
     * not, taken out of its group when it was in one.
     */
    public void place(String key, @Nullable String before) {
        if (key.equals(before)) return;
        edit();
        int from = indexOf(key);
        Item item = from < 0 ? new App(key) : items.get(from);
        if (from < 0) remove(key);
        else items.remove(from);
        int at = before == null ? -1 : indexOf(before);
        items.add(at < 0 ? items.size() : at, item);
        onDidChange.emit();
    }

    /** Moves {@code app} to just before {@code before} inside the group it is in, or to that group's end. */
    public void placeInGroup(String app, @Nullable String before) {
        Group group = groupOf(app);
        if (group == null || app.equals(before)) return;
        edit();
        List<String> apps = new ArrayList<>(group.apps());
        apps.remove(app);
        int at = before == null ? -1 : apps.indexOf(before);
        apps.add(at < 0 ? apps.size() : at, app);
        items.set(indexOf(group.key()), group.with(apps));
        onDidChange.emit();
    }

    /** Adds {@code app} to {@code target}: a group, or an application it makes a new one with, in that one's place. */
    public void group(String target, String app) {
        if (target.equals(app)) return;
        edit();
        Group holding = groupOf(app);
        if (holding != null && holding.key().equals(target)) return;
        remove(app);
        int at = indexOf(target);
        if (at < 0) return;
        Item item = items.get(at);
        if (item instanceof Group group) {
            List<String> apps = new ArrayList<>(group.apps());
            apps.add(app);
            items.set(at, group.with(apps));
        } else {
            items.set(at, new Group(nextKey(), NEW_GROUP_NAME, List.of(target, app)));
        }
        onDidChange.emit();
    }

    /** Puts {@code app} in a new group of its own, where it was. @return the group's key */
    public String newGroup(String app) {
        edit();
        int at = indexOf(app);
        remove(app);
        Group group = new Group(nextKey(), NEW_GROUP_NAME, List.of(app));
        items.add(at < 0 ? items.size() : at, group);
        onDidChange.emit();
        return group.key();
    }

    /** Adds a group with nothing in it at the end. @return its key */
    public String newGroup() {
        edit();
        Group group = new Group(nextKey(), NEW_GROUP_NAME, List.of());
        items.add(group);
        onDidChange.emit();
        return group.key();
    }

    /** Puts the board in order. What compares equal keeps its order. */
    public void sort(Comparator<Item> by) {
        edit();
        items.sort(by);
        onDidChange.emit();
    }

    /** Names a group; a blank name changes nothing. */
    public void rename(String key, String name) {
        Group group = group(key);
        String trimmed = name.trim();
        if (group == null || trimmed.isEmpty() || trimmed.equals(group.name())) return;
        edit();
        items.set(indexOf(key), new Group(key, trimmed, group.apps()));
        onDidChange.emit();
    }

    /** Puts a group's applications on the board in its place. */
    public void ungroup(String key) {
        Group group = group(key);
        if (group == null) return;
        edit();
        int at = indexOf(key);
        items.remove(at);
        for (String app : group.apps()) items.add(at++, new App(app));
        onDidChange.emit();
    }

    /** Takes a group off the board with everything in it. */
    public void unpinGroup(String key) {
        if (group(key) == null) return;
        edit();
        items.remove(indexOf(key));
        onDidChange.emit();
    }

    /**
     * Replaces everything with a saved arrangement, or with what applications ask for when that is null: what the desktop
     * does when it reads its record.
     */
    public void restore(@Nullable List<Item> saved) {
        items.clear();
        arranged = saved != null;
        if (saved == null) saved = List.of();
        for (Item item : saved) {
            if (item instanceof Group group) items.add(new Group(nextKey(), group.name(), group.apps()));
            else items.add(item);
        }
        onDidChange.emit();
    }

    /** The first change makes what it was showing the player's own. */
    private void edit() {
        if (arranged) return;
        items.addAll(defaults.get());
        arranged = true;
    }

    private String nextKey() {
        String key;
        do key = "group-" + ++groups; while (indexOf(key) >= 0);
        return key;
    }

    private int indexOf(String key) {
        for (int i = 0; i < items.size(); i++) if (items.get(i).key().equals(key)) return i;
        return -1;
    }

    /** Takes an application out of wherever it is. A group it leaves with one application becomes that one. */
    private void remove(String app) {
        int at = indexOf(app);
        if (at >= 0) {
            items.remove(at);
            return;
        }
        for (int i = 0; i < items.size(); i++) {
            if (!(items.get(i) instanceof Group group) || !group.apps().contains(app)) continue;
            List<String> left = new ArrayList<>(group.apps());
            left.remove(app);
            if (left.isEmpty()) items.remove(i);
            else items.set(i, left.size() == 1 ? new App(left.get(0)) : group.with(left));
            return;
        }
    }
}
