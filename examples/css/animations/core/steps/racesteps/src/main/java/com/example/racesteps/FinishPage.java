package com.example.racesteps;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.GroupEffect;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.style.animation.SequenceEffect;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

import java.util.Arrays;

/** The end of a race: a place, three numbers and a stamp. */
public final class FinishPage extends UIElement {

    private final int step, titleTakes;

    private final UIElement title = box("title", text("place", "2nd"), text("of", "of 8"));
    private final UIElement speed = box("stat speed", text("label", "km/h at your fastest"));
    private final UIElement drift = box("stat drift", text("label", "seconds of drifting"));
    private final UIElement points = box("stat points", text("label", "points"));
    private final UIElement stamp = box("stamp", new UIText("NEW RECORD"));
    /** The whole scene, once it has been played. */
    private Animation scene;

    public FinishPage(int step, int titleTakes) {
        this.step = step;
        this.titleTakes = titleTakes;
        addClass("page");
        Button again = new Button("Once more");
        again.onPressed.connect(() -> play());
        Button leave = new Button("Continue");
        leave.addClass("leave");
        leave.onPressed.connect(() -> leave());

        append(box("shade"), title, box("stats", speed, drift, points), stamp, box("buttons", again, leave));
        onMouseDown.attachListener((el, press) -> {
            if (scene != null) {
                scene.finish();
            }
        }, false, true);
        play();
    }

    /** Plays the whole scene from its start. */
    private void play() {
        if (scene != null) {
            scene.cancel();
        }
        if (step == 1) {
            title.animate(land());
            speed.animate(count(speed, 500));
            return;
        }
        scene = new Animation(new SequenceEffect(
                Arrays.asList(land(), step == 2 ? count(speed, 0) : countAll()),
                EffectTiming.auto().fill(EffectTiming.Fill.BOTH)));
        scene.play();
    }

    private KeyframeEffect land() {
        return new KeyframeEffect(title, Arrays.asList(
                Keyframe.at(0).set("opacity", "0").set("scale", "3")),
                EffectTiming.of(titleTakes).easing("ease-in").fill(EffectTiming.Fill.BOTH));
    }

    private KeyframeEffect count(UIElement stat, int wait) {
        return new KeyframeEffect(stat, Arrays.asList(
                Keyframe.at(0).set("opacity", "0").set("--shown", "0")),
                EffectTiming.of(900).easing("ease-out").delay(wait).fill(EffectTiming.Fill.BOTH));
    }

    private GroupEffect countAll() {
        return new GroupEffect(
                Arrays.asList(count(speed, 0), count(drift, 150), count(points, 300)),
                EffectTiming.auto().fill(EffectTiming.Fill.BOTH));
    }

    /** Packs it all away again. */
    private void leave() {
        if (scene.playbackRate() > 0) {
            scene.playbackRate(-2);
            scene.play();
        }
    }

    private static UIText text(String name, String words) {
        UIText text = new UIText(words);
        text.addClass(name);
        return text;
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
