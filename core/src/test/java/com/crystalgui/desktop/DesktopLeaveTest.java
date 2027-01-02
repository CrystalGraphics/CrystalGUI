package com.crystalgui.desktop;

import com.crystalgui.core.window.WindowState;
import com.crystalgui.desktop.motion.WindowAnimator;
import com.crystalgui.desktop.window.WindowFrame;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** The desktop going off the screen and coming back, as it does when a game screen takes over. */
public class DesktopLeaveTest {

    private final long[] nanos = {1_000_000_000L};
    private final UIDocument document = new UIDocument();
    private Desktop desktop;
    private boolean animationsWere;

    @Before
    public void openDesktop() {
        animationsWere = WindowAnimator.isEnabled();
        WindowAnimator.setEnabled(true);
        document.timeline().virtualClock(() -> nanos[0]);
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        desktop = Desktop.of(document);
        frames(1);
    }

    @After
    public void animationsBack() {
        WindowAnimator.setEnabled(animationsWere);
    }

    private void frames(int count) {
        for (int i = 0; i < count; i++) {
            nanos[0] += 50_000_000L;
            document.frame(0.05f, 800, 600);
        }
    }

    @Test
    public void aWindowClosingAsTheDesktopLeavesStillCloses() {
        WindowFrame window = desktop.addWindow(new WindowFrame("Going"));
        frames(10);

        window.dismiss();
        desktop.leave(() -> { });
        frames(20);
        desktop.arrive();
        frames(20);

        assertEquals(WindowState.DESTROYED, window.state());
    }

    @Test
    public void aWindowClosingIntoHudModeStillCloses() {
        WindowFrame window = desktop.addWindow(new WindowFrame("Going"));
        frames(10);

        window.dismiss();
        desktop.windowManager().enterHudMode();
        frames(20);
        desktop.windowManager().exitHudMode();
        frames(20);

        assertEquals(WindowState.DESTROYED, window.state());
    }

    @Test
    public void aWindowClosingAsTheDesktopIsPutAwayStillCloses() {
        WindowFrame window = desktop.addWindow(new WindowFrame("Going"));
        frames(10);

        window.dismiss();
        desktop.suspend();
        frames(5);
        desktop.resume();
        frames(20);

        assertEquals(WindowState.DESTROYED, window.state());
    }
}
