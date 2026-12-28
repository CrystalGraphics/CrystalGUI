package com.crystalgui.desktop.launcher;

import com.crystalgui.style.CssDefaults;
import com.crystalgui.style.StyleGroup;
import com.crystalgui.style.StyleOrigin;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.border.LengthPercent;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.overlay.Popover;
import org.joml.Vector2f;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Consumer;

/**
 * An open group: its name, to type over, and its applications. It opens over its own tile, inside the launcher, and grows
 * out of it.
 *
 * <pre>{@code
 * panel.open(tile, false);
 * panel.open(tile, true);      // with its name selected
 * }</pre>
 */
final class LauncherGroupPanel extends Popover {

    static final String CLASS = "launcher-group";
    static final String TITLE_CLASS = "launcher-group-title";

    /** How close it comes to the edges of what scrolls. */
    private static final float MARGIN = 12f;

    private final Launcher launcher;
    private final TextField title = new TextField();
    private final LauncherBoard board;

    @Nullable
    private LauncherTile tile;
    private String key = "";

    LauncherGroupPanel(Launcher launcher, Consumer<LauncherTile> wire) {
        this.launcher = launcher;
        set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        addClass(CLASS);
        title.addClass(TITLE_CLASS);
        title.setMaxLength(40);
        title.onSubmit.connect(name -> launcher.focusSearch());
        title.onBlur.connect(event -> launcher.pins().rename(key, title.getText()));
        append(title);
        board = new LauncherBoard(false, wire);
        append(board);
    }

    LauncherBoard board() {
        return board;
    }

    void open(LauncherTile from, boolean naming) {
        if (from.group() == null) return;
        tile = from;
        key = from.group().key();
        refresh();
        showFor(from, from);
        UIDocument document = document();
        if (naming && document != null) {
            document.focus().requestFocus(title);
            title.selectAll();
        }
    }

    /** Rereads its group, and closes when there is none any more. */
    void refresh() {
        LauncherPins.Group group = launcher.pins().group(key);
        if (group == null) {
            hide();
            return;
        }
        LauncherTile now = launcher.board().tile(key);
        if (now != null) tile = now;
        if (!title.isFocused()) title.setText(group.name());
        board.show(group.apps().stream().map(LauncherPins.App::new).toList(), launcher.applications());
    }

    /** Over its tile's middle, as far as there is room under the search box, and growing from that point. */
    @Override
    public void reposition() {
        UIDocument document = document();
        Box self = box(), home = launcher.page().box(), from = tile == null ? null : tile.face().box();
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
