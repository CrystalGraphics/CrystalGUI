package com.crystalgui.widget.composite;

import com.crystalgui.style.property.StylePropertyRegistry;
import java.util.List;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.input.FocusPolicy;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

import javax.annotation.Nullable;

/**
 * One thing to open: a picture over its name, or a row with the two beside each other. The launcher's apps and the
 * projects window's projects are each one.
 *
 * <pre>{@code
 * final class Recipe extends BrowseTile {
 *     Recipe(String title) {
 *         super(Shape.TILE);
 *         appendToFace(new UIImage("mymod:textures/bread.png"));
 *         setName(title);
 *     }
 * }
 * recipe.setRunning(true);                 // the line under its picture
 * recipe.setDetail("mymod/recipes");       // a second line, for a row
 * }</pre>
 *
 * <ul>
 *   <li>A press keeps the focus where it was, such as a search box; Tab still reaches it.</li>
 *   <li>The sheet gives each shape its layout, and each consumer its sizes: nothing sizes the picture here.</li>
 * </ul>
 */
public class BrowseTile extends Button {

    /** A picture over its name, a row, or the picture alone. */
    public enum Shape { TILE, ROW, ICON }

    public static final String CLASS = "browse-item";
    public static final String TILE_SHAPE_CLASS = "browse-tile";
    public static final String ROW_SHAPE_CLASS = "browse-row";
    public static final String FACE_CLASS = "browse-face";
    public static final String MARK_CLASS = "browse-mark";
    public static final String NAME_CLASS = "browse-name";
    /** The name and {@link #setDetail}, once there is a second line. */
    public static final String WORDS_CLASS = "browse-words";
    public static final String DETAIL_CLASS = "browse-detail";

    /** What it stands for is open. */
    public static final String RUNNING_STATE = "running";
    /** What Enter would open: {@link TileCursor} sets it. */
    public static final String CURRENT_STATE = "current";

    private final UIElement face = new UIElement();
    private final UIElement mark = new UIElement();
    private final UIText name = new UIText("");
    @Nullable
    private UIText detail;

    protected BrowseTile(Shape shape) {
        super("");
        addClass(CLASS);
        if (shape == Shape.TILE) addClass(TILE_SHAPE_CLASS);
        if (shape == Shape.ROW) addClass(ROW_SHAPE_CLASS);
        setFocusPolicy(FocusPolicy.FOCUSABLE);
        face.addClass(FACE_CLASS);
        face.setHitTest(false);
        mark.addClass(MARK_CLASS);
        face.append(mark);
        append(face);
        name.addClass(NAME_CLASS);
        name.setHitTest(false);
        append(name);
    }

    /** The picture's square. */
    public UIElement face() {
        return face;
    }

    /** The picture, or one of several, drawn under the running line. */
    protected final void appendToFace(UIElement picture) {
        picture.moveTo(face, face.children().size() - 1);
    }

    protected final UIElement mark() {
        return mark;
    }

    protected final UIText nameText() {
        return name;
    }

    public void setName(String text) {
        name.setText(text);
    }

    /** A second, quieter line under the name. Call it before appending anything of your own after the name. */
    public void setDetail(String text) {
        if (detail == null) {
            UIElement words = new UIElement();
            words.addClass(WORDS_CLASS);
            words.setHitTest(false);
            append(words);
            name.moveTo(words, 0);
            detail = new UIText("");
            detail.addClass(DETAIL_CLASS);
            words.append(detail);
        }
        detail.setText(text);
    }

    /**
     * Names the picture, so that it travels from its place in one view to its place in the next
     * ({@link ViewChoice#swap}). One name per thing, the same in both views: {@code tile.setPictureName("app-3")}.
     */
    public void setPictureName(String key) {
        face.generalStyle(g -> {
            g.set(StylePropertyRegistry.VIEW_TRANSITION_NAME, "browse-" + key);
            g.set(StylePropertyRegistry.VIEW_TRANSITION_CLASS, List.of(FACE_CLASS));
        });
    }

    public void setRunning(boolean running) {
        setState(RUNNING_STATE, running);
    }
}
