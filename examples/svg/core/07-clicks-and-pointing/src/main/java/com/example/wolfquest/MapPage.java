package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

public final class MapPage extends UIElement {

    private final SvgElement map = new SvgElement("wolfquest:textures/gui/map.svg");
    private final UIText name = new UIText("Where to?");
    private final UIText about = new UIText("Choose a land.");

    public MapPage() {
        addClass("page");
        map.addClass("map");
        name.addClass("name");

        UIElement card = new UIElement();
        card.addClass("card");
        card.append(name, about);

        append(map, card);
    }
}
