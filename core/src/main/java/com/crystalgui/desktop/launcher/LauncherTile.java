package com.crystalgui.desktop.launcher;

import com.crystalgui.application.ApplicationKind;
import com.crystalgui.core.data.DataKey;
import com.crystalgui.core.data.DataProvider;
import com.crystalgui.desktop.window.WindowIcon;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.composite.BrowseTile;
import com.crystalgui.widget.overlay.Tooltip;

import javax.annotation.Nullable;
import java.util.List;

/**
 * One application or group in the launcher: a big icon over its name on the board, or a row with both beside each other.
 * It answers for what it shows, so its menu's commands act on that.
 *
 * <pre>{@code
 * LauncherTile tile = new LauncherTile(LauncherTile.TILE_CLASS);
 * tile.show(VfxLab.KIND, running);
 * tile.show(group, itsApplications);          // up to four of their icons
 * }</pre>
 */
final class LauncherTile extends BrowseTile implements DataProvider {

    /** The group a tile shows. What a command in {@code MenuId.LAUNCHER_GROUP} acts on. */
    static final DataKey<LauncherPins.Group> GROUP = DataKey.create("launcherGroup", LauncherPins.Group.class);

    static final String TILE_CLASS = "launcher-tile";
    static final String ROW_CLASS = "launcher-row";
    /** Its icon alone, in a folder. The name is its tip. */
    static final String APP_CLASS = "launcher-app";
    static final String FACE_CLASS = "launcher-tile-face";
    static final String MARK_CLASS = "launcher-tile-mark";
    static final String NAME_CLASS = "launcher-tile-name";
    static final String GROUP_ICONS_CLASS = "launcher-group-icons";

    static final String GROUP_STATE = "group";
    /** Its place, while the tile itself is under the pointer. */
    static final String HELD_STATE = "held";
    /** A dragged application would join it. */
    static final String JOINING_STATE = "joining";

    /** How many of a group's icons its tile shows. */
    private static final int GROUP_ICONS = 4;

    private final WindowIcon icon = new WindowIcon();
    private final UIElement groupIcons = new UIElement();

    private String key = "";
    @Nullable
    private ApplicationKind kind;
    @Nullable
    private LauncherPins.Group group;
    private boolean folder;
    @Nullable
    private final Tooltip tip;

    LauncherTile(String cssClass) {
        super(cssClass.equals(TILE_CLASS) ? Shape.TILE : cssClass.equals(ROW_CLASS) ? Shape.ROW : Shape.ICON);
        addClass(cssClass);
        face().addClass(FACE_CLASS);
        appendToFace(icon);
        groupIcons.addClass(GROUP_ICONS_CLASS);
        appendToFace(groupIcons);
        mark().addClass(MARK_CLASS);
        nameText().addClass(NAME_CLASS);
        tip = cssClass.equals(APP_CLASS) ? Tooltip.attach(this, "") : null;
    }

    LauncherTile show(ApplicationKind shown, boolean running) {
        key = shown.id();
        kind = shown;
        group = null;
        icon.show(shown.icon(), shown.displayName());
        name(shown.displayName());
        setState(GROUP_STATE, false);
        setRunning(running);
        return this;
    }

    /** @param apps its applications that are installed, in order */
    LauncherTile show(LauncherPins.Group shown, List<ApplicationKind> apps) {
        key = shown.key();
        kind = null;
        group = shown;
        for (int i = 0; i < Math.max(groupIcons.children().size(), Math.min(apps.size(), GROUP_ICONS)); i++) {
            if (i == groupIcons.children().size()) groupIcons.append(new WindowIcon());
            WindowIcon small = (WindowIcon) groupIcons.children().get(i);
            small.setDisplayed(i < apps.size());
            if (i < apps.size()) small.show(apps.get(i).icon(), apps.get(i).displayName());
        }
        name(shown.name());
        setState(GROUP_STATE, true);
        setRunning(false);
        return this;
    }

    /** The place in a folder that holds the rest of it. Its {@link #group} is the whole folder, which is nobody's to edit. */
    LauncherTile showFolder(String title, List<ApplicationKind> all, List<ApplicationKind> rest) {
        folder = true;
        show(new LauncherPins.Group("folder:" + title, title, all.stream().map(ApplicationKind::id).toList()), rest);
        name("More in " + title);
        return this;
    }

    private void name(String text) {
        setName(text);
        if (tip != null) tip.setText(text);
    }

    /** Whether it holds the rest of a folder, and so {@link #group} is not a pinned one. */
    boolean isFolder() {
        return folder;
    }

    /** What it shows, as {@link LauncherPins.Item#key}. */
    String key() {
        return key;
    }

    @Nullable
    ApplicationKind kind() {
        return kind;
    }

    @Nullable
    LauncherPins.Group group() {
        return group;
    }

    @Override
    @Nullable
    public Object getData(DataKey<?> asked) {
        if (asked == ApplicationKind.DATA_KEY) return kind;
        return asked == GROUP && !folder ? group : null;
    }
}
