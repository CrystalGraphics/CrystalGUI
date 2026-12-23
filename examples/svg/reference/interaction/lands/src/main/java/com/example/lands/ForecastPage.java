package com.example.lands;

import com.crystalgraphics.svg.element.SvgShape;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

public final class ForecastPage extends UIElement {

    private final int[] degrees = {8, 9, 11, 14, 17, 20, 22, 23, 22, 19, 16, 13, 10};      // every hour from 6:00

    private final SvgShape line = SvgShape.path("");
    private final SvgShape dot = SvgShape.circle(0, 0, 6);
    private final UIText reading = new UIText("Point at the line");

    public ForecastPage() {
        addClass("forecast-page");
        line.addClass("temperature");
        dot.addClass("dot");
        line.d(p -> {
            p.move(0, height(0));
            for (int hour = 1; hour < degrees.length; hour++) p.line(hour * 20, height(hour));
        });

        SvgElement chart = new SvgElement().viewBox(0, 0, 240, 120);
        chart.addClass("chart");
        chart.append(line).append(dot);
        chart.onMove((x, y) -> read(Math.round(x / 20)));      // the hours are 20 units apart

        append(chart, reading);
    }

    private void read(int hour) {
        int h = Math.max(0, Math.min(degrees.length - 1, hour));
        dot.moveTo(h * 20, height(h));
        reading.setText((6 + h) + ":00, " + degrees[h] + " degrees");
    }

    private float height(int hour) {
        return 120 - degrees[hour] * 4;
    }
}
