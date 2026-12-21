package com.example.lobbyvariations;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

import java.util.Arrays;

import com.crystalgui.style.sheet.StyleSheetRegistry;

public final class AlertPage extends UIElement {

    private int players = 7;

    public AlertPage() {
        addClass("lobby-page");

        UIElement spinner = new UIElement();
        spinner.addClass("spinner");
        UIElement searching = new UIElement();
        searching.addClass("searching");
        searching.append(spinner, new UIText("Finding a game"));

        UIText count = new UIText(players + " of 10 players");
        count.addClass("count");

        Button hold = new Button("Pause");
        Button join = new Button("Someone joins");
        UIElement buttons = new UIElement();
        buttons.addClass("buttons");
        buttons.append(hold, join);

        Button alert = new Button("Alert");
        buttons.append(alert);
        UIElement dot = new UIElement();
        dot.addClass("dot");

        append(searching, count, buttons, dot);

        // Alert recolours the blink, and the dot changes at once, without starting again
        alert.onPressed.connect(() -> StyleSheetRegistry.of("lobby:lobby")
                .keyframesRule("blink").findRule("from").setProperty("background-color", "#ff4b4b"));

        // Pause holds the ring's animation where it is, and Play runs it on from there
        hold.onPressed.connect(() -> {
            for (Animation spin : spinner.getAnimations()) {
                if (spin.playState() == Animation.PlayState.PAUSED) {
                    spin.play();
                    hold.setText("Pause");
                } else {
                    spin.pause();
                    hold.setText("Play");
                }
            }
        });

        // A new count, and an animation made in Java that flashes it yellow
        join.onPressed.connect(() -> {
            if (players == 10) {
                return;
            }
            players++;
            count.setText(players + " of 10 players");
            count.animate(
                    Arrays.asList(Keyframe.at(0).set("color", "#ffd60a"), Keyframe.at(1).set("color", "#d6d6dc")),
                    EffectTiming.of(900));
        });
    }
}
