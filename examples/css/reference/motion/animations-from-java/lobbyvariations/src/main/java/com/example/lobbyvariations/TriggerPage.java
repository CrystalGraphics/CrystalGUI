package com.example.lobbyvariations;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

import java.util.Arrays;

import com.crystalgraphics.easing.CgEasings;
import com.crystalgui.style.animation.AnimationRange;
import com.crystalgui.style.animation.AnimationTimeline;
import com.crystalgui.style.animation.AnimationTrigger;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.style.animation.TimelineTrigger;
import com.crystalgui.style.animation.ViewTimeline;
import com.crystalgui.widget.scroll.ScrollerView;

public final class TriggerPage extends UIElement {

    private int players = 7;

    public TriggerPage() {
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

        ScrollerView cards = new ScrollerView();
        cards.addClass("cards");
        append(searching, count, buttons, cards);

        // Each card rises once all of it has scrolled into view
        for (String game : new String[] {"Moon Gate", "Riverside", "Cherry Grove", "Old Mill", "Frost Peak"}) {
            UIElement card = new UIElement();
            card.addClass("game-card");
            card.append(new UIText(game));
            cards.append(card);

            card.onConnected(() -> {
                Animation rise = card.animate(new KeyframeEffect(card, Arrays.asList(
                        Keyframe.at(0).set("transform", "translateY(24px)").set("opacity", "0"), Keyframe.at(1)),
                        EffectTiming.of(500).easing(CgEasings.EASE_OUT).fill(EffectTiming.Fill.BOTH)));
                TimelineTrigger seen = new TimelineTrigger(new ViewTimeline(card, AnimationTimeline.Axis.BLOCK, null, null),
                        AnimationRange.parse("contain"), AnimationRange.NORMAL);
                seen.addAnimation(rise, AnimationTrigger.Action.PLAY_ONCE, AnimationTrigger.Action.NONE);
            });
        }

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
