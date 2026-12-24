package com.example.mymod;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

public final class EditorPage extends UIElement {

    private final UIElement corner = box("corner");
    private int sent;

    public EditorPage() {
        addClass("page");

        Button send = new Button("Send one");
        send.onPressed.connect(() -> {
            UIElement note = makeNote();
            corner.append(note);
            document().scheduler().after(note, 5, note::removeSelf);
        });
        Button bell = new Button("Earlier");
        UIElement earlier = box("earlier", old("Priya liked your photo", "Yesterday"), old("Backed up 96 photos", "Monday"));
        bell.onPressed.connect(() -> earlier.toggleClass("open", !earlier.hasClass("open")));

        append(box("bar", new UIText("lake.png"), box("buttons", send, bell)), box("photo"), earlier, corner);
    }

    /** The next notification. There are three, and then it's the first one's turn again. */
    private UIElement makeNote() {
        String[][] notes = {
                {"check", "", "Export finished", "It's in your pictures"},
                {"person", "M", "Mia joined your album", "Say hello"},
                {"cloud", "", "Backed up 214 photos", "Just now"},
        };
        String[] about = notes[sent++ % notes.length];

        UIElement badge = box("badge", new UIText(about[1]));
        badge.addClass(about[0]);
        Button close = new Button("×");
        close.addClass("close");

        UIElement note = box("note", badge, words(about[2], about[3]), close);
        note.exitOnRemove(true);
        close.onPressed.connect(() -> note.removeSelf());
        return note;
    }

    private static UIElement words(String title, String more) {
        UIText name = new UIText(title);
        name.addClass("title");
        return box("words", name, new UIText(more));
    }

    private static UIElement old(String title, String when) {
        return box("old", words(title, when));
    }

    private static UIElement box(String name, UIElement... inside) {
        UIElement box = new UIElement();
        box.addClass(name);
        box.append(inside);
        return box;
    }
}
