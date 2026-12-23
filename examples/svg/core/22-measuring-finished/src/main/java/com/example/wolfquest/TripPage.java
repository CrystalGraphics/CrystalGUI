package com.example.wolfquest;

import com.crystalgraphics.svg.SvgPoint;
import com.crystalgraphics.svg.element.SvgShape;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

public final class TripPage extends UIElement {

    private static final String[] STOPS = {"Bakery", "Old bridge", "Mill", "Harbour lights", "Your door"};

    private final SvgElement trip = new SvgElement("wolfquest:textures/gui/trip.svg");
    private final UIText words = new UIText("Your bread is on its way");
    private int stop;                                  // which one it's at

    public TripPage() {
        addClass("page");
        trip.addClass("trip");
        words.addClass("words");
        Button next = new Button("Next stop");
        next.onPressed.connect(this::drive);

        append(trip, words, next);

        for (int i = 0; i < STOPS.length; i++) {
            SvgPoint spot = place(i);
            trip.append("stops", SvgShape.circle(spot.x(), spot.y(), 6));
        }
        ride(0, 0);
    }

    // Where a stop is on the road
    private SvgPoint place(int number) {
        return trip.pointAt("road", trip.lengthOf("road") * number / (STOPS.length - 1));
    }

    // Drives from one part of the road to another: 0 is its start, and 1 is its end
    private void ride(float from, float to) {
        trip.animation("drive").keyPoints(from, to);
        trip.animation("tagalong").keyPoints(from, to);
        trip.play("drive");
    }

    private void drive() {
        if (stop == STOPS.length - 1) return;           // it's here
        stop = stop + 1;
        float last = STOPS.length - 1;
        ride((stop - 1) / last, stop / last);

        trip.text("place").content(STOPS[stop]);
        float wide = trip.lengthOf("place") + 16;
        trip.shape("back").x(-wide / 2).width(wide);
        trip.setVariable("--done", String.valueOf(stop / last));
    }
}
