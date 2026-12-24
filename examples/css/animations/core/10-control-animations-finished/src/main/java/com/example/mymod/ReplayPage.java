package com.example.mymod;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.Slider;
import com.crystalgui.widget.text.UIText;

public final class ReplayPage extends UIElement {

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
    /** Whether it was playing when they took the bar. */
    private boolean wasRunning;
    private boolean isSlow;
    private boolean begun;

    public ReplayPage() {
        addClass("page");
        again.addClass("again");
        append(scene, bar, box("buttons", play, slow, back, again));

        play.onPressed.connect(() -> playOrPause());
        slow.onPressed.connect(() -> slowOrNot());
        back.onPressed.connect(() -> turnRound());
        again.onPressed.connect(() -> watchAgain());

        bar.onDragging.connect(held -> {
            dragging = held;
            hold(held);
        });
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
        for (Animation each : scene.getAnimations(true)) {
            if (running) {
                each.pause();
            } else {
                each.play();
            }
        }
        goes(!running);
    }

    /** Somebody dragged the bar: 0 is its left end, and 1 is its right end. */
    private void moveTo(float share) {
        for (Animation each : scene.getAnimations(true)) {
            each.currentTime(share * LENGTH);
        }
    }

    /** Somebody took the bar, or let it go. */
    private void hold(boolean held) {
        if (held) {
            wasRunning = ball.getAnimation("ball").playState() == Animation.PlayState.RUNNING;
        }
        boolean goesOn = !held && wasRunning && bar.getValue() < 1;
        for (Animation each : scene.getAnimations(true)) {
            if (held) {
                each.pause();
            } else if (goesOn) {
                each.play();
            }
        }
        goes(goesOn);
    }

    /** The replay has begun, so there's an animation to listen to. */
    private void started() {
        ball.getAnimation("ball").onUpdate.connect(now -> {
            if (!dragging) {
                bar.setValue((float) (now.currentTime() / LENGTH));
            }
        });
        ball.getAnimation("ball").onFinish.connect(done -> {
            goes(false);
            again.addClass("shown");
        });
    }

    private void slowOrNot() {
        isSlow = !isSlow;
        slow.setText(isSlow ? "Normal speed" : "Slow");
        for (Animation each : scene.getAnimations(true)) {
            each.updatePlaybackRate(each.playbackRate() * (isSlow ? 0.25 : 4));
        }
    }

    private void turnRound() {
        for (Animation each : scene.getAnimations(true)) {
            each.reverse();
        }
        goes(true);
    }

    private void watchAgain() {
        for (Animation each : scene.getAnimations(true)) {
            each.playbackRate(isSlow ? 0.25 : 1);
            each.currentTime(0);
            each.play();
        }
        goes(true);
    }

    /** What the buttons say, now that the replay goes on or stands still. */
    private void goes(boolean on) {
        play.setText(on ? "Pause" : "Play");
        again.removeClass("shown");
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
