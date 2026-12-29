package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.ui.dom.UIElement;

final class CopyConstructorRevertLayer extends WaapiPage {

    CopyConstructorRevertLayer() {
        super("web-animations/interfaces/KeyframeEffect/copy-constructor-revert-layer.html");
        test("revert-layer in a keyframe follows the author value as it changes", () -> {
            UIElement target = sized("100px");
            KeyframeEffect effect = new KeyframeEffect(target, revertToWide(), steps());
            assertEquals("revert-layer is retained", "revert-layer", effect.keyframes().get(0).text().get("width"));
            pausedAtStart(effect);
            width(target, "150px");
            inline(target, "width", "120px");
            width(target, "160px");
        });
        test("revert-layer survives the copy constructor and resolves in the copy", () -> {
            UIElement target = sized("100px");
            KeyframeEffect source = new KeyframeEffect(target, revertToWide(), steps());
            Animation first = pausedAtStart(source);
            width(target, "150px");
            KeyframeEffect copy = new KeyframeEffect(source);
            assertEquals("revert-layer", copy.keyframes().get(0).text().get("width"));
            first.cancel();
            pausedAtStart(copy);
            width(target, "150px");
            inline(target, "width", "120px");
            width(target, "160px");
        });
    }

    private UIElement sized(String width) {
        UIElement target = createDiv();
        inline(target, "width", width);
        return target;
    }

    private static List<Keyframe> revertToWide() {
        return Keyframe.indexed().values("width", "revert-layer", "200px").build();
    }

    private static EffectTiming steps() {
        return EffectTiming.of(3600 * SEC).easing("steps(2, start)").fill(EffectTiming.Fill.BOTH);
    }

    private Animation pausedAtStart(KeyframeEffect effect) {
        Animation animation = new Animation(effect, document.timeline());
        animation.pause();
        animation.currentTime(0);
        return animation;
    }

    private void width(UIElement target, String expected) {
        frame(0);
        assertStyle(target, "width", expected);
    }
}
