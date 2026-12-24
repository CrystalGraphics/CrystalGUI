package com.example.moves;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

/** A name beside a track, with a dot that starts at its left end. */
final class Track extends UIElement {

    /** How far the dot can go. */
    static final int LENGTH = 352;

    final UIElement dot = new UIElement();

    Track(String name) {
        addClass("row");
        UIText label = new UIText(name);
        label.addClass("name");
        UIElement track = new UIElement();
        track.addClass("track");
        dot.addClass("dot");
        track.append(dot);
        append(label, track);
    }
}
