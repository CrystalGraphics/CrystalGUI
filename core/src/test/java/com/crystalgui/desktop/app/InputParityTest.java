package com.crystalgui.desktop.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.desktop.motion.WindowAnimator;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.ShellRouter;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/** One gesture, on a document fed directly and on the same content in an application's window: the same is heard. */
public class InputParityTest extends UiDocumentTestBase {

    private static final ApplicationKind KIND = ApplicationKind.define("test:parity").title("Parity").multiInstance().build();

    private ShellRouter shellRouter;
    private boolean animationsWere;
    /* Set while the events go through the shell and its router; else straight into the application's document */
    private boolean throughTheShell;
    private UIDocument own;
    private AppDocument application;

    @Override
    protected void pointer(CgSystemInput.Mouse.Event event) {
        if (!throughTheShell) {
            own.input().consumeMouseEvent(event);
            return;
        }
        if (shellRouter == null) shellRouter = new ShellRouter(document);
        shellRouter.pointer(event);
    }

    @Override
    protected boolean fixtureBoxes() {
        return false;
    }

    @Before
    public void noAnimations() {
        animationsWere = WindowAnimator.isEnabled();
        WindowAnimator.setEnabled(false);
        withDefaultStyles();
        document.styles().setZoom(1f, 1f);
    }

    @After
    public void restore() {
        WindowAnimator.setEnabled(animationsWere);
    }

    @Test
    public void aWindowHearsWhatABareDocumentHears() {
        List<String> bare = gesture(false);
        List<String> inWindow = gesture(true);
        assertTrue("the gesture was heard: " + bare, bare.size() > 6);
        assertEquals(bare, inWindow);
    }

    private List<String> gesture(boolean window) {
        List<String> heard = new ArrayList<>();
        UIElement content = new UIElement();
        content.layout(l -> l.widthPercent(100f).heightPercent(100f));
        own = new UIDocument();
        own.styles().setZoom(1f, 1f);
        throughTheShell = window;
        if (window) {
            own.styles().addStylesheet(StyleSheet.parse(ClientRoot.SHEET + PopupLayer.SHEET));
            own.useTopLayer(new PopupLayer());
            application = new AppDocument(own, new Direct(own));
            AppWindows.open(Desktop.of(document), KIND, application, WindowSpec.titled("Parity").content(content).size(300, 200));
        } else {
            own.append(content);
        }
        settle(window);

        Box box = content.box();
        float left = box.worldX(), top = box.worldY();
        if (window) {
            Box portal = application.active().box();
            left += portal.worldX();
            top += portal.worldY();
        }
        content.onMouseDown.connect(e -> heard.add(line("down", e.getPosition().x(), e.getPosition().y(), content,
                e.getButtonId()) + " x" + e.getDetail()));
        content.onMouseUp.connect(e -> heard.add(line("up", e.getPosition().x(), e.getPosition().y(), content,
                e.getButtonId())));
        content.onMouseMove.connect(e -> heard.add(line("move", e.getPosition().x(), e.getPosition().y(), content, -1)));
        content.onMouseScroll.connect(e -> heard.add("scroll " + e.getScroll()));

        move(left + 20, top + 30);
        press(left + 20, top + 30);
        settle(window);
        move(left + 60, top + 40);
        settle(window);
        move(left - 15, top - 10);   // held: it goes on hearing outside itself
        settle(window);
        move(left + 10, top + 10);   // back in before letting go: outside, a window is also told the pointer left
        release(left + 10, top + 10);
        settle(window);
        click(left + 50, top + 50);
        click(left + 50, top + 50);
        settle(window);
        press(left + 70, top + 60, 1);
        release(left + 70, top + 60, 1);
        wheel(left + 70, top + 60, -1f);
        settle(window);
        return heard;
    }

    private static String line(String what, float x, float y, UIElement content, int button) {
        Box box = content.box();
        return what + " " + button + " at " + Math.round(x - box.worldX()) + "," + Math.round(y - box.worldY());
    }

    private void settle(boolean window) {
        for (int i = 0; i < 4; i++) {
            if (window) {
                ClientPortal portal = application.active();
                if (portal != null && portal.box() != null) portal.paintContent(null, portal.box());
                float w = application.windowWidth(), h = application.windowHeight();
                own.frame(0.016f, w > 0f ? (int) w : 800, w > 0f ? (int) h : 600);
                application.committed();
                frame();
            } else {
                own.frame(0.016f, 300, 200);
            }
        }
    }

    private static final class Direct implements AppDocument.Backend {
        private final UIDocument own;

        private Direct(UIDocument own) {
            this.own = own;
        }

        @Override
        public boolean consumeMouseEvent(CgSystemInput.Mouse.Event event) {
            return own.input().consumeMouseEvent(event);
        }

        @Override
        public boolean consumeKeyboardEvent(CgSystemInput.Keyboard.Event event) {
            return own.input().consumeKeyboardEvent(event);
        }

        @Override
        public boolean consumeComposition(String text, int caret) {
            return own.input().consumeComposition(text, caret);
        }

        @Override
        public void close() {
        }
    }
}
