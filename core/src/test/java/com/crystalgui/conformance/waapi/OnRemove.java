package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import java.util.ArrayList;
import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.ui.dom.UIElement;

final class OnRemove extends WaapiPage {

    OnRemove() {
        super("web-animations/interfaces/Animation/onremove.html");
        test("onremove event is fired when replaced animation is removed.", () -> {
            UIElement div = createDiv();
            Animation a = filling(div);
            Animation b = filling(div);
            List<String> heard = new ArrayList<>();
            b.onFinish.connect(x -> heard.add("finished"));
            a.onRemove.connect(x -> heard.add(x.replaceState() + " at " + x.currentTime()));
            frames(3);
            assertEquals(List.of("finished", "REMOVED at 1.0"), heard);
        });
        test("onremove events are fired in the correct order", () -> {
            UIElement div = createDiv();
            Animation a = filling(div), b = filling(div), c = filling(div), d = filling(div);
            StringBuilder removed = new StringBuilder();
            a.onRemove.connect(x -> removed.append('A'));
            b.onRemove.connect(x -> removed.append('B'));
            c.onRemove.connect(x -> removed.append('C'));
            d.onRemove.connect(x -> removed.append('D'));
            frames(2);
            assertEquals("ABC", removed.toString());
        });
    }

    private Animation filling(UIElement div) {
        return animate(div, EffectTiming.of(1).fill(EffectTiming.Fill.FORWARDS), Keyframe.at(0).set("opacity", "1"),
                Keyframe.at(1).set("opacity", "1"));
    }
}
