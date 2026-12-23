package com.example.wolfquest;

import com.crystalgraphics.svg.element.SvgShape;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.svg.SvgElement;

import java.time.LocalTime;

public final class ClockPage extends UIElement {

    private final SvgElement clock = new SvgElement("wolfquest:textures/gui/clock.svg");

    public ClockPage() {
        addClass("page");
        clock.addClass("clock");
        append(clock);

        for (int hour = 0; hour < 12; hour++) {
            SvgShape mark = SvgShape.rect(-1.5f, -90, 3, 9);
            mark.addClass("mark");
            mark.turn(30 * hour);
            clock.append("marks", mark);
        }
        setTime();
    }

    // Turns the hands to the time it is now
    private void setTime() {
        LocalTime now = LocalTime.now();
        int seconds = now.getSecond();
        float minutes = now.getMinute() + seconds / 60f;
        float hours = now.getHour() + minutes / 60f;

        clock.find("second").turn(6 * seconds);
        clock.find("minute").turn(6 * minutes);
        clock.find("hour").turn(30 * hours);
        clock.find("moon").turn(-30 * hours);
    }
}
