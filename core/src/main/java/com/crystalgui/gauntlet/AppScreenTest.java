package com.crystalgui.gauntlet;

import java.util.concurrent.atomic.AtomicInteger;
import javax.annotation.Nullable;

import com.crystalgraphics.gauntlet.CgGauntletController;
import com.crystalgraphics.gauntlet.CgGauntletState;
import com.crystalgraphics.platform.input.CgInput;
import com.crystalgraphics.platform.input.CgInputStage;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgui.app.frameprofiler.FrameProfiler;
import com.crystalgui.application.ApplicationRegistry;
import com.crystalgui.app.vfxlab.VfxLab;
import com.crystalgui.app.gamegallery.GameGallery;
import com.crystalgui.app.gallery.GalleryRoute;
import com.crystalgui.app.gamegallery.GalleryPage;
import com.crystalgui.app.frameprofiler.FrameProfilerPanel;
import com.crystalgui.application.Application;
import com.crystalgui.widget.text.UIText;
import com.crystalgui.widget.overlay.Popover;
import com.crystalgui.desktop.notification.NotificationBalloons;
import com.crystalgui.core.notify.Notification;
import com.crystalgui.application.SizeClasses;
import com.crystalgui.application.AppContext;
import com.crystalgui.application.ApplicationFrame;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.ApplicationRuntime;
import com.crystalgui.application.Presentation;
import com.crystalgui.application.nav.Navigator;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.desktop.app.AppDocument;
import com.crystalgui.desktop.app.DesktopApplicationHost;
import com.crystalgui.desktop.window.WindowChrome;
import com.crystalgui.screen.CgUiScreen;
import com.crystalgui.screen.UiScale;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.TextField;

/**
 * {@code crystalgui:app-screen}: one application shown as a game screen from a world where the desktop was never
 * opened, a click and typing reaching it through the host's input stage, switched to a window and back with its typed
 * text in the same field, the Frame Profiler's gear in both hosts, and a launch that throws said in a screen.
 *
 * <pre>{@code
 * -Dcrystalgraphics.gauntlet=crystalgui:app-screen
 * }</pre>
 */
public final class AppScreenTest extends CgGauntletController {

    public static final String ID = "crystalgui:app-screen";

    private static final String TYPED = "abc";
    /** Seconds in a world before it starts, so the world's pipeline has run some frames. */
    private static final float START_AFTER = 3f;
    /** Frames between steps: a show and a switch each take a few. */
    private static final int STEP = 20;

    private static TextField field;
    private static AppContext context;
    @Nullable
    private static Popover popover;

    /** The stand-in: one text field, centred in a screen; compact in its 600-pixel window. */
    private static final ApplicationKind PROBE = ApplicationKind.define("crystalgui:app-screen-probe").title("Probe")
            .presents(Presentation.SCREEN)
            .compactBelow(800f)
            .window(w -> w.size(600f, 300f))
            .content(app -> {
                context = app;
                field = new TextField();
                field.layout(l -> l.width(600f).height(80f));
                return field;
            })
            .build();

    /** A launch that throws from its builder. */
    private static final ApplicationKind THROWS = ApplicationKind.define("crystalgui:app-screen-throws").title("Throws")
            .presents(Presentation.SCREEN)
            .content(app -> {
                throw new IllegalStateException("a stand-in that never builds");
            })
            .build();

    private boolean started;
    private int frame;
    @Nullable
    private Application probe;

    @Override
    protected void onStateChange(CgGauntletState from, CgGauntletState to) {
        if (to.equals(CgGauntletState.TITLE)) enterWorld();
    }

    @Override
    protected void onTick(float seconds) {
        if (!started) {
            if (!state().equals(CgGauntletState.IN_WORLD) || timeInState() < START_AFTER) return;
            started = true;
            markHeartbeatActive("in a world");
            check("app-screen.no-desktop", !CgUiScreen.isOpen(), "the desktop was never opened");
            ApplicationRuntime runtime = ApplicationRuntime.client();
            if (runtime == null) {
                fail("app-screen.runtime", "no client runtime");
                endTest();
                return;
            }
            // on the runtime's thread, whose sequence the registry's signals belong to
            runtime.host().execute(() -> {
                runtime.applications().install(PROBE);
                runtime.applications().install(THROWS);
                PROBE.open().show();
            });
            return;
        }
        frame++;
        switch (frame) {
            case STEP -> CgUiScreen.run(this::clickAndType);
            case 3 * STEP / 2 -> CgUiScreen.run(this::popupAndToast);
            case 2 * STEP -> CgUiScreen.run(() -> {
                hostSays("screen", Presentation.SCREEN, false);
                typedAndSwitchToWindow();
            });
            case 5 * STEP / 2 -> CgUiScreen.run(this::popupAndToast);
            case 3 * STEP -> CgUiScreen.run(() -> {
                hostSays("window", Presentation.WINDOW, true);
                inWindowAndBack();
            });
            case 4 * STEP -> CgUiScreen.run(this::backInScreen);
            case 5 * STEP -> FrameProfiler.KIND.open().as(Presentation.SCREEN).show();
            case 6 * STEP -> CgUiScreen.run(() -> gear("screen"));
            case 7 * STEP -> CgUiScreen.run(() -> present(FrameProfiler.KIND, Presentation.WINDOW));
            case 8 * STEP -> CgUiScreen.run(() -> gear("window"));
            case 9 * STEP -> CgUiScreen.run(() -> {
                close(FrameProfiler.KIND);
                THROWS.open().show();
            });
            case 10 * STEP -> CgUiScreen.run(this::faultShown);
            case 11 * STEP -> openAtRoutes();
            case 13 * STEP -> keptScreenOpened();
            case 14 * STEP -> CgUiScreen.run(this::keptScreenHidden);
            case 16 * STEP -> CgUiScreen.run(this::keptScreenIdle);
            case 17 * STEP -> keptScreenBack();
            case 18 * STEP -> VfxLab.KIND.open().as(Presentation.SCREEN).show();
            case 19 * STEP -> CgUiScreen.run(() -> hide(VfxLab.KIND));
            case 20 * STEP -> CgUiScreen.run(() -> check("app-screen.destroy-on-close", running(VfxLab.KIND) == null,
                    "the VFX Lab closed as a screen is gone"));
            case 21 * STEP -> endTest();
            default -> {
            }
        }
    }

    private void clickAndType() {
        UIElement layer = screenLayer();
        check("app-screen.shown", CgUiScreen.mode() == CgUiScreen.Mode.GAME_SCREEN && layer != null,
                "the probe is up as a screen, mode " + CgUiScreen.mode());
        probe = running(PROBE);
        Desktop desktop = CgUiScreen.desktop();
        var work = desktop.windowLayer().box();
        info("app-screen.shell", "attached " + (desktop.parent() != null) + ", suspended " + desktop.isSuspended()
                + ", work area " + (work == null ? "no box" : work.width() + "x" + work.height())
                + ", layer in it " + (layer != null && layer.parent() == desktop.windowLayer())
                + ", presented " + CgUiScreen.presentedFrames()
                + ", document " + (desktop.document() == null ? "none" : desktop.document().box() == null ? "no box"
                : desktop.document().box().width() + "x" + desktop.document().box().height()));
        if (layer == null || layer.box() == null) return;
        check("app-screen.whole-window", desktop.document().box() != null
                && Math.abs(layer.box().height() - desktop.document().box().height()) < 1f,
                "the screen is the whole game window: " + layer.box().height() + " of " + desktop.document().box().height());
        float scale = UiScale.desktop();
        int x = Math.round((layer.box().worldX() + layer.box().width() / 2f) * scale);
        int y = Math.round((layer.box().worldY() + layer.box().height() / 2f) * scale);
        CgInput.movePointer(x, y);
        boolean down = CgInputStage.SCREEN.mouseButton(new CgSystemInput.Mouse.Event(x, y, 0, 0, 0, true, 0f,
                System.currentTimeMillis()));
        CgInputStage.SCREEN.mouseButton(new CgSystemInput.Mouse.Event(x, y, 0, 0, 0, false, 0f, System.currentTimeMillis()));
        // WHICH WAY A MISS WENT: the press not taken, or taken and the field not focused
        info("app-screen.press-taken", String.valueOf(down));
        info("app-screen.layer", layer.box().worldX() + "," + layer.box().worldY() + " " + layer.box().width() + "x"
                + layer.box().height() + ", pressed at " + x + "," + y);
        for (char c : TYPED.toCharArray()) {
            CgInputStage.SCREEN.character(new CgSystemInput.Keyboard.Event(c, 0, true, false, System.currentTimeMillis()));
        }
    }

    /** A popover from the field and a toast from the application, on its own thread. */
    private void popupAndToast() {
        Application app = running(PROBE);
        if (app == null || field == null) return;
        onApplication(app, () -> {
            if (popover != null) popover.hide();
            popover = new Popover();
            popover.append(new UIText("a popover of the probe's"));
            popover.showFor(field, null);
        });
        context.notifications().show(Notification.info("a toast of the probe's"));
    }

    /** What its host gives it: its classes, its popover drawn by the shell, its toast on screen. */
    private void hostSays(String where, Presentation as, boolean compact) {
        Application app = running(PROBE);
        if (app == null || field == null) {
            fail("app-screen.host-" + where, "no probe running");
            return;
        }
        boolean[] classes = {false};
        boolean[] popped = {false};
        onApplication(app, () -> {
            classes[0] = field.hasClass(as == Presentation.WINDOW ? SizeClasses.IN_WINDOW : SizeClasses.IN_SCREEN)
                    && field.hasClass(SizeClasses.COMPACT) == compact;
            popped[0] = popover != null && popover.box() != null && popover.box().width() > 0f;
        });
        check("app-screen.classes-" + where, classes[0], "in-" + where + (compact ? " and compact" : ", not compact"));
        Desktop desktop = CgUiScreen.desktop();
        info("app-screen.popover-" + where + "-parts", "laid out " + popped[0] + ", shell top layer "
                + desktop.document().hasTopLayerContent() + ", popover " + (popover == null ? "none"
                : "open " + popover.isDisplayed() + " box " + popover.box()));
        check("app-screen.popover-" + where, popped[0] && desktop.document().hasTopLayerContent(),
                "a popover from the application laid out and drawn by the shell in a " + where);
        UIElement balloon = find(desktop, NotificationBalloons.BALLOON_CLASS);
        check("app-screen.toast-" + where, balloon != null && !balloon.hasClass(NotificationBalloons.HIDDEN_CLASS)
                && balloon.box() != null && balloon.box().height() > 0f, "a toast from the application shows over a " + where);
        onApplication(app, () -> {
            if (popover != null) popover.hide();
        });
    }

    private void typedAndSwitchToWindow() {
        Application app = running(PROBE);
        if (app != null && field != null) onApplication(app, () -> {
            var box = field.box();
            info("app-screen.field", box == null ? "no box" : box.worldX() + "," + box.worldY() + " " + box.width() + "x"
                    + box.height() + ", focused " + field.isFocused());
        });
        String text = typed();
        check("app-screen.typed", TYPED.equals(text), "a click and typing reached the field: '" + text + "'");
        present(PROBE, Presentation.WINDOW);
    }

    /** The field's text, read on its application's thread. */
    @Nullable
    private static String typed() {
        Application app = running(PROBE);
        String[] text = {null};
        if (app != null && field != null) onApplication(app, () -> text[0] = field.getText());
        return text[0];
    }

    /** Runs {@code work} on {@code app}'s own document thread, and waits. */
    private static void onApplication(Application app, Runnable work) {
        if (CgUiScreen.desktop().applications().documentOf(app) instanceof AppDocument own) own.run(work);
        else work.run();
    }

    private void inWindowAndBack() {
        Application app = running(PROBE);
        check("app-screen.to-window", app == probe && app != null && DesktopApplicationHost.mainOf(app) != null
                && TYPED.equals(typed()),
                "the same instance in a window, its field still '" + TYPED + "'");
        present(PROBE, Presentation.SCREEN);
    }

    private void backInScreen() {
        Application app = running(PROBE);
        ApplicationFrame frame = app == null ? null : DesktopApplicationHost.frameOf(app);
        check("app-screen.to-screen", app == probe && frame != null && frame.presentation() == Presentation.SCREEN
                && TYPED.equals(typed()), "back as a screen, its field still '" + TYPED + "'");
        close(PROBE);
    }

    /** The profiler's gear, found where its host shows it, opens its settings. */
    private void gear(String where) {
        Application app = running(FrameProfiler.KIND);
        FrameProfilerPanel panel = app != null && app.content() instanceof Navigator nav
                && nav.page() instanceof FrameProfilerPanel shown ? shown : null;
        Button gear = panel == null ? null : find(panel.captionActions(), WindowChrome.SETTINGS_ACTION_CLASS);
        if (gear == null || panel == null) {
            fail("app-screen.gear-" + where, "no gear in the profiler's " + where);
            return;
        }
        boolean[] toggled = {false};
        onApplication(app, () -> {
            boolean before = panel.isSettingsOpen();
            gear.onPressed.emit();
            toggled[0] = panel.isSettingsOpen() != before;
        });
        check("app-screen.gear-" + where, toggled[0], "the gear toggles the settings in a " + where);
    }

    /** The Gallery's frames, counted on its own document: none while it is hidden. */
    private final AtomicInteger galleryFrames = new AtomicInteger();
    private int framesWhenHidden;
    @Nullable
    private Application kept;

    /** A screen the player closes is kept: opened here on its Checks page, its frames counted. */
    private void keptScreenOpened() {
        GameGallery.KIND.open().as(Presentation.SCREEN).at(GalleryPage.CHECKS).show().then(view -> {
            kept = view.application();
            UIElement root = view.view();
            if (root != null) root.document().animation().every(root, delta -> {
                galleryFrames.incrementAndGet();
                return true;
            });
        }).onError(error -> fail("app-screen.kept", "the Gallery did not open as a screen: " + error));
    }

    /** Closed as the player closes a screen: hidden, not ended. */
    private void keptScreenHidden() {
        if (kept == null) {
            fail("app-screen.kept-hidden", "no Gallery screen");
            return;
        }
        CgUiScreen.desktop().applicationHost().hide(kept);
    }

    private void keptScreenIdle() {
        Application app = kept;
        if (app == null) return;
        ApplicationRegistry registry = CgUiScreen.desktop().applications();
        framesWhenHidden = galleryFrames.get();
        check("app-screen.kept-hidden", registry.running().contains(app) && registry.lifeOf(app) == ApplicationRegistry.Life.HIDDEN,
                "closed, the screen's instance is kept and hidden: " + registry.lifeOf(app));
    }

    /** Opened again: the same instance, where it was, framing again; and it ran no frame while hidden. */
    private void keptScreenBack() {
        int whileHidden = galleryFrames.get() - framesWhenHidden;
        check("app-screen.hidden-no-frame", whileHidden == 0, "the hidden screen ran " + whileHidden + " frames");
        GameGallery.KIND.open().as(Presentation.SCREEN).show().then(view -> {
            boolean same = view.application() == kept;
            Object at = view.nav().current();
            check("app-screen.kept-where-it-was", same && at == GalleryPage.CHECKS,
                    "opened again: the same instance " + same + ", on " + at);
            CgUiScreen.execute(() -> close(GameGallery.KIND));
        }).onError(error -> fail("app-screen.kept-where-it-was", "it did not open again: " + error));
    }

    private static void hide(ApplicationKind kind) {
        Application app = running(kind);
        if (app != null) CgUiScreen.desktop().applicationHost().hide(app);
    }

    /** {@code KIND.open().at(route)}: the Gallery on a named page, the profiler on a frame. */
    private void openAtRoutes() {
        GameGallery.KIND.open().as(Presentation.WINDOW).at(GalleryPage.CHECKS).show().then(view -> {
            GalleryRoute shown = GameGallery.panel(view).shown();
            check("app-screen.open-at-page", view.nav().current() == GalleryPage.CHECKS && shown == GalleryPage.CHECKS,
                    "the Gallery opened on its Checks page: " + shown);
            CgUiScreen.execute(() -> close(GameGallery.KIND));
        }).onError(error -> fail("app-screen.open-at-page", "the Gallery did not open: " + error));
        FrameProfiler.KIND.open().as(Presentation.WINDOW).at(new FrameProfiler.FrameAt(1L)).show().then(view -> {
            boolean paused = view.nav().page() instanceof FrameProfilerPanel panel && !panel.model().isFollowing();
            check("app-screen.open-at-frame", view.nav().current() instanceof FrameProfiler.FrameAt && paused,
                    "the profiler opened paused on a frame");
            CgUiScreen.execute(() -> close(FrameProfiler.KIND));
        }).onError(error -> fail("app-screen.open-at-frame", "the profiler did not open: " + error));
    }

    private void faultShown() {
        UIElement layer = screenLayer();
        boolean said = layer != null && find(layer, "__screen-fault__") != null;
        check("app-screen.couldnt-start", said, "a launch that threw is said in a screen, and the game carries on");
        CgUiScreen.closeScreen();
    }

    private static void present(ApplicationKind kind, Presentation as) {
        Application app = running(kind);
        if (app != null) CgUiScreen.desktop().applicationHost().present(app, as);
    }

    private static void close(ApplicationKind kind) {
        Application app = running(kind);
        if (app != null) CgUiScreen.desktop().applicationHost().close(app);
    }

    @Nullable
    private static Application running(ApplicationKind kind) {
        Desktop desktop = CgUiScreen.desktop();
        if (desktop == null) return null;
        var all = desktop.applications().running(kind);
        return all.isEmpty() ? null : all.get(0);
    }

    @Nullable
    private static UIElement screenLayer() {
        Desktop desktop = CgUiScreen.desktop();
        if (desktop == null) return null;
        for (UIElement child : desktop.windowLayer().children()) if (child.hasClass("__app-screen__")) return child;
        return null;
    }

    @Nullable
    @SuppressWarnings("unchecked")
    private static <T extends UIElement> T find(@Nullable UIElement in, String cssClass) {
        if (in == null) return null;
        if (in.hasClass(cssClass)) return (T) in;
        for (UIElement child : in.children()) {
            T found = find(child, cssClass);
            if (found != null) return found;
        }
        return null;
    }
}
