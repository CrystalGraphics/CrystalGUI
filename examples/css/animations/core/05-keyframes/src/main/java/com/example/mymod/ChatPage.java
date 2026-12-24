package com.example.mymod;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

public final class ChatPage extends UIElement {

    public ChatPage() {
        addClass("page");
        addClass("loading");

        // Pretends that the messages have come, or that they're on their way again
        Button arrive = new Button("Arrive");
        arrive.onPressed.connect(() -> toggleClass("loading", !hasClass("loading")));

        append(box("head", box("face", new UIText("M")), box("online", box("ripple"), box("green")), new UIText("Mia"), arrive),
                box("waiting", box("line"), box("line short")),
                box("messages", bubble("Are you there yet?"), bubble("Send me a picture!")),
                box("photo", box("ring")),
                box("typing", box("dot"), box("dot"), box("dot")),
                box("answer", bubble("Oh, it's lovely. Is it cold?")));
    }

    private static UIElement bubble(String words) {
        return box("bubble", new UIText(words));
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
