package com.example.drawings;

import com.crystalgraphics.svg.element.SvgShape;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.svg.SvgElement;

public final class PricesPage extends UIElement {

    private final int[] prices = {12, 15, 14, 19, 17, 24, 22, 29, 26, 34};        // one for each day
    private final SvgShape line = SvgShape.path("");
    private final SvgShape area = SvgShape.path("");

    public PricesPage() {
        addClass("prices-page");
        line.addClass("line");
        area.addClass("area");

        SvgElement chart = new SvgElement().viewBox(0, 0, 360, 160);
        chart.addClass("chart");
        chart.append(area).append(line);

        Button next = new Button("Next day");
        next.onPressed.connect(() -> {
            System.arraycopy(prices, 1, prices, 0, prices.length - 1);            // forget the oldest day
            prices[prices.length - 1] = 10 + (int) (Math.random() * 30);
            draw();
        });

        append(chart, next);
        draw();
    }

    private void draw() {
        StringBuilder points = new StringBuilder();
        for (int day = 0; day < prices.length; day++) {
            points.append(day == 0 ? "M" : " L").append(day * 40).append(' ').append(150 - prices[day] * 3);
        }
        line.d(points.toString());
        area.d(points + " L360 160 L0 160 Z");                                    // the same line, closed at the bottom
    }
}
