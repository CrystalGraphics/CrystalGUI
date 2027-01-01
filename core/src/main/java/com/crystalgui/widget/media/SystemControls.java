package com.crystalgui.widget.media;

import com.crystalgraphics.job.CgJob;
import com.crystalgraphics.media.CgMediaPicture;
import com.crystalgraphics.media.CgMediaPlayer;
import com.crystalgraphics.media.image.codec.CgDecodeRequest;
import com.crystalgraphics.media.image.codec.CgImageCodecs;
import com.crystalgraphics.media.image.codec.CgImageException;
import com.crystalgraphics.media.image.frames.CgImageFrames;
import com.crystalgraphics.platform.CgMediaControls;
import com.crystalgraphics.storage.web.CgWeb;
import com.crystalgraphics.storage.web.CgWebResource;
import com.crystalgui.html.view.WebLink;

import javax.annotation.Nullable;
import java.nio.ByteBuffer;
import java.util.IdentityHashMap;
import java.util.Map;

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
    /** The poster asked for as the card's picture, and whether it could not be had. */
    private static String posted = "";
    private static boolean unposted;

    /* What each playing element needs of the machine, and the most of it, as last told */
    private static final Map<UIMedia, CgMediaControls.Wake> AWAKE = new IdentityHashMap<>();
    private static CgMediaControls.Wake awake = CgMediaControls.Wake.NOT;

    private SystemControls() {
    }

    /** Each frame of an open player; {@code started} on the frame it began to be heard. */
    static synchronized void tick(UIMedia media, CgMediaPlayer player, boolean started) {
        if ((started || owner == null && media.audible()) && owner != media) {
            owner = media;
            pictured = 0;
            posted = "";
            CgMediaControls.artwork(null);
        }
        if (owner == media) answer(media, player);
    }

    /*
     * As a browser's wake lock: the screen stays on for a film that is seen and playing, the machine stays up for
     * sound, and nothing is held for what is paused.
     */
    static synchronized void needs(UIMedia media, CgMediaControls.Wake wake) {
        if (wake == CgMediaControls.Wake.NOT) {
            if (AWAKE.remove(media) == null) return;
        } else if (AWAKE.put(media, wake) == wake) {
            return;
        }
        CgMediaControls.Wake most = CgMediaControls.Wake.NOT;
        for (CgMediaControls.Wake each : AWAKE.values()) if (each.compareTo(most) > 0) most = each;
        if (most == awake) return;
        awake = most;
        CgMediaControls.keepAwake(most);
    }

    /* For a test: what other tests' documents, never ended, still claim to need */
    static synchronized void forgetNeeds() {
        AWAKE.clear();
        awake = CgMediaControls.Wake.NOT;
    }

    /* The owner's keys and card, whether or not its element is framed: a minimised app's is not */
    static synchronized void frame() {
        UIMedia media = owner;
        CgMediaPlayer player = media == null ? null : media.playerIfOpen();
        if (player != null) answer(media, player);
    }

    private static void answer(UIMedia media, CgMediaPlayer player) {
        // To the player, which is safe from any thread: the element takes it up when next framed
        for (CgMediaControls.Press press; (press = CgMediaControls.poll()) != null; ) {
            UIMedia.Remote remote = media.remote();
            if (remote != null) {
                switch (press.button()) {
                    case CgMediaControls.PLAY -> remote.play();
                    case CgMediaControls.PAUSE, CgMediaControls.STOP -> remote.pause();
                    case CgMediaControls.SEEK -> remote.seek(press.position());
                    default -> { }
                }
                continue;
            }
            switch (press.button()) {
                case CgMediaControls.PLAY -> player.play();
                case CgMediaControls.PAUSE, CgMediaControls.STOP -> player.pause();
                case CgMediaControls.SEEK -> player.seek(press.position());
                default -> { }
            }
        }
        double duration = player.duration();
        CgMediaControls.Showing now = new CgMediaControls.Showing(media.title(), media.author(), !player.paused(),
                player.currentTime(), duration > 0 ? duration : 0);
        long time = System.nanoTime();
        if (shown != null && time - shownAt < AGAIN_NANOS && shown.title().equals(now.title()) && shown.artist().equals(now.artist())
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
        // A page's own thumbnail where it has one, as a browser shows: else a frame of the film
        String poster = media.artwork();
        if (WebLink.of(poster) != null && !(unposted && poster.equals(posted))) {
            if (!poster.equals(posted)) post(media, poster);
            return;
        }
        if (!player.hasVideo() || pictured > 1) return;
        double later = player.duration() > 0 ? Math.min(LATER_SECONDS, player.duration() / 10) : LATER_SECONDS;
        if (pictured == 1 && player.currentTime() < later) return;
        int asked = ++pictured;
        player.snapshot()
                .then(frame -> CgJob.run(() -> frame.fitted(ARTWORK_SIDE).png()).then(png -> still(media, png)))
                // None has shown yet: asked again the next time round
                .onError(none -> retry(media, asked));
    }

    private static void post(UIMedia media, String poster) {
        posted = poster;
        unposted = false;
        CgWebResource resource = CgWeb.fetch(poster).start();
        resource.whenReady(bytes -> {
            resource.release();
            CgJob.run(() -> thumbnail(poster, bytes)).then(png -> artwork(media, png)).onError(bad -> unposted(poster));
        }).onFailure(why -> {
            resource.release();
            unposted(poster);
        });
    }

    private static byte[] thumbnail(String name, byte[] file) {
        try {
            CgImageFrames frames = CgImageCodecs.decode(file, CgDecodeRequest.of(name)).frames();
            ByteBuffer pixels = frames.pixels(0).duplicate();
            byte[] rgba = new byte[pixels.remaining()];
            pixels.get(rgba);
            return new CgMediaPicture(frames.width(), frames.height(), rgba).fitted(ARTWORK_SIDE).png();
        } catch (CgImageException unreadable) {
            throw new IllegalStateException(unreadable);
        }
    }

    private static synchronized void unposted(String poster) {
        if (poster.equals(posted)) unposted = true;
    }

    private static synchronized void artwork(UIMedia media, byte[] png) {
        if (owner == media) CgMediaControls.artwork(png);
    }

    /* A frame of the film, which never takes the place of a thumbnail: one asked for before it was known lands late */
    private static synchronized void still(UIMedia media, byte[] png) {
        if (posted.isEmpty() || unposted) artwork(media, png);
    }

    private static synchronized void retry(UIMedia media, int asked) {
        if (owner == media && pictured == asked) pictured = asked - 1;
    }

    static synchronized void release(UIMedia media) {
        needs(media, CgMediaControls.Wake.NOT);
        if (owner != media) return;
        owner = null;
        shown = null;
        CgMediaControls.clear();
    }
}
