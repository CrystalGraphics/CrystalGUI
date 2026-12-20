package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

public final class SignsPage extends UIElement {

    public SignsPage() {
        addClass("street");
        append(sign("tavern", "Iron Fang", "a tale of wolves"),
                sign("blocks", "Wolf Craft", "Press any key"),
                sign("arcade", "Neon Howl", "insert coin"),
                sign("race", "Wolf GP", "Lap 2 of 3"));
    }

    private static UIElement sign(String name, String big, String small) {
        UIElement sign = new UIElement();
        sign.addClass("sign");
        sign.addClass(name);
        sign.append(text("big", big), text("small", small));
        return sign;
    }

    private static UIText text(String name, String words) {
        UIText text = new UIText(words);
        text.addClass(name);
        return text;
    }
}
