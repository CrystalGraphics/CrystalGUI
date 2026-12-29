package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.concurrent.atomic.AtomicBoolean;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.AnimationTimeline;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.style.transition.TransitionPhase;

final class AnimationStyleChangeEvents extends WaapiPage {

    AnimationStyleChangeEvents() {
        super("web-animations/interfaces/Animation/style-change-events.html");
        test("Animation.id produces expected style change events", () -> {
            uses(this::idleFade, animation -> animation.id("yer"));
        });
        test("Animation.effect produces expected style change events", () -> {
            KeyframeEffect[] made = new KeyframeEffect[1];
            plays(div -> {
                made[0] = fades(div, "0.5", long100());
                return div.animate(List.of(), long100());
            }, animation -> animation.effect(made[0]));
        });
        test("Animation.timeline produces expected style change events", () -> {
            plays(div -> {
                Animation animation = new Animation(fades(div, "0.5", long100()), AnimationTimeline.parse("none"));
                animation.currentTime(0);
                return animation;
            }, animation -> animation.timeline(document.timeline()));
        });
        test("Animation.startTime produces expected style change events", () -> {
            plays(this::idleFade, animation -> animation.startTime(timelineTime()));
        });
        test("Animation.currentTime produces expected style change events", () -> {
            plays(this::idleFade, animation -> animation.currentTime(0));
        });
        test("Animation.playbackRate produces expected style change events", () -> {
            uses(this::idleFade, animation -> animation.playbackRate(animation.playbackRate() * 1.1));
        });
        test("Animation.playState produces expected style change events", () -> {
            uses(this::idleFade, Animation::playState);
        });
        test("Animation.pending produces expected style change events", () -> {
            uses(this::idleFade, Animation::pending);
        });
        test("Animation.rangeStart produces expected style change events", () -> {
            uses(this::idleFade, Animation::rangeStart);
        });
        test("Animation.rangeEnd produces expected style change events", () -> {
            uses(this::idleFade, Animation::rangeEnd);
        });
        test("Animation.overallProgress produces expected style change events", () -> {
            uses(this::idleFade, Animation::overallProgress);
        });
        test("Animation.replaceState produces expected style change events", () -> {
            uses(this::idleFade, Animation::replaceState);
        });
        test("Animation.ready produces expected style change events", () -> {
            uses(this::idleFade, Animation::ready);
        });
        test("Animation.finished produces expected style change events", () -> {
            uses(this::idleFade, Animation::finished);
        });
        test("Animation.onfinish produces expected style change events", () -> {
            uses(this::idleFade, animation -> animation.onFinish.connect(done -> {}));
        });
        test("Animation.onremove produces expected style change events", () -> {
            uses(this::idleFade, animation -> animation.onRemove.connect(done -> {}));
        });
        test("Animation.oncancel produces expected style change events", () -> {
            uses(this::idleFade, animation -> animation.onCancel.connect(done -> {}));
        });
        test("Animation.cancel produces expected style change events", () -> {
            uses(div -> div.animate(Keyframe.indexed().values("color", "green", "blue").build(), long100()), Animation::cancel);
        });
        test("Animation.finish produces expected style change events", () -> {
            plays(div -> new Animation(fades(div, "0.5", long100().fill(EffectTiming.Fill.BOTH)), AnimationTimeline.AUTO), Animation::finish);
        });
        test("Animation.play produces expected style change events", () -> {
            plays(this::idleFade, Animation::play);
        });
        test("Animation.pause produces expected style change events", () -> {
            plays(this::idleFade, Animation::pause);
        });
        test("Animation.updatePlaybackRate produces expected style change events", () -> {
            uses(this::idleFade, animation -> animation.updatePlaybackRate(1.1));
        });
        test("Animation.reverse produces expected style change events", () -> {
            uses(div -> {
                Animation animation = fade(div);
                animation.finish();
                return animation;
            }, Animation::reverse);
        });
        test("Animation.persist produces expected style change events", () -> {
            plays(this::replaced, Animation::persist);
        });
        test("Animation.commitStyles produces expected style change events", () -> {
            styleChange(this::replaced, Animation::commitStyles, false, true);
        });
        test("Animation.Animation constructor produces expected style change events", () -> {
            UIElement[] first = new UIElement[1];
            uses(div -> {
                first[0] = div;
                return div.animate(List.of(), long100());
            }, animation -> new Animation(fades(first[0], "0.5", long100()), AnimationTimeline.AUTO));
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

    /** A forwards fill that a later one replaced and was then cancelled. */
    private Animation replaced(UIElement target) {
        EffectTiming timing = EffectTiming.of(1).fill(EffectTiming.Fill.FORWARDS);
        Animation first = target.animate(Keyframe.indexed().values("opacity", "1", "1").build(), timing);
        Animation second = target.animate(Keyframe.indexed().values("opacity", "1", "1").build(), timing);
        finished(first);
        second.cancel();
        return first;
    }
}
