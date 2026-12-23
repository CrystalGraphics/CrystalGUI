package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.svg.SvgElement;

public final class BoardPage extends UIElement {

    private final SvgElement drawing = new SvgElement("wolfquest:textures/gui/drawing.svg");

    public BoardPage() {
        addClass("board");
        drawing.addClass("drawing");

        append(drawing);
    }
}
