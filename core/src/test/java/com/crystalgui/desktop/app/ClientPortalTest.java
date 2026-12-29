package com.crystalgui.desktop.app;

import com.crystalgui.application.ApplicationKind;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgui.core.async.UiSequence;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.desktop.motion.WindowAnimator;
import com.crystalgui.desktop.window.WindowChrome;
import com.crystalgui.desktop.window.WindowFrame;
import com.crystalgui.testsupport.TestPlatformService;
import com.crystalgui.style.StyleOrigin;
import com.crystalgui.style.animation.AnimationPhase;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/** A window whose application runs in a document of its own: the frame shows a portal; the content stays in the application's document. */
public class ClientPortalTest {

    private static final class Stub implements AppDocument.Backend {
        final List<CgSystemInput.Mouse.Event> mouse = new ArrayList<>();
        final List<CgSystemInput.Keyboard.Event> keys = new ArrayList<>();
        boolean closed;

        @Override
        public boolean consumeMouseEvent(CgSystemInput.Mouse.Event event) {
            mouse.add(event);
            return true;
        }

        @Override
        public boolean consumeKeyboardEvent(CgSystemInput.Keyboard.Event event) {
            keys.add(event);
            return true;
        }

        @Override
        public void close() {
            closed = true;
        }
    }

    private static final ApplicationKind KIND = ApplicationKind.define("test:own").title("Own").multiInstance().build();

    private boolean animationsWere;
    private Desktop desktop;
    private UIDocument shell;
    private UIDocument applicationDocument;
    private Stub backend;
    private AppDocument document;

    @Before
    public void openDesktop() {
        animationsWere = WindowAnimator.isEnabled();
        WindowAnimator.setEnabled(false);
        desktop = Desktop.of(shell = new UIDocument());
        TestPlatformService.install();
        applicationDocument = new UIDocument();
        backend = new Stub();
        document = new AppDocument(applicationDocument, backend);
    }

    @After
    public void restore() {
        WindowAnimator.setEnabled(animationsWere);
    }

    @Test
    public void itsPageIsBehindWhileAnotherProgramHasTheKeyboard() {
        AppWindows.open(desktop, KIND, document, WindowSpec.titled("Own"));
        frame();
        assertFalse(applicationDocument.hasState("window-behind"));
        TestPlatformService.focusWindow(false);
        frame();
        assertTrue(applicationDocument.hasState("window-behind"));
        TestPlatformService.focusWindow(true);
        frame();
        assertFalse(applicationDocument.hasState("window-behind"));
    }

    private void frame() {
        shell.frame(0.016f, 800, 600);
        applicationDocument.frame(0.016f, 800, 600);
    }

    @Test
    public void theFrameHoldsAPortalAndTheContentStaysInTheApplicationsDocument() {
        UIElement content = new UIElement();
        AppWindow window = AppWindows.open(desktop, KIND, document, WindowSpec.titled("Own").content(content));
        assertNotNull(window.frame());
        assertTrue("the frame shows a portal", window.frame().content().children().get(0) instanceof ClientPortal);
        assertSame("the window's content is its client root", window.content(), window.content());
        assertSame("under the client root, in the application's document", applicationDocument,
                content.document());
    }

    @Test
    public void setContentGoesToTheClientNotTheFrame() {
        AppWindow window = AppWindows.open(desktop, KIND, document, WindowSpec.titled("Own"));
        UIElement later = new UIElement();
        window.setContent(later);
        assertSame(applicationDocument, later.document());
        assertTrue(window.frame().content().children().get(0) instanceof ClientPortal);
    }

    @Test
    public void itsWindowTakesThePagesOwnBackdropFilterAndGivesItBack() {
        applicationDocument.styles().addStylesheet(StyleSheet.parse(ClientRoot.SHEET
                + ".page { width: 100%; height: 100%; } .glass { backdrop-filter: blur(4px); }"));
        UIElement page = new UIElement();
        page.addClass("page");
        page.addClass("glass");
        WindowFrame frame = AppWindows.open(desktop, KIND, document, WindowSpec.titled("Own").content(page)).frame();
        ((ClientPortal) frame.content().children().get(0)).client().setClientSize(400f, 300f);
        assertFalse("nothing until it has been laid out", frame.hasState(WindowFrame.PAGE_GLASS_STATE));

        commit();
        assertTrue(frame.hasState(WindowFrame.PAGE_GLASS_STATE));
        assertEquals(4f, frame.getStyle().getComputed(StylePropertyRegistry.BACKDROP_FILTER).blur(), 0.001f);

        page.removeClass("glass");
        commit();
        assertFalse(frame.hasState(WindowFrame.PAGE_GLASS_STATE));
        assertFalse("the sheet's decides again", frame.getStyle().containsCandidate(StylePropertyRegistry.BACKDROP_FILTER,
                slot -> slot.origin() == StyleOrigin.INLINE));
    }

    /** A game screen closes a turn after its application has ended: what it then asks of the document is too late to run. */
    @Test
    public void workForAnApplicationThatHasEndedIsDropped() {
        applicationDocument.styles().addStylesheet(StyleSheet.parse(ClientRoot.SHEET
                + "@keyframes turn { to { opacity: 0; } } .planet { animation: turn 5s infinite; }"));
        UiSequence sequence = UiSequence.create("app:test:own");
        UIDocument.Ownership owned = applicationDocument.own(new UIDocument.Owner() {
            @Override
            public boolean isCurrent() {
                return sequence.isCurrent();
            }

            @Override
            public void execute(Runnable work) {
                sequence.execute(work);
            }

            @Override
            public String name() {
                return sequence.name();
            }
        });
        ClientRoot[] client = new ClientRoot[1];
        List<AnimationPhase> phases = new ArrayList<>();
        sequence.runNow(() -> {
            UIElement planet = new UIElement();
            planet.addClass("planet");
            planet.onAnimation.connect(event -> phases.add(event.phase()));
            client[0] = document.openClient(planet);
            for (int i = 0; i < 3; i++) applicationDocument.frame(0.016f, 400, 300);
        });
        assertEquals("it moves", List.of(AnimationPhase.START), phases);

        sequence.close();
        owned.release();
        document.execute(() -> document.removeClient(client[0]));
        assertEquals(List.of(AnimationPhase.START), phases);
    }

    /** An app with a bar of its own in the title bar, as an editor's menu, which zooms with it. */
    private static final class Barred extends UIElement implements WindowChrome {

        final UIElement bar = new UIElement().layout(l -> l.width(100f).height(30f));

        @Override
        public UIElement captionChrome() {
            return bar;
        }
    }

    @Test
    public void aTitleBarTheAppUsesZoomsWithItButNeverBelowItsSize() {
        desktop.document().styles().addStylesheet(StyleSheet.DEFAULT);
        applicationDocument.styles().addStylesheet(StyleSheet.parse(ClientRoot.SHEET));
        Barred page = new Barred();
        AppWindow window = AppWindows.open(desktop, KIND, document, WindowSpec.titled("Own"));
        WindowFrame frame = window.frame();
        window.setContent(page);
        UIElement icon = frame.titleBar().children().get(0), close = frame.controls();
        float[] at100 = null;
        for (float zoom : new float[] {1f, 2f, 0.33f}) {
            applicationDocument.styles().setZoom(1f, zoom);
            for (int i = 0; i < 3; i++) commit();
            ClientPortal bar = barOf(frame);
            float shown = Math.max(1f, zoom);
            assertEquals("room for all of it at " + zoom, 100f * shown, device(bar), 0.5f);
            assertEquals("drawn that large at " + zoom, 100f * shown, device(page.bar), 0.5f);
            float[] now = {frame.titleBar().box().height(), device(icon), device(close)};
            if (at100 == null) at100 = now;
            assertEquals("its height at " + zoom, at100[0] * shown, now[0], 0.5f);
            assertEquals("its picture at " + zoom, at100[1] * shown, now[1], 0.5f);
            assertEquals("the window's buttons at " + zoom, at100[2] * shown, now[2], 0.5f);
        }
    }

    /** The page is laid out once for a zoom, in the room the grown title bar leaves, before the frame has grown. */
    @Test
    public void aZoomLaysThePageOutInTheRoomItWillHave() {
        desktop.document().styles().addStylesheet(StyleSheet.DEFAULT);
        applicationDocument.styles().addStylesheet(StyleSheet.parse(ClientRoot.SHEET));
        AppWindow window = AppWindows.open(desktop, KIND, document, WindowSpec.titled("Own"));
        WindowFrame frame = window.frame();
        window.setContent(new Barred());
        for (int i = 0; i < 3; i++) commit();
        ClientPortal content = ClientPortal.of(frame);
        content.client().setClientSize(device(content), slot(content), frame.titleBar().box().height(), 1f);
        commit();
        assertEquals(slot(content), slot(content.client()), 0.5f);
        float before = slot(content);

        applicationDocument.styles().setZoom(1f, 2f);
        for (int i = 0; i < 2; i++) applicationDocument.frame(0.016f, 400, 300);
        float laid = slot(content.client());
        assertTrue("less room", laid < before - 10f);
        document.committed();
        desktop.document().update(800, 600);
        assertEquals("what the frame then leaves it", slot(content), laid, 0.5f);
    }

    private static float slot(UIElement node) {
        return node.box().height() * node.box().zoom();
    }

    /** An app is often ready before its window is on the desktop: its bar's size waits for the window. */
    @Test
    public void aBarMeasuredBeforeItsWindowIsShownStillGetsItsRoom() {
        applicationDocument.styles().addStylesheet(StyleSheet.parse(ClientRoot.SHEET));
        ClientRoot client = new ClientRoot();
        client.asCaption();
        client.setContent(new UIElement().layout(l -> l.width(100f).height(30f)));
        document.addClient(client);
        ClientPortal bar = new ClientPortal(document, client, true);
        for (int i = 0; i < 3; i++) commit();

        WindowFrame frame = AppWindows.open(desktop, KIND, document, WindowSpec.titled("Own")).frame();
        frame.titleBar().append(bar);
        for (int i = 0; i < 3; i++) commit();
        assertEquals(100f, bar.box().width(), 0.5f);
        assertEquals(1f, frame.captionZoom(), 0f);
    }

    /** One whose title bar holds nothing of the app's is the desktop's, whatever the app's zoom. */
    @Test
    public void aPlainTitleBarNeverZooms() {
        desktop.document().styles().addStylesheet(StyleSheet.DEFAULT);
        applicationDocument.styles().addStylesheet(StyleSheet.parse(ClientRoot.SHEET));
        WindowFrame frame = AppWindows.open(desktop, KIND, document, WindowSpec.titled("Own").content(new UIElement())).frame();
        commit();
        float before = frame.titleBar().box().height();
        applicationDocument.styles().setZoom(1f, 2f);
        for (int i = 0; i < 3; i++) commit();
        assertEquals(before, frame.titleBar().box().height(), 0f);
    }

    private static float device(UIElement node) {
        return node.box().width() * node.box().zoom();
    }

    private static ClientPortal barOf(UIElement in) {
        for (UIElement each : in.children()) {
            if (each instanceof ClientPortal portal && portal.caption()) return portal;
            ClientPortal found = barOf(each);
            if (found != null) return found;
        }
        return null;
    }

    private void commit() {
        for (int i = 0; i < 2; i++) applicationDocument.frame(0.016f, 400, 300);
        document.committed();
        desktop.document().update(800, 600);
    }

    @Test
    public void closingTheWindowEndsNothingTheRegistryOwns() {
        AppWindow window = AppWindows.open(desktop, KIND, document, WindowSpec.titled("Own"));
        assertEquals(1, desktop.windowManager().registry().windows().size());
        window.close();
        assertEquals(0, desktop.windowManager().registry().windows().size());
    }
}
