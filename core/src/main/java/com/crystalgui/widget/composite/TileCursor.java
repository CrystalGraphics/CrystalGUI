package com.crystalgui.widget.composite;

import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.TextField;
import org.joml.Vector2f;

import javax.annotation.Nullable;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntPredicate;

/**
 * The highlight a search box moves over a set of tiles with the arrow keys, while it keeps the keyboard.
 *
 * <pre>{@code
 * TileCursor<Recipe> cursor = new TileCursor<>();
 * cursor.drive(search, key -> cursor.move(key, recipes, true));
 * search.onSubmit.connect(typed -> { if (cursor.current() != null) open(cursor.current()); });
 * cursor.set(recipes.get(0));             // the best match, once a search has one
 * }</pre>
 *
 * <ul>
 *   <li>Up and Down go to the nearest tile on the next line; Left and Right stay on the line, and are the text's once
 *       there is some.</li>
 *   <li>Tiles need a box: nothing moves before the first layout.</li>
 * </ul>
 */
public final class TileCursor<T extends UIElement> {

    private final Consumer<T> onMoved;
    @Nullable
    private T current;

    public TileCursor() {
        this(tile -> { });
    }

    /** @param onMoved told each new highlight, null for none */
    public TileCursor(Consumer<T> onMoved) {
        this.onMoved = onMoved;
    }

    /** Hands {@code field}'s arrow keys to {@code mover}, which answers whether it used one. */
    public void drive(TextField field, IntPredicate mover) {
        field.claimKeys((key, typed, modifiers) -> modifiers == 0 && moves(key, field));
        field.onKeyDown.connect(event -> {
            if (!moves(event.getKeyCode(), field) || !mover.test(event.getKeyCode())) return;
            event.stopPropagation();
            event.preventDefault();
        });
    }

    private static boolean moves(int key, TextField field) {
        return key == CgKeyCodes.KEY_DOWN || key == CgKeyCodes.KEY_UP
                || (key == CgKeyCodes.KEY_LEFT || key == CgKeyCodes.KEY_RIGHT) && field.getText().isEmpty();
    }

    @Nullable
    public T current() {
        return current;
    }

    /** Highlights {@code tile} and scrolls to it, or nothing for null. */
    public void set(@Nullable T tile) {
        if (current == tile) return;
        if (current != null) current.setState(BrowseTile.CURRENT_STATE, false);
        current = tile;
        onMoved.accept(tile);
        if (tile == null) return;
        tile.setState(BrowseTile.CURRENT_STATE, true);
        if (tile.box() != null) tile.box().scrollIntoView();
    }

    /**
     * Highlights the nearest of {@code tiles} the way {@code key} points.
     *
     * @param offTop whether Up from the first line takes the highlight off
     * @return whether the key was the cursor's
     */
    public boolean move(int key, List<? extends T> tiles, boolean offTop) {
        if (tiles.isEmpty()) return false;
        T from = current;
        if (from == null || from.box() == null || !tiles.contains(from)) {
            set(key == CgKeyCodes.KEY_UP ? tiles.get(tiles.size() - 1) : tiles.get(0));
            return true;
        }
        Box space = from.document() == null ? null : from.document().box();
        if (space == null) return false;
        Vector2f at = new Vector2f(Box.centreIn(from.box(), space));
        T best = null;
        float nearest = Float.MAX_VALUE;
        boolean vertical = key == CgKeyCodes.KEY_DOWN || key == CgKeyCodes.KEY_UP;
        for (T tile : tiles) {
            if (tile == from || tile.box() == null) continue;
            Vector2f to = Box.centreIn(tile.box(), space);
            float dx = to.x - at.x, dy = to.y - at.y;
            float along = switch (key) {
                case CgKeyCodes.KEY_DOWN -> dy;
                case CgKeyCodes.KEY_UP -> -dy;
                case CgKeyCodes.KEY_RIGHT -> dx;
                default -> -dx;
            };
            float across = Math.abs(vertical ? dx : dy);
            if (along < 4f || !vertical && across > 8f) continue;
            // The next line first, then the closest on it
            float distance = vertical ? along * 4f + across : along;
            if (distance < nearest) {
                nearest = distance;
                best = tile;
            }
        }
        if (best != null) set(best);
        else if (key == CgKeyCodes.KEY_UP && offTop) set(null);
        return true;
    }
}
