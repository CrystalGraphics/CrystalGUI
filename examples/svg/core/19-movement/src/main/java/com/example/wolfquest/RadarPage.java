package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

public final class RadarPage extends UIElement {

    private final SvgElement radar = new SvgElement("wolfquest:textures/gui/radar.svg");

    public RadarPage() {
        addClass("page");
        radar.addClass("radar");

        append(radar, new UIText("Looking for boats nearby"));
    }
}
