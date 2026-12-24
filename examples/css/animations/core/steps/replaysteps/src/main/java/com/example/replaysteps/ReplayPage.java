package com.example.replaysteps;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.Slider;
import com.crystalgui.widget.text.UIText;

/** The replay as it is after one of the first three steps, for the pictures. */
public final class ReplayPage extends UIElement {

    private final int step;

    /** How long the replay is, in milliseconds. */
    private static final float LENGTH = 6000;

    private final UIElement ball = box("ball");
    /** The whole scene: the pitch with everybody on it, the score, the clock and the crowd. */
    private final UIElement scene = box("scene",
            box("board", new UIText("Lakeside"), box("score"), new UIText("Old Town"), box("clock")),
            box("pitch", box("player leo", new UIText("L")), box("player priya", new UIText("P")),
                    box("player keeper", new UIText("K")), ball, box("goal", new UIText("GOAL!"))),
            box("crowd", box("loud")));

    private final Slider bar = new Slider();
    private final Button play = new Button("Pause");
    private final Button slow = new Button("Slow");
    private final Button back = new Button("Backwards");
    private final Button again = new Button("Watch again");

    /** While somebody holds the bar. */
    private boolean dragging;
    private boolean isSlow;
    private boolean begun;

    public ReplayPage(int step) {
        this.step = step;
        addClass("page");
        again.addClass("again");
        append(scene, bar, box("buttons", play, slow, back, again));

        play.onPressed.connect(() -> playOrPause());
        slow.onPressed.connect(() -> slowOrNot());
        back.onPressed.connect(() -> turnRound());
        again.onPressed.connect(() -> watchAgain());

        bar.onDragging.connect(held -> dragging = held);
        bar.attachListener(share -> {
            if (dragging) {
                moveTo(share);
            }
        });

        // The first time that the ball sets off
        ball.onAnimation.connect(event -> {
            if (!begun) {
                begun = true;
                started();
            }
        });
    }

    /** Play and Pause are the same button. */
    private void playOrPause() {
        boolean running = ball.getAnimation("ball").playState() == Animation.PlayState.RUNNING;
        for (Animation each : step == 1 ? ball.getAnimations() : scene.getAnimations(true)) {
            if (running) {
                each.pause();
            } else {
                each.play();
            }
        }
        play.setText(running ? "Play" : "Pause");
    }

    /** Somebody dragged the bar: 0 is its left end, and 1 is its right end. */
    private void moveTo(float share) {
        for (Animation each : scene.getAnimations(true)) {
            each.currentTime(share * LENGTH);
        }
    }

    /** The replay has begun, so there's an animation to listen to. */
    private void started() {
        if (step < 4) {
            return;
        }
        ball.getAnimation("ball").onUpdate.connect(now -> {
            if (!dragging) {
                bar.setValue((float) (now.currentTime() / LENGTH));
            }
        });
        ball.getAnimation("ball").onFinish.connect(done -> again.addClass("shown"));
    }

    private void slowOrNot() {
        isSlow = !isSlow;
        slow.setText(isSlow ? "Normal speed" : "Slow");
        for (Animation each : scene.getAnimations(true)) {
            each.updatePlaybackRate(isSlow ? 0.25 : 1);
        }
    }

    private void turnRound() {
        for (Animation each : scene.getAnimations(true)) {
            each.reverse();
        }
    }

    private void watchAgain() {
        again.removeClass("shown");
        for (Animation each : scene.getAnimations(true)) {
            each.playbackRate(1);
            each.currentTime(0);
            each.play();
        }
        play.setText("Pause");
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
