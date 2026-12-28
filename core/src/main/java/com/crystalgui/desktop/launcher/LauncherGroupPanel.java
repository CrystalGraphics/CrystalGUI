package com.crystalgui.desktop.launcher;

import com.crystalgui.style.CssDefaults;
import com.crystalgui.style.StyleGroup;
import com.crystalgui.style.StyleOrigin;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.border.LengthPercent;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.overlay.Popover;
import com.crystalgui.widget.scroll.ScrollerView;
import com.crystalgui.widget.text.UIText;
import org.joml.Vector2f;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Consumer;

/**
 * An open folder: its name, to type over, and its applications. It opens over itself, inside the launcher, and grows
 * out of it. A pinned one can be arranged. One of All apps keeps its order, and its name too unless the player made it.
 *
 * <pre>{@code
 * panel.open(tile, false);
 * panel.open(tile, true);      // with its name selected
 * panel.openFolder("Tools", false);
 * }</pre>
 */
final class LauncherGroupPanel extends Popover {

    static final String CLASS = "launcher-group";
    static final String TITLE_CLASS = "launcher-group-title";
    static final String FOLDER_TITLE_CLASS = "launcher-group-folder-title";
    static final String PAGE_CLASS = "launcher-group-page";
    static final String EMPTY_CLASS = "launcher-group-empty";

    /** How close it comes to the edges of what scrolls. */
    private static final float MARGIN = 12f;

    private final Launcher launcher;
    private final TextField title = new TextField();
    private final UIText folderTitle = new UIText("");
    private final ScrollerView page = new ScrollerView();
    private final LauncherBoard board;
    private final UIText empty = new UIText("");

    /** What it grows out of. */
    @Nullable
    private UIElement face;
    private String key = "";
    /** The folder of All apps it shows, null when that is a pinned one. */
    @Nullable
    private String folder;

    LauncherGroupPanel(Launcher launcher, Consumer<LauncherTile> wire) {
        this.launcher = launcher;
        set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        addClass(CLASS);
        title.addClass(TITLE_CLASS);
        title.setMaxLength(40);
        title.onSubmit.connect(name -> launcher.focusSearch());
        title.onBlur.connect(event -> {
            if (folder == null) {
                launcher.pins().rename(key, title.getText());
                return;
            }
            String old = folder, name = title.getText().trim();
            if (name.isEmpty() || !launcher.isOwn(old)) return;
            // First: the rename is heard at once, and looks for the folder by its name
            folder = name;
            launcher.folders().rename(old, name);
        });
        append(title);
        folderTitle.addClass(FOLDER_TITLE_CLASS);
        append(folderTitle);
        board = new LauncherBoard(false, wire);
        page.addClass(PAGE_CLASS);
        page.append(board);
        empty.addClass(EMPTY_CLASS);
        page.append(empty);
        append(page);
    }

    LauncherBoard board() {
        return board;
    }

    ScrollerView page() {
        return page;
    }

    void open(LauncherTile from, boolean naming) {
        if (from.group() == null) return;
        key = from.group().key();
        folder = null;
        show(naming);
    }

    /** Opens the folder {@code name} of All apps. */
    void openFolder(String name, boolean naming) {
        key = "";
        folder = name;
        show(naming && launcher.isOwn(name));
    }

    private void show(boolean naming) {
        boolean named = folder == null || launcher.isOwn(folder);
        title.setDisplayed(named);
        folderTitle.setDisplayed(!named);
        if (!refresh()) return;
        showFor(face, face);
        UIDocument document = document();
        if (!naming || document == null) return;
        // Once the menu it was asked from has gone: closing, that hands the keyboard back to whoever had it
        document.scheduler().afterLayout(this, (delta, self) -> {
            if (isOpen() && title.box() == null) return;
            self.disconnect();
            if (!isOpen()) return;
            document().focus().requestFocus(title);
            title.selectAll();
        });
    }

    /** Whether what it shows is a folder of All apps, whose applications can be taken out and not arranged. */
    boolean isFolder() {
        return folder != null;
    }

    /** Rereads its folder, and closes when there is none any more. @return whether there is */
    boolean refresh() {
        LauncherPins.Group group = folder == null ? launcher.pins().group(key) : null;
        LauncherTile pinned = group == null ? null : launcher.board().tile(key);
        LauncherFolder listed = folder == null ? null : launcher.folderNamed(folder);
        if (pinned == null && listed == null) {
            hide();
            return false;
        }
        face = pinned != null ? pinned.face() : listed.face();
        List<String> apps = pinned != null ? group.apps() : launcher.appsIn(folder);
        String name = pinned != null ? group.name() : folder;
        folderTitle.setText(name);
        if (!title.isFocused()) title.setText(name);
        empty.setText(folder == null ? "Drag apps onto this folder." : "Drag apps onto this category.");
        empty.setDisplayed(apps.isEmpty());
        board.show(apps.stream().map(LauncherPins.App::new).toList(), launcher.applications());
        return true;
    }

    /** Over its face's middle, as far as there is room under the search box, and growing from that point. */
    @Override
    public void reposition() {
        UIDocument document = document();
        Box self = box(), home = launcher.page().box(), from = face == null ? null : face.box();
        if (!isOpen() || document == null || self == null || home == null || from == null) return;
        Vector2f corner = new Vector2f(Box.originIn(home, document.box())), middle = Box.centreIn(from, document.box());
        float left = within(middle.x - self.width() / 2f, corner.x, home.width(), self.width());
        float top = within(middle.y - self.height() / 2f, corner.y, home.height(), self.height());
        float originX = middle.x - left, originY = middle.y - top;
        StyleGroup.inlinePipeline(getStyle().getLayoutGroup(), l -> l.left(left).top(top));
        getStyle().getGeneralGroup().set(StyleOrigin.INLINE, StylePropertyRegistry.TRANSFORM_ORIGIN_X, LengthPercent.px(originX));
        getStyle().getGeneralGroup().set(StyleOrigin.INLINE, StylePropertyRegistry.TRANSFORM_ORIGIN_Y, LengthPercent.px(originY));
    }

    private static float within(float wanted, float start, float room, float size) {
        return Math.round(Math.max(start + MARGIN, Math.min(wanted, start + room - size - MARGIN)));
    }
}
