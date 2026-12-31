package com.crystalgui.style.animation;

import com.crystalgraphics.render.CgFrameClock;
import org.jetbrains.annotations.Nullable;

import java.util.function.LongSupplier;

/**
 * The document's clock, as the web's {@code DocumentTimeline}: milliseconds since its origin, one time for the whole of
 * a frame. Every animation, transition and view transition of a document reads its document's.
 *
 * <pre>{@code
 * double ms = document.timeline().currentTime();           // the frame's time, as every animation of it reads
 * document.timeline().playbackRate(0.25);                  // the whole document in slow motion
 * document.timeline().pause();                             // held: every animation stands still, then play()
 * DocumentTimeline late = new DocumentTimeline(500);       // a timeline of your own: the host's time, less 500 ms
 * }</pre>
 *
 * <p>Tests move a document's time themselves rather than the process's:</p>
 *
 * <pre>{@code
 * document.timeline().virtualClock(() -> now);             // nanoseconds the test sets; read once a frame
 * }</pre>
 *
 * <ul>
 *   <li>A document's time is {@link CgFrameClock#seconds()} read once at the start of each of its frames
 *       ({@link #sample()}), with its own pause and playback rate laid over it: two animations started in one frame
 *       share their start time.</li>
 *   <li>One made with {@code new} reads the host's time ({@link #hostNanos()}) as it is, with no pause or rate of its own.</li>
 * </ul>
 */
public final class DocumentTimeline implements Timeline {

    private static final LongSupplier HOST_TIME = DocumentTimeline::hostNanos;
    private static final long WALL_START = System.nanoTime();
    /** What the frame clock is behind the wall's count, taken at its first frame; unset until then. */
    private static volatile long frameOffset = Long.MIN_VALUE;

    private final double originMs;
    /** Null for one of the caller's, which reads the host's time directly. */
    @Nullable
    private final Clock clock;

    public DocumentTimeline() {
        this(0);
    }

    /** One whose time zero is {@code originTime} ms of the host's time. */
    public DocumentTimeline(double originTime) {
        this.originMs = originTime;
        this.clock = null;
    }

    private DocumentTimeline(Clock clock) {
        this.originMs = 0;
        this.clock = clock;
    }

    /**
     * The host's time in nanoseconds: the frame clock's, or the wall's until a host has advanced it, as in a test or a
     * tool with no frames. Continuous where it changes over, so no document's time jumps.
     */
    public static long hostNanos() {
        long wall = System.nanoTime() - WALL_START;
        if (CgFrameClock.frameIndex() == 0) return wall;
        long frame = (long) (CgFrameClock.seconds() * 1e9);
        long offset = frameOffset;
        // Two threads at the first frame may each take an offset: the last write stands, a moment apart
        if (offset == Long.MIN_VALUE) frameOffset = offset = wall - frame;
        return frame + offset;
    }

    /** A document's own timeline, which its document samples each frame. */
    public static DocumentTimeline forDocument() {
        return new DocumentTimeline(new Clock());
    }

    @Override
    public Double currentTime() {
        return nanos() / 1e6 - originMs;
    }

    @Override
    public Animation adopt(Animation animation) {
        animation.origin((long) (originMs * 1e6));
        return animation;
    }

    /** The time in nanoseconds: a document's this frame's, the host's for one of the caller's. */
    public long nanos() {
        return clock == null ? HOST_TIME.getAsLong() : clock.now();
    }

    /** Reads the clock for a new frame of the document: its time until the next. The document's, at a frame's start. */
    public void sample() {
        if (clock != null) clock.sample();
    }

    /** Holds the document's time where it is: every animation stands still. */
    public void pause() {
        if (clock != null) clock.rate(0);
    }

    /** Lets the document's time run again, at its playback rate. */
    public void play() {
        if (clock != null) clock.rate(clock.playbackRate);
    }

    public boolean paused() {
        return clock != null && clock.rate == 0;
    }

    /** How fast the document's time runs against the host's time: 1 by default, below 1 slow motion. */
    public double playbackRate() {
        return clock == null ? 1 : clock.playbackRate;
    }

    public void playbackRate(double rate) {
        if (clock == null) return;
        clock.playbackRate = rate;
        if (!paused()) clock.rate(rate);
    }

    /**
     * Times the document by {@code nanos} instead of the host's time: a test's own time. Read once a frame, as the
     * host's is. From now on the document's time is the source's reading, so it jumps to it here, then runs through the
     * document's pause and rate.
     */
    public void virtualClock(LongSupplier nanos) {
        if (clock != null) clock.source(nanos);
    }

    /** Whether it is timed by the host, not by a {@linkplain #virtualClock source of the caller's}. */
    public boolean followsHost() {
        return clock == null || clock.source == HOST_TIME;
    }

    @Nullable
    @Override
    public Double duration() {
        return null;
    }

    @Override
    public AnimationTimeline spec() {
        return AnimationTimeline.AUTO;
    }

    /**
     * How the document's time follows the host's, as of this frame: what the compositor reads on the render thread to
     * sample at the moment a frame is presented, in the document's time. Immutable.
     *
     * <pre>{@code
     * DocumentTimeline.Mapping mapping = document.timeline().mapping();   // on the document's thread
     * long at = mapping.at(DocumentTimeline.hostNanos());                 // on the render thread, at present
     * }</pre>
     *
     * Under a virtual clock it stands still at the document's time: nothing moves between the document's frames.
     */
    public record Mapping(long base, long hostAt, double rate) {

        /** The document's time at the host's {@code hostNanos}. */
        public long at(long hostNanos) {
            return base + (long) ((hostNanos - hostAt) * rate);
        }
    }

    /** How the document's time follows the host's as of this frame. @see Mapping */
    public Mapping mapping() {
        if (clock == null) return new Mapping(0, 0, 1);
        return clock.mapping();
    }

    /** A document's time: its source's, read once a frame, through its pause and rate. The document's thread. */
    private static final class Clock {
        private LongSupplier source = HOST_TIME;
        /** The document's time at the source's reading {@code sourceAt}, and how fast it runs from there. */
        private long base, sourceAt;
        /** The source's last reading: a host's that comes back below it has set its clock back. */
        private long lastRead;
        private double rate = 1, playbackRate = 1;
        private long now;
        private boolean sampled;

        long now() {
            if (!sampled) sample();
            return now;
        }

        void sample() {
            long read = source.getAsLong();
            if (!sampled) {
                // From the source's own time: a document's time is the host's until something changes it
                base = read;
                sourceAt = read;
                sampled = true;
            } else if (read < lastRead && source == HOST_TIME) {
                // The host set its clock back (a scene reloaded, a studio reset): re-anchored, so the document's time
                // never decreases. A test's clock is followed exactly, back as well as on
                base = now;
                sourceAt = read;
            }
            lastRead = read;
            now = base + (long) ((read - sourceAt) * rate);
        }

        Mapping mapping() {
            long at = now();
            return source == HOST_TIME ? new Mapping(base, sourceAt, rate) : new Mapping(at, 0, 0);
        }

        /** From the time it has now, at {@code rate}. */
        void rate(double rate) {
            anchor();
            this.rate = rate;
        }

        void source(LongSupplier source) {
            this.source = source;
            long read = source.getAsLong();
            base = read;
            sourceAt = read;
            lastRead = read;
            sampled = true;
            now = read;
        }

        private void anchor() {
            long read = source.getAsLong();
            base = sampled ? base + (long) ((read - sourceAt) * rate) : read;
            sourceAt = read;
            lastRead = read;
            sampled = true;
        }
    }
}
