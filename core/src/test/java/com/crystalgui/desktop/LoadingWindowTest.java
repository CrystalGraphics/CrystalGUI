package com.crystalgui.desktop;


import com.crystalgui.fs.Resource;
import com.crystalgui.fs.CgPath;
import com.crystalgraphics.job.reply.CgReply;
import com.crystalgraphics.net.object.CgNetType;
import com.crystalgraphics.serialization.CgCodecs;
import com.crystalgraphics.storage.config.CgInMemoryConfigStorage;
import com.crystalgui.application.Application;
import com.crystalgui.core.window.WindowState;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.Presentation;
import com.crystalgui.desktop.app.DesktopApplicationHost;
import com.crystalgui.desktop.window.LoadingView;
import java.util.List;
import com.crystalgui.widget.text.UIText;
import com.crystalgui.widget.control.Button;
import com.crystalgui.desktop.window.WindowFrame;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/** A launch's window on the frame it was asked for, showing the loading view, and the application built into its place. */
public class LoadingWindowTest extends UiDocumentTestBase {

    public static final class Pet {
        public int health;
    }

    private static final CgNetType<Pet> PET = CgNetType.define("test:loading/pet", CgCodecs.fieldsOf(Pet.class).build()).build();

    private Desktop desktop;
    private int built;
    private ApplicationKind kind;

    @Before
    public void openADesktop() {
        Desktop.setAnimationsEnabled(false);
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        desktop = Desktop.of(document);
        kind = ApplicationKind.define("test:slow").title("Slow").multiInstance().window(win -> win.size(400, 260))
                .content(app -> {
                    built++;
                    return new UIElement();
                }).build();
        desktop.applications().install(kind);
        desktop.persistTo(new CgInMemoryConfigStorage(), "loading");
        document.update(800f, 600f);
    }

    @After
    public void animationsBackOn() {
        Desktop.setAnimationsEnabled(true);
    }

    private void frames(int count) {
        for (int i = 0; i < count; i++) frame();
    }

    private void slowFrames(int count) throws InterruptedException {
        for (int i = 0; i < count; i++) {
            Thread.sleep(40);
            frame();
        }
    }

    /** One window, at the place of what it resumes, not at the place a launch with nothing was last left. */
    @Test
    public void aPlainLaunchOpensWhatItResumesAtThatPlace() {
        Resource quest = Resource.of(CgPath.ofProject("quest"));
        ApplicationKind editor = ApplicationKind.define("test:resuming").title("Editor").windowPerResource()
                .resumes((runtime, workspace) -> CgReply.of(List.of(quest)))
                .content(app -> new UIElement()).build();
        desktop.applications().install(editor);
        leave("test:resuming", 10f, 10f, 700f, 500f);
        leave("test:resuming.quest", 40f, 30f, 300f, 200f);
        desktop.applicationHost().launchBehindLoading(editor, null);
        List<WindowFrame> windows = desktop.windowManager().registry().windows();
        assertEquals("one window", 1, windows.size());
        frames(1);
        assertEquals(300f, windows.get(0).recordedWidth(), 0.5f);
        assertEquals(40f, windows.get(0).getWantedLeft(), 0.5f);
        frames(4);
        assertEquals("one window still", 1, desktop.windowManager().registry().windows().size());
    }

    /** A window left under {@code key} at that place, as a last session leaves one. */
    private void leave(String key, float left, float top, float width, float height) {
        WindowFrame window = new WindowFrame(key);
        window.setKey(key);
        desktop.addWindow(window);
        window.resizeTo(width, height);
        window.moveTo(left, top);
        frames(2);
        desktop.rememberPlacement(window);
        window.destroy();
        frames(2);
    }

    @Test
    public void theWindowOpensAtOnceAndTheApplicationTakesItsPlace() {
        desktop.applicationHost().launchBehindLoading(kind, null);
        assertTrue("no window on the frame it was asked for", desktop.isLoading(kind));
        assertEquals("built in the asking call", 0, built);
        WindowFrame loading = desktop.windowManager().registry().windows().get(0);

        frames(4);
        assertEquals(1, built);
        assertFalse("the loading window outlived its application's", desktop.isLoading(kind));
        assertEquals("two windows for one launch", 1, desktop.windowManager().registry().windows().size());
        WindowFrame main = desktop.windowManager().registry().windows().get(0);
        assertEquals("test:slow", main.key());
        assertEquals("it moved on the swap", loading.getWantedLeft(), main.getWantedLeft(), 0.5f);
        assertEquals(400f, main.recordedWidth(), 0.5f);
    }

    /**
     * A resize or maximise made while it loads is kept by the application's window, over the placement the loading
     * window itself opened at.
     */
    @Test
    public void geometryChangedWhileItLoadsOutlivesTheRecord() {
        // A record for the application: it opened and closed once
        desktop.applicationHost().launchBehindLoading(kind, null);
        frames(4);
        desktop.windowManager().registry().windows().get(0).requestClose();
        frames(2);
        assertTrue(desktop.windowManager().registry().windows().isEmpty());

        desktop.applicationHost().launchBehindLoading(kind, null);
        WindowFrame loading = desktop.windowManager().registry().windows().get(0);
        loading.resizeTo(300f, 220f);
        frames(4);
        WindowFrame main = desktop.windowManager().registry().windows().get(0);
        assertEquals("test:slow", main.key());
        assertEquals("the record put back the size it had before the resize", 300f, main.recordedWidth(), 0.5f);
        main.requestClose();
        frames(2);

        desktop.applicationHost().launchBehindLoading(kind, null);
        desktop.windowManager().registry().windows().get(0).maximize();
        frames(4);
        main = desktop.windowManager().registry().windows().get(0);
        assertEquals("test:slow", main.key());
        assertTrue("the record put back the window it had before the maximise", main.isMaximized());
    }

    /** The build does not wait for the window's open, which it would only add to; the window then fades off it. */
    @Test
    public void theApplicationBuildsWhileItsWindowOpensAndIsFadedTo() throws InterruptedException {
        Desktop.setAnimationsEnabled(true);
        desktop.applicationHost().launchBehindLoading(kind, null);
        frames(3);
        assertEquals("the window's open held the build", 1, built);
        assertTrue("it was shown before the open had landed", applicationWindow().hasState(WindowFrame.HANDOVER_STATE));
        seconds(0.8f);
        assertTrue("its icon was only a flicker", applicationWindow().hasState(WindowFrame.HANDOVER_STATE));
        seconds(0.4f);
        slowFrames(30);
        assertFalse("still unseen", applicationWindow().hasState(WindowFrame.HANDOVER_STATE));
        assertEquals("the loading window outlived the fade", 1, desktop.windowManager().registry().windows().size());
    }

    @Test
    public void whatItIsDoingIsSaidOnlyOnceItIsSlow() {
        LoadingView view = open(kind);
        view.says("Finding your music", 0.25f);
        assertTrue("it knows how far it is", view.hasState(LoadingView.PROGRESS_STATE));
        assertFalse(view.hasState(LoadingView.SLOW_STATE));
        seconds(2.1f);
        assertTrue(view.hasState(LoadingView.SLOW_STATE));
        assertEquals("Finding your music", text(view, LoadingView.MESSAGE_CLASS));
        assertTrue("Cancel before it was late", view.querySelectorAll("button").isEmpty());
    }

    /** A late one offers Cancel, which closes its window and so ends the launch. */
    @Test
    public void aLateOneCanBeCancelled() {
        LoadingView view = open(kind);
        seconds(10.1f);
        assertTrue(view.hasState(LoadingView.LATE_STATE));
        List<UIElement> buttons = view.querySelectorAll("button");
        assertEquals(1, buttons.size());
        ((Button) buttons.get(0)).onPressed.emit();
        frames(2);
        assertTrue(desktop.windowManager().registry().windows().isEmpty());
    }

    /** It says so in the window it was opening, and Try again builds it there. */
    @Test
    public void aFailedLaunchIsTriedAgainInItsOwnWindow() {
        boolean[] broken = {true};
        ApplicationKind flaky = ApplicationKind.define("test:flaky").title("Flaky").multiInstance()
                .content(app -> {
                    if (broken[0]) throw new IllegalStateException("the music folder is missing");
                    return new UIElement();
                }).build();
        desktop.applications().install(flaky);
        desktop.applicationHost().launchBehindLoading(flaky, null);
        frames(4);
        assertEquals("a box beside its window", 1, desktop.windowManager().registry().windows().size());
        LoadingView view = desktop.loadingView(flaky);
        assertNotNull("its window went with the failure", view);
        assertTrue(view.hasState(LoadingView.FAILED_STATE));
        assertTrue(text(view, LoadingView.DETAIL_CLASS).contains("the music folder is missing"));

        broken[0] = false;
        ((Button) view.querySelectorAll("button").get(0)).onPressed.emit();
        frames(4);
        assertNull("it still says it failed", desktop.loadingView(flaky));
        assertEquals(1, desktop.applications().running(flaky).size());
        assertEquals(1, desktop.windowManager().registry().windows().size());
    }

    @Test
    public void closingTheLoadingWindowCancelsTheLaunch() {
        desktop.applicationHost().launchBehindLoading(kind, null);
        desktop.windowManager().registry().windows().get(0).destroy();
        frames(4);
        assertTrue("its application opened after its window was closed", desktop.windowManager().registry().windows().isEmpty());
        assertTrue("its application kept running", desktop.applications().running(kind).isEmpty());
    }

    /** The application is built behind the view, which is still on screen: closing it closes the application. */
    @Test
    public void closingTheLoadingWindowAfterTheBuildClosesTheApplication() throws InterruptedException {
        Desktop.setAnimationsEnabled(true);
        desktop.applicationHost().launchBehindLoading(kind, null);
        frames(3);
        assertEquals(1, built);
        WindowFrame loading = null;
        for (WindowFrame window : desktop.windowManager().registry().windows()) {
            if (window.content().hasState(Desktop.LOADING_STATE)) loading = window;
        }
        assertTrue("the view was gone before it could be closed", loading != null && !loading.isClosing());

        loading.requestClose();
        slowFrames(10);
        assertTrue("its application opened under the window that was closed", desktop.windowManager().registry().windows().isEmpty());
        assertTrue("its application kept running", desktop.applications().running(kind).isEmpty());
    }

    @Test
    public void aDesktopClosedWhileLoadingShowsItsApplicationOnceBack() {
        desktop.applicationHost().launchBehindLoading(kind, null);
        desktop.suspend();
        frames(4);
        desktop.resume();
        frames(4);
        assertEquals("the launch was lost with the desktop closed", 1, built);
        assertFalse(desktop.isLoading(kind));
        assertNotNull(applicationWindow());
    }

    @Test
    public void minimisedWhileItLoadsItWaitsForTheFlightAndStaysMinimised() throws InterruptedException {
        Desktop.setAnimationsEnabled(true);
        desktop.applicationHost().launchBehindLoading(kind, null);
        WindowFrame loading = desktop.windowManager().registry().windows().get(0);
        loading.minimize();
        slowFrames(3);
        assertEquals(1, built);
        assertTrue("the application cut the minimise's flight short", loading.animator().isPlaying());
        slowFrames(12);   // past the 350 ms minimise
        WindowFrame main = applicationWindow();
        assertNotNull(main);
        assertEquals("the application opened over the minimise", WindowState.HIDDEN, main.state());
    }

    @Test
    public void aLoadingWindowClosingIsNoLongerLoading() {
        Desktop.setAnimationsEnabled(true);
        desktop.applicationHost().launchBehindLoading(kind, null);
        WindowFrame loading = desktop.windowManager().registry().windows().get(0);
        loading.requestClose();
        // its build may land over the close's 125 ms, and would take the place of a window being closed
        assertFalse("a window playing its close still counts as loading", desktop.isLoading(kind));
    }

    @Test
    public void aSecondClickWhileLoadingOpensNoSecondWindow() {
        desktop.applicationHost().launchBehindLoading(kind, null);
        WindowFrame loading = desktop.windowManager().registry().windows().get(0);
        desktop.applicationHost().launchBehindLoading(kind, null);
        assertSame(loading, desktop.windowManager().registry().windows().get(0));
        assertEquals(1, desktop.windowManager().registry().windows().size());
    }

    @Test
    public void aKindNamingItsOwnLoadingViewShowsIt() {
        UIElement mine = new UIElement();
        ApplicationKind own = ApplicationKind.define("test:own").title("Own").multiInstance().loadingView(() -> mine)
                .content(app -> new UIElement()).build();
        desktop.applications().install(own);
        desktop.applicationHost().launchBehindLoading(own, null);
        WindowFrame loading = desktop.windowManager().registry().windows().get(0);
        assertTrue("the host's view, not its own", mine.parent() instanceof LoadingView view && view.parent() == loading.content());
    }

    @Test
    public void aStateNotYetArrivedShowsTheLoadingViewOverTheContent() {
        ApplicationKind waiting = ApplicationKind.define("test:waiting").title("Waiting").multiInstance().state(PET)
                .content(app -> new UIElement()).build();
        desktop.applications().install(waiting);
        // AS A SESSION THE SERVER OPENED BUILDS IT, before its state has arrived
        Application app = desktop.applications().openHere(waiting, null, Presentation.WINDOW);
        frames(2);
        WindowFrame window = desktop.windowManager().registry().windows().get(0);
        assertTrue("no loading view while its state has not arrived", hasChild(window, LoadingView.COVER_CLASS));
        DesktopApplicationHost.frameOf(app).showLoading(false);
        assertFalse(hasChild(window, LoadingView.COVER_CLASS));
    }

    /** Launches {@code kind}, whose build never lands, and answers what its window shows. */
    private LoadingView open(ApplicationKind kind) {
        desktop.openLoadingWindow(kind);
        frame();
        return desktop.loadingView(kind);
    }

    private void seconds(float seconds) {
        for (float at = 0f; at < seconds; at += 0.1f) frame(0.1f);
    }

    private static String text(UIElement in, String cssClass) {
        return ((UIText) in.querySelector("." + cssClass)).getText();
    }

    private WindowFrame applicationWindow() {
        for (WindowFrame window : desktop.windowManager().registry().windows()) {
            if ("test:slow".equals(window.key())) return window;
        }
        return null;
    }

    private static boolean hasChild(WindowFrame frame, String cssClass) {
        for (UIElement child : frame.content().children()) {
            if (child.hasClass(cssClass)) return true;
        }
        return false;
    }
}
