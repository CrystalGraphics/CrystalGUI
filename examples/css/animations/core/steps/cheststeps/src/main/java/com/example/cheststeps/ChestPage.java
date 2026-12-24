package com.example.cheststeps;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.Composite;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;
import org.joml.Vector2f;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Steps 1 to 4 are the lesson's, 5 is its step 5 without ADD, 6 is all of it, and 7 and 8 leave a copy at every moment. */
public final class ChestPage extends UIElement {

    private final int step;

    private static final String[] LOOT = {"key", "potion", "ruby", "map", "lantern", "purse"};

    private final UIElement chest = box("chest");
    private final UIText count = new UIText("0");
    private final UIElement bag = box("bag");
    /** What's still in the chest, by its name. */
    private final Map<String, UIElement> left = new HashMap<>();
    private int carried;

    public ChestPage(int step) {
        this.step = step;
        addClass("page");
        count.addClass("count");
        bag.append(count);

        Button all = new Button("Take all");
        all.onPressed.connect(() -> takeAll());
        Button fill = new Button("Fill it again");
        fill.onPressed.connect(() -> fill());

        append(chest, box("bottom", all, fill, bag));
        fill();
    }

    private void take(String name, int wait) {
        if (step == 1) {
            landed();
            return;
        }
        Vector2f from = left.get(name).centreIn(this);
        Vector2f to = bag.centreIn(this);
        takeOut(name);
        if (step >= 7) {
            for (int moment = 0; moment < 450; moment += 45) {
                for (Animation each : fly(name, from, to, 0)) {
                    each.pause();
                    each.currentTime(moment);
                }
            }
            return;
        }
        fly(name, from, to, wait);
        if (step == 2) {
            landed();
        }
    }

    private List<Animation> fly(String name, Vector2f from, Vector2f to, int wait) {
        UIElement copy = box("flying " + name);
        append(copy);
        EffectTiming timing = EffectTiming.of(450).delay(wait).fill(step == 2 ? EffectTiming.Fill.NONE : EffectTiming.Fill.BOTH);
        Animation flight = copy.animate(Arrays.asList(
                Keyframe.at(0).set("translate", px(from)),
                Keyframe.at(1).set("translate", px(to)).set("scale", step == 2 ? "1" : "0.35")), timing);
        if (step > 2 && step < 7) {
            flight.onFinish.connect(done -> {
                copy.removeSelf();
                landed();
            });
        }
        if (step >= 4 && step != 7) {
            copy.animate(Arrays.asList(
                    Keyframe.at(0).set("transform", "translateY(0px)").easing("ease-out"),
                    Keyframe.at(0.5).set("transform", "translateY(-90px)").easing("ease-in"),
                    Keyframe.at(1).set("transform", "translateY(0px)")), timing);
        }
        return copy.getAnimations();
    }

    private void landed() {
        carried++;
        count.setText("" + carried);
        count.animate(600,
                Keyframe.at(0).set("background", "#ffd257").set("scale", "1.5"),
                Keyframe.at(1).set("background", "#16131c").set("scale", "1"));
        if (step >= 5) {
            Composite how = step == 5 ? Composite.REPLACE : Composite.ADD;
            bag.animate(260,
                    Keyframe.at(0.35).set("translate", "0 12px").composite(how),
                    Keyframe.at(1).set("translate", "0 0").composite(how));
        }
    }

    private void takeAll() {
        int wait = 0;
        for (String name : LOOT) {
            if (left.containsKey(name)) {
                take(name, wait);
                wait += 90;
            }
        }
    }

    /** Puts all six back, and empties the backpack. Not while one is still on its way. */
    private void fill() {
        boolean flying = carried + left.size() < LOOT.length;
        if (flying && !chest.children().isEmpty()) {
            return;
        }
        chest.removeAll();
        left.clear();
        for (String name : LOOT) {
            UIElement item = box("item " + name);
            item.onMouseDown.attachListener((el, press) -> {
                if (left.containsKey(name)) {
                    take(name, 0);
                }
            }, false, true);
            left.put(name, item);
            chest.append(item);
        }
        carried = 0;
        count.setText("0");
    }

    /** The place in the chest is empty now. */
    private void takeOut(String name) {
        left.remove(name).addClass("empty");
    }

    /** A spot, written as CSS has it: "120px 80px". */
    private static String px(Vector2f spot) {
        return spot.x + "px " + spot.y + "px";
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
