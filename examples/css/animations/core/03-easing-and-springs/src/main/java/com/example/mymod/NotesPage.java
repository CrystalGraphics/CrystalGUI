package com.example.mymod;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

public final class NotesPage extends UIElement {

    public NotesPage() {
        addClass("page");

        UIElement menu = box("menu", choice("Note", "yellow"), choice("Checklist", "green"),
                choice("Photo", "blue"), choice("Voice memo", "red"));
        UIElement plus = box("plus", new UIText("+"));

        // The button and its menu together, so that one class on them says whether it's open
        UIElement add = box("add", menu, plus);
        plus.onMouseDown.attachListener((el, press) -> add.toggleClass("open", !add.hasClass("open")), false, true);

        append(note("Packing for the lake", "Tent, torch, two jumpers, the good mugs"),
                note("Ideas for Priya's birthday", "A picnic, if it doesn't rain"),
                note("Soup", "Leeks, potatoes, more pepper than last time"),
                add);
    }

    private static UIElement note(String title, String words) {
        UIText name = new UIText(title);
        name.addClass("title");
        return box("note", name, new UIText(words));
    }

    private static UIElement choice(String name, String colour) {
        UIElement dot = box("dot");
        dot.addClass(colour);
        return box("choice", dot, new UIText(name));
    }

    private static UIElement box(String name, UIElement... inside) {
        UIElement box = new UIElement();
        box.addClass(name);
        box.append(inside);
        return box;
    }
}
