package com.example.lobbyvariations;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

import java.util.Arrays;

import com.crystalgui.style.animation.AnimationTimeline;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.style.animation.ScrollTimeline;
import com.crystalgui.widget.scroll.ScrollerView;

public final class ScrollPage extends UIElement {

    private int players = 7;

    public ScrollPage() {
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

        UIElement read = new UIElement();
        read.addClass("read");
        ScrollerView rows = new ScrollerView();
        rows.addClass("rows");
        for (String game : new String[] {"Moon Gate", "Riverside", "Cherry Grove", "Old Mill", "Frost Peak",
                "Sunken Ship", "Desert Well", "Lantern Bay"}) {
            rows.append(new UIText(game));
        }

        append(searching, count, buttons, read, rows);

        // Once the bar is on screen, it fills as the list scrolls, from empty at the top to full at the bottom
        read.onConnected(() -> {
            ScrollTimeline scrolled = new ScrollTimeline(rows, AnimationTimeline.Axis.BLOCK);
            read.animate(new KeyframeEffect(read,
                    Arrays.asList(Keyframe.at(0).set("transform", "scaleX(0)"), Keyframe.at(1).set("transform", "scaleX(1)")),
                    EffectTiming.of(1)), scrolled);
        });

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
