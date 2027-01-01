package com.crystalgui.desktop;

import com.crystalgui.desktop.window.WindowFrame;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** {@link WindowFrame#isSeen}: what an application is paused by while its window shows nothing. */
public class WindowSeenTest extends UiDocumentTestBase {

    private WindowFrame under, over;

    @Before
    public void twoWindowsOneOnTheOther() {
        Desktop.setAnimationsEnabled(false);
        viewport(800f, 600f);
        UIElement root = new UIElement().layout(l -> l.width(800).height(600));
        document.append(root);
        document.styleEngine().addStylesheet(StyleSheet.DEFAULT);
        under = Desktop.of(document).addWindow(new WindowFrame("Under"));
        over = Desktop.of(document).addWindow(new WindowFrame("Over"));
        // The glass window is the title bar; what hides is its content, so it has to be opaque
        over.content().getStyle().getGeneralGroup().backgroundColor(0xFF202020);
        settle();
        over.maximize();
        settle();
    }

    @After
    public void restore() {
        Desktop.setAnimationsEnabled(true);
    }

    private void settle() {
        for (int i = 0; i < 4; i++) frame();
    }

    @Test
    public void aWindowUnderAnOpaqueOneIsUnseen() {
        assertFalse(under.isSeen());
        assertTrue(over.isSeen());
    }

    @Test
    public void raisedItIsSeenAgain() {
        Desktop.of(document).windowManager().raise(under);
        settle();
        assertTrue(under.isSeen());
    }

    @Test
    public void aSeeThroughWindowHidesNothing() {
        over.content().getStyle().getGeneralGroup().backgroundColor(0x80202020);
        settle();
        assertTrue(under.isSeen());
    }

    @Test
    public void aPictureWantedKeepsItSeen() {
        under.wantPicture(this, true);
        assertTrue(under.isSeen());
    }
}
