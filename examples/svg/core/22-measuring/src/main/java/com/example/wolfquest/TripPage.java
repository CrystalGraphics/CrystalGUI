package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

public final class TripPage extends UIElement {

    private final SvgElement trip = new SvgElement("wolfquest:textures/gui/trip.svg");
    private final UIText words = new UIText("Your bread is on its way");

    public TripPage() {
        addClass("page");
        trip.addClass("trip");
        words.addClass("words");
        Button next = new Button("Next stop");
        next.onPressed.connect(this::drive);

        append(trip, words, next);
    }

    private void drive() {
    }
}
