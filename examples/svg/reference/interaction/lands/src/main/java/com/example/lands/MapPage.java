package com.example.lands;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

public final class MapPage extends UIElement {

    private final UIText chosen = new UIText("Choose a land");

    public MapPage() {
        addClass("map-page");

        SvgElement map = SvgElement.parse(
                "<svg class=\"map\" viewBox=\"0 0 240 120\">"
                + "<path id=\"wood\" fill=\"#3f7a5a\" d=\"M20 40 L60 18 L108 28 L112 80 L60 104 L22 78 Z\"/>"
                + "<path id=\"hills\" fill=\"#9a7b4f\" d=\"M136 34 L186 20 L222 48 L212 88 L160 106 L132 78 Z\"/>"
                + "</svg>");
        map.onClick("wood", () -> chosen.setText("The Whispering Wood"));
        map.onClick("hills", () -> chosen.setText("The Copper Hills"));

        append(map, chosen);
    }
}
