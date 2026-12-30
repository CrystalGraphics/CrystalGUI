package com.crystalgui.widget.media;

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

    // Threads: documents tick on their own, so everything here is under the class's lock
    @Nullable
    private static UIMedia owner;
    @Nullable
    private static CgMediaControls.Showing shown;
    private static long shownAt;

    private SystemControls() {
    }

    /** Each frame of an open player; {@code started} on the frame it began to be heard. */
    static synchronized void tick(UIMedia media, CgMediaPlayer player, boolean started) {
        if (started || owner == null && media.audible()) owner = media;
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
    }

    static synchronized void release(UIMedia media) {
        if (owner != media) return;
        owner = null;
        shown = null;
        CgMediaControls.clear();
    }
}
