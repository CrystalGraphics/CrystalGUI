package com.example.mymod;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

public final class FlashCardPage extends UIElement {

    public FlashCardPage() {
        addClass("desk");

        UIElement front = box("face", box("fox"), text("word", "der Fuchs"));
        front.addClass("front");
        UIElement back = box("face", text("word", "the fox"), text("hint", "You'd find one in a wood"));
        back.addClass("back");

        // The place stays still. Only the card in it moves
        UIElement place = box("place", box("card", front, back));
        place.onMouseDown.attachListener((el, press) -> place.toggleClass("turned", !place.hasClass("turned")), false, true);

        append(place, text("count", "Card 4 of 12"));
    }

    private static UIText text(String name, String words) {
        UIText text = new UIText(words);
        text.addClass(name);
        return text;
    }

    private static UIElement box(String name, UIElement... inside) {
        UIElement box = new UIElement();
        box.addClass(name);
        box.append(inside);
        return box;
    }
}
