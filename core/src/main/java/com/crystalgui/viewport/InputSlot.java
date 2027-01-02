package com.crystalgui.viewport;

import com.crystalgraphics.input.CgInputSurface;
import com.crystalgraphics.input.CgSurfaceMapping;
import com.crystalgui.ui.box.Box;

import javax.annotation.Nullable;

/**
 * An element showing another surface inside its box: an application's picture, its popups. A pointer over it goes to
 * that surface, in that surface's pixels, without this document hearing it.
 *
 * <pre>{@code
 * public CgInputSurface inner() { return application; }
 *
 * public CgSurfaceMapping mapping(Box box) {
 *     Matrix4f toLocal = new Matrix4f(box.worldToLocal());   // a copy: read later, on another thread
 *     return new Placed(toLocal, scale);
 * }
 * }</pre>
 *
 * <ul>
 *   <li>Both are asked on the document's thread after layout, and the answers are read on the host's: copy what the
 *       mapping reads.</li>
 * </ul>
 */
public interface InputSlot {

    /** The surface shown; null while there is none. */
    @Nullable
    CgInputSurface inner();

    /** From this document's surface pixels to {@link #inner}'s. */
    CgSurfaceMapping mapping(Box box);
}
