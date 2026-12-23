package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

public final class ExplorePage extends UIElement {

    private final SvgElement map = new SvgElement("wolfquest:textures/gui/island.svg");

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
    }
}
