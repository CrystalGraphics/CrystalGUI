package com.crystalgui.ui.box;

import javax.annotation.Nullable;

import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgraphics.api.paint.effect.CgFilter;
import com.crystalgraphics.api.vector.CgVectorPath;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/**
 * An element a box's {@code url(#id)} can name in {@code filter}, {@code clip-path} or {@code mask}: an {@code svg}'s
 * {@code filter}, {@code clipPath} or {@code mask}. Sizes are the box's, in its own pixels from its top-left.
 *
 * <pre>{@code
 * <svg width="0" height="0"><clipPath id="hex"><path d="..."/></clipPath></svg>
 * .badge { clip-path: url(#hex); }
 * }</pre>
 *
 * <ul>
 *   <li>The id is looked up in the box's document, not inside a shadow tree.</li>
 *   <li>A reference that names nothing draws no filter and no clip; a mask that names nothing shows nothing.</li>
 * </ul>
 */
public interface BoxReference {

    /** The reference {@code id} names from {@code from}, or null. */
    @Nullable
    static BoxReference named(UIElement from, String id) {
        UIDocument document = from.document();
        return document != null && document.getElementById(id) instanceof BoxReference found ? found : null;
    }

    /** As a {@code filter}: {@link CgFilter#NONE} where it is not one. */
    CgFilter filter(float width, float height);

    /** As a {@code clip-path}: its outline, or null where it is not one. */
    @Nullable
    CgVectorPath clip(float width, float height);

    /** As a {@code mask}: draws {@code content} cut by it; false, with nothing drawn, where it is not one. */
    boolean mask(CgCanvas canvas, float width, float height, Runnable content);
}
