package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

public final class CardPage extends UIElement {

    public CardPage() {
        addClass("stage");

        // The light is there twice: once for the glow behind the card, and once for its edge
        UIElement glow = box("glow", box("light"));
        UIElement edge = box("edge", box("light"));

        UIElement live = box("live", box("dot", box("ping")), text("", "Live"), text("players", "7 of 10 players"));
        UIElement words = box("text", text("name", "Moon Gate"), text("about", "Hide and seek, on until 9 pm"));
        Button join = new Button("Join");
        join.addClass("join");

        UIElement face = box("face", box("photo"), box("dim"), live, words, join, box("shine"));
        append(box("card", glow, edge, face));
    }

    private static UIElement box(String name, UIElement... inside) {
        UIElement box = new UIElement();
        box.addClass(name);
        for (UIElement each : inside) {
            box.append(each);
        }
        return box;
    }

    private static UIText text(String name, String words) {
        UIText text = new UIText(words);
        if (!name.isEmpty()) {
            text.addClass(name);
        }
        return text;
    }
}
