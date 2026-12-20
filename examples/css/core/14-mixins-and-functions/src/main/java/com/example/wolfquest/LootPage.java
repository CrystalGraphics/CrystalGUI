package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

public final class LootPage extends UIElement {

    public LootPage() {
        addClass("loot");
        append(card("common", "🪵", "Stick"),
                card("rare", "🏹", "Hunter's bow"),
                card("epic", "🔮", "Moon crystal"),
                card("legendary", "🐉", "Emberwing"));
    }

    // One card. Its rarity is a class, so CSS can tell the cards apart, and it's the word on the label too
    private static UIElement card(String rarity, String art, String name) {
        UIElement card = new UIElement();
        card.addClass("card");
        card.addClass(rarity);
        card.append(text("art", art), text("name", name), text("label", rarity));
        return card;
    }

    private static UIText text(String name, String words) {
        UIText text = new UIText(words);
        text.addClass(name);
        return text;
    }
}
