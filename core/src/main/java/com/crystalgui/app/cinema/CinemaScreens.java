package com.crystalgui.app.cinema;

import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgraphics.job.reply.CgPendingReply;
import com.crystalgraphics.job.reply.CgReply;
import com.crystalgraphics.media.CgMediaRef;
import com.crystalgraphics.media.party.CgPartyView;
import com.crystalgraphics.media.party.CgScreenRequests;
import com.crystalgraphics.media.party.CgScreenSpec;
import com.crystalgraphics.media.party.CgWatchParties;
import com.crystalgraphics.net.object.CgNetObject;
import com.crystalgraphics.world.placement.CgPlacement;
import com.crystalgraphics.world.placement.session.CgPlaced;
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

    /* For everyone: the server keeps it, and its party takes over the video as it plays here */
    static void share(CinemaPlayback playback) {
        CgMediaRef ref = playback.current();
        if (ref == null || CgPlacing.current() != null) return;
        playback.holdForScreen();
        Preview preview = new Preview(playback);
        CgUiScreen.close();
        CgPlacing.hold(CgPlacementSession.pick(RULES)
                .width(lastWidth)
                .target(at -> {
                    CgMediaPlayer now = playback.player();
                    CgWatchParties.offer(ref, playback::give);
                    return CgScreenRequests.place(at, ref, playback.queue(), now == null ? 0 : now.currentTime(),
                            now == null || !now.paused()).onError(refused -> CgWatchParties.offer(null, null));
                })
                .onEnd(session -> {
                    preview.close();
                    playback.releaseScreen();
                    if (session.state() == CgPlacementSession.State.PLACED) {
                        lastWidth = session.solution().placement().width();
                    } else {
                        CgUiScreen.open();
                    }
                }), preview::paint).live();
    }

    /* A screen of the viewer's own on the server, carried again */
    static void move(CgPartyView view) {
        CgPlacement from = placementOf(view);
        if (from == null || CgPlacing.current() != null) return;
        int id = view.object().id();
        CgUiScreen.close();
        CgPlacing.hold(CgPlacementSession.pick(RULES)
                .width(from.width())
                .from(from)
                .target(to -> {
                    CgPendingReply<CgPlaced> moved = new CgPendingReply<>(null);
                    CgScreenRequests.SCREENS.move(id, to)
                            .then(done -> moved.resolve(CgScreenRequests.SCREENS.placed(id)))
                            .onError(moved::fail);
                    return moved;
                })
                .onEnd(session -> {
                    if (session.state() != CgPlacementSession.State.PLACED) CgUiScreen.open();
                }), (canvas, width, height) -> canvas.box(0, 0, width, height).fill(0xFF1B2430).draw());
    }

    @Nullable
    private static CgPlacement placementOf(CgPartyView view) {
        if (view.screens().isEmpty()) return null;
        CgScreenSpec screen = view.screens().get(0);
        CgNetObject at = view.object();
        return new CgPlacement(at.x() + screen.x(), at.y() + screen.y(), at.z() + screen.z(), screen.yaw(),
                screen.pitch(), screen.width(), screen.height());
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
                .target(at -> {
                    CgWorldScreen hung = CgWorldScreen.put(() -> {
                        playback.tick();
                        return playback.player();
                    }, at, playback::releaseScreen);
                    CgPlacing held = CgPlacing.current();
                    if (held != null) hung.following(held.session().following());
                    return CgReply.of(hung);
                })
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

        void paint(CgCanvas canvas, float width, float height) {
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
