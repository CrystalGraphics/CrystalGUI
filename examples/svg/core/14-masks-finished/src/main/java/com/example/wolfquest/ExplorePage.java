package com.example.wolfquest;

import com.crystalgraphics.svg.element.SvgShape;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

public final class ExplorePage extends UIElement {

    private final SvgElement map = new SvgElement("wolfquest:textures/gui/island.svg");
    private float x = 70;                                // where you are
    private float y = 80;

    public ExplorePage() {
        addClass("page");
        map.addClass("map");

        UIElement guide = new UIElement();
        guide.addClass("guide");
        UIText name = new UIText("Otis, your guide");
        name.addClass("name");
        UIElement words = new UIElement();
        words.append(name, new UIText("Where shall we go? Click on the map."));

        UIElement strip = new UIElement();
        strip.addClass("strip");
        strip.append(guide, words);

        append(map, strip);

        map.onClick("island", (toX, toY) -> walk(toX, toY));
    }

    private void walk(float toX, float toY) {
        for (int i = 1; i <= 8; i++) {
            clear(x + (toX - x) * i / 8, y + (toY - y) * i / 8);
        }
        x = toX;
        y = toY;
        map.shape("me").cx(x).cy(y);
    }

    // Clears the fog round one place
    private void clear(float placeX, float placeY) {
        SvgShape place = SvgShape.circle(placeX, placeY, 26);
        place.addClass("place");
        map.append("places", place);
    }
}
