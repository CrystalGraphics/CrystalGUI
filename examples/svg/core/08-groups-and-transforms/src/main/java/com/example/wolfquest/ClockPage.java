package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.svg.SvgElement;

public final class ClockPage extends UIElement {

    private final SvgElement clock = new SvgElement("wolfquest:textures/gui/clock.svg");

    public ClockPage() {
        addClass("page");
        clock.addClass("clock");
        append(clock);
    }
}
