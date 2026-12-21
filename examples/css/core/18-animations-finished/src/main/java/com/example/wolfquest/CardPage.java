package com.example.wolfquest;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.AnimationPhase;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

public final class CardPage extends UIElement {

    public CardPage() {
        addClass("stage");

        // The light is there twice: once for the glow behind the card, and once for its edge
        UIElement glow = box("glow", box("light"));
        UIElement edge = box("edge", box("light"));

        UIElement live = box("live", box("dot", box("ping")), text("", "Live"), text("players", "7 of 10 players"));
        UIElement words = box("text", text("name", "Moon Gate"), text("about", "Hide and seek, on until 9 pm"));
        Button join = new Button("Join");
        join.addClass("join");

        UIElement face = box("face", box("photo"), box("dim"), live, words, join, box("shine"));
        UIElement card = box("card", glow, edge, face);
        append(card);

        // Pressing Join flares the glow, or starts the flare again if it's already going
        join.onPressed.connect(() -> {
            for (Animation each : glow.getAnimations()) {
                if ("flare".equals(each.animationName())) {
                    each.currentTime(0);
                }
            }
            card.addClass("joining");
        });

        // Once the flare is over, the class comes off, so the next press can put it back
        glow.onAnimation.connect(event -> {
            if (event.name().equals("flare") && event.phase() == AnimationPhase.END) {
                card.removeClass("joining");
            }
        });
    }

    private static UIElement box(String name, UIElement... inside) {
        UIElement box = new UIElement();
        box.addClass(name);
        for (UIElement each : inside) {
            box.append(each);
        }
        return box;
    }

    private static UIText text(String name, String words) {
        UIText text = new UIText(words);
        if (!name.isEmpty()) {
            text.addClass(name);
        }
        return text;
    }
}
