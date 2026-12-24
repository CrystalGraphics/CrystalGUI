package com.crystalgui.style.animation;

import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgui.ui.service.Drag;
import com.crystalgui.core.signal.Connection;
import com.crystalgraphics.easing.CgEasing;
import com.crystalgraphics.easing.CgSpringEasing;
import com.crystalgui.ui.dom.UIElement;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * A timeline whose progress Java sets, from 0 to 1: a drawer that follows the pointer while it is dragged and springs
 * open or shut when it is let go, while what the drawer looks like at each point stays ordinary {@code @keyframes}.
 *
 * <pre>{@code
 * DrivenTimeline open = new DrivenTimeline(drawer);
 * drawer.animate(List.of(Keyframe.at(0).set("translate", "-240px 0"), Keyframe.at(1).set("translate", "0 0")),
 *         EffectTiming.of(1).fill(Fill.BOTH), open);
 * open.follow(dragged / 240f);                                // while the pointer drags it
 * open.release(dragged > 120 ? 1 : 0, speed / 240f);          // let go: springs there from the hand's speed
 * }</pre>
 *
 * Published under a name, a stylesheet animates by it as it does by a {@code scroll-timeline-name}: the element and
 * everything inside it can name it.
 *
 * <pre>{@code
 * DrivenTimeline.publish(sidebar, "--drawer", open);
 * // .drawer { animation: slide-in linear both; animation-timeline: --drawer; }
 * }</pre>
 *
 * <ul>
 *   <li>{@code animation-range} cuts it as it cuts a scroll timeline: {@code 25% 75%} plays the animation over the middle
 *       half of the progress.</li>
 *   <li>Its progress moves on its owner's document's time, so a spring pauses and slows with the document.</li>
 * </ul>
 */
public final class DrivenTimeline implements Timeline {

    // Threads: synchronized, since documents can run on different ones. The names inside are the element's document's.
    private static final Map<UIElement, Map<String, DrivenTimeline>> PUBLISHED =
            Collections.synchronizedMap(new WeakHashMap<>());

    private static final AtomicInteger MADE = new AtomicInteger();

    private final UIElement owner;
    private final AnimatedValue progress;
    /** The name it is published under on its owner, for the engine to find it by: no CSS name, which starts {@code --}. */
    private final String key;

    /** A timeline at {@code 0}, on {@code owner}'s document's time. */
    public DrivenTimeline(UIElement owner) {
        this.owner = owner;
        this.progress = new AnimatedValue(owner, value -> { }, 0f).threshold(0.001f);
        this.key = "driven " + MADE.getAndIncrement();
        publish(owner, key, this);
    }

    /**
     * Makes {@code timeline} the one {@code name} reaches from {@code element} and everything inside it, as
     * {@code scroll-timeline-name} does. A null timeline takes the name away.
     */
    public static void publish(UIElement element, String name, @Nullable DrivenTimeline timeline) {
        if (timeline == null) {
            Map<String, DrivenTimeline> names = PUBLISHED.get(element);
            if (names != null) names.remove(name);
            return;
        }
        PUBLISHED.computeIfAbsent(element, ignored -> new HashMap<>(2)).put(name, timeline);
    }

    /** The timeline {@code element} itself publishes as {@code name}, or null. */
    @Nullable
    public static DrivenTimeline published(UIElement element, String name) {
        Map<String, DrivenTimeline> names = PUBLISHED.get(element);
        return names == null ? null : names.get(name);
    }

    /** What it moves: its progress as one number, for a motion beyond {@link #release}. */
    public AnimatedValue progress() {
        return progress;
    }

    /** Where it is, 0 to 1 (a spring may pass either end on its way). */
    public float at() {
        return progress.value();
    }

    /** Puts it at {@code progress} at once: what a drag calls as the pointer moves. */
    public void follow(float progress) {
        this.progress.snapTo(progress);
    }

    /**
     * Springs to {@code target} from {@code velocity}, in progress a second, with {@link AnimatedValue#SPRING}: what a
     * drag calls when it is let go, with the pointer's speed divided by how far the full progress moves it.
     */
    public void release(float target, float velocity) {
        progress.withVelocity(velocity).animateTo(AnimatedValue.SPRING, target);
    }

    /**
     * Lets {@code handle} be dragged to move this: {@code distance} pixels along {@code axis} are the whole way from 0 to 1,
     * and below 0 the way is up or left. Let go, it springs to whichever end is nearer once the hand's speed is
     * counted, so a throw carries on.
     *
     * <pre>{@code
     * DrivenTimeline open = new DrivenTimeline(drawer);
     * DrivenTimeline.publish(drawer, "--drawer", open);
     * open.followDrag(grip, AnimationTimeline.Axis.Y, -320);      // up opens it
     * grip.onPressed.connect(() -> open.animateTo(open.at() < 0.5f ? 1 : 0, AnimatedValue.SPRING));
     * }</pre>
     *
     * <ul>
     *   <li>A press that does not move is still a click, so a {@code Button} can be the handle.</li>
     *   <li>The distance is in the timeline's owner's pixels, whatever the handle does on the way.</li>
     *   <li>Disconnect it, and dragging does nothing. A drag under way ends as it would have.</li>
     * </ul>
     */
    public Connection followDrag(UIElement handle, AnimationTimeline.Axis axis, float distance) {
        if (distance == 0) throw new IllegalArgumentException("a drag of 0 pixels has no way to go");
        return handle.onMouseDown.subscribe((element, press) -> {
            if (press.getButtonId() != CgMouseCodes.LEFT_BUTTON) return;
            float from = at();
            boolean[] moved = {false};
            Drag.start(handle, press.getPosition().x(), press.getPosition().y(), CgMouseCodes.LEFT_BUTTON, null, 3f,
                    new Drag.Listener() {
                        @Override
                        public void onDragUpdate(float x, float y, float startX, float startY, float dx, float dy) {
                            moved[0] = true;
                            follow(Math.max(0, Math.min(1, from + (axis.horizontal() ? dx : dy) / distance)));
                        }

                        @Override
                        public void onDragEnd(float x, float y, float velocityX, float velocityY) {
                            if (!moved[0]) return;
                            float speed = (axis.horizontal() ? velocityX : velocityY) / distance;
                            release(at() + speed * THROW_SECONDS > 0.5f ? 1 : 0, speed);
                        }

                        @Override
                        public void onDragCancel() {
                            if (moved[0]) release(from > 0.5f ? 1 : 0, 0);
                        }
                    }).measuredIn(owner);
        }, false, true);
    }

    /** How much of a second the hand's speed carries on for, in choosing an end. */
    private static final float THROW_SECONDS = 0.2f;

    /** Moves to {@code target} over {@code seconds} by {@code easing}, keeping the speed it has. */
    public void animateTo(float target, double seconds, CgEasing easing) {
        progress.animateTo(seconds, easing, target);
    }

    /** Springs to {@code target} with {@code spring}, keeping the speed it has. */
    public void animateTo(float target, CgSpringEasing spring) {
        progress.animateTo(spring, target);
    }

    /** Its progress as a percentage, 0 to 100, as a scroll timeline answers. */
    @Override
    public Double currentTime() {
        return (double) progress.value() * 100d;
    }

    @Override
    public Double duration() {
        return 100d;
    }

    @Override
    public AnimationTimeline spec() {
        return new AnimationTimeline(AnimationTimeline.Kind.DRIVEN, key, AnimationTimeline.Scroller.SELF,
                AnimationTimeline.Axis.BLOCK, null, null, owner);
    }
}
