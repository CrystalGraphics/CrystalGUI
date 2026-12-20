package com.example.wolfquest;

import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

public final class ShopPage extends UIElement {

    // How many of an item there are. Giving it a name here is what lets CSS read it
    private static final Attribute<String> COUNT = Attribute.of("count", String.class, "");

    public ShopPage() {
        addClass("shop");

        UIElement sword = item("🗡️", "Moonfang", "250", "3");
        sword.addClass("sale");

        UIElement items = new UIElement();
        items.addClass("items");
        items.append(sword, item("🧪", "Wolf tonic", "40", "12"), item("🛡️", "Oak shield", "90", "1"));

        UIElement help = new UIElement();
        help.addClass("help");
        help.append(text("line", "Pick something you like"), text("line", "Press Buy"), text("line", "Try not to lose it"));

        UIElement keeper = new UIElement();
        keeper.addClass("keeper");
        UIElement bubble = new UIElement();
        bubble.addClass("bubble");
        bubble.append(text("words", "Everything must go!"));
        keeper.append(text("face", "🐺"), bubble);

        UIElement bottom = new UIElement();
        bottom.addClass("bottom");
        bottom.append(keeper, help);

        append(items, bottom);
    }

    private static UIElement item(String picture, String name, String price, String count) {
        UIElement art = new UIElement();
        art.addClass("art");
        art.append(text("picture", picture));

        Button buy = new Button("Buy");
        buy.addClass("buy");

        UIElement item = new UIElement();
        item.addClass("item");
        item.set(COUNT, count);
        item.append(art, text("name", name), text("price", price), buy);

        buy.onPressed.connect(() -> item.addClass("sold"));
        return item;
    }

    private static UIText text(String name, String words) {
        UIText text = new UIText(words);
        text.addClass(name);
        return text;
    }
}
