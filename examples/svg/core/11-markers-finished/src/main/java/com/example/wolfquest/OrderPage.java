package com.example.wolfquest;

import com.crystalgraphics.svg.element.SvgShape;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.svg.SvgElement;

public final class OrderPage extends UIElement {

    private final SvgElement chart = new SvgElement("wolfquest:textures/gui/order.svg");

    public OrderPage() {
        addClass("page");
        chart.addClass("chart");
        append(chart);

        link("done", 100, 44, 136, 44);
        link("done", 220, 44, 256, 44);
        link("now", 300, 64, 300, 106);
        link("back", 300, 150, 300, 176, 60, 176, 60, 68);
    }

    // Draws one arrow through these places: how far across, how far down, and so on
    private void link(String state, float... places) {
        SvgShape link = SvgShape.polyline(places);
        link.addClass("link");
        link.addClass(state);
        chart.append("links", link);
    }
}
