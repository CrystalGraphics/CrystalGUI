package com.example.mymod;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

/** Four rings inside each other, one for each season. */
public final class SeasonsPage extends UIElement {

    public SeasonsPage() {
        addClass("page");
        UIElement rings = new UIElement();
        rings.addClass("rings");
        UIElement names = new UIElement();
        names.addClass("names");

        String[] seasons = {"Winter", "Spring", "Summer", "Autumn"};
        int[] hours = {58, 31, 44, 79};
        for (int i = 0; i < seasons.length; i++) {
            UIElement ring = new UIElement();
            ring.addClass("ring");
            ring.addClass(seasons[i].toLowerCase());
            ring.setVariable("--part", hours[i] + "%");
            rings.append(ring);

            UIText name = new UIText(seasons[i] + ", " + hours[i] + " hours");
            name.addClass(seasons[i].toLowerCase());
            names.append(name);
        }

        Button fill = new Button("Fill them");
        fill.onPressed.connect(() -> rings.toggleClass("on", !rings.hasClass("on")));
        UIElement side = new UIElement();
        side.addClass("side");
        side.append(names, fill);
        append(rings, side);
    }
}
