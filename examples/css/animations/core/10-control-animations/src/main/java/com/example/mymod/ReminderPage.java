package com.example.mymod;

import com.crystalgui.style.animation.AnimationPhase;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

/** A note with a line that runs down. When it's empty, the note leaves. */
public final class ReminderPage extends UIElement {

    public ReminderPage() {
        addClass("page");
        Button remind = new Button("Remind me");
        remind.onPressed.connect(() -> append(makeNote()));
        append(remind);
    }

    private static UIElement makeNote() {
        UIElement line = new UIElement();
        line.addClass("line");

        UIElement note = new UIElement();
        note.addClass("note");
        note.append(new UIText("Choir at seven. Bring the blue folder."), line);
        note.exitOnRemove(true);

        line.onAnimation.connect(event -> {
            if (event.phase() == AnimationPhase.END) {
                note.removeSelf();
            }
        });
        return note;
    }
}
