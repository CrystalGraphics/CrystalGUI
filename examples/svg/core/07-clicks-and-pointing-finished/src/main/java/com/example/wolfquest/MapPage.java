package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

public final class MapPage extends UIElement {

    private final SvgElement map = new SvgElement("wolfquest:textures/gui/map.svg");
    private final UIText name = new UIText("Where to?");
    private final UIText about = new UIText("Choose a land.");
    private String chosen;                               // the id of the chosen land, or null

    public MapPage() {
        addClass("page");
        map.addClass("map");
        name.addClass("name");

        UIElement card = new UIElement();
        card.addClass("card");
        card.append(name, about);

        append(map, card);

        land("wood", "The Whispering Wood", "Nobody agrees on what it says.");
        land("hills", "The Copper Hills", "Bring a coat, and a pickaxe.");
        land("sands", "The Red Sands", "Somebody buried something here.");
        land("marsh", "The Long Marsh", "It's longer than it looks.");
        land("fields", "The Old Fields", "The scarecrows moved again.");
        land("town", "Harrow", "Soup, beds and bad directions.");
        land("stones", "The Counting Stones", "Count them twice. It's never the same.");

        Button back = new Button("Whole map");
        back.addClass("back");
        back.onPressed.connect(() -> map.showAll());
        append(back);

        map.playersCanZoom(true);
    }

    // Says what happens when somebody clicks one land
    private void land(String id, String title, String words) {
        map.onClick(id, () -> choose(id, title, words));
    }

    private void choose(String id, String title, String words) {
        name.setText(title);
        about.setText(words);

        if (chosen != null) {
            map.shape(chosen).removeClass("chosen");
        }
        map.shape(id).addClass("chosen");
        chosen = id;
        map.zoomTo(id);
    }
}
