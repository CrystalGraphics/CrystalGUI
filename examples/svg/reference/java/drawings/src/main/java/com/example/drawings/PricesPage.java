package com.example.drawings;

import com.crystalgraphics.svg.element.SvgPathBuilder;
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
        line.d(this::plot);
        area.d(p -> plot(p).line(360, 160).line(0, 160).close());                 // the same line, closed at the bottom
    }

    private SvgPathBuilder plot(SvgPathBuilder p) {
        p.move(0, 150 - prices[0] * 3);
        for (int day = 1; day < prices.length; day++) {
            p.line(day * 40, 150 - prices[day] * 3);
        }
        return p;
    }
}
