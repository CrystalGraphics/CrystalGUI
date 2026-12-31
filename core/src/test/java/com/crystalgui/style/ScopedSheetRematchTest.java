package com.crystalgui.style;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.ShadowRoot;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** Adding or removing a scoped sheet re-matches what it can reach, and no more. */
public class ScopedSheetRematchTest extends UiDocumentTestBase {

    @Test
    public void aScopedSheetRematchesItsHostAndShadowTreeOnly() {
        UIDocument document = new UIDocument();
        for (int i = 0; i < 20; i++) document.append(new UIElement());
        UIElement host = new UIElement();
        document.append(host);
        ShadowRoot shadow = host.attachShadow();
        UIElement inside = new UIElement();
        inside.addClass("s");
        shadow.append(inside);
        document.calculateStyle(0f);

        StyleSheet sheet = StyleSheet.parse(".s { width: 7px }");
        document.styles().resetRematchCountForTesting();
        document.styles().addStylesheet(sheet, shadow);
        document.calculateStyle(0f);
        assertEquals("the host and its one child", 2, document.styles().rematchCountForTesting());

        document.styles().resetRematchCountForTesting();
        document.styles().removeStylesheet(sheet, shadow);
        document.calculateStyle(0f);
        assertEquals(2, document.styles().rematchCountForTesting());
    }

    /** The built-in styles declare layers, and every embedded player adds them to its own shadow tree. */
    @Test
    public void aLayeredSheetAlreadyInstalledStaysInItsScope() {
        UIDocument document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        for (int i = 0; i < 20; i++) document.append(new UIElement());
        UIElement host = new UIElement();
        document.append(host);
        ShadowRoot shadow = host.attachShadow();
        shadow.append(new UIElement());
        document.calculateStyle(0f);

        document.styles().resetRematchCountForTesting();
        document.styles().addStylesheet(StyleSheet.DEFAULT, shadow);
        document.calculateStyle(0f);
        assertEquals(2, document.styles().rematchCountForTesting());
    }
}
