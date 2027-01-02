package com.crystalgui.app.cinema;

import com.crystalgraphics.media.CgMedia;
import com.crystalgraphics.media.CgMediaPlayer;
import com.crystalgraphics.media.CgMediaRef;
import com.crystalgraphics.media.CgMediaResolvers;
import com.crystalgraphics.settings.CgGraphicsSettings;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import javax.annotation.Nullable;

/*
 * What the viewer plays on their own: the link, its player and the queue behind it. It belongs to no window, so closing
 * one does not stop a screen in the world showing it. Held by whatever shows it, and stopped when nothing holds it.
 */
final class CinemaPlayback {

    static final CinemaPlayback SHARED = new CinemaPlayback();

    private final List<CgMediaRef> queue = new ArrayList<>();
    @Nullable
    private CgMediaPlayer player;
    @Nullable
    private CompletableFuture<CgMediaResolvers.Found> looking;
    @Nullable
    private CgMediaRef current;
    private String failure = "";
    private int holders, screens;

    private CinemaPlayback() {
    }

    synchronized void hold() {
        holders++;
    }

    /* A screen in the world shows it: nothing a window does then stops it, save playing something else */
    synchronized void holdForScreen() {
        screens++;
        hold();
    }

    synchronized void releaseScreen() {
        screens--;
        release();
    }

    synchronized boolean onAScreen() {
        return screens > 0;
    }

    synchronized void release() {
        if (--holders <= 0) {
            holders = 0;
            stop();
            queue.clear();
        }
    }

    @Nullable
    synchronized CgMediaPlayer player() {
        return player;
    }

    @Nullable
    synchronized CgMediaRef current() {
        return current;
    }

    synchronized boolean looking() {
        return looking != null;
    }

    synchronized String failure() {
        return failure;
    }

    /* The links waiting, in order; the view edits it */
    synchronized List<CgMediaRef> queue() {
        return queue;
    }

    /* Put up and not started: nothing is fetched until it is opened */
    synchronized void cue(CgMediaRef ref) {
        stop();
        current = ref;
    }

    synchronized void open(CgMediaRef ref) {
        cue(ref);
        try {
            switch (ref.kind()) {
                case ASSET -> start(CgMedia.open(ref.value()));
                case WEB -> start(CgMedia.openPublic(ref.value(), lines()));
                default -> looking = CgMediaResolvers.resolve(ref);
            }
        } catch (RuntimeException failed) {
            failure = String.valueOf(failed.getMessage());
        }
    }

    /* Once a frame, from whatever is showing it: an answer opens, and a finished video gives way to the next */
    synchronized void tick() {
        if (looking != null && looking.isDone()) {
            CompletableFuture<CgMediaResolvers.Found> done = looking;
            looking = null;
            try {
                CgMediaResolvers.Found found = done.join();
                CgMediaPlayer opened = CgMedia.openPublic(found.url(), lines());
                found.prepare().accept(opened);
                start(opened);
            } catch (RuntimeException failed) {
                Throwable why = failed.getCause() != null ? failed.getCause() : failed;
                failure = String.valueOf(why.getMessage());
            }
        }
        if (player != null && player.ended() && !queue.isEmpty()) open(queue.remove(0));
    }

    /* Gives the player up without stopping it, to whatever shows it from now on */
    @Nullable
    synchronized CgMediaPlayer give() {
        CgMediaPlayer given = player;
        player = null;
        return given;
    }

    synchronized void stop() {
        looking = null;
        current = null;
        failure = "";
        if (player == null) return;
        player.release();
        player = null;
    }

    private void start(CgMediaPlayer opened) {
        player = opened;
        opened.play();
    }

    private static int lines() {
        return (int) CgGraphicsSettings.MEDIA_QUALITY.get();
    }
}
