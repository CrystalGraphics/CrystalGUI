package com.crystalgui.desktop.launcher;

import com.crystalgui.application.ApplicationKind;
import com.crystalgui.core.data.DataKey;
import com.crystalgui.core.data.DataProvider;
import com.crystalgui.desktop.window.WindowIcon;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.input.FocusPolicy;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.overlay.Tooltip;
import com.crystalgui.widget.text.UIText;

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
final class LauncherTile extends Button implements DataProvider {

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
    static final String RUNNING_STATE = "running";
    /** What Enter would open. */
    static final String CURRENT_STATE = "current";
    /** Its place, while the tile itself is under the pointer. */
    static final String HELD_STATE = "held";
    /** A dragged application would join it. */
    static final String JOINING_STATE = "joining";

    /** How many of a group's icons its tile shows. */
    private static final int GROUP_ICONS = 4;

    private final UIElement face = new UIElement();
    private final WindowIcon icon = new WindowIcon();
    private final UIElement groupIcons = new UIElement();
    private final UIText name = new UIText("");

    private String key = "";
    @Nullable
    private ApplicationKind kind;
    @Nullable
    private LauncherPins.Group group;
    private boolean folder;
    @Nullable
    private final Tooltip tip;

    LauncherTile(String cssClass) {
        super("");
        addClass(cssClass);
        // A press keeps the caret in the search box, and Tab still comes here
        setFocusPolicy(FocusPolicy.FOCUSABLE);
        face.addClass(FACE_CLASS);
        face.setHitTest(false);
        face.append(icon);
        groupIcons.addClass(GROUP_ICONS_CLASS);
        face.append(groupIcons);
        UIElement mark = new UIElement();
        mark.addClass(MARK_CLASS);
        face.append(mark);
        append(face);
        name.addClass(NAME_CLASS);
        name.setHitTest(false);
        append(name);
        tip = cssClass.equals(APP_CLASS) ? Tooltip.attach(this, "") : null;
    }

    LauncherTile show(ApplicationKind shown, boolean running) {
        key = shown.id();
        kind = shown;
        group = null;
        icon.show(shown.icon(), shown.displayName());
        name(shown.displayName());
        setState(GROUP_STATE, false);
        setState(RUNNING_STATE, running);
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
        setState(RUNNING_STATE, false);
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
        name.setText(text);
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

    /** The icon's square, which a dragged one lands on. */
    UIElement face() {
        return face;
    }

    @Override
    @Nullable
    public Object getData(DataKey<?> asked) {
        if (asked == ApplicationKind.DATA_KEY) return kind;
        return asked == GROUP && !folder ? group : null;
    }
}
