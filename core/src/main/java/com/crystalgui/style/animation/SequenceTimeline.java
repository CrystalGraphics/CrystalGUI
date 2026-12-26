package com.crystalgui.style.animation;

import com.crystalgraphics.sequence.CgSequencePlayer;
import com.crystalgui.ui.dom.UIElement;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleSupplier;

/**
 * A timeline that keeps time with a CrystalGraphics sequence: the animations on it show the moment the sequence's
 * playhead is at, every frame, so a HUD keeps time with a cue or a cutscene while what it looks like stays CSS's and
 * Java's keyframes.
 *
 * <pre>{@code
 * SequenceTimeline cutscene = new SequenceTimeline(hud, player);
 * subtitle.animate(new KeyframeEffect(subtitle, fadeInOut, EffectTiming.of(3000).delay(1500)), cutscene);
 * cutscene.follow(new Animation(introGroup, AnimationTimeline.AUTO));   // a group, or one made before
 * }</pre>
 *
 * Its time is the playhead's, in milliseconds from the sequence's start, so an effect's delay is where in the sequence it
 * starts. Seek, rewind, slow or pause the sequence and the animations go with it.
 *
 * <ul>
 *   <li>An animation it follows is held, and sought to the playhead each frame: its own {@code play()} and rate do
 *       nothing while it follows. {@link #unfollow} lets it go, held where it is.</li>
 *   <li>It reads the playhead on its owner's document's thread, before each style pass, as it stands then.</li>
 *   <li>It follows only while its owner is in a document.</li>
 * </ul>
 */
public final class SequenceTimeline implements Timeline {

    private final UIElement owner;
    private final DoubleSupplier seconds;
    private final List<Animation> following = new ArrayList<>();
    /** Followed before their target was in a document: held at the first sync that finds it there. */
    private final List<Animation> waiting = new ArrayList<>();

    /** A timeline at {@code player}'s playhead, read for {@code owner}'s document. */
    public SequenceTimeline(UIElement owner, CgSequencePlayer player) {
        this(owner, player::seconds);
    }

    /** A timeline at a playhead read in seconds: any clock a game keeps, such as a video's. */
    public SequenceTimeline(UIElement owner, DoubleSupplier seconds) {
        this.owner = owner;
        this.seconds = seconds;
        owner.whileConnected(() -> owner.document().scheduler().every(owner, delta -> sync()));
    }

    /**
     * Makes {@code animation} show the playhead's moment from now on, and answers it. One whose target is in no document
     * yet takes hold at the first frame it is.
     */
    public Animation follow(Animation animation) {
        if (following.contains(animation) || waiting.contains(animation)) return animation;
        if (animation.target().styleEngine() == null) {
            waiting.add(animation);
            return animation;
        }
        following.add(animation);
        animation.pause();
        animation.currentTime(seconds.getAsDouble() * 1000);
        return animation;
    }

    /** Lets {@code animation} go, held where the playhead last put it. */
    public void unfollow(Animation animation) {
        following.remove(animation);
        waiting.remove(animation);
    }

    /** What it follows: the animations made on it and those given to {@link #follow}. */
    public List<Animation> following() {
        List<Animation> all = new ArrayList<>(following);
        all.addAll(waiting);
        return all;
    }

    private void sync() {
        for (int i = waiting.size() - 1; i >= 0; i--) {
            Animation each = waiting.get(i);
            if (each.target().styleEngine() == null) continue;
            waiting.remove(i);
            follow(each);
        }
        double ms = seconds.getAsDouble() * 1000;
        for (int i = following.size() - 1; i >= 0; i--) {
            Animation each = following.get(i);
            if (each.playState() == Animation.PlayState.IDLE) {
                following.remove(i);
                continue;
            }
            each.currentTime(ms);
        }
    }

    /** The playhead, in milliseconds from the sequence's start. */
    @Override
    public Double currentTime() {
        return seconds.getAsDouble() * 1000;
    }

    /** Null: a time, not a progress, as the document's clock. */
    @Override
    @Nullable
    public Double duration() {
        return null;
    }

    /** The document's clock, which it holds and seeks its animations over. */
    @Override
    public AnimationTimeline spec() {
        return AnimationTimeline.AUTO;
    }

    @Override
    public Animation adopt(Animation animation) {
        return follow(animation);
    }
}
