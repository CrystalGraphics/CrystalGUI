package com.crystalgui.style.sheet;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;


import org.junit.After;
import org.junit.Test;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** One saved stylesheet is read again, in every open document, and no other sheet is. */
public class StyleSheetReloadTest extends UiDocumentTestBase {

    private static final String EDITED = ".probe { opacity: 0.5; }";

    @After
    public void theFilesAgain() {
        StyleSheetRegistry.reloadAll();
    }

    @Test
    public void anOpenDocumentShowsTheFileThatWasReadAgain() {
        StyleSheet sheet = StyleSheetRegistry.of("crystalgui:decorations");
        sheet.refill(StyleSheet.Source.of(EDITED, "test:edited"));
        document.styles().addStylesheet(sheet);
        UIElement probe = new UIElement();
        probe.addClass("probe");
        document.append(probe);
        frame();
        assertEquals(0.5f, probe.computedStyle().get(StylePropertyRegistry.OPACITY), 0.001f);

        assertTrue(StyleSheetRegistry.reload("crystalgui:ui/styles/decorations.css"));
        frame();
        assertEquals("the file has no such rule", 1f, probe.computedStyle().get(StylePropertyRegistry.OPACITY), 0.001f);
    }

    @Test
    public void onlyTheSheetsMadeFromTheFileAreReadAgain() {
        StyleSheet decorations = StyleSheetRegistry.of("crystalgui:decorations"), core = StyleSheetRegistry.of("crystalgui:ua/core");
        int decorationRules = decorations.getRules().size(), coreRules = core.getRules().size();
        decorations.refill(StyleSheet.Source.of(EDITED, "test:edited"));
        core.refill(StyleSheet.Source.of(EDITED, "test:edited"));

        assertFalse("nothing loaded it", StyleSheetRegistry.reload("mymod:ui/styles/never-loaded.css"));
        assertTrue(StyleSheetRegistry.reload("crystalgui:ui/styles/decorations.css"));
        assertEquals(decorationRules, decorations.getRules().size());
        assertEquals("another file's sheet", 1, core.getRules().size());

        assertTrue(StyleSheetRegistry.reload("crystalgui:ui/styles/ua/core.css"));
        assertEquals(coreRules, core.getRules().size());
    }

    @Test
    public void aPartOfTheUserAgentSheetReadsTheWholeSheetAgain() {
        int rules = StyleSheet.DEFAULT.getRules().size();
        StyleSheet.DEFAULT.refill(StyleSheet.Source.of(EDITED, "test:edited"));
        assertTrue(StyleSheetRegistry.reload("crystalgui:ui/styles/ua/desktop.css"));
        assertEquals(rules, StyleSheet.DEFAULT.getRules().size());
    }
}
