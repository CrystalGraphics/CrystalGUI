package com.example.mymod;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

public final class SettingsPage extends UIElement {

    public SettingsPage() {
        addClass("page");
        addClass("night");

        UIElement sky = box("sky", box("sun", box("bite")));

        // Night mode switches a class on the whole page as well as its own
        UIElement night = row("Night mode", true);
        night.onMouseDown.attachListener((el, press) -> flip(this, "night"), false, true);

        UIElement speakers = box("speakers");
        UIElement head = box("row", new UIText("Speakers"), box("arrow"));
        head.onMouseDown.attachListener((el, press) -> flip(speakers, "open"), false, true);
        speakers.append(head, box("drawer", detail("Volume", "70%"), detail("Output", "Headphones")));

        append(sky, night, row("Game sounds", true), row("Friends can join", false), speakers);
    }

    /** A line with a switch at its end. A press anywhere on the line flips the switch. */
    private static UIElement row(String name, boolean on) {
        UIElement toggle = box("toggle", box("knob"));
        toggle.toggleClass("on", on);
        UIElement row = box("row", new UIText(name), toggle);
        row.onMouseDown.attachListener((el, press) -> flip(toggle, "on"), false, true);
        return row;
    }

    private static UIElement detail(String name, String value) {
        UIText shown = new UIText(value);
        shown.addClass("value");
        return box("detail", new UIText(name), shown);
    }

    /** Takes the class away if the element has it, and adds it if it doesn't. */
    private static void flip(UIElement element, String name) {
        element.toggleClass(name, !element.hasClass(name));
    }

    private static UIElement box(String name, UIElement... inside) {
        UIElement box = new UIElement();
        box.addClass(name);
        box.append(inside);
        return box;
    }
}
