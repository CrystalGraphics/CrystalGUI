package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import java.util.ArrayList;
import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.ui.dom.UIElement;

final class Persist extends WaapiPage {

    Persist() {
        super("web-animations/interfaces/Animation/persist.html");
        test("Allows an animation to be persisted after being removed", () -> {
            UIElement div = createDiv();
            Animation a = filling(div);
            filling(div);
            List<Animation> removed = new ArrayList<>();
            a.onRemove.connect(removed::add);
            frames(3);
            assertEquals(1, removed.size());
            assertEquals(Animation.ReplaceState.REMOVED, a.replaceState());
            a.persist();
            assertEquals(Animation.ReplaceState.PERSISTED, a.replaceState());
        });
        test("Allows an animation to be persisted before being removed", () -> {
            UIElement div = createDiv();
            Animation a = filling(div);
            filling(div);
            a.persist();
            finished(a);
            assertEquals(Animation.ReplaceState.PERSISTED, a.replaceState());
        });
    }

    private Animation filling(UIElement div) {
        return animate(div, EffectTiming.of(1).fill(EffectTiming.Fill.FORWARDS), Keyframe.at(0).set("opacity", "1"),
                Keyframe.at(1).set("opacity", "1"));
    }
}
