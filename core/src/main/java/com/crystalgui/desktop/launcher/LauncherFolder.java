package com.crystalgui.desktop.launcher;

import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.ApplicationRegistry;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * One folder of the launcher's <em>All apps</em>: its applications' icons, each opening its own, over the folder's name.
 * With more than four, the last place holds the rest, small, and opens the whole folder.
 *
 * <pre>{@code
 * LauncherFolder folder = new LauncherFolder(this::wire, this::open);
 * folder.show("Tools", kinds, applications);
 * }</pre>
 */
final class LauncherFolder extends UIElement {

    static final String CLASS = "launcher-folder";
    static final String BOX_CLASS = "launcher-folder-box";
    static final String NAME_CLASS = "launcher-folder-name";

    /** How many places there are. */
    private static final int PLACES = 4;

    private final Consumer<LauncherTile> wire;
    private final UIElement box = new UIElement();
    private final UIText caption = new UIText("");
    /** One for each place, made as they are first needed. */
    private final List<LauncherTile> tiles = new ArrayList<>();
    private final LauncherTile rest = new LauncherTile(LauncherTile.APP_CLASS);

    private String title = "";
    private int shown;

    /**
     * @param wire    gives an application's tile its click, menu and drag
     * @param openAll called with the tile that holds the rest, whose {@link LauncherTile#group} is the whole folder
     */
    LauncherFolder(Consumer<LauncherTile> wire, Consumer<LauncherTile> openAll) {
        this.wire = wire;
        addClass(CLASS);
        box.addClass(BOX_CLASS);
        append(box);
        caption.addClass(NAME_CLASS);
        append(caption);
        rest.attachListener(() -> openAll.accept(rest));
    }

    void show(String name, List<ApplicationKind> apps, ApplicationRegistry applications) {
        title = name;
        caption.setText(name);
        boolean over = apps.size() > PLACES;
        shown = over ? PLACES - 1 : apps.size();
        while (tiles.size() < shown) {
            LauncherTile tile = new LauncherTile(LauncherTile.APP_CLASS);
            wire.accept(tile);
            tiles.add(tile);
        }
        for (int i = 0; i < tiles.size(); i++) {
            LauncherTile tile = tiles.get(i);
            if (i >= shown) tile.removeSelf();
            else {
                tile.show(apps.get(i), !applications.running(apps.get(i)).isEmpty());
                if (tile.parentElement() != box) box.append(tile);
            }
        }
        if (!over) rest.removeSelf();
        else {
            rest.showFolder(name, apps, apps.subList(shown, apps.size()));
            box.append(rest);
        }
    }

    /** What is drawn, the one that holds the rest included. */
    List<LauncherTile> tiles() {
        List<LauncherTile> out = new ArrayList<>(tiles.subList(0, shown));
        if (rest.parentElement() == box) out.add(rest);
        return out;
    }

    /** The icons have no names of their own, so the folder's name gives way to the one the arrows are on. */
    void highlight(@Nullable LauncherTile current) {
        boolean here = current != null && current.kind() != null && tiles().contains(current);
        caption.setText(here ? current.kind().displayName() : title);
    }
}
