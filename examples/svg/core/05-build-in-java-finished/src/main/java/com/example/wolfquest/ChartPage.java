package com.example.wolfquest;

import com.crystalgraphics.svg.element.SvgShape;
import com.crystalgraphics.svg.element.SvgText;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

public final class ChartPage extends UIElement {

    private static final String[] DAYS = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};

    private final int[] week = {40, 70, 25, 55, 80, 35, 60};
    private final SvgElement chart = new SvgElement().viewBox(0, 0, 120, 120);

    public ChartPage() {
        addClass("page");
        chart.addClass("chart");

        UIText title = new UIText("Guitar practice");
        title.addClass("title");
        append(title, chart);

        for (int day = 0; day < week.length; day++) {
            addBar(day, week[day]);
        }
    }

    // Draws one day's bar. Day 0 is Monday
    private void addBar(int day, int minutes) {
        int left = 6 + 16 * day;
        int top = 100 - minutes;

        SvgShape bar = SvgShape.rect(left, top, 12, minutes);
        bar.addClass("bar");
        if (minutes == longest()) {
            bar.addClass("best");
        }
        chart.append(bar);

        SvgText name = SvgText.text(DAYS[day]).at(left + 6, 112);
        name.addClass("day");
        chart.append(name);
    }

    // The longest anybody practised on one day
    private int longest() {
        int longest = 0;
        for (int minutes : week) {
            longest = Math.max(longest, minutes);
        }
        return longest;
    }
}
