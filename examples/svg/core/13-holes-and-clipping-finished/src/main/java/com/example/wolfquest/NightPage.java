package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.svg.SvgElement;

public final class NightPage extends UIElement {

    public NightPage() {
        addClass("page");

        SvgElement night = new SvgElement("wolfquest:textures/gui/night.svg");
        night.addClass("night");
        night.onMove((x, y) -> {
            night.shape("hole").cx(x).cy(y);
            night.shape("ring").cx(x).cy(y);
        });
        append(night);
    }
}
