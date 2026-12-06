package com.crystalgui.gauntlet.studio;

import com.crystalgraphics.gauntlet.CgGauntletCapture;
import com.crystalgraphics.gauntlet.CgGauntletController;
import com.crystalgraphics.gauntlet.CgGauntletState;
import com.crystalgraphics.platform.CgPlatform;
import com.crystalgraphics.platform.input.CgInputListener;
import com.crystalgraphics.platform.input.CgInputStage;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgraphics.platform.service.CgHostWindow;
import com.crystalgraphics.platform.world.CgEntityMovement;
import com.crystalgraphics.platform.world.CgPlayers;
import com.crystalgraphics.platform.world.CgWorldStimulus;
import com.crystalgraphics.render.host.CgHostEnvironment;
import com.crystalgraphics.render.host.CgStageHost;
import com.crystalgraphics.render.stage.CgRenderStage;
import com.crystalgraphics.render.view.CgView;
import com.crystalgraphics.variable.CgVar;
import com.crystalgui.screen.CgUiScreen;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import javax.annotation.Nullable;
import java.io.IOException;
import java.nio.file.Path;

/**
 * {@code crystalgui:studio} in Minecraft: the docs' picture studio's game, for the pictures that need one (an item, an
 * entity, a game screen, a world behind the window). {@link StudioPlayer} plays the shots; this gives it the game's
 * screen and world. {@code tools/studio/studio.py} starts it and writes its jobs, so run that, not this.
 *
 * <pre>{@code
 * python tools/studio/studio.py take css/introduction
 * }</pre>
 *
 * <p>The player's pointer and movement keys are kept out of the game's, and the scene's screen size, view, time and
 * weather are read back from the game before every picture, not only asked for.</p>
 */
public final class StudioTest extends CgGauntletController {

    public static final String ID = "crystalgui:studio";

    /** Whether the shots play in a world the scene sets, rather than on the main menu. */
    private static final boolean WORLD = CgVar.bool("crystalgui.studio.world", false, CgVar.DEV | CgVar.RESTART,
            "The picture studio plays in a world its scene sets (its commands, view, time and weather), not on the main menu.")
            .get();

    /** Whether the game's window is taken off the screen for the run: nobody watches it, and it draws all the same. */
    private static final boolean HIDDEN = CgVar.bool("crystalgui.studio.hidden", true, CgVar.DEV | CgVar.RESTART,
            "The picture studio hides the game's window, as the harness runs without showing its own.").get();

    private final StudioPlayer player = new StudioPlayer(new Game());

    @Override
    protected int timeoutSeconds() {
        return 86_400;
    }

    @Override
    protected void onInit() {
        if (HIDDEN) CgHostWindow.hide();
        player.init();
    }

    @Override
    protected void onStateChange(CgGauntletState from, CgGauntletState to) {
        if (WORLD && to.equals(CgGauntletState.TITLE)) enterWorld();
    }

    @Override
    protected void onEnd() {
        player.end();
    }

    @Override
    protected void onTick(float seconds) {
        if (!state().equals(WORLD ? CgGauntletState.IN_WORLD : CgGauntletState.TITLE)) return;
        player.tick(seconds);
    }

    /** The game: its screen, its pixels, and the world the scene's commands set. */
    private final class Game implements StudioHost {
        /** The world's time of day and weather, copied while a stage has them: they can't be read outside one. */
        private long dayTime = -1;
        private float rain = Float.NaN, thunder = Float.NaN;
        @Nullable
        private CgInputStage.Registration keyboard;

        @Override
        public int width() {
            return CgGauntletCapture.width();
        }

        @Override
        public int height() {
            return CgGauntletCapture.height();
        }

        @Override
        public void pixels(int x, int y, int width, int height, Pixels sink) {
            CgGauntletCapture.pixels(x, y, width, height, new CgGauntletCapture.PixelSink() {
                @Override
                public void accept(int[] pixels) {
                    sink.accept(pixels);
                }

                @Override
                public void failed(String reason) {
                    sink.failed(reason);
                }
            });
        }

        @Override
        public byte[] png(int[] pixels, int width, int height) throws IOException {
            return CgGauntletCapture.png(pixels, width, height);
        }

        @Override
        public void screenshot(Path file) {
            CgGauntletCapture.request(file);
        }

        @Override
        public boolean world() {
            return WORLD;
        }

        @Override
        public void begin() {
            if (WORLD) {
                CgPlatform.get(CgWorldStimulus.SERVICE).keepRunning();
                CgRenderStage.OVERLAY.register(0, frame -> {
                    if (frame.view() != CgView.main()) return;
                    CgHostEnvironment world = CgStageHost.frame(CgStageHost.WORLD_OPAQUE).environment();
                    dayTime = world.dayTime();
                    rain = world.rain();
                    thunder = world.thunder();
                });
            }
            // Alt-Tab's Alt is the key that opens the desktop. hostKey comes after this stage, so the studio's own keys pass
            keyboard = CgInputStage.SCREEN.register(Integer.MIN_VALUE, new CgInputListener() {
                @Override
                public boolean key(CgSystemInput.Keyboard.Event event) {
                    return true;
                }

                @Override
                public boolean character(CgSystemInput.Keyboard.Event event) {
                    return !player.typing();
                }
            });
        }

        @Override
        public void end() {
            if (keyboard != null) keyboard.close();
            if (WORLD) CgEntityMovement.holdInput(false);
            CgUiScreen.holdHostPointer(false);
            if (CgUiScreen.isInstalled() && CgUiScreen.isOpen()) CgUiScreen.close();
        }

        @Override
        public void leaveDesktop() {
            CgUiScreen.holdHostPointer(false);
            if (CgUiScreen.isOpen()) CgUiScreen.close();
            CgEntityMovement.holdInput(true);
        }

        @Override
        public void enterDesktop() {
            CgUiScreen.open();
            CgUiScreen.holdHostPointer(true);
        }

        @Override
        public void clearToasts() {
            if (WORLD) CgPlatform.get(CgWorldStimulus.SERVICE).clearToasts();
        }

        @Override
        public boolean command(String command) {
            return WORLD && CgPlatform.get(CgWorldStimulus.SERVICE).command(command);
        }

        @Nullable
        @Override
        public String wrong(JsonObject wanted) {
            if (!WORLD) return null;
            Object who = CgPlayers.local();
            float yaw = CgEntityMovement.yaw(who), pitch = CgEntityMovement.pitch(who);
            JsonArray view = wanted.getAsJsonArray("view");
            if (!(turn(yaw, view.get(0).getAsFloat()) < 0.01f) || !(turn(pitch, view.get(1).getAsFloat()) < 0.01f)) {
                return "the player looks at yaw " + yaw + ", pitch " + pitch + ", not " + view;
            }
            long time = wanted.get("time").getAsLong();
            if (dayTime < 0 || dayTime % 24_000 != time) return "the time is " + dayTime + ", not " + time;
            if (!(rain == 0f) || !(thunder == 0f)) return "the weather isn't clear: rain " + rain + ", thunder " + thunder;
            return null;
        }

        /** Degrees between two angles, so 180 and -180 are the same; NaN stays NaN. */
        private float turn(float from, float to) {
            return Math.abs((((from - to) % 360f) + 540f) % 360f - 180f);
        }

        @Override
        public void finish() {
            endTest();
        }

        @Override
        public void fail(String key, String why) {
            StudioTest.this.fail(key, why);
        }

        @Override
        public void info(String key, String value) {
            StudioTest.this.info(key, value);
        }

        @Override
        public void busy(String what) {
            markHeartbeatActive(what);
        }
    }
}
