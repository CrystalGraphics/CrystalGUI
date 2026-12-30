package com.crystalgui.widget.media;

import com.crystalgraphics.job.CgJob;
import com.crystalgraphics.media.CgMediaPlayer;
import com.crystalgraphics.platform.CgMediaControls;

import javax.annotation.Nullable;

/**
 * Which player the system's media controls act on, as a browser's: the one last started with sound, until it is let go.
 * A muted backdrop never takes them.
 */
final class SystemControls {

    /** Told again this often while nothing else changes, so the card's clock stays true. */
    private static final long AGAIN_NANOS = 1_000_000_000L;
    /** The card's picture at its largest, and how far in a second one is taken: many films open on black. */
    private static final int ARTWORK_SIDE = 320;
    private static final double LATER_SECONDS = 5;

    // Threads: documents tick on their own, so everything here is under the class's lock
    @Nullable
    private static UIMedia owner;
    @Nullable
    private static CgMediaControls.Showing shown;
    private static long shownAt;
    /** How many pictures of the owner's film have been asked for: the first, then the one further in. */
    private static int pictured;

    private SystemControls() {
    }

    /** Each frame of an open player; {@code started} on the frame it began to be heard. */
    static synchronized void tick(UIMedia media, CgMediaPlayer player, boolean started) {
        if ((started || owner == null && media.audible()) && owner != media) {
            owner = media;
            pictured = 0;
            CgMediaControls.artwork(null);
        }
        if (owner != media) return;
        for (CgMediaControls.Press press; (press = CgMediaControls.poll()) != null; ) {
            switch (press.button()) {
                case CgMediaControls.PLAY -> media.play();
                case CgMediaControls.PAUSE, CgMediaControls.STOP -> media.pause();
                case CgMediaControls.SEEK -> media.seek(press.position());
                default -> { }
            }
        }
        double duration = player.duration();
        CgMediaControls.Showing now = new CgMediaControls.Showing(media.title(), "", media.playing(),
                player.currentTime(), duration > 0 ? duration : 0);
        long time = System.nanoTime();
        if (shown != null && time - shownAt < AGAIN_NANOS && shown.title().equals(now.title())
                && shown.playing() == now.playing() && shown.duration() == now.duration()
                && Math.abs(now.position() - shown.position()) < 2 * media.speed()) {
            return;
        }
        shown = now;
        shownAt = time;
        CgMediaControls.show(now);
        picture(media, player);
    }

    private static void picture(UIMedia media, CgMediaPlayer player) {
        if (!player.hasVideo() || pictured > 1) return;
        double later = player.duration() > 0 ? Math.min(LATER_SECONDS, player.duration() / 10) : LATER_SECONDS;
        if (pictured == 1 && player.currentTime() < later) return;
        int asked = ++pictured;
        player.snapshot()
                .then(frame -> CgJob.run(() -> frame.fitted(ARTWORK_SIDE).png()).then(png -> artwork(media, png)))
                // None has shown yet: asked again the next time round
                .onError(none -> retry(media, asked));
    }

    private static synchronized void artwork(UIMedia media, byte[] png) {
        if (owner == media) CgMediaControls.artwork(png);
    }

    private static synchronized void retry(UIMedia media, int asked) {
        if (owner == media && pictured == asked) pictured = asked - 1;
    }

    static synchronized void release(UIMedia media) {
        if (owner != media) return;
        owner = null;
        shown = null;
        CgMediaControls.clear();
    }
}
