package com.crystalgui.harness.scene;

import com.crystalgraphics.input.CgPointerSource;
import com.crystalgraphics.input.CgPick;
import com.crystalgraphics.input.CgInputSurface;
import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgraphics.api.texture.CgTexture;
import com.crystalgraphics.collision.CgCollisionWorld;
import com.crystalgraphics.harness.FrameInfo;
import com.crystalgraphics.harness.InteractiveSceneLifecycle;
import com.crystalgraphics.harness.camera.Camera3D;
import com.crystalgraphics.harness.config.HarnessContext;
import com.crystalgraphics.harness.runtime.HarnessWindow;
import com.crystalgraphics.harness.scene.test.HarnessWorld;
import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgraphics.platform.service.CgScreens;
import com.crystalgraphics.platform.world.CgEntityQuery;
import com.crystalgraphics.platform.world.CgWorldQuery;
import com.crystalgraphics.render.stage.CgStageFrame;
import com.crystalgraphics.widget.CgWidgetComponent;
import com.crystalgraphics.widget.CgWidgetContent;
import com.crystalgraphics.world.placement.CgPlacement;
import com.crystalgraphics.world.placement.client.CgPlacing;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.desktop.window.WindowFrame;
import com.crystalgui.screen.CgUiScreen;

import javax.annotation.Nullable;

import java.util.List;

/**
 * Input on a panel in the world, scripted down the route real input takes: a panel that records what reaches it, and
 * each rule checked and printed as {@code [input] PASS} or {@code FAIL}. Ends itself.
 */
public class CgUiWorldInputScene implements InteractiveSceneLifecycle {

    private static final int CENTRE_X = 800, CENTRE_Y = 450, TASKBAR_Y = 885;

    private final Recorder panel = new Recorder();
    private CgWidgetComponent component;
    private Camera3D camera;
    private int frames, failed;
    private boolean covered;

    @Override
    public void init(HarnessContext ctx) {
        camera = ctx.getCamera3D();
        // Its screen host, which a panel that takes the mouse opens a screen on
        ctx.getUi();
        camera.moveCamera(0, 2, 6);
        camera.setYaw(0);
        component = CgWidgetComponent.world(panel, new CgPlacement(0, 2, 2, 0, 0, 3, 1.7f)).pixels(480).interactive(8);
        CgPlacing.world(() -> CgCollisionWorld.of(CgWorldQuery.NONE, CgEntityQuery.NONE));
    }

    @Override
    public void render(HarnessContext ctx, FrameInfo frame) {
        switch (++frames) {
            // A drag that leaves the panel goes on reaching it, outside its rectangle
            case 60 -> button(CgMouseCodes.LEFT_BUTTON, true);
            case 62 -> camera.setYaw(60);
            case 66 -> check("drag off the panel", panel.x != -1 && (panel.x < 0 || panel.x > panel.width),
                    "last at " + panel.x + "," + panel.y);
            case 68 -> button(CgMouseCodes.LEFT_BUTTON, false);
            case 70 -> camera.setYaw(0);
            case 80 -> button(CgMouseCodes.RIGHT_BUTTON, true);
            case 82 -> button(CgMouseCodes.RIGHT_BUTTON, false);
            case 88 -> {
                check("right-click reaches the panel", panel.right == 2 && !CgScreens.anyOpen(),
                        panel.right + " events, screen " + CgScreens.anyOpen());
                CgScreens.closeFront();
            }
            case 96 -> ctx.getArtifactService().requestCapture("cursor");
            case 100 -> key(CgKeyCodes.KEY_G);
            case 106 -> check("G frees the mouse", CgScreens.anyOpen(), "no screen opened");
            case 110 -> {
                panel.left = 0;
                button(CgMouseCodes.LEFT_BUTTON, true);
                button(CgMouseCodes.LEFT_BUTTON, false);
            }
            case 116 -> check("free mouse clicks the panel", panel.left == 2 && CgScreens.anyOpen(), panel.left + " events");
            case 120 -> key(CgKeyCodes.KEY_ESCAPE);
            case 126 -> check("Escape goes to the panel first", CgScreens.anyOpen() && panel.escapes == 1,
                    "screen " + CgScreens.anyOpen() + ", panel heard " + panel.escapes);
            case 130 -> key(CgKeyCodes.KEY_ESCAPE);
            case 136 -> {
                check("Escape then leaves the panel", !CgScreens.anyOpen(), "screen still open");
            }
            // The desktop, over the same panel: bare desktop lets the mouse through, the taskbar does not
            case 140 -> key(CgKeyCodes.KEY_ESCAPE);
            // A window the desktop restored covers the middle: it takes the click, not the panel behind it
            case 200 -> {
                panel.left = 0;
                covered = !windows().isEmpty();
                click(CENTRE_X, CENTRE_Y);
            }
            case 206 -> {
                check("a window is in front of a panel", !covered || panel.left == 0, panel.left + " events");
                CgUiScreen.execute(() -> windows().forEach(WindowFrame::minimize));
            }
            case 240 -> {
                panel.left = 0;
                click(CENTRE_X, CENTRE_Y);
            }
            case 246 -> {
                check("a click on bare desktop reaches the panel", CgScreens.anyOpen() && panel.left == 2,
                        "screen " + CgScreens.anyOpen() + ", " + panel.left + " events");
                type('a');
            }
            case 252 -> check("the panel clicked has the keyboard", panel.typed == 1, panel.typed + " characters");
            case 254 -> key(CgKeyCodes.KEY_ESCAPE);
            case 260 -> {
                check("Escape leaves the panel before the desktop", CgScreens.anyOpen(), "the desktop closed");
                type('b');
            }
            case 266 -> {
                check("a panel left has no keyboard", panel.typed == 1, panel.typed + " characters");
                click(CENTRE_X, CENTRE_Y);
            }
            case 268 -> {
                panel.left = 0;
                click(CENTRE_X, TASKBAR_Y);
            }
            case 272 -> {
                check("the taskbar is in front of a panel", panel.left == 0, panel.left + " events");
                type('c');
            }
            case 278 -> {
                check("a click elsewhere takes the keyboard back", panel.typed == 1, panel.typed + " characters");
                System.out.println("[input] " + (failed == 0 ? "all passed" : failed + " failed"));
            }
            default -> {
            }
        }
        HarnessWorld.fire(ctx, camera.getViewMatrix(), ctx.getProjection());
    }

    private static List<WindowFrame> windows() {
        return Desktop.of(CgUiScreen.document()).windowManager().registry().windows();
    }

    private static void button(int button, boolean pressed) {
        HarnessWindow.script(new CgSystemInput.Mouse.Event(CENTRE_X, CENTRE_Y, 0, 0, button, pressed, 0f,
                System.currentTimeMillis()));
    }

    private static void click(int x, int y) {
        long now = System.currentTimeMillis();
        HarnessWindow.script(new CgSystemInput.Mouse.Event(x, y, 0, 0, CgMouseCodes.LEFT_BUTTON, true, 0f, now));
        HarnessWindow.script(new CgSystemInput.Mouse.Event(x, y, 0, 0, CgMouseCodes.LEFT_BUTTON, false, 0f, now));
    }

    private static void type(char typed) {
        HarnessWindow.script(new CgSystemInput.Keyboard.Event(typed, CgKeyCodes.KEY_NONE, true, false,
                System.currentTimeMillis()));
    }

    private static void key(int key) {
        long now = System.currentTimeMillis();
        HarnessWindow.script(new CgSystemInput.Keyboard.Event((char) 0, key, true, false, now));
        HarnessWindow.script(new CgSystemInput.Keyboard.Event((char) 0, key, false, false, now));
    }

    private void check(String rule, boolean held, String otherwise) {
        if (!held) failed++;
        System.out.println("[input] " + (held ? "PASS " : "FAIL ") + rule + (held ? "" : ": " + otherwise));
    }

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
        return frames < 290;
    }

    @Override
    public void dispose() {
        if (component != null) component.remove();
    }

    /* What reached the panel. Its first Escape is used, as a panel with a menu open uses it */
    private static final class Recorder implements CgWidgetContent {

        private int x = -1, y = -1, width, left, right, escapes, typed;

        @Override
        @Nullable
        public CgTexture draw(CgStageFrame frame, int width, int height, @Nullable CgTexture backdrop) {
            this.width = width;
            return null;
        }

        @Override
        public boolean paint(CgStageFrame frame, CgCanvas canvas, int width, int height) {
            this.width = width;
            canvas.box(0, 0, width, height).fill(0xF01B2430).radius(16).draw();
            canvas.box(24, 24, width - 48, 56).fill(0xFF4DA3FF).radius(12).draw();
            return true;
        }

        private final CgInputSurface input = new CgInputSurface() {
            @Override
            public void pick(float atX, float atY, CgPick out) {
                out.here();
            }

            @Override
            public void pointer(CgSystemInput.Mouse.Event event, CgPointerSource source) {
                mouse(event);
            }

            @Override
            public boolean key(CgSystemInput.Keyboard.Event event) {
                return Recorder.this.key(event);
            }
        };

        @Override
        public CgInputSurface input() {
            return input;
        }

        private void mouse(CgSystemInput.Mouse.Event event) {
            if (event.button() == CgMouseCodes.LEFT_BUTTON) left++;
            else if (event.button() == CgMouseCodes.RIGHT_BUTTON) right++;
            else {
                x = event.x();
                y = event.y();
            }
        }

        private boolean key(CgSystemInput.Keyboard.Event event) {
            if (event.key() == CgKeyCodes.KEY_NONE && event.character() != 0) {
                typed++;
                return true;
            }
            if (event.key() != CgKeyCodes.KEY_ESCAPE || !event.pressed() || escapes > 0) return false;
            escapes++;
            return true;
        }
    }
}
