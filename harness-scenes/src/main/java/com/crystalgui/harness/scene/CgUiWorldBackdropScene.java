package com.crystalgui.harness.scene;

import com.crystalgraphics.harness.FrameInfo;
import com.crystalgraphics.harness.InteractiveSceneLifecycle;
import com.crystalgraphics.harness.camera.Camera3D;
import com.crystalgraphics.harness.config.HarnessContext;
import com.crystalgraphics.harness.scene.test.HarnessWorld;
import com.crystalgraphics.render.scene.CgScene;
import com.crystalgraphics.widget.CgWidgetComponent;
import com.crystalgraphics.world.placement.CgPlacement;
import com.crystalgraphics.collision.CgCollisionWorld;
import com.crystalgraphics.platform.input.CgInputStage;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgraphics.platform.world.CgEntityQuery;
import com.crystalgraphics.platform.world.CgWorldQuery;
import com.crystalgraphics.world.placement.client.CgPlacing;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.app.cinema.CrystalCinema;
import com.crystalgui.application.Application;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.Presentation;
import com.crystalgui.screen.CgUiScreen;
import com.crystalgui.screen.WorldDesktop;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.theme.UiThemeManager;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;
import com.crystalgui.world.CgDocumentContent;

/**
 * A CrystalGUI document on a tilted panel in the world, CSS glass and all: its picture begins with the world behind
 * it. Where the mapping is right the panel's clear parts cannot be
 * told from the world around them.
 */
public class CgUiWorldBackdropScene implements InteractiveSceneLifecycle {

    private static final boolean APP = Boolean.getBoolean("crystalgui.harness.backdrop.app");
    private static final boolean DROP = Boolean.getBoolean("crystalgui.harness.backdrop.drop");
    /* Where the drag presses and releases, x,y;x,y in window pixels */
    private static final String PATH = System.getProperty("crystalgui.harness.backdrop.dropPath", "640,120;640,640");
    /* The application alone on its wall, placed once and the sign out of the way: what is photographed and profiled */
    private static final boolean ALONE = Boolean.getBoolean("crystalgui.harness.backdrop.alone");
    private static final boolean SCREEN = Boolean.getBoolean("crystalgui.harness.backdrop.screen");
    private static final boolean CARRY = Boolean.getBoolean("crystalgui.harness.backdrop.carry");
    private static final boolean PUT = Boolean.getBoolean("crystalgui.harness.backdrop.put");
    private static final boolean FOCUS = Boolean.getBoolean("crystalgui.harness.backdrop.focus");
    private TextField typed;
    private static final boolean DESKTOP = Boolean.getBoolean("crystalgui.harness.backdrop.desktop");
    private static final boolean APP_CLICK = Boolean.getBoolean("crystalgui.harness.backdrop.appClick");
    private static final boolean CLICK = Boolean.getBoolean("crystalgui.harness.backdrop.click");
    private static final float yawTo = Float.parseFloat(System.getProperty("crystalgui.harness.backdrop.yaw", "0"));
    private static final float pitchTo = Float.parseFloat(System.getProperty("crystalgui.harness.backdrop.pitch", "0"));
    private static final boolean SHOTS = Boolean.getBoolean("crystalgui.harness.backdrop.shots");
    private static final float WIDE = 6, TALL = 3.4f;
    private static final int PX = 1024, PY = 580;

    private static final String CSS = """
            .sign { display: flex; width: 100%; height: 100%; padding: 40px; flex-direction: row; gap: 32px;
                    border: 3px solid white; border-radius: 18px; }
            .glass { display: flex; width: 440px; height: 100%; border-radius: 28px; padding: 24px; flex-direction: column; gap: 16px;
                     background: rgba(255, 255, 255, 0.18); border: 2px solid rgba(255, 255, 255, 0.5);
                     backdrop-filter: blur(18px) saturate(1.4); }
            .side { display: flex; flex-direction: column; gap: 20px; }
            .card { width: 320px; height: 110px; border-radius: 16px; padding: 20px; background: #1B2430;
                    border: 2px solid #4DA3FF; }
            .pill { display: flex; width: 320px; height: 46px; border-radius: 23px; background: #4DA3FF; align-items: center;
                    justify-content: center; }
            .heading { font-size: 34px; color: white; }
            .words { font-size: 20px; color: white; }
            """;

    private Camera3D camera;
    private CgWidgetComponent panel;
    private ApplicationKind buttonApp;
    private CgPlacement stands;
    private int frames;

    @Override
    public void init(HarnessContext ctx) {
        camera = ctx.getCamera3D();
        camera.moveCamera(0, 2, 6);
        camera.setYaw(0);
        // Things to be seen through it, at different depths
        int[] colours = {0xFFE0483E, 0xFF3FA65B, 0xFF3B7DD8, 0xFFE8B931, 0xFF8E5BD0};
        for (int i = 0; i < colours.length; i++) {
            int colour = colours[i];
            CgScene.client().canvas((c, w, h) -> c.box(0, 0, w, h).fill(colour).draw())
                    .size(1.1f, 2.6f).solid()
                    .at(-4 + i * 2, 1.6, -5 - i % 2 * 2).spawn();
        }
        // Facing south, turned 25 degrees and tipped back 8
        stands = new CgPlacement(0.3, 2.2, 0, 25, 8, WIDE, TALL);
        panel = CgWidgetComponent.world(new CgDocumentContent(sign(), 1024), stands).pixels(Integer.getInteger("crystalgui.harness.backdrop.pixels", PX)).backdrop(true)
                .interactive(12);
        CgPlacing.world(() -> CgCollisionWorld.of(CgWorldQuery.NONE, CgEntityQuery.NONE));
    }

    private static UIDocument sign() {
        UIDocument document = new UIDocument();
        UiThemeManager themes = UiThemeManager.getInstance();
        themes.installInto(document.styles());
        document.styles().addStylesheet(StyleSheet.parse(CSS));
        Button counter = new Button("Click me");
        int[] clicks = {0};
        counter.onPressed.connect(() -> {
            counter.setText("Clicked " + ++clicks[0]);
            System.out.println("[panel] clicked " + clicks[0]);
        });
        UIElement sign = box("sign", box("glass", words("heading", "Glass on a wall"),
                words("words", "backdrop-filter over the real world")),
                box("side", box("card", words("words", "A document, unchanged")),
                        box("pill", words("words", "Any CSS")), counter));
        document.append(sign);
        return document;
    }

    private static UIElement box(String name, UIElement... children) {
        UIElement box = new UIElement();
        box.addClass(name);
        for (UIElement child : children) box.append(child);
        return box;
    }

    private static UIElement words(String name, String said) {
        UIText text = new UIText(said);
        text.addClass(name);
        return text;
    }

    @Override
    public void render(HarnessContext ctx, FrameInfo frame) {
        frames++;
        // An application beside the sign: Crystal Cinema on a panel of its own
        if (APP && frames == 5) ctx.getUi().open(CrystalCinema.KIND);
        if (APP && frames == 40) {
            CgUiScreen.close();
            CrystalCinema.KIND.open().inWorld(new CgPlacement(0, 2.4, -1.5, 0, 0, 7, 3.94f), 960).show();
            if (!ALONE) CgUiScreen.run(() -> CgUiScreen.desktop().applications().running(CrystalCinema.KIND)
                    .forEach(app -> CgUiScreen.desktop().applicationHost().present(app, Presentation.WORLD)));
        }
        if (ALONE && frames == 1) panel.at(stands.moved(0, -1000, 0));
        // An application of one button on a panel of its own, straight ahead: its input goes through the portal
        if (APP_CLICK && frames == 5) {
            ApplicationKind kind = ApplicationKind.define("cgui_harness:panel_button").title("Button").launch(app -> {
                Button button = new Button("Press the app");
                button.layout(layout -> layout.widthPercent(100).heightPercent(100));
                button.onPressed.connect(() -> {
                    button.setText("Pressed");
                    System.out.println("[panel] the app was pressed");
                });
                return new Application() {
                    @Override
                    public UIElement content() {
                        return button;
                    }

                    @Override
                    public void dispose() {
                    }
                };
            }).build();
            ctx.getUi().open(CrystalCinema.KIND);
            kind.run();
            buttonApp = kind;
        }
        if (APP_CLICK && frames == 40) {
            CgUiScreen.close();
            panel.at(stands.moved(0, -1000, 0));
            buttonApp.open().inWorld(new CgPlacement(0, 2, 2, 0, 0, 3, 1.7f), 480).show();
        }
        if (APP_CLICK && (frames == 150 || frames == 153)) {
            CgInputStage.WORLD.mouseButton(new CgSystemInput.Mouse.Event(0, 0, 0, 0, 0, frames == 150, 0, 0));
        }
        if (APP_CLICK && frames == 400) ctx.getArtifactService().requestCapture("app-clicked");
        // Focus: use the sign's button's panel, then click and type through the mouse
        if (FOCUS && frames == 5) {
            TextField box = new TextField();
            box.layout(layout -> layout.widthPercent(40).height(40));
            typed = box;
            UIDocument document = new UIDocument();
            UiThemeManager.getInstance().installInto(document.styles());
            box.onTextChanged.connect(text -> System.out.println("[panel] typed " + text));
            document.append(box);
            panel.at(stands.moved(0, -1000, 0));
            CgWidgetComponent.world(new CgDocumentContent(document, 640), new CgPlacement(0, 2, 2, 0, 0, 3, 1.7f))
                    .pixels(640).interactive(8);
        }
        if (FOCUS && frames == 40) {
            camera.setYaw(0);
            camera.setPitch(0);
        }
        if (FOCUS && (frames == 60 || frames == 62)) {
            CgInputStage.WORLD.mouseButton(new CgSystemInput.Mouse.Event(0, 0, 0, 0, 1, frames == 60, 0, 0));
        }
        if (FOCUS && (frames == 90 || frames == 93)) {
            // The box is at the panel's top left: the mouse over it, in window pixels
            CgInputStage.SCREEN.mouseButton(new CgSystemInput.Mouse.Event(500, 262, 0, 0, 0, frames == 90, 0, 0));
        }
        if (FOCUS && frames == 120) {
            for (char c : "hi".toCharArray()) {
                CgInputStage.SCREEN.character(new CgSystemInput.Keyboard.Event(c, 0, true, false, 0));
            }
        }
        if (FOCUS && frames == 160) ctx.getArtifactService().requestCapture("focus");
        // Put in World from the window's menu: run the command, aim, click
        if (PUT && frames == 5) ctx.getUi().open(CrystalCinema.KIND);
        if (PUT && frames == 60) {
            CgUiScreen.run(() -> WorldDesktop.holdApp(CrystalCinema.KIND));
            panel.at(stands.moved(0, -1000, 0));
            CgPlacing.world(() -> CgCollisionWorld.of(CgWorldQuery.NONE, CgEntityQuery.NONE));
        }
        if (PUT && frames == 70) {
            camera.setYaw(0);
            camera.setPitch(-8);
        }
        if (PUT && frames == 125) ctx.getArtifactService().requestCapture("holding");
        if (PUT && (frames == 130 || frames == 133)) {
            CgInputStage.WORLD.mouseButton(new CgSystemInput.Mouse.Event(0, 0, 0, 0, 0, frames == 130, 0, 0));
        }
        if (PUT && frames == 240) ctx.getArtifactService().requestCapture("put");
        // Held, then following as the viewer walks and turns
        if (CARRY && frames == 500) CgUiScreen.run(() -> WorldDesktop.carry(CrystalCinema.KIND, false, true));
        if (CARRY && frames == 600) ctx.getArtifactService().requestCapture("held");
        if (CARRY && frames == 610) CgUiScreen.run(() -> WorldDesktop.carry(CrystalCinema.KIND, true, false));
        if (CARRY && frames == 640) {
            camera.moveCamera(3, 2, 4);
            camera.setYaw(90);
        }
        if (CARRY && frames == 780) ctx.getArtifactService().requestCapture("followed");
        // A window dragged by its caption onto the drop pill
        if (DROP && frames == 5) ctx.getUi().open(CrystalCinema.KIND);
        if (DROP && frames > 400 && frames <= 490) drag(ctx);
        if (DROP && frames == 480) ctx.getArtifactService().requestCapture("drop");
        if (DROP && frames == 600) ctx.getArtifactService().requestCapture("dropped");
        // An application as a game screen, its window about it
        if (SCREEN && frames == 5) ctx.getUi().open(CrystalCinema.KIND);
        if (SCREEN && frames == 420) CgUiScreen.run(() -> CgUiScreen.desktop().applications()
                .running(CrystalCinema.KIND).forEach(app -> CgUiScreen.desktop().applicationHost()
                        .present(app, Presentation.SCREEN)));
        if (SCREEN && frames == 700) ctx.getArtifactService().requestCapture("screen");
        // The desktop with an application open, closed, then on a panel of its own
        if (DESKTOP && frames == 5) ctx.getUi().open(CrystalCinema.KIND);
        if (DESKTOP && frames == 60) {
            CgUiScreen.close();
            panel.at(stands.moved(0, -1000, 0));
        }
        if (DESKTOP && frames == 120) WorldDesktop.hang(new CgPlacement(0, 2.3, 1.5, 0, 0, 5.4f, 3.0375f));
        // The crosshair on the wall desktop, and a press
        if (DESKTOP && frames == 180 && (yawTo != 0 || pitchTo != 0)) {
            camera.setYaw(yawTo);
            camera.setPitch(pitchTo);
        }
        if (DESKTOP && (yawTo != 0 || pitchTo != 0) && (frames == 200 || frames == 203)) {
            CgInputStage.WORLD.mouseButton(new CgSystemInput.Mouse.Event(0, 0, 0, 0, 0, frames == 200, 0, 0));
        }
        if (DESKTOP && frames == 300) ctx.getArtifactService().requestCapture("desktop");
        // The crosshair on the button, and a press as a host sends one
        if (CLICK && frames == 60) {
            camera.setYaw(yawTo);
            camera.setPitch(pitchTo);
        }
        if (CLICK && (frames == 90 || frames == 93)) {
            CgInputStage.WORLD.mouseButton(new CgSystemInput.Mouse.Event(0, 0, 0, 0, 0, frames == 90, 0, 0));
        }
        if (CLICK && frames == 120) ctx.getArtifactService().requestCapture("clicked");
        if (APP && frames == 400) ctx.getArtifactService().requestCapture("app");
        // One shot without the panel, to measure the backdrop against
        if (SHOTS && frames == 91) panel.at(stands.moved(0, -1000, 0));
        if (SHOTS && frames == 120) panel.at(stands);
        HarnessWorld.fire(ctx, camera.getViewMatrix(), ctx.getProjection());
        if (!SHOTS) return;
        if (frames == 90) ctx.getArtifactService().requestCapture("front");
        if (frames == 119) ctx.getArtifactService().requestCapture("off");
        if (frames == 121) {
            camera.moveCamera(5, 2.4f, 4);
            camera.setYaw(49);
        }
        if (frames == 180) ctx.getArtifactService().requestCapture("side");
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
        if (SCREEN) return frames < 710;
        if (DROP) return frames < 610;
        if (PUT) return frames < (CARRY ? 790 : 250);
        if (FOCUS) return frames < 170;
        if (DESKTOP) return frames < 310;
        if (APP_CLICK) return frames < 410;
        if (CLICK) return frames < 130;
        // Alone it is measured, ended by the profile or the run's cap: its application takes seconds to open, however
        // many frames that is
        if (ALONE) return true;
        if (APP) return frames < 410;
        return !SHOTS || frames < 190;
    }

    @Override
    public void dispose() {
        if (panel != null) panel.remove();
    }

    /* Pressed at 401, moved to the end by 460, held for a picture, released at 490 */
    private void drag(HarnessContext ctx) {
        String[] ends = PATH.split(";");
        String[] a = ends[0].split(","), b = ends[1].split(",");
        float t = Math.min(1, Math.max(0, (frames - 405) / 55f));
        int x = Math.round(Integer.parseInt(a[0]) + t * (Integer.parseInt(b[0]) - Integer.parseInt(a[0])));
        int y = Math.round(Integer.parseInt(a[1]) + t * (Integer.parseInt(b[1]) - Integer.parseInt(a[1])));
        int button = frames == 401 || frames == 490 ? 0 : -1;
        CgUiScreen.hostPointer(CgUiScreen.document(), x, y, button, frames == 401);
    }
}
