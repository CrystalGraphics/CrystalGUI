package com.crystalgui.desktop.manager;

import com.crystalgraphics.serialization.CgCodec;
import com.crystalgraphics.serialization.CgCodecs;
import com.crystalgraphics.storage.config.CgConfigStorage;
import com.crystalgui.core.window.WindowState;
import com.crystalgui.desktop.launcher.LauncherFolders;
import com.crystalgui.desktop.launcher.LauncherPins;
import com.crystalgui.desktop.launcher.LauncherView;
import com.crystalgui.desktop.taskbar.TaskbarPins;
import com.crystalgui.desktop.window.WindowRegistry;
import com.crystalgui.desktop.window.WindowFrame;
import com.crystalgraphics.serialization.format.CgFiles;

import javax.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Set;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The session the window manager records and the desktop puts back: which windows were open, where each one was, which
 * were put away, in what order, which applications were running and what each said of itself.
 *
 * <pre>{@code
 * SessionRecord record = new SessionRecord(manager, storage);
 * record.save("main", waiting, pins, start, folders, apps);       // when the desktop leaves the screen
 * for (SessionRecord.Placement p : record.read("main"))  // when it comes back: applied to windows as they open
 *     pending.put(p.key(), p);
 * for (SessionRecord.App app : record.readApplications("main")) relaunch(app);
 * }</pre>
 *
 * <ul>
 *   <li><b>The intent pair, never the placement.</b> {@code getWantedLeft} is what was asked for; saving the clamped
 *       placement would pull a window further in on every launch.</li>
 *   <li><b>Two orders.</b> The taskbar reads open order, the switcher MRU; neither derives from the other. The pinned
 *       applications' order is the third, the only one the user arranges by hand.</li>
 *   <li><b>A window with no key is not persisted</b>: a record can only name a window by its key.</li>
 *   <li><b>An application's own state</b> is the string it last gave {@code AppContext.saveState}; the record never reads it.</li>
 *   <li><b>An old record is discarded, never migrated</b>: an arrangement invented by a migration is one nobody chose.
 *       The one exception is 2 to 3, UI16's lengths doubled, which is the same arrangement in other units.</li>
 * </ul>
 */
public final class SessionRecord {

    /** Bump on any change that makes an older record mean something different. 3 is UI16's: lengths at a scale of 1. */
    public static final int VERSION = 3;

    private static final String KEY_VERSION = "version";
    private static final String KEY_WINDOWS = "windows";
    private static final String KEY_MRU = "mru";
    private static final String KEY_PINS = "pins";
    private static final String KEY_START = "start";
    private static final String KEY_FOLDERS = "folders";
    private static final String KEY_FOLDER = "folder";
    private static final String KEY_MADE_FOLDERS = "madeFolders";
    private static final String KEY_VIEW = "launcherView";
    private static final String KEY_NAME = "name";
    private static final String KEY_KEY = "key";
    private static final String KEY_LEFT = "left";
    private static final String KEY_TOP = "top";
    private static final String KEY_WIDTH = "width";
    private static final String KEY_HEIGHT = "height";
    private static final String KEY_MAXIMIZED = "maximized";
    private static final String KEY_HIDDEN = "hidden";
    private static final String KEY_APP = "app";
    private static final String KEY_APPS = "apps";
    private static final String KEY_ID = "id";
    private static final String KEY_STATE = "state";

    @Nullable
    private final WindowRegistry registry;
    private final CgConfigStorage storage;

    /** @param manager the window manager whose windows are recorded; null for a record that is only read */
    public SessionRecord(@Nullable WindowManager manager, CgConfigStorage storage) {
        this.registry = manager == null ? null : manager.registry();
        this.storage = storage;
    }

    /**
     * Where a desktop's record lives.
     *
     * <p>Composed the same way {@code WorkbenchSession.fileNameFor} composes its own, and for the same
     * reason: an id may be validated on construction, but building a FILENAME from it is a different
     * question, and anything that could steer a write out of the config directory becomes an underscore.
     * Beside the session record, never in the workspace — a desktop arrangement is private to this
     * machine and must not become part of a project a resource pack could ship.</p>
     */
    public static String fileNameFor(String desktopId) {
        StringBuilder safe = new StringBuilder("desktop.");
        for (char c : desktopId.toCharArray()) {
            safe.append(Character.isLetterOrDigit(c) || c == '.' || c == '-' || c == '_' ? c : '_');
        }
        return safe.append(".json").toString().toLowerCase(Locale.ROOT);
    }

    // ── Saving ──────────────────────────────────────────────────────────────────────────────────

    /**
     * Writes the record.
     *
     * @param waiting placements recorded but not yet claimed by a window: kept, or a window not reopened before the
     *                next save would lose its size for good
     * @param pins    the pinned application ids, in the bar's order
     * @param start   what is pinned in the launcher, or null while the player has not arranged it
     * @param folders the launcher's folders: what the player moved and made, and the view they are in
     * @param apps    the running applications and their state
     */
    public void save(String desktopId, Collection<Placement> waiting, List<String> pins,
                     @Nullable List<LauncherPins.Item> start, LauncherFolders folders, List<App> apps) {
        if (!storage.isWritable()) return;
        storage.write(fileNameFor(desktopId), toJson(waiting, pins, start, folders, apps));
    }

    /** The record as text, without writing it: what a test asserts on. */
    public String toJson(Collection<Placement> waiting, List<String> pins,
                     @Nullable List<LauncherPins.Item> start, LauncherFolders folders, List<App> apps) {
        List<Placement> windows = new ArrayList<>();
        Set<String> open = new HashSet<>();
        for (WindowFrame frame : registry.windows()) {
            if (!isPersistable(frame)) continue;
            windows.add(Placement.of(frame));
            open.add(frame.key());
        }
        for (Placement placement : waiting) {
            if (open.add(placement.key())) windows.add(placement);
        }
        List<String> mru = new ArrayList<>();
        for (WindowFrame frame : registry.mruOrder()) {
            if (isPersistable(frame)) mru.add(frame.key());
        }
        return CgFiles.JSON.toText(Saved.CODEC, new Saved(VERSION, windows, mru, List.copyOf(pins),
                Start.of(start), folders.moved().entrySet().stream().map(e -> new Moved(e.getKey(), e.getValue())).toList(),
                List.copyOf(folders.made()), folders.view().id(), List.copyOf(apps)));
    }

    /** A running application at the time of the record, and the state it last gave to {@code saveState}; empty for none. */
    public record App(String id, String state) {

        static final CgCodec<App> CODEC = CgCodecs.record(
                CgCodecs.fieldOr(KEY_ID, CgCodecs.STRING, App::id, ""),
                CgCodecs.optionalField(KEY_STATE, CgCodecs.STRING, App::state, ""),
                App::new);
    }

    /** What is pinned in the launcher. An empty board the player emptied is not one they never touched. */
    private record Start(boolean arranged, List<Pinned> items) {

        static final Start UNTOUCHED = new Start(false, List.of());

        static final CgCodec<Start> CODEC = CgCodecs.xmap(CgCodecs.listOf(Pinned.CODEC),
                (List<Pinned> items) -> new Start(true, items), Start::items);

        static Start of(@Nullable List<LauncherPins.Item> items) {
            if (items == null) return UNTOUCHED;
            List<Pinned> out = new ArrayList<>();
            for (LauncherPins.Item item : items) {
                out.add(item instanceof LauncherPins.Group group ? new Pinned("", group.name(), group.apps())
                        : new Pinned(item.key(), "", List.of()));
            }
            return new Start(true, out);
        }
    }

    /** One place in the launcher: an application's id, or a group's name and its applications'. */
    private record Pinned(String app, String name, List<String> apps) {

        static final CgCodec<Pinned> CODEC = CgCodecs.record(
                CgCodecs.optionalField(KEY_APP, CgCodecs.STRING, Pinned::app, ""),
                CgCodecs.optionalField(KEY_NAME, CgCodecs.STRING, Pinned::name, ""),
                CgCodecs.optionalField(KEY_APPS, CgCodecs.listOf(CgCodecs.STRING), Pinned::apps, List.of()),
                Pinned::new);
    }

    /** An application the player moved to another folder of the launcher's. */
    private record Moved(String app, String folder) {

        static final CgCodec<Moved> CODEC = CgCodecs.record(
                CgCodecs.fieldOr(KEY_APP, CgCodecs.STRING, Moved::app, ""),
                CgCodecs.fieldOr(KEY_FOLDER, CgCodecs.STRING, Moved::folder, ""),
                Moved::new);
    }

    /** The whole file. */
    private record Saved(int version, List<Placement> windows, List<String> mru, List<String> pins, Start start,
                         List<Moved> folders, List<String> madeFolders, String view, List<App> apps) {

        private static final CgCodec<String> MRU_ENTRY = CgCodecs.record(
                CgCodecs.fieldOr(KEY_KEY, CgCodecs.STRING, (String key) -> key, ""), (String key) -> key);

        static final CgCodec<Saved> CODEC = CgCodecs.record(
                CgCodecs.fieldOr(KEY_VERSION, CgCodecs.INT, Saved::version, -1),
                CgCodecs.fieldOr(KEY_WINDOWS, CgCodecs.listOf(Placement.CODEC), Saved::windows, List.of()),
                CgCodecs.fieldOr(KEY_MRU, CgCodecs.listOf(MRU_ENTRY), Saved::mru, List.of()),
                // A record from before pins were saved reads as none pinned, which is what it meant
                CgCodecs.fieldOr(KEY_PINS, CgCodecs.listOf(CgCodecs.STRING), Saved::pins, List.of()),
                CgCodecs.optionalField(KEY_START, Start.CODEC, Saved::start, Start.UNTOUCHED),
                CgCodecs.optionalField(KEY_FOLDERS, CgCodecs.listOf(Moved.CODEC), Saved::folders, List.of()),
                CgCodecs.optionalField(KEY_MADE_FOLDERS, CgCodecs.listOf(CgCodecs.STRING), Saved::madeFolders, List.of()),
                CgCodecs.optionalField(KEY_VIEW, CgCodecs.STRING, Saved::view, LauncherView.CATEGORY.id()),
                CgCodecs.fieldOr(KEY_APPS, CgCodecs.listOf(App.CODEC), Saved::apps, List.of()),
                Saved::new);

        /** A version 2 record at version 3: written for a scale of 2, so every rect doubles. */
        Saved atScaleOne() {
            List<Placement> doubled = new ArrayList<>(windows.size());
            for (Placement p : windows) {
                doubled.add(new Placement(p.key(), p.left() * 2f, p.top() * 2f, p.width() * 2f, p.height() * 2f,
                        p.maximized(), p.hidden(), p.app()));
            }
            return new Saved(VERSION, doubled, mru, pins, start, folders, madeFolders, view, apps);
        }
    }

    /**
     * Whether this desktop's record is the right home for {@code frame}'s geometry.
     *
     * <h3>A tool window's geometry belongs to the PROJECT, not to the desktop</h3>
     *
     * <p>This record is per <em>host</em> — one file for the whole client, or the whole harness — while a
     * tool window's placement is per <em>project</em>, stored beside its mode in {@code ToolWindowState}
     * because opening a different project must not inherit the last one's arrangement.</p>
     *
     * <p>Both were writing it, which is one fact with two owners and therefore a bug waiting on an
     * ordering: {@code showInFrame} applied the project's bounds and <em>then</em> called
     * {@code openWindow}, so this record was applied second and won. The first windowed tool window to
     * open after launch landed wherever the previous project had left it. Floating ones were unaffected,
     * because {@code attachOwned} never reaches {@code addWindow} at all — so it presented as only some
     * of them being wrong, which reads as a placement bug rather than as a duplicated record.</p>
     */
    public static boolean isPersistable(WindowFrame frame) {
        return frame.key() != null && !frame.key().isEmpty()
                && frame.state() != WindowState.DESTROYED
                && !frame.isToolWindow();
    }

    // ── Restoring ───────────────────────────────────────────────────────────────────────────────

    /**
     * One window's recorded geometry.
     *
     * @param app the application whose main window it was, empty for any other: what a starting window opens at
     *            before the application has named its window's key
     */
    public record Placement(String key, float left, float top, float width, float height,
                            boolean maximized, boolean hidden, String app) {

        static final CgCodec<Placement> CODEC = CgCodecs.record(
                CgCodecs.fieldOr(KEY_KEY, CgCodecs.STRING, Placement::key, ""),
                CgCodecs.fieldOr(KEY_LEFT, CgCodecs.FLOAT, Placement::left, 0f),
                CgCodecs.fieldOr(KEY_TOP, CgCodecs.FLOAT, Placement::top, 0f),
                CgCodecs.fieldOr(KEY_WIDTH, CgCodecs.FLOAT, Placement::width, 0f),
                CgCodecs.fieldOr(KEY_HEIGHT, CgCodecs.FLOAT, Placement::height, 0f),
                CgCodecs.optionalField(KEY_MAXIMIZED, CgCodecs.BOOL, Placement::maximized, false),
                CgCodecs.optionalField(KEY_HIDDEN, CgCodecs.BOOL, Placement::hidden, false),
                CgCodecs.optionalField(KEY_APP, CgCodecs.STRING, Placement::app, ""),
                Placement::new);

        /**
         * {@code frame} as its record.
         *
         * <h4>The geometry is always the UN-maximised one</h4>
         *
         * <p>A maximised window's own box is the work area, which is not worth recording — it is whatever the
         * screen happens to be next launch. What has to survive is the rect it goes BACK to, so that is what
         * the four numbers mean, with the maximised state as a flag beside them. Recording the maximised box
         * as well would be a second set of keys describing something already known, and restoring a maximised
         * window without the rect leaves nothing to restore to.</p>
         *
         * <h4>Position is the INTENT pair; size is the measured box</h4>
         *
         * <p>Deliberately asymmetric. {@code getX()} is the CLAMPED placement, so saving it writes the clamp
         * into the record and every launch pulls the window further in — the frame's own javadoc says as
         * much. Size has no equivalent hazard: nothing stores a wanted size, and a size clamped up to a
         * minimum is idempotent, so asking for it again gives the same answer rather than compounding.</p>
         */
        /** The same geometry, shown rather than minimised: a closed window reopens on screen. */
        public Placement shown() {
            return new Placement(key, left, top, width, height, maximized, false, app);
        }

        public static Placement of(WindowFrame frame) {
            boolean maximized = frame.isMaximized();
            // recordedWidth, never the measured box: a HIDDEN window is detached, so its box is zero -- and
            // a 0x0 rect is refused on the way back in, so the window would simply not come back.
            return new Placement(frame.key(),
                    maximized ? frame.restoreLeft() : frame.getWantedLeft(),
                    maximized ? frame.restoreTop() : frame.getWantedTop(),
                    maximized ? frame.restoreWidth() : frame.recordedWidth(),
                    maximized ? frame.restoreHeight() : frame.recordedHeight(),
                    maximized, frame.state() == WindowState.HIDDEN,
                    frame.isApplicationMain() && frame.application() != null ? frame.application().id() : "");
        }

        /**
         * Whether this describes a window that can actually be put on screen.
         *
         * <p>A 0x0 frame at the origin is a legal encoding and an unusable window, and four floats cannot
         * tell it from "never placed" — the rule W8 already paid for, generalised. A record that fails
         * this is dropped rather than applied, so the window opens at its default instead of at nothing.
         * </p>
         */
        public boolean isUsable() {
            return width > 0f && height > 0f;
        }
    }

    /**
     * What the record says was there, in OPEN order — the reading half, with nothing applied.
     *
     * <p>This class is the RECORD and {@code Desktop} is the policy: reading, applying and writing all
     * belong to the compositor, which is what lets a host supply a storage and an id and nothing else.
     * Separating the two is what makes the record assertable — a test can ask what was written without
     * standing a desktop up to receive it, and the version and zero-rect gates below both live here for
     * the same reason.</p>
     *
     * @return the usable placements, or empty when there is no record this version understands
     */
    public List<Placement> read(String desktopId) {
        Saved saved = saved(desktopId);
        if (saved == null) return List.of();
        List<Placement> out = new ArrayList<>();
        for (Placement placement : saved.windows()) {
            if (!placement.key().isEmpty() && placement.isUsable()) out.add(placement);
        }
        return out;
    }

    /** The keys in most-recently-activated order, first is most recent. Empty when there is no record. */
    public List<String> readMruOrder(String desktopId) {
        Saved saved = saved(desktopId);
        return saved == null ? List.of() : saved.mru();
    }

    /** The applications that were running, in the order they started. Empty when there is no record. */
    public List<App> readApplications(String desktopId) {
        Saved saved = saved(desktopId);
        if (saved == null) return List.of();
        List<App> out = new ArrayList<>();
        for (App app : saved.apps()) if (!app.id().isEmpty()) out.add(app);
        return out;
    }

    /** The pinned application ids, in the bar's order. Empty when there is no record. @see TaskbarPins */
    public List<String> readPins(String desktopId) {
        Saved saved = saved(desktopId);
        return saved == null ? List.of() : saved.pins();
    }

    /** What is pinned in the launcher, or null when the player never arranged it. @see LauncherPins */
    @Nullable
    public List<LauncherPins.Item> readStart(String desktopId) {
        Saved saved = saved(desktopId);
        if (saved == null || !saved.start().arranged()) return null;
        List<LauncherPins.Item> out = new ArrayList<>();
        for (Pinned item : saved.start().items()) {
            if (!item.app().isEmpty()) out.add(new LauncherPins.App(item.app()));
            else if (!item.name().isEmpty()) out.add(new LauncherPins.Group("", item.name(), item.apps()));
        }
        return out;
    }

    /** The applications the player moved to another of the launcher's folders, by id. @see LauncherFolders */
    public Map<String, String> readFolders(String desktopId) {
        Saved saved = saved(desktopId);
        Map<String, String> out = new LinkedHashMap<>();
        if (saved != null) for (Moved each : saved.folders()) out.put(each.app(), each.folder());
        return out;
    }

    /** The launcher's folders the player made, which may be empty. @see LauncherFolders */
    public List<String> readMadeFolders(String desktopId) {
        Saved saved = saved(desktopId);
        return saved == null ? List.of() : saved.madeFolders();
    }

    /** The view the launcher's All apps is in. */
    public LauncherView readLauncherView(String desktopId) {
        Saved saved = saved(desktopId);
        return saved == null ? LauncherView.CATEGORY : LauncherView.of(saved.view());
    }

    /** The record's codecs made and the JSON reader loaded, by a read of an empty record: {@code CgUiStart}'s worker. */
    public static void ahead() {
        CgFiles.JSON.fromText(Saved.CODEC, "{}");
    }

    /** The file, or null when there is none, it will not parse, or it is another version's. */
    @Nullable
    private Saved saved(String desktopId) {
        String raw = storage.read(fileNameFor(desktopId));
        if (raw == null || raw.isEmpty()) return null;
        try {
            Saved saved = CgFiles.JSON.fromText(Saved.CODEC, raw);
            if (saved.version() == 2) return saved.atScaleOne();
            return saved.version() == VERSION ? saved : null;
        } catch (RuntimeException malformed) {
            // A record that will not parse is a record that describes nothing. Discarded rather than
            // reported: there is no user action, and the desktop simply opens at its defaults.
            return null;
        }
    }

}
