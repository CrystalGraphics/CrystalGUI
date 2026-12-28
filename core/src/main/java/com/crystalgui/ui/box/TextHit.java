package com.crystalgui.ui.box;

import com.crystalgui.ui.dom.TextPlace;

/** Something with text that a point can be nearest to: a {@link TextLine}, or a drawing with text of its own. */
public interface TextHit {

    /** How far the point is, a line above or below counting for more than any distance across. */
    float distance(float x, float y);

    /** The caret place nearest the point; null where there is none. */
    TextPlace placeAt(float x, float y);
}
