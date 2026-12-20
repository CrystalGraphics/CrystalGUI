package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

public final class AbilityPage extends UIElement {

    public AbilityPage() {
        addClass("stage");

        UIElement bar = new UIElement();
        bar.addClass("bar");
        bar.append(slot("ready", "🔥", "1", "Fireball", "Burns for 5 seconds"),
                slot("ready", "❄️", "2", "Frost ring", "Slows everything"),
                slot("cooling", "⚡", "3", "Storm", "Ready in 8 seconds"),
                slot("ready", "🐺", "4", "Call wolf", "A friend for a minute"),
                slot("locked", "🌙", "5", "Eclipse", "Opens at level 20"));

        // Each press starts or ends a fight, by giving the whole page the class "fighting" or taking it away
        Button fight = new Button("Fight!");
        fight.addClass("fight");
        fight.onPressed.connect(() -> toggleClass("fighting", !hasClass("fighting")));

        append(bar, fight);
    }

    // One slot: its picture, its key, and a tip that's hidden until somebody writes the CSS for it
    private static UIElement slot(String state, String icon, String key, String name, String does) {
        UIElement tip = new UIElement();
        tip.addClass("tip");
        tip.append(text("tip-name", name), text("tip-text", does));

        UIElement slot = new UIElement();
        slot.addClass("slot");
        slot.addClass(state);
        slot.append(text("icon", icon), text("key", key), tip);
        return slot;
    }

    private static UIText text(String name, String words) {
        UIText text = new UIText(words);
        text.addClass(name);
        return text;
    }
}
