package com.crystalgui.desktop.launcher;

import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.ApplicationRegistry;
import com.crystalgui.core.command.Commands;
import com.crystalgui.core.command.MenuId;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.desktop.DesktopCommands;
import com.crystalgui.desktop.DesktopKinds;
import com.crystalgui.desktop.window.WindowFrame;
import com.crystalgui.style.StyleGroup;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.input.FocusPolicy;
import com.crystalgui.ui.service.AnchoredPlacement;
import com.crystalgui.ui.service.Input;
import com.crystalgui.widget.composite.SearchField;
import com.crystalgui.widget.overlay.ContextMenu;
import com.crystalgui.widget.overlay.Dropdown;
import com.crystalgui.widget.overlay.Popover;
import com.crystalgui.widget.scroll.ScrollerView;
import com.crystalgui.widget.text.UIText;
import org.joml.Vector2f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * What Start opens: the applications the player pinned, in groups if they like, every application there is, in the
 * folders they name ({@link ApplicationKind.Builder#startFolder}) or from A to Z, and a search over them all.
 *
 * <pre>{@code
 * Launcher launcher = new Launcher();
 * launcher.refill();
 * launcher.showFor(startButton);
 * launcher.search("fps");                     // as if it had been typed
 * }</pre>
 *
 * <ul>
 *   <li><b>It names no application</b>: everything here is an {@link ApplicationKind} from the desktop's registry, so a
 *       mod's appears with nothing added here.</li>
 *   <li><b>The search box always has the keyboard.</b> Letters search, the arrows move a highlight over what is shown, and
 *       Enter opens it, or the best match when nothing is highlighted.</li>
 *   <li>One application running already is brought back, as {@link ApplicationRegistry} does for any launch.</li>
 *   <li>What is pinned is {@link LauncherPins}'. Dragging is {@link LauncherDrag}'s.</li>
 * </ul>
 */
public class Launcher extends Popover {

    public static final Name NAME = DesktopKinds.LAUNCHER;

    public static final String PAGE_CLASS = "launcher-page";
    public static final String HEADING_CLASS = "launcher-heading";
    public static final String PINNED_CLASS = "launcher-pinned";
    public static final String HINT_CLASS = "launcher-hint";
    public static final String APPS_CLASS = "launcher-apps";
    public static final String EMPTY_CLASS = "launcher-empty";
    public static final String FOLDERS_CLASS = "launcher-folders";
    public static final String ALL_HEAD_CLASS = "launcher-all-head";
    public static final String VIEW_CLASS = "launcher-view";
    /** Every application from A to Z: a {@link #LETTER_CLASS} over the ones that start with it, for each. */
    public static final String LETTERS_CLASS = "launcher-letters";
    public static final String LETTER_CLASS = "launcher-letter";
    /** One application in what a search finds. */
    public static final String ROW_CLASS = LauncherTile.ROW_CLASS;
    /** One on the board. */
    public static final String TILE_CLASS = LauncherTile.TILE_CLASS;

    /** While there is a query: the board is away and the list is what it finds. */
    public static final String SEARCHING_STATE = "searching";
    public static final String GROUP_OPEN_STATE = "group-open";

    /** A tile's width, and how far down it its icon's middle is: launcher.css has both. A dragged row is held there. */
    static final float TILE_WIDTH = 108f, TILE_ICON_MIDDLE = 40f;

    private final SearchField search = new SearchField();
    private final ScrollerView page = new ScrollerView();
    private final UIElement pinned = new UIElement();
    private final UIText hint = new UIText("Nothing is pinned. Drag an app here, or right-click it.");
    private final UIText allHeading = new UIText("All apps");
    private final UIElement folders = new UIElement();
    private final Dropdown viewChoice = new Dropdown();
    private final UIElement letters = new UIElement();
    /** What a search finds. */
    private final UIElement apps = new UIElement();
    private final UIText empty = new UIText("");
    private final LauncherBoard board = new LauncherBoard(true, this::wire);
    private final LauncherGroupPanel groupPanel = new LauncherGroupPanel(this, this::wire);
    private final LauncherDrag drag;

    /** In the order they are drawn, by name. */
    private final Map<String, LauncherFolder> folderList = new LinkedHashMap<>();
    private final Map<String, LauncherTile> rows = new HashMap<>();
    /** What is from A to Z, by application, in the order it is drawn. Made again for the other of the two views. */
    private final Map<String, LauncherTile> lettered = new LinkedHashMap<>();
    /** The view {@link #fillAll} last showed. */
    private LauncherView view = LauncherView.CATEGORY;
    private final List<ApplicationKind> shown = new ArrayList<>();
    @Nullable
    private LauncherTile current;
    /** How many applications ran when last looked, to tell one starting from the list merely changing. */
    private int running;

    /** How far above Start it opens: the sheet's {@code --launcher-offset}. */
    @Override
    public float getOffset() {
        String offset = variable("--launcher-offset");
        return offset == null ? super.getOffset() : Float.parseFloat(offset.replace("px", "").trim());
    }

    /**
     * The desktop's work area, so the taskbar paints over it and it slides out from behind the bar. A full-screen
     * window covers that area, so over one it opens in the top layer.
     */
    @Override
    @Nullable
    protected UIElement host() {
        UIDocument document = document();
        for (UIElement each : document.promotedNodes()) {
            if (each instanceof WindowFrame window && window.isFullscreen()) return null;
        }
        return document.workArea();
    }

    public Launcher() {
        super(NAME);
        LauncherCommands.register();
        // Over its button, opening off the bar and centred on Start, as Windows 11's. Naming the side saves relying on the
        // flip; the clamp keeps it on screen at an edge.
        setPreferredSide(AnchoredPlacement.Side.TOP, 12f);
        setCrossAlign(AnchoredPlacement.CrossAlign.CENTER);
        fitsRoom(true);

        search.setPlaceholder("Search apps");
        // A drag or an open group's name takes the keyboard for a moment
        search.field().setPlaceholderShownUnfocused(true);
        search.onQueryChanged.connect(this::refilter);
        search.field().onSubmit.connect(query -> openCurrent());
        search.field().claimKeys((key, typed, modifiers) -> modifiers == 0 && moves(key));
        search.field().onKeyDown.connect(event -> {
            if (!moves(event.getKeyCode()) || !moveCurrent(event.getKeyCode())) return;
            event.stopPropagation();
            event.preventDefault();
        });
        append(search);

        page.addClass(PAGE_CLASS);
        pinned.addClass(PINNED_CLASS);
        pinned.append(heading(new UIText("Pinned")));
        pinned.append(board);
        hint.addClass(HINT_CLASS);
        pinned.append(hint);
        page.append(pinned);
        UIElement allHead = new UIElement();
        allHead.addClass(ALL_HEAD_CLASS);
        allHead.append(heading(allHeading));
        viewChoice.addClass(VIEW_CLASS);
        // As a tile: a press leaves the keyboard searching, and Tab still comes here
        viewChoice.setFocusPolicy(FocusPolicy.FOCUSABLE);
        viewChoice.getMenu().setPreferredSide(AnchoredPlacement.Side.BOTTOM, 4f);
        viewChoice.getMenu().setCrossAlign(AnchoredPlacement.CrossAlign.CENTER);
        for (LauncherView each : LauncherView.values()) viewChoice.addOption(each.label());
        viewChoice.select(view.ordinal());
        viewChoice.attachSelectionListener(chosen -> folders().show(LauncherView.values()[chosen]));
        allHead.append(viewChoice);
        page.append(allHead);
        folders.addClass(FOLDERS_CLASS);
        page.append(folders);
        letters.addClass(LETTERS_CLASS);
        letters.setDisplayed(false);
        page.append(letters);
        apps.addClass(APPS_CLASS);
        page.append(apps);
        empty.addClass(EMPTY_CLASS);
        page.append(empty);
        append(page);
        ContextMenu.attach(page, Commands.process(), pressed -> hasState(SEARCHING_STATE) ? null
                : ContextMenu.of(pinned.contains(pressed) ? MenuId.LAUNCHER_PINNED : MenuId.LAUNCHER_APPS));

        append(groupPanel);
        groupPanel.onClosed.connect(() -> setState(GROUP_OPEN_STATE, false));
        drag = new LauncherDrag(this);
        onClosed.connect(drag::cancel);

        // Closed, it holds no application: opening it refills it, so a desktop costs no icon until then
        whileConnected(() -> {
            Desktop desktop = desktop();
            return desktop == null ? Connection.DISCONNECTED : desktop.launcherPins().onDidChange.connect(() -> {
                if (isOpen()) refreshBoards();
            });
        });
        whileConnected(() -> {
            Desktop desktop = desktop();
            return desktop == null ? Connection.DISCONNECTED : desktop.launcherFolders().onDidChange.connect(() -> {
                if (!isOpen()) return;
                if (!hasState(SEARCHING_STATE)) fillAll();
                if (groupPanel.isOpen() && groupPanel.isFolder()) groupPanel.refresh();
            });
        });
        // An application starting closes it, however it was asked for: its menu's Open passes through nothing here
        whileConnected(() -> {
            Desktop desktop = desktop();
            if (desktop == null) return Connection.DISCONNECTED;
            running = desktop.applications().running().size();
            return desktop.applications().onDidChange.connect(() -> {
                int now = desktop.applications().running().size();
                boolean started = now > running;
                running = now;
                if (started && isOpen()) hide();
            });
        });
    }

    private static UIText heading(UIText text) {
        text.addClass(HEADING_CLASS);
        return text;
    }

    public SearchField searchField() {
        return search;
    }

    /** What there is right now: every application, or what the query finds, best first. */
    public List<ApplicationKind> shown() {
        return Collections.unmodifiableList(shown);
    }

    /** What one of {@link #shown} is drawn as under the board: its icon in a folder, or its place from A to Z or in what a
     * search found. Null for one that is among the rest of a folder. */
    @Nullable
    public UIElement rowOf(ApplicationKind kind) {
        if (!shown.contains(kind)) return null;
        if (hasState(SEARCHING_STATE)) return rows.get(kind.id());
        if (view != LauncherView.CATEGORY) return lettered.get(kind.id());
        for (LauncherFolder folder : folderList.values()) {
            for (LauncherTile tile : folder.tiles()) if (tile.kind() == kind) return tile;
        }
        return null;
    }

    /** The place in the folder {@code name} that holds the rest of it, and opens it. Null when all of it is shown. */
    @Nullable
    public UIElement folder(String name) {
        LauncherFolder folder = folderList.get(name);
        if (folder != null) for (LauncherTile tile : folder.tiles()) if (tile.isFolder()) return tile;
        return null;
    }

    /** The board's tile for an application's id or a group's key, or null. */
    @Nullable
    public UIElement tileOf(String key) {
        return board.tile(key);
    }

    /** Clears the query and rereads the registry: what whoever opens it calls first, as an application may have come since. */
    public void refill() {
        groupPanel.hide();
        search("");
        page.setScroll(0f, 0f);
        refreshBoards();
    }

    /**
     * Sets the query and applies it. {@code searchField().setText} is silent on purpose: a {@link SearchField} tells its
     * listeners about a player's edit, not a program's.
     */
    public void search(String query) {
        search.setText(query == null ? "" : query);
        refilter();
    }

    /** Opens the group {@code key}, with its name selected when {@code naming}. */
    public void openGroup(String key, boolean naming) {
        LauncherTile tile = board.tile(key);
        if (tile != null && tile.group() != null) openGroup(tile, naming);
    }

    private void openGroup(LauncherTile tile, boolean naming) {
        setCurrent(null);
        groupPanel.open(tile, naming);
        setState(GROUP_OPEN_STATE, groupPanel.isOpen());
    }

    /**
     * Opens the folder {@code name} of All apps, with its name selected when {@code naming} and the player made it. Ends a
     * search, which has no folders. Does nothing while they are from A to Z.
     */
    public void openFolder(String name, boolean naming) {
        if (hasState(SEARCHING_STATE)) search("");
        if (view != LauncherView.CATEGORY || !folderList.containsKey(name)) return;
        setCurrent(null);
        groupPanel.openFolder(name, naming);
        setState(GROUP_OPEN_STATE, groupPanel.isOpen());
    }

    // ── What its parts ask ──────────────────────────────────────────────────────────────────────────

    LauncherBoard board() {
        return board;
    }

    LauncherGroupPanel groupPanel() {
        return groupPanel;
    }

    /** What scrolls, which an open group keeps inside, clear of the search box. */
    ScrollerView page() {
        return page;
    }

    /** Where a drop goes on the board: its heading, the space round it and the hint too. */
    UIElement pinnedArea() {
        return pinned;
    }

    LauncherPins pins() {
        return desktop().launcherPins();
    }

    LauncherFolders folders() {
        return desktop().launcherFolders();
    }

    /** The folders there are, in the order they are drawn. */
    List<String> folderNames() {
        return new ArrayList<>(folderList.keySet());
    }

    /** Whether the player made it: no application says it belongs there. */
    boolean isOwn(String folder) {
        for (ApplicationKind kind : applications().listed()) if (kind.startFolder().equals(folder)) return false;
        return true;
    }

    /** The ids of the folder's applications, by name. Empty for none. */
    List<String> appsIn(String folder) {
        List<ApplicationKind> out = new ArrayList<>();
        for (ApplicationKind kind : applications().listed()) if (folders().folderOf(kind).equals(folder)) out.add(kind);
        out.sort(BY_NAME);
        return out.stream().map(ApplicationKind::id).toList();
    }

    @Nullable
    LauncherFolder folderNamed(String name) {
        return folderList.get(name);
    }

    /** The folder of All apps at a point on the surface, or null. */
    @Nullable
    LauncherFolder folderAt(float surfaceX, float surfaceY) {
        if (hasState(SEARCHING_STATE) || view != LauncherView.CATEGORY || !page.containsSurfacePoint(surfaceX, surfaceY)) return null;
        for (LauncherFolder folder : folderList.values()) if (folder.containsSurfacePoint(surfaceX, surfaceY)) return folder;
        return null;
    }

    /** Whether a tile is All apps' own: from A to Z, or in one of its folders, open or not. */
    boolean isInAllApps(LauncherTile tile) {
        return folders.contains(tile) || letters.contains(tile) || groupPanel.isFolder() && groupPanel.contains(tile);
    }

    ApplicationRegistry applications() {
        return desktop().applications();
    }

    List<ApplicationKind> installed(LauncherPins.Group group) {
        List<ApplicationKind> out = new ArrayList<>();
        for (String id : group.apps()) if (applications().byId(id) != null) out.add(applications().byId(id));
        return out;
    }

    void refreshBoards() {
        if (desktop() == null) return;
        board.show(pins().items(), applications());
        hint.setDisplayed(board.tiles().isEmpty());
        if (groupPanel.isOpen()) groupPanel.refresh();
    }

    /** Typing searches, from the first frame it is laid out: until then its opening transition hides it from focus. */
    @Override
    protected void onOpened() {
        boolean[] taken = {false};
        document().scheduler().afterLayout(this, (delta, self) -> {
            if (!isOpen()) {
                self.disconnect();
            } else if (box() != null) {
                // Whoever has it, as a press on Start gives it to Start
                if (taken[0]) keepKeyboard();
                else focusSearch();
                taken[0] = true;
            }
        });
    }

    /** A press, a menu that closed or a drag leaves the keyboard nowhere, or on something here that nobody tabbed to. */
    private void keepKeyboard() {
        UIElement focused = document().focus().focused();
        boolean ours = focused == page || focused == viewChoice || focused instanceof LauncherTile && contains(focused);
        if (focused == null || ours && !focused.isFocusVisible()) focusSearch();
    }

    void focusSearch() {
        UIDocument document = document();
        if (isOpen() && document != null) document.focus().requestPointerFocus(search.field());
    }

    @Nullable
    Desktop desktop() {
        return document() == null ? null : Desktop.ifPresent(document());
    }

    // ── Search ──────────────────────────────────────────────────────────────────────────────────────

    private void refilter() {
        Desktop desktop = desktop();
        String query = search.getText().trim().toLowerCase(Locale.ROOT);
        boolean searching = !query.isEmpty();
        groupPanel.hide();
        holdHeight(searching);
        setState(SEARCHING_STATE, searching);
        shown.clear();
        if (desktop != null) {
            for (ApplicationKind kind : desktop.applications().listed()) if (rank(kind, query) < NO_MATCH) shown.add(kind);
            shown.sort(Comparator.comparingInt((ApplicationKind kind) -> rank(kind, query))
                    .thenComparing(BY_NAME));
        }
        for (UIElement row : new ArrayList<>(apps.children())) {
            if (!searching || !shown.contains(((LauncherTile) row).kind())) row.removeSelf();
        }
        if (!searching) fillAll();
        for (int i = 0; searching && i < shown.size(); i++) {
            LauncherTile row = rows.computeIfAbsent(shown.get(i).id(), id -> {
                LauncherTile made = new LauncherTile(ROW_CLASS);
                wire(made);
                return made;
            });
            row.show(shown.get(i), !desktop.applications().running(shown.get(i)).isEmpty());
            if (i >= apps.children().size() || apps.children().get(i) != row) row.moveTo(apps, i);
        }
        boolean nothing = shown.isEmpty();
        // Two different empties: nothing installed is a broken classpath, and no match is a typo
        empty.setText(!nothing ? "" : searching ? "No app matches \u201C" + search.getText().trim() + "\u201D."
                : "No applications installed.");
        empty.setDisplayed(nothing);
        search.setNotFound(nothing && searching);
        page.setScroll(0f, 0f);
        // What Enter opens is always the one that looks chosen
        setCurrent(searching && !nothing ? rows.get(shown.get(0).id()) : null);
    }

    /** CrystalGUI's folders, in this order. After them come the ones applications name, by name, and then {@link #LAST_FOLDERS}. */
    private static final List<String> FIRST_FOLDERS = List.of("Create", "Tools", "Game"), LAST_FOLDERS = List.of("Examples", "Other");

    private void fillAll() {
        LauncherView now = folders().view();
        boolean switched = now != view;
        view = now;
        viewChoice.select(now.ordinal());
        boolean inFolders = now == LauncherView.CATEGORY;
        folders.setDisplayed(inFolders);
        letters.setDisplayed(!inFolders);
        if (switched) {
            groupPanel.hide();
            setCurrent(null);
            lettered.clear();
        }
        if (inFolders) fillFolders();
        else fillLetters();
        if (switched && box() != null && page.box() != null) glideToNewHeight(inFolders ? folders : letters);
    }

    /** The folders are far shorter than a list: the launcher grows to what it holds now, and that comes in with it. */
    private void glideToNewHeight(UIElement filled) {
        page.animate(Arrays.asList(Keyframe.at(0).set("height", page.box().height() + "px"),
                Keyframe.at(1).set("height", "calc-size(auto, size)")), EffectTiming.of(this, "--motion-move", "300ms ease-out"));
        filled.animate(Arrays.asList(Keyframe.at(0).set("opacity", "0").set("translate", "0 8px"),
                Keyframe.at(1).set("opacity", "1").set("translate", "0 0")), EffectTiming.of(this, "--motion-fade", "250ms ease-out"));
    }

    /** What an application is under from A to Z. Everything that isn't a letter comes first, together. */
    private static String letterOf(ApplicationKind kind) {
        String name = kind.displayName().trim();
        return name.isEmpty() || !Character.isLetter(name.charAt(0)) ? "#" : name.substring(0, 1).toUpperCase(Locale.ROOT);
    }

    private void fillLetters() {
        Map<String, LauncherTile> before = new HashMap<>(lettered);
        Map<String, UIElement> places = new TreeMap<>();
        lettered.clear();
        List<ApplicationKind> byName = new ArrayList<>(shown);
        byName.sort(BY_NAME);
        boolean grid = view == LauncherView.GRID;
        for (ApplicationKind kind : byName) {
            LauncherTile tile = before.get(kind.id());
            if (tile == null) {
                tile = new LauncherTile(grid ? TILE_CLASS : ROW_CLASS);
                wire(tile);
            } else tile.removeSelf();
            tile.show(kind, !applications().running(kind).isEmpty());
            places.computeIfAbsent(letterOf(kind), letter -> {
                UIElement place = new UIElement();
                if (grid) place.addClass(LauncherBoard.CLASS);
                return place;
            }).append(tile);
        }
        letters.removeAll();
        places.forEach((letter, place) -> {
            UIText head = new UIText(letter);
            head.addClass(LETTER_CLASS);
            letters.append(head);
            letters.append(place);
            for (UIElement tile : place.children()) lettered.put(((LauncherTile) tile).key(), (LauncherTile) tile);
        });
    }

    private void fillFolders() {
        Map<String, List<ApplicationKind>> named = new TreeMap<>(Comparator.comparingInt((String name) -> FIRST_FOLDERS.contains(name)
                ? FIRST_FOLDERS.indexOf(name) - FIRST_FOLDERS.size() : 1 + LAST_FOLDERS.indexOf(name))
                .thenComparing(String.CASE_INSENSITIVE_ORDER));
        for (ApplicationKind kind : shown) named.computeIfAbsent(folders().folderOf(kind), name -> new ArrayList<>()).add(kind);
        for (String made : folders().made()) named.computeIfAbsent(made, name -> new ArrayList<>());
        Map<String, LauncherFolder> before = new HashMap<>(folderList);
        folderList.clear();
        boolean seen = folders.box() != null && !before.isEmpty();
        int at = 0;
        for (Map.Entry<String, List<ApplicationKind>> each : named.entrySet()) {
            LauncherFolder folder = before.remove(each.getKey());
            if (folder == null) {
                folder = new LauncherFolder(this::wire, name -> openFolder(name, false));
                if (seen) LauncherBoard.arrive(folder);
            }
            folder.show(each.getKey(), each.getValue(), applications());
            folderList.put(each.getKey(), folder);
            if (at >= folders.children().size() || folders.children().get(at) != folder) folder.moveTo(folders, at);
            at++;
        }
        for (LauncherFolder gone : before.values()) gone.removeSelf();
    }

    private static final Comparator<ApplicationKind> BY_NAME =
            Comparator.comparing(ApplicationKind::displayName, String.CASE_INSENSITIVE_ORDER);

    /** Keeps its height while it searches: it hangs from its foot, so a shorter list would move the box being typed in. */
    private void holdHeight(boolean hold) {
        if (hold == hasState(SEARCHING_STATE)) return;
        Box box = box();
        if (hold && box != null) StyleGroup.inlinePipeline(getStyle().getLayoutGroup(), l -> l.height(box.height()));
        else StyleGroup.inlinePipeline(getStyle().getLayoutGroup(), l -> l.heightAuto());
    }

    /**
     * How well {@code kind} answers {@code query}, lowest best: its name, its keywords, then its id. Anywhere in the name,
     * as "profiler" has to find "Frame Profiler".
     */
    private static int rank(ApplicationKind kind, String query) {
        if (query.isEmpty()) return 0;
        String name = kind.displayName().toLowerCase(Locale.ROOT);
        if (name.startsWith(query)) return 0;
        if (name.contains(" " + query)) return 1;
        if (name.contains(query)) return 2;
        for (String keyword : kind.keywordList()) {
            if (keyword.toLowerCase(Locale.ROOT).contains(query)) return 3;
        }
        return kind.id().toLowerCase(Locale.ROOT).contains(query) ? 4 : NO_MATCH;
    }

    private static final int NO_MATCH = 5;

    // ── A tile's click, menu and drag ───────────────────────────────────────────────────────────────

    private void wire(LauncherTile tile) {
        // Bubbling: the press lands on the slot what it holds is shown in
        tile.onMouseDown.connect(event -> {
            if (event.getButtonId() != CgMouseCodes.LEFT_BUTTON || event.getDetail() == Input.KEYBOARD_DETAIL) return;
            drag.press(tile, event.getPosition().x(), event.getPosition().y());
        });
        tile.attachListener(() -> {
            // The release that ended a drag is not a click
            if (!drag.swallowClick()) open(tile);
        });
        ContextMenu.attach(tile, Commands.process(),
                pressed -> ContextMenu.of(tile.group() == null ? MenuId.APPLICATION : MenuId.LAUNCHER_GROUP));
    }

    private void open(LauncherTile tile) {
        if (tile.group() != null) {
            if (tile.isFolder()) openFolder(tile.group().name(), false);
            else openGroup(tile, false);
            return;
        }
        Desktop desktop = desktop();
        if (desktop == null || tile.kind() == null) return;
        // First, or it is still over the window it opens
        hide();
        DesktopCommands.open(desktop, tile.kind());
    }

    // ── The keyboard ────────────────────────────────────────────────────────────────────────────────

    private void openCurrent() {
        if (current != null) open(current);
    }

    private void setCurrent(@Nullable LauncherTile tile) {
        if (current == tile) return;
        if (current != null) current.setState(LauncherTile.CURRENT_STATE, false);
        current = tile;
        for (LauncherFolder folder : folderList.values()) folder.highlight(tile);
        if (tile == null) return;
        tile.setState(LauncherTile.CURRENT_STATE, true);
        if (tile.box() != null) tile.box().scrollIntoView();
    }

    /** Left and Right are the text's once there is some. */
    private boolean moves(int key) {
        return key == CgKeyCodes.KEY_DOWN || key == CgKeyCodes.KEY_UP
                || (key == CgKeyCodes.KEY_LEFT || key == CgKeyCodes.KEY_RIGHT) && search.getText().isEmpty();
    }

    /** Highlights the nearest tile that way. @return whether it moved, or took the highlight off at the top */
    private boolean moveCurrent(int key) {
        List<LauncherTile> all = new ArrayList<>();
        if (groupPanel.isOpen()) all.addAll(groupPanel.board().tiles());
        else {
            if (!hasState(SEARCHING_STATE)) {
                all.addAll(board.tiles());
                if (view != LauncherView.CATEGORY) all.addAll(lettered.values());
                else for (LauncherFolder folder : folderList.values()) all.addAll(folder.tiles());
            }
            for (UIElement row : apps.children()) all.add((LauncherTile) row);
        }
        Box space = document() == null ? null : document().box();
        if (all.isEmpty() || space == null) return false;
        if (current == null || current.box() == null || !all.contains(current)) {
            setCurrent(key == CgKeyCodes.KEY_UP ? all.get(all.size() - 1) : all.get(0));
            return true;
        }
        Vector2f from = new Vector2f(Box.centreIn(current.box(), space));
        LauncherTile best = null;
        float nearest = Float.MAX_VALUE;
        for (LauncherTile tile : all) {
            if (tile == current || tile.box() == null) continue;
            Vector2f to = Box.centreIn(tile.box(), space);
            float dx = to.x - from.x, dy = to.y - from.y;
            float along = switch (key) {
                case CgKeyCodes.KEY_DOWN -> dy;
                case CgKeyCodes.KEY_UP -> -dy;
                case CgKeyCodes.KEY_RIGHT -> dx;
                default -> -dx;
            };
            boolean vertical = key == CgKeyCodes.KEY_DOWN || key == CgKeyCodes.KEY_UP;
            float across = Math.abs(vertical ? dx : dy);
            if (along < 4f || !vertical && across > 8f) continue;
            // The next line first, then the closest on it
            float distance = vertical ? along * 4f + across : along;
            if (distance < nearest) {
                nearest = distance;
                best = tile;
            }
        }
        if (best != null) setCurrent(best);
        else if (key == CgKeyCodes.KEY_UP && !hasState(SEARCHING_STATE)) setCurrent(null);
        return true;
    }
}
