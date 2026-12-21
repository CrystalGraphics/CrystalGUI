package com.example.queue;

import com.crystalgui.style.animation.AnimationPhase;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

/** Two columns that each show their notes one at a time: the next appears when the last one's animation ends. */
final class QueuePage extends UIElement {

    private static final String[] NOTES = {"Home set", "Fang joined", "Level 13"};

    QueuePage() {
        addClass("queue-page");
        append(column("now", "animation-delay-end: 0s"), column("later", "animation-delay-end: 0.8s"));
    }

    private static UIElement column(String kind, String label) {
        UIElement column = new UIElement();
        column.addClass("column");
        column.addClass(kind);
        UIText title = new UIText(label);
        title.addClass("label");
        UIElement area = new UIElement();
        area.addClass("area");
        column.append(title, area);
        show(area, 0);
        return column;
    }

    private static void show(UIElement area, int index) {
        UIText note = new UIText(NOTES[index % NOTES.length]);
        note.addClass("note");
        note.onAnimation.connect(event -> {
            if (event.name().equals("visit") && event.phase() == AnimationPhase.END) {
                // At the next frame: removing an element inside its own animation's END currently breaks the frame
                note.document().post(() -> {
                    note.removeSelf();
                    show(area, index + 1);
                });
            }
        });
        area.append(note);
    }
}
