package com.example.drawings;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.svg.SvgElement;

public final class AtlasPage extends UIElement {

    public AtlasPage() {
        addClass("atlas-page");

        SvgElement map = SvgElement.parse(
                "<svg class=\"map\" viewBox=\"0 0 240 120\">"
                + "<g id=\"wood\"><path fill=\"#3f7a5a\" d=\"M20 40 L60 18 L108 28 L112 80 L60 104 L22 78 Z\"/>"
                + "<path fill=\"#2c5a41\" d=\"M50 74 L62 44 L74 74 Z M72 82 L82 58 L92 82 Z M36 66 L44 46 L52 66 Z\"/></g>"
                + "<g id=\"hills\"><path fill=\"#9a7b4f\" d=\"M136 34 L186 20 L222 48 L212 88 L160 106 L132 78 Z\"/>"
                + "<path fill=\"#c9a66b\" d=\"M148 82 Q164 44 180 82 Z M172 76 Q190 34 206 76 Z\"/></g>"
                + "</svg>");
        map.playersCanZoom(true);                              // the wheel and dragging

        append(map, buttons(map));
    }

    private static UIElement buttons(SvgElement map) {
        Button wood = new Button("The wood");
        wood.onPressed.connect(() -> map.zoomTo("wood"));
        Button hills = new Button("The hills");
        hills.onPressed.connect(() -> map.zoomTo("hills"));
        Button all = new Button("Everything");
        all.onPressed.connect(() -> map.showAll());

        UIElement row = new UIElement();
        row.addClass("buttons");
        row.append(wood, hills, all);
        return row;
    }
}
