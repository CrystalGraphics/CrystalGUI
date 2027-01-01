package com.crystalgui.harness.scene;

import com.crystalgraphics.harness.FrameInfo;
import com.crystalgraphics.harness.InteractiveSceneLifecycle;
import com.crystalgraphics.harness.config.HarnessContext;
import com.crystalgraphics.harness.scene.test.HarnessWorld;
import com.crystalgraphics.job.CgJob;
import com.crystalgraphics.media.CgMediaPlayer;
import com.crystalgraphics.media.CgMediaRef;
import com.crystalgraphics.media.CgMediaTrust;
import com.crystalgraphics.media.party.CgPartyView;
import com.crystalgraphics.media.party.CgWatchParties;
import com.crystalgraphics.media.party.CgMediaConfig;
import com.crystalgraphics.media.party.CgPartyControl;
import com.crystalgraphics.media.party.CgScreenSpec;
import com.crystalgraphics.media.party.CgWatchParty;
import com.crystalgraphics.net.object.CgAnchor;
import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgraphics.storage.config.CgInMemoryConfigStorage;
import com.crystalgui.app.watch.WatchTogether;
import com.crystalgui.application.Application;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.desktop.app.DesktopApplicationHost;
import com.crystalgui.screen.CgUiScreen;

/**
 * A watch party's screen standing in the world, on the harness's own server. Escape opens the desktop;
 * Watch Together is in its launcher, and on F4. What is pasted there plays on the screen.
 *
 * <pre>{@code
 * ./gradlew :gl-debug-harness:runHarness --args="--mode=cgui-watch-party"
 * }</pre>
 *
 * <p>{@code -Dcrystalgui.harness.watch.shot=<link>} opens the app by itself, photographs it idle, plays the link,
 * photographs it playing and exits.</p>
 */
public class CgUiWatchPartyScene implements InteractiveSceneLifecycle {

    private static final String SHOT = System.getProperty("crystalgui.harness.watch.shot");

    private CgWatchParty party;
    private int frames, done, resolved;

    @Override
    public void init(HarnessContext ctx) {
        ctx.getCamera3D().moveCamera(0f, 2f, 6f);
        ctx.getCamera3D().setYaw(0f);
        ctx.getCamera3D().setPitch(0f);
        ctx.getUi().bind(CgKeyCodes.KEY_F4, WatchTogether.KIND);
    }

    /*
     * On the server the harness already runs, never a CgNetTestRig: a rig takes the network over, and the workspace
     * Crystal and the other apps need goes with it. Anchored globally, since the harness names no players or levels.
     */
    private void start() {
        CgMediaTrust.storage(new CgInMemoryConfigStorage());
        CgMediaConfig.use(CgMediaConfig.DEFAULTS);
        CgWatchParty.install();
        party = CgWatchParty.create(CgAnchor.global())
                .control(CgPartyControl.EVERYONE)
                .screen(CgScreenSpec.wall(CgScreenSpec.Facing.SOUTH, 6.4f, 3.6f).at(0, 2.2f, 0))
                .spawn();
    }

    @Override
    public void render(HarnessContext ctx, FrameInfo frame) {
        if (party == null) start();
        CgJob.drain();   // a client thread's, as Minecraft's tick does: a site's answer lands here
        HarnessWorld.fire(ctx, ctx.getCamera3D().getViewMatrix(), ctx.getProjection());
        if (SHOT != null) script(ctx);
    }

    private void script(HarnessContext ctx) {
        frames++;
        if (frames == 5) ctx.getUi().open(WatchTogether.KIND);
        // The desktop brings a window back where it was last left, which may be half off the picture
        if (frames == 400) place(160);
        if (frames == 420) ctx.getArtifactService().requestCapture("idle");
        if (frames == 425) {
            party.cue(CgMediaRef.parse(SHOT));
            party.queue(CgMediaRef.parse("youtube:aqz-KE-bpKQ"));
            party.queue(CgMediaRef.parse("https://example.com/films/tides.mp4"));
        }
        // Nobody is here to press the consent card
        if (frames > 425) CgWatchParties.views().stream()
                .filter(view -> view.status() == CgPartyView.Status.ASKING)
                .forEach(view -> view.answer(true, CgMediaTrust.Scope.ONCE));
        // Put up and waiting: the app's card, then the screen in the world with the window out of its way
        boolean up = CgWatchParties.views().stream()
                .anyMatch(view -> view.media() != null && !view.media().poster().isEmpty());
        if (resolved == 0 && up) resolved = frames;
        if (resolved > 0 && frames == resolved + 500) ctx.getArtifactService().requestCapture("waiting");
        if (resolved > 0 && frames == resolved + 505) place(1150);
        if (resolved > 0 && frames == resolved + 560) {
            ctx.getArtifactService().requestCapture("world");
        }
        if (resolved > 0 && frames == resolved + 565) {
            place(160);
            party.play();
        }
        // A site takes seconds to answer, so wait for the film and give up after a minute
        boolean film = CgWatchParties.views().stream()
                .anyMatch(view -> view.media() != null && view.media().currentTime() > 8
                        && view.media().readyState().compareTo(CgMediaPlayer.ReadyState.HAVE_CURRENT_DATA) >= 0);
        if (frames % 600 == 0) System.out.println("[watch] frame " + frames + " " + CgWatchParties.views().stream()
                .map(view -> view.media() == null ? view.status().name()
                        : view.media().readyState() + " at " + view.media().currentTime()).toList());
        if (done == 0 && frames > 425 && (film || frames > 7200)) {
            done = frames;
            ctx.getArtifactService().requestCapture("playing");
            System.out.println("[watch] " + CgWatchParties.views().stream()
                    .map(view -> view.status() + " " + (view.media() == null ? "no player"
                            : view.media().readyState() + " at " + view.media().currentTime()
                                    + (view.media().paused() ? " paused" : " playing")))
                    .toList());
        }
    }

    private static void place(int left) {
        CgUiScreen.run(() -> {
            Desktop desktop = CgUiScreen.desktop();
            for (Application app : desktop.applications().running(WatchTogether.KIND)) {
                DesktopApplicationHost.mainOf(app).frame().moveTo(left, 8).resizeTo(960, 640);
            }
        });
    }

    /* The harness world's sky and ground, F9 for night */
    @Override
    public boolean editorEnvironment() {
        return true;
    }

    @Override
    public boolean uses3DCamera() {
        return true;
    }

    @Override
    public boolean shouldShutdownOnComplete() {
        return true;
    }

    @Override
    public boolean isRunning() {
        return SHOT == null || done == 0 || frames < done + 10;
    }

    @Override
    public void dispose() {
        if (party != null) party.despawn();
        CgMediaConfig.use(null);
    }
}
