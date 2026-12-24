package com.example.mymod;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

/** A group call. Join brings the next person in, and a press on a face lets them go. */
public final class CallPage extends UIElement {

    private static final String[] PEOPLE = {"Mia", "Noah", "Priya", "Leo"};

    private final UIElement faces = new UIElement();
    private int next;

    public CallPage() {
        addClass("room");
        faces.addClass("faces");
        for (int i = 0; i < 3; i++) {
            faces.append(makeFace());
        }

        Button join = new Button("Join");
        join.onPressed.connect(() -> faces.append(makeFace()));
        append(faces, join);
    }

    private UIElement makeFace() {
        String name = PEOPLE[next++ % PEOPLE.length];
        UIElement face = new UIElement();
        face.addClass("face");
        face.addClass(name.toLowerCase());
        face.append(new UIText(name.substring(0, 1)));

        face.exitOnRemove(true);
        face.onMouseDown.attachListener((el, press) -> face.removeSelf(), false, true);
        return face;
    }
}
