package com.crystalgui.conformance.waapi;

import static com.crystalgui.conformance.waapi.CssEffectGetKeyframes.assertFrames;
import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/KeyframeEffect-getKeyframes-non-css-animation.html}. */
final class CssKeyframesMoved extends CssPage {

    CssKeyframesMoved() {
        super("css/css-animations/KeyframeEffect-getKeyframes-non-css-animation.html",
                "@keyframes anim-omit-from { to { color: rgb(255, 0, 0) } }");
        css("KeyframeEffect.getKeyframes() does not return computed CSS keyframes after re-attaching a detached effect to a CSSAnimation", () -> {
            UIElement div = addDiv("color", "rgb(0, 0, 255)", "animation", "anim-omit-from 100s");
            Animation cssAnim = div.getAnimations().get(0);
            KeyframeEffect effect = (KeyframeEffect) cssAnim.effect();
            cssAnim.effect(null);
            cssAnim.effect(effect);
            style(div, "color", "rgb(0, 128, 0)");
            assertFrames(effect.keyframes(), "1 ease auto color: rgb(255, 0, 0)");
        });
        leaveOut("KeyframeEffect.getKeyframes() does not return computed CSS keyframes after moving effect from a CSSAnimation to an Animation", "Chrome fails it too");
        leaveOut("KeyframeEffect.getKeyframes() does not return computed CSS keyframes after detaching effect from a CSSAnimation", "Chrome fails it too");
        leaveOut("KeyframeEffect.getKeyframes() does not synthesize empty keyframes when target has no computed style", "Chrome fails it too");
        leaveOut("KeyframeEffect.getKeyframes() on an effect moved from a CSSAnimation does not trigger a style change event", "Chrome fails it too");
    }
}
