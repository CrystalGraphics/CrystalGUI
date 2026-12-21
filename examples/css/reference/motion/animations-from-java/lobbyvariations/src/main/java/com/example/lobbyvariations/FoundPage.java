package com.example.lobbyvariations;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

import java.util.Arrays;

import com.crystalgui.style.animation.AnimationTimeline;
import com.crystalgui.style.animation.GroupEffect;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.style.animation.SequenceEffect;

public final class FoundPage extends UIElement {

    private Animation found;

    public FoundPage() {
        addClass("lobby-page");

        UIElement spinner = new UIElement();
        spinner.addClass("spinner");
        UIElement searching = new UIElement();
        searching.addClass("searching");
        searching.append(spinner, new UIText("Finding a game"));

        UIText count = new UIText("10 of 10 players");
        count.addClass("count");

        UIText ready = new UIText("Game found!");
        ready.addClass("found");

        Button show = new Button("Game found");
        UIElement buttons = new UIElement();
        buttons.addClass("buttons");
        buttons.append(show);

        append(ready, searching, count, buttons);

        // The search fades out, then the title drops in while the count turns yellow
        SequenceEffect steps = new SequenceEffect(Arrays.asList(
                new KeyframeEffect(searching, Arrays.asList(
                        Keyframe.at(0).set("opacity", "1"),
                        Keyframe.at(1).set("opacity", "0")),
                        EffectTiming.of(300).fill(EffectTiming.Fill.FORWARDS)),
                new GroupEffect(Arrays.asList(
                        new KeyframeEffect(ready, Arrays.asList(
                                Keyframe.at(0).set("opacity", "0").set("transform", "translateY(-16px)"),
                                Keyframe.at(1).set("opacity", "1").set("transform", "translateY(0px)")),
                                EffectTiming.of(400).fill(EffectTiming.Fill.FORWARDS)),
                        new KeyframeEffect(count, Arrays.asList(
                                Keyframe.at(0).set("color", "#d6d6dc"),
                                Keyframe.at(1).set("color", "#ffd60a")),
                                EffectTiming.of(400).fill(EffectTiming.Fill.FORWARDS))),
                        EffectTiming.auto().fill(EffectTiming.Fill.FORWARDS))),
                EffectTiming.auto().fill(EffectTiming.Fill.FORWARDS));

        // The first press plays the three as one, the next plays them all backwards
        show.onPressed.connect(() -> {
            if (found == null) {
                found = new Animation(steps, AnimationTimeline.AUTO);
                found.play();
                show.setText("Back to searching");
            } else {
                found.reverse();
                show.setText(found.playbackRate() > 0 ? "Back to searching" : "Game found");
            }
        });
    }
}
