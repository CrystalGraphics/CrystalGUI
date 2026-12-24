package com.example.leaving;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;

final class LeavingPage extends UIElement {

    LeavingPage() {
        addClass("players");
        for (String who : new String[] {"Leo", "Mia", "Noah"}) {
            Button name = new Button(who);
            name.addClass("name");
            name.exitOnRemove(true);
            name.onPressed.connect(() -> name.removeSelf());
            append(name);
        }
    }
}
