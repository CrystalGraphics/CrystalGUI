package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import java.util.ArrayList;
import java.util.List;

import com.crystalgraphics.easing.CgEasings;
import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.AnimationTimeline;
import com.crystalgui.style.animation.Composite;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIElement;

final class KeyframeEffectCopyConstructor extends WaapiPage {

    KeyframeEffectCopyConstructor() {
        super("web-animations/interfaces/KeyframeEffect/copy-constructor.html");
        test("Copied KeyframeEffect has the same target", () -> {
            KeyframeEffect effect = new KeyframeEffect(createDiv(), List.of(), EffectTiming.of(0));
            assertEquals(effect.target(), new KeyframeEffect(effect).target());
        });
        test("Copied KeyframeEffect has the same keyframes", () -> {
            KeyframeEffect effect = new KeyframeEffect(createDiv(), List.of(Keyframe.at("from").set("margin-left", "0px"), Keyframe.at(0.1).set("margin-left", "-20px").easing(CgEasings.EASE_IN),
                    Keyframe.at(0.5).set("margin-left", "100px").easing(CgEasings.EASE_OUT), Keyframe.at("to").set("margin-left", "50px")), EffectTiming.of(0));
            assertEquals(described(effect), described(new KeyframeEffect(effect)));
        });
        test("Copied KeyframeEffect has the same KeyframeEffectOptions", () -> {
            KeyframeEffect effect = new KeyframeEffect(createDiv(), List.of(), EffectTiming.of(0));
            effect.iterationComposite(Composite.ACCUMULATE);
            KeyframeEffect copied = new KeyframeEffect(effect);
            assertEquals(effect.iterationComposite(), copied.iterationComposite());
            assertEquals(effect.composite(), copied.composite());
        });
        test("Copied KeyframeEffect has the same timing content", () -> {
            KeyframeEffect effect = new KeyframeEffect(createDiv(), List.of(), EffectTiming.of(100 * SEC).delay(-SEC).endDelay(2 * SEC)
                    .fill(EffectTiming.Fill.FORWARDS).iterationStart(2).iterations(20).easing(CgEasings.EASE_OUT).direction(EffectTiming.Direction.ALTERNATE));
            assertEquals(effect.timing(), new KeyframeEffect(effect).timing());
        });
        test("Copied KeyframeEffect from a CSSTransition does not inherit transition cascade priority", () -> {
            document.styles().addStylesheet(StyleSheet.parse(".important { opacity: 0.75 !important }"));
            document.styles().addStylesheet(StyleSheet.parse(".a { opacity: 1; transition: opacity 100s } .b { opacity: 0.5 }"));
            UIElement source = createDiv();
            source.addClass("a");
            frame(0);
            source.addClass("b");
            frame(0);
            Animation transition = source.getAnimations().get(0);
            UIElement target = createDiv();
            target.addClass("important");
            frame(0);
            KeyframeEffect copy = new KeyframeEffect((KeyframeEffect) transition.effect());
            copy.keyframes(List.of(Keyframe.at(0).set("opacity", "0.25"), Keyframe.at(1).set("opacity", "0.25")));
            copy.target(target);
            new Animation(copy, AnimationTimeline.AUTO).play();
            frame(16);
            assertStyle(target, "opacity", "0.75");
        });
        test("Copied KeyframeEffect from a CSSTransition does not share its event delegate", () -> {
            document.styles().addStylesheet(StyleSheet.parse(".a { opacity: 1; transition: opacity 100s } .b { opacity: 0.5 }"));
            UIElement source = createDiv();
            source.addClass("a");
            frame(0);
            source.addClass("b");
            frame(0);
            Animation transition = source.getAnimations().get(0);
            frames(2);
            List<String> unexpected = new ArrayList<>();
            source.onTransition.connect(event -> unexpected.add(event.toString()));
            Animation animation = new Animation(new KeyframeEffect((KeyframeEffect) transition.effect()), AnimationTimeline.AUTO);
            animation.play();
            ready(animation);
            animation.finish();
            animation.cancel();
            frames(2);
            assertEquals(List.of(), unexpected);
        });
        leaveOut("Copied KeyframeEffect does not expose UA-shadow DOM", "an effect here animates ::before, ::after and ::marker");
    }

    private static List<String> described(KeyframeEffect effect) {
        return effect.keyframes().stream()
                .map(k -> k.offset() + " " + k.computedOffset() + " " + k.easing() + " " + k.composite() + " " + k.text()).toList();
    }
}
