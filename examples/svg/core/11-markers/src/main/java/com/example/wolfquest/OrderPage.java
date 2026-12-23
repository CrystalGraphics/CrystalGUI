package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.svg.SvgElement;

public final class OrderPage extends UIElement {

    private final SvgElement chart = new SvgElement("wolfquest:textures/gui/order.svg");

    public OrderPage() {
        addClass("page");
        chart.addClass("chart");
        append(chart);
    }
}
