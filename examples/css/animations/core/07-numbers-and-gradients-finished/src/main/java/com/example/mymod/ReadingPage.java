package com.example.mymod;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

public final class ReadingPage extends UIElement {

    private final UIElement card = box("card",
            text("title", "Mia's year in reading"),
            box("middle", box("glow"), box("ring"), box("words", box("number"), text("small", "hours"))),
            box("line", box("books"), text("small", "books, and a goal of 300 hours")));

    public ReadingPage() {
        addClass("page");
        Button show = new Button("Show my year");
        show.onPressed.connect(() -> {
            card.toggleClass("on", !card.hasClass("on"));
            card.setVariable("--hours", card.hasClass("on") ? "" + hoursRead() : "0");
        });
        append(card, show);
    }

    /** What Mia really read. A real app would add this up from somewhere. */
    private static int hoursRead() {
        int[] seasons = {58, 31, 44, 79};
        int all = 0;
        for (int hours : seasons) {
            all += hours;
        }
        return all;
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
