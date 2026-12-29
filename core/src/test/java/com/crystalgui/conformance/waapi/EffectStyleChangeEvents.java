package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.concurrent.atomic.AtomicBoolean;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.AnimationTimeline;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.style.transition.TransitionPhase;
import com.crystalgui.style.animation.Composite;

final class EffectStyleChangeEvents extends WaapiPage {

    EffectStyleChangeEvents() {
        super("web-animations/interfaces/KeyframeEffect/style-change-events.html");
        test("KeyframeEffect.getTiming does NOT trigger a style change event", () -> {
            uses(this::coloured, animation -> animation.effect().timing());
        });
        test("KeyframeEffect.getComputedTiming does NOT trigger a style change event", () -> {
            uses(this::coloured, animation -> animation.effect().computedTiming());
        });
        test("KeyframeEffect.updateTiming does NOT trigger a style change event", () -> {
            plays(div -> div.animate(Keyframe.indexed().values("opacity", "0.5", "1").build(), long100().delay(100 * SEC)),
                    animation -> animation.effect().updateTiming(animation.effect().timing().delay(0)));
        });
        test("KeyframeEffect.target does NOT trigger a style change event", () -> {
            UIElement[] first = new UIElement[1];
            plays(div -> {
                first[0] = div;
                return fade(createDiv());
            }, animation -> effectOf(animation).target(first[0]));
        });
        test("KeyframeEffect.pseudoElement does NOT trigger a style change event", () -> {
            document.styles().addStylesheet(StyleSheet.parse(".marked::before { content: \"a\" }"));
            plays(div -> {
                div.addClass("marked");
                frame(0);
                return div.animate(new KeyframeEffect(div, "::before", Keyframe.indexed().values("opacity", "0.5", "1").build(), long100()));
            }, animation -> effectOf(animation).pseudoElement(null));
        });
        test("KeyframeEffect.iterationComposite does NOT trigger a style change event", () -> {
            uses(this::coloured, animation -> {
                effectOf(animation).iterationComposite();
                effectOf(animation).iterationComposite(Composite.ACCUMULATE);
            });
        });
        test("KeyframeEffect.composite does NOT trigger a style change event", () -> {
            uses(this::coloured, animation -> {
                effectOf(animation).composite();
                effectOf(animation).composite(Composite.ADD);
            });
        });
        test("KeyframeEffect.getKeyframes does NOT trigger a style change event", () -> {
            uses(this::coloured, animation -> effectOf(animation).keyframes());
        });
        test("KeyframeEffect.setKeyframes does NOT trigger a style change event", () -> {
            plays(this::coloured, animation -> effectOf(animation).keyframes(Keyframe.indexed().values("opacity", "0.5", "1").build()));
        });
        test("KeyframeEffect.KeyframeEffect constructor does NOT trigger a style change event", () -> {
            UIElement[] first = new UIElement[1];
            uses(div -> {
                first[0] = div;
                return div.animate(List.of(), long100());
            }, animation -> fades(first[0], "0.5", long100()));
        });
        test("KeyframeEffect.KeyframeEffect copy constructor does NOT trigger a style change event", () -> {
            KeyframeEffect[] made = new KeyframeEffect[1];
            uses(div -> {
                made[0] = fades(div, "0.5", long100());
                return div.animate(List.of(), long100());
            }, animation -> new KeyframeEffect(made[0]));
        });
        leaveOut("All property keys are recognized", "Java has no prototype to list an interface's members from");
    }

    private static EffectTiming long100() {
        return EffectTiming.of(100 * SEC);
    }

    private KeyframeEffect fades(UIElement target, String from, EffectTiming timing) {
        return new KeyframeEffect(target, Keyframe.indexed().values("opacity", from, "1").build(), timing);
    }

    private Animation fade(UIElement target) {
        return target.animate(Keyframe.indexed().values("opacity", "0.5", "1").build(), long100());
    }

    private Animation idleFade(UIElement target) {
        return new Animation(fades(target, "0", long100()), AnimationTimeline.AUTO);
    }

    /**
     * Sets a transition on {@code opacity} going, changes it without a style pass, makes the call, and says whether a
     * transition ran: whether the call was a style change event.
     */
    private void styleChange(Function<UIElement, Animation> setup, Consumer<Animation> call, boolean covering,
                             boolean expected) {
        UIElement div = createDiv();
        AtomicBoolean ran = new AtomicBoolean();
        div.onTransition.connect(event -> {
            if (event.phase() == TransitionPhase.RUN) ran.set(true);
        });
        Animation cover = covering ? idleFade(div) : null;
        Animation animation = setup.apply(div);
        inline(div, "transition", "opacity 100s");
        frame(0);
        inline(div, "opacity", "0.5");
        call.accept(animation);
        if (cover != null) cover.play();
        frames(3);
        assertEquals(expected, ran.get());
    }

    /** A call that may make the animation take effect. */
    private void plays(Function<UIElement, Animation> setup, Consumer<Animation> call) {
        styleChange(setup, call, false, false);
    }

    /** A call that cannot: an animation of the same property starts after it, to cover the change. */
    private void uses(Function<UIElement, Animation> setup, Consumer<Animation> call) {
        styleChange(setup, call, true, false);
    }

    /** What this page sets up by default: an animation in effect, of another property. */
    private Animation coloured(UIElement target) {
        return target.animate(Keyframe.indexed().values("color", "blue", "green").build(), long100());
    }

    private static KeyframeEffect effectOf(Animation animation) {
        return (KeyframeEffect) animation.effect();
    }
}
