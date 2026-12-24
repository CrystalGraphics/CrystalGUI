package com.example.mymod;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

/** The end of a race: a place, three numbers and a stamp. */
public final class FinishPage extends UIElement {

    private final UIElement title = box("title", text("place", "2nd"), text("of", "of 8"));
    private final UIElement speed = box("stat speed", text("label", "km/h at your fastest"));
    private final UIElement drift = box("stat drift", text("label", "seconds of drifting"));
    private final UIElement points = box("stat points", text("label", "points"));
    private final UIElement stamp = box("stamp", new UIText("NEW RECORD"));

    public FinishPage() {
        addClass("page");
        Button again = new Button("Once more");
        again.onPressed.connect(() -> play());
        Button leave = new Button("Continue");
        leave.addClass("leave");
        leave.onPressed.connect(() -> leave());

        append(box("shade"), title, box("stats", speed, drift, points), stamp, box("buttons", again, leave));
        play();
    }

    /** Plays the whole scene from its start. */
    private void play() {
    }

    /** Packs it all away again. */
    private void leave() {
    }

    private static UIText text(String name, String words) {
        UIText text = new UIText(words);
        text.addClass(name);
        return text;
    }

    /** An element with these classes, with a space between them. */
    private static UIElement box(String names, UIElement... inside) {
        UIElement box = new UIElement();
        for (String name : names.split(" ")) {
            box.addClass(name);
        }
        box.append(inside);
        return box;
    }
}
