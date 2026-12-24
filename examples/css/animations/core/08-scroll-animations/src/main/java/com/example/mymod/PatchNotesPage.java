package com.example.mymod;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.scroll.ScrollerView;
import com.crystalgui.widget.text.UIText;

public final class PatchNotesPage extends UIElement {

    public PatchNotesPage() {
        addClass("page");

        UIElement stamp = box("stamp", new UIText("NEW"));
        UIElement fishing = card("Ice fishing", "Cut a hole, sit down, and wait. Some of what lives down there is worth a lot.");
        fishing.append(stamp);

        ScrollerView notes = new ScrollerView();
        notes.addClass("notes");
        notes.append(box("frame", box("harbour")),
                text("intro", "Winter has come to the harbour, and the sea has frozen over. You can walk out to the ships now."),
                card("The lighthouse", "Climb it to see the whole bay. At night, its light keeps the wolves away."),
                card("Sledges", "Pull up to three chests behind you. They're faster on ice, and slower on snow."),
                fishing,
                card("Warmer coats", "Coats made from wool now keep you warm for twice as long."),
                card("A quieter wind", "You can turn the wind down in the settings, without losing the music."),
                card("Fixed: lost boats", "Boats no longer drift away while you're asleep."),
                card("Fixed: floating snow", "Snow falls down again when you take away what's under it."),
                text("intro", "Thank you for playing. See you on the ice!"));

        append(box("head", text("title", "The Frozen Harbour"), box("line")), notes);
    }

    private static UIElement card(String title, String words) {
        return box("card", text("name", title), new UIText(words));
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
