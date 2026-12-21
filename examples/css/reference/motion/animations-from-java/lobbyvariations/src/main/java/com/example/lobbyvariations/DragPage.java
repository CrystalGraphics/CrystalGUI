package com.example.lobbyvariations;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

import java.util.Arrays;

import com.crystalgui.style.animation.DrivenTimeline;
import com.crystalgui.ui.service.Drag;

public final class DragPage extends UIElement {

    private int players = 7;

    public DragPage() {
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

        UIElement swipe = new UIElement();
        swipe.addClass("swipe");
        UIElement knob = new UIElement();
        knob.addClass("knob");
        swipe.append(knob, new UIText("Swipe when you're ready"));

        append(searching, count, buttons, swipe);

        // The knob's place and colour follow this timeline, and the drag moves it
        DrivenTimeline ready = new DrivenTimeline(swipe);
        DrivenTimeline.publish(swipe, "--ready", ready);

        knob.onMouseDown.attachListener((el, press) -> {
            float from = ready.at();
            Drag.start(knob, press.getPosition().x(), press.getPosition().y(), new Drag.Listener() {
                @Override
                public void onDragUpdate(float x, float y, float startX, float startY, float dx, float dy) {
                    // 256px is how far the knob travels from one end to the other
                    ready.follow(Math.max(0, Math.min(1, from + dx / 256)));
                }

                @Override
                public void onDragEnd(float x, float y, float velocityX, float velocityY) {
                    // Past halfway, or thrown that way, it springs to ready; otherwise back
                    float speed = velocityX / 256;
                    ready.release(ready.at() + speed * 0.2f > 0.5f ? 1 : 0, speed);
                }
            });
        }, false, false);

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
