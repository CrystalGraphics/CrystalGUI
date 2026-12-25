package com.example.mymod;

import java.util.Arrays;
import java.util.Random;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.Composite;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.transition.TransitionPhase;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.service.Drag;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

/** A prize stand at a fair: a wheel, a pack of stickers, and an album they go into. */
public final class StandPage extends UIElement {

    private static final String[] PRIZES = {"Sticker pack", "Lemonade", "Try again", "Balloon", "Sticker pack", "Pinwheel", "Try again", "Popcorn"};
    private static final String[] STICKERS = {"goose", "ice", "crab"};
    private static final String[] COLOURS = {"#f25f4c", "#ffd23f", "#2aa198", "#f7f3e3", "#4a7fd4"};

    private final UIElement wheel = box("wheel");
    private final UIElement turning = box("turning", wheel, box("hand"));
    private final UIElement pack = box("pack", box("glow"), box("lower"), box("strip"), box("flap"));
    private final UIElement stickers = box("stickers");
    private final UIElement sky = box("sky");
    private final Button spin = new Button("Spin");
    private final Random random = new Random(11);

    public StandPage() {
        addClass("page");
        for (int i = 0; i < PRIZES.length; i++) {
            UIElement slice = box("slice", text("prize", PRIZES[i]));
            slice.setVariable("--i", "" + i);
            wheel.append(slice);
        }
        for (int i = 0; i < PRIZES.length; i++) {
            UIElement peg = box("peg");
            peg.setVariable("--i", "" + i);
            wheel.append(peg);
        }
        spin.onPressed.connect(() -> spin());
        turning.onTransition.connect(event -> {
            if (event.phase() == TransitionPhase.END && hasClass("spinning")) {
                stopped();
            }
        });
        pack.onMouseDown.connect(press -> tear(press.getPosition().x(), press.getPosition().y()));

        for (String name : STICKERS) {
            UIElement sticker = box("sticker " + name, box("rays one"), box("rays two"), box("turner", box("side back"), box("side front")));
            sticker.onMouseDown.connect(press -> turnOver(sticker));
            stickers.append(sticker);
        }

        UIElement album = box("album", text("album-words", "Sticker album"), box("track", box("full")),
                box("badge", text("level old", "4"), text("level new", "5")));
        append(box("awning"), box("stand", turning, spin), text("tickets", "One ticket, one spin"),
                box("table", pack, stickers), album, sky);
        // A press anywhere shows how it ends
        onMouseDown.connect(press -> {
            if (hasClass("spinning") && !spin.isPressed()) {
                turning.getAnimations(true).forEach(Animation::finish);
            }
        });
    }

    /** The prize is chosen first. Then the wheel is told where to stop: five times round, and on to the prize. */
    private void spin() {
        if (hasClass("spinning") || hasClass("won")) {
            return;
        }
        int prize = 4;
        double middle = (prize + 0.5) / PRIZES.length;
        // Not quite in the middle, as with a real wheel
        turning.setVariable("--at", "" + (6 - middle + 0.035));
        addClass("spinning");
        spin.setEnabled(false);
        // Without a transition there's no end to wait for
        document().scheduler().after(this, 0.1, () -> {
            if (turning.getAnimations(true).isEmpty()) {
                stopped();
            }
        });
    }

    private void stopped() {
        removeClass("spinning");
        addClass("won");
    }

    /** The tear follows the pointer along the top of the pack. Nearly at the end, it comes off by itself. */
    private void tear(float x, float y) {
        if (pack.hasClass("open")) {
            return;
        }
        Drag.start(pack, x, y, new Drag.Listener() {
            @Override
            public void onDragUpdate(float nowX, float nowY, float startX, float startY, float across, float down) {
                float part = Math.max(0, Math.min(1, across / pack.box().width()));
                pack.setVariable("--tear", "" + part);
                if (part > 0.85f) {
                    open();
                }
            }

            @Override
            public void onDragEnd(float nowX, float nowY) {
                if (!pack.hasClass("open")) {
                    pack.setVariable("--tear", "0");
                }
            }

            @Override
            public void onDragCancel() {
                onDragEnd(0, 0);
            }
        }).measuredIn(this);
    }

    private void open() {
        if (!pack.hasClass("open")) {
            pack.setVariable("--tear", "1");
            pack.addClass("open");
            addClass("opened");
        }
    }

    private void turnOver(UIElement sticker) {
        if (sticker.hasClass("shown")) {
            return;
        }
        sticker.addClass("shown");
        if (sticker.hasClass("crab")) {
            // The rare one: a moment to see it, and then everything at once
            document().scheduler().after(this, 0.5, () -> {
                sticker.addClass("rare");
                addClass("party");
                confetti();
            });
        }
    }

    /** 60 pieces of paper, thrown from both lower corners. You'll write this one. */
    private void confetti() {
    }

    private static UIText text(String names, String words) {
        UIText text = new UIText(words);
        for (String name : names.split(" ")) {
            text.addClass(name);
        }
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
