package com.crystalgui.app.cinema;

import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgraphics.job.reply.CgReply;
import com.crystalgraphics.media.CgMediaPlayer;
import com.crystalgraphics.media.CgMediaScreen;
import com.crystalgraphics.media.CgWorldScreen;
import com.crystalgraphics.world.placement.CgPlacementRules;
import com.crystalgraphics.world.placement.client.CgPlacing;
import com.crystalgraphics.world.placement.session.CgPlacementSession;
import com.crystalgui.screen.CgUiScreen;

import javax.annotation.Nullable;

/* Crystal Cinema's screens in the world. Render thread. */
final class CinemaScreens {

    private static final CgPlacementRules RULES = CgPlacementRules.of(16f / 9).width(2, 24).reach(32);

    /* The size last hung, so the next starts there */
    private static float lastWidth = 5;

    private CinemaScreens() {
    }

    /* Carried again from where it is; put away, it stays there */
    static void move(CgWorldScreen screen) {
        if (CgPlacing.current() != null) return;
        Preview preview = new Preview(CinemaPlayback.SHARED);
        screen.visible(false);
        CgUiScreen.close();
        CgPlacing.hold(CgPlacementSession.pick(RULES)
                .width(screen.placement().width())
                .from(screen.placement())
                .neighbours(() -> CgWorldScreen.all().stream().filter(other -> other != screen)
                        .map(CgWorldScreen::placement).toList())
                .target(to -> {
                    screen.move(to);
                    return CgReply.of(screen);
                })
                .onEnd(session -> {
                    preview.close();
                    screen.visible(true);
                    if (session.state() == CgPlacementSession.State.PLACED) lastWidth = screen.placement().width();
                    else CgUiScreen.open();
                }), preview::paint).live();
    }

    static void hang(CinemaPlayback playback) {
        if (CgPlacing.current() != null) return;
        // Held from the moment it is picked up: the window may close while it is carried
        playback.holdForScreen();
        Preview preview = new Preview(playback);
        CgUiScreen.close();
        CgPlacing.hold(CgPlacementSession.pick(RULES)
                .width(lastWidth)
                .neighbours(() -> CgWorldScreen.all().stream().map(CgWorldScreen::placement).toList())
                .target(at -> CgReply.of(CgWorldScreen.put(() -> {
                    playback.tick();
                    return playback.player();
                }, at, playback::releaseScreen)))
                .onEnd(session -> {
                    preview.close();
                    if (session.state() == CgPlacementSession.State.PLACED) {
                        lastWidth = session.solution().placement().width();
                    } else {
                        // Put away: back to where it came from, nothing lost
                        playback.releaseScreen();
                        CgUiScreen.open();
                    }
                }), preview::paint).live();
    }

    /* The video as it plays, for the ghost: its player may arrive, or change, while it is carried */
    private static final class Preview {
        private final CinemaPlayback playback;
        @Nullable
        private CgMediaPlayer player;
        @Nullable
        private CgMediaScreen film;

        Preview(CinemaPlayback playback) {
            this.playback = playback;
        }

        void paint(CgCanvas canvas, int width, int height) {
            playback.tick();
            CgMediaPlayer now = playback.player();
            if (now != player) {
                close();
                player = now;
                if (now != null) film = CgMediaScreen.of(now);
            }
            if (film != null) film.painter().paint(canvas, width, height);
            else canvas.box(0, 0, width, height).fill(0xFF000000).draw();
        }

        void close() {
            if (film != null) film.close();
            film = null;
            player = null;
        }
    }
}
