package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

public final class ChartPage extends UIElement {

    private final SvgElement chart = new SvgElement().viewBox(0, 0, 120, 120);

    public ChartPage() {
        addClass("page");
        chart.addClass("chart");

        UIText title = new UIText("Guitar practice");
        title.addClass("title");
        append(title, chart);
    }
}
