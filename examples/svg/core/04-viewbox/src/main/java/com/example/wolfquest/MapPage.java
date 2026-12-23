package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.svg.SvgElement;

public final class MapPage extends UIElement {

    public MapPage() {
        addClass("page");

        SvgElement map = new SvgElement("wolfquest:textures/gui/map.svg");
        map.addClass("map");

        // Two empty elements. The stylesheet decides what they are
        UIElement town = new UIElement();
        town.addClass("town");
        UIElement hills = new UIElement();
        hills.addClass("hills");

        append(map, town, hills);
    }
}
