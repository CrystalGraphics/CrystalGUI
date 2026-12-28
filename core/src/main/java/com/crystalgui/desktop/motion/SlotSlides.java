package com.crystalgui.desktop.motion;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;

import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Slides elements to their slots when their order changes, FLIP's way: each is laid out where it now belongs and drawn
 * from where it was. The taskbar's buttons and the launcher's icons make room for a dragged one with it.
 *
 * <pre>{@code
 * private final SlotSlides slides = new SlotSlides();
 *
 * // every frame while anything may move, after layout:
 * slides.follow(row.children(), dragged);           // the dragged one is its owner's to move
 *
 * // letting go of the dragged one, drawn (dx, dy) from its slot:
 * slides.slide(dragged, dx, dy);
 * }</pre>
 *
 * <ul>
 *   <li>It learns where things are from {@code follow}, so the first call after {@link #forget} moves nothing.</li>
 *   <li>The slide is {@code --motion-move-fast} of the element's theme.</li>
 * </ul>
 */
public final class SlotSlides {

    /** One element settling from an offset into its slot: the animation playing it, and where it began. */
    private static final class Slide {
        float fromX, fromY;
        @Nullable
        Animation playing;
        EffectTiming timing;

        float remain() {
            return playing == null ? 0f : left(playing, timing);
        }
    }

    /** The part of a slide still to go, of 1: nothing once it is over. */
    public static float left(Animation playing, EffectTiming timing) {
        Double at = playing.currentTime();
        double elapsed = at == null ? timing.duration() : at - timing.delay();
        if (elapsed >= timing.duration()) return 0f;
        return (float) (1.0 - timing.easing().ease(Math.max(0, elapsed / timing.duration())));
    }

    /** Each element's layout position when last followed. */
    private final Map<UIElement, float[]> last = new IdentityHashMap<>();
    private final Map<UIElement, Slide> slides = new IdentityHashMap<>();

    /** Slides every element layout has moved since the last call. {@code held}'s place is noted and nothing more. */
    public void follow(Iterable<? extends UIElement> elements, @Nullable UIElement held) {
        for (UIElement each : elements) {
            Box box = each.box();
            if (box == null) continue;
            float x = box.x(), y = box.y();
            float[] was = last.put(each, new float[]{x, y});
            if (each == held || was == null) continue;
            if (Math.abs(was[0] - x) <= 0.01f && Math.abs(was[1] - y) <= 0.01f) continue;
            // From where it is drawn now, a slide still playing included
            Slide sliding = slides.get(each);
            float remain = sliding == null ? 0f : sliding.remain();
            slide(each, was[0] - x + (sliding == null ? 0f : sliding.fromX * remain),
                    was[1] - y + (sliding == null ? 0f : sliding.fromY * remain));
        }
    }

    /** Plays {@code element} from {@code (dx, dy)} off its slot to it, replacing a slide still playing. */
    public void slide(UIElement element, float dx, float dy) {
        Slide slide = slides.computeIfAbsent(element, key -> new Slide());
        if (slide.playing != null) slide.playing.cancel();
        slide.fromX = dx;
        slide.fromY = dy;
        slide.timing = EffectTiming.of(element, "--motion-move-fast", "150ms ease-out");
        Animation playing = element.animate(Arrays.asList(
                        Keyframe.at(0).set(StylePropertyRegistry.TRANSLATE.name, dx + "px " + dy + "px"),
                        Keyframe.at(1).set(StylePropertyRegistry.TRANSLATE.name, "0px 0px")),
                slide.timing);
        slide.playing = playing;
        playing.finished().thenRun(() -> {
            if (slides.get(element) != slide || slide.playing != playing) return;
            slides.remove(element);
            Box box = element.box();
            if (box != null) box.setZIndex(null);
        });
    }

    /** Whether anything is still on its way. */
    public boolean isPlaying() {
        return !slides.isEmpty();
    }

    /** Forgets where everything was, for a next gesture that starts from a new layout. */
    public void forget() {
        last.clear();
    }
}
