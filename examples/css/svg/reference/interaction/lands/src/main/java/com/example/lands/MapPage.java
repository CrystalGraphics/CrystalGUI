package com.example.lands;

import com.crystalgraphics.svg.SvgNode;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.event.MouseEvent;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

public final class MapPage extends UIElement {

    private final UIText chosen = new UIText("Choose a land");
    private final SvgElement map = SvgElement.parse(
            "<svg class=\"map\" viewBox=\"0 0 240 120\">"
            + "<path id=\"wood\" fill=\"#3f7a5a\" d=\"M20 40 L60 18 L108 28 L112 80 L60 104 L22 78 Z\"/>"
            + "<path id=\"hills\" fill=\"#9a7b4f\" d=\"M136 34 L186 20 L222 48 L212 88 L160 106 L132 78 Z\"/>"
            + "</svg>");

    public MapPage() {
        addClass("map-page");
        append(map, chosen);

        sayWhenClicked("wood", "The Whispering Wood");
        sayWhenClicked("hills", "The Copper Hills");
    }

    private void sayWhenClicked(String id, String name) {
        SvgNode land = map.find(id);
        map.element(land).events.getGroup(MouseEvent.Down.class)
                .attachListener((element, event) -> chosen.setText(name), false, true);
    }
}
