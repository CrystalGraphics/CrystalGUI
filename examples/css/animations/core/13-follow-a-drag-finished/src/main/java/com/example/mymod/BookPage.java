package com.example.mymod;

import com.crystalgui.style.animation.AnimationTimeline;
import com.crystalgui.style.animation.DrivenTimeline;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

/** A book whose page follows your hand, and falls to the nearer side. */
public final class BookPage extends UIElement {

    public BookPage() {
        addClass("page");
        UIElement leaf = box("leaf",
                box("side front", text("chapter", "3"), text("words", "The harbour was white. Nobody had seen it like that before.")),
                box("side back", text("chapter", "4"), text("words", "By noon, all of us had walked out to the ships.")));
        append(box("book",
                box("side left", text("words", "It had been cold for weeks, and still nobody spoke of ice.")),
                box("side right", text("words", "The captain made tea, and asked if we were staying.")),
                leaf));

        DrivenTimeline turn = new DrivenTimeline(this);
        DrivenTimeline.publish(this, "--turn", turn);
        turn.followDrag(leaf, AnimationTimeline.Axis.X, -400);
    }

    private static UIText text(String name, String words) {
        UIText text = new UIText(words);
        text.addClass(name);
        return text;
    }

    private static UIElement box(String names, UIElement... inside) {
        UIElement box = new UIElement();
        for (String name : names.split(" ")) {
            box.addClass(name);
        }
        box.append(inside);
        return box;
    }
}
