package com.crystalgui.style.sheet;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;


import org.junit.After;
import org.junit.Test;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.theme.ThemeSet;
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
        StyleSheet sheet = StyleSheetRegistry.of("crystalgui:workbench/file-states");
        sheet.refill(StyleSheet.Source.of(EDITED, "test:edited"));
        document.styles().addStylesheet(sheet);
        UIElement probe = new UIElement();
        probe.addClass("probe");
        document.append(probe);
        frame();
        assertEquals(0.5f, probe.computedStyle().get(StylePropertyRegistry.OPACITY), 0.001f);

        assertTrue(StyleSheetRegistry.reload("crystalgui:ui/styles/workbench/file-states.css"));
        frame();
        assertEquals("the file has no such rule", 1f, probe.computedStyle().get(StylePropertyRegistry.OPACITY), 0.001f);
    }

    @Test
    public void anEditedPropertyRuleReachesAnOpenDocument() {
        String rules = " .panel { --frame: #7be08a; } .row { background-color: var(--frame); }";
        StyleSheet sheet = StyleSheetRegistry.of("crystalgui:workbench/file-states");
        sheet.refill(StyleSheet.Source.of(
                "@property --frame { syntax: \"<color>\"; inherits: false; initial-value: #c9a15a; }" + rules, "test:edited"));
        document.styles().addStylesheet(sheet);
        UIElement panel = new UIElement().addClass("panel"), row = new UIElement().addClass("row");
        panel.append(row);
        document.append(panel);
        frame();
        assertEquals(0xFFC9A15A, (int) row.computedStyle().get(StylePropertyRegistry.BACKGROUND_COLOR));

        sheet.refill(StyleSheet.Source.of(
                "@property --frame { syntax: \"<color>\"; inherits: true; initial-value: #c9a15a; }" + rules, "test:edited"));
        document.styles().invalidateAllMatches();
        frame();
        assertEquals(0xFF7BE08A, (int) row.computedStyle().get(StylePropertyRegistry.BACKGROUND_COLOR));
    }

    @Test
    public void aPositionTryRuleAddedByAnEditIsFound() {
        StyleSheet sheet = StyleSheetRegistry.of("crystalgui:workbench/file-states");
        sheet.refill(StyleSheet.Source.of("@position-try --below { position-area: bottom; }", "test:edited"));
        assertTrue(sheet.positionTry("--below") != null);
    }

    @Test
    public void onlyTheSheetsMadeFromTheFileAreReadAgain() {
        StyleSheet states = StyleSheetRegistry.of("crystalgui:workbench/file-states");
        StyleSheet core = StyleSheetRegistry.of("crystalgui:base/reset");
        int stateRules = states.getRules().size(), coreRules = core.getRules().size();
        states.refill(StyleSheet.Source.of(EDITED, "test:edited"));
        core.refill(StyleSheet.Source.of(EDITED, "test:edited"));

        assertFalse("nothing loaded it", StyleSheetRegistry.reload("mymod:ui/styles/never-loaded.css"));
        assertTrue(StyleSheetRegistry.reload("crystalgui:ui/styles/workbench/file-states.css"));
        assertEquals(stateRules, states.getRules().size());
        assertEquals("another file's sheet", 1, core.getRules().size());

        assertTrue(StyleSheetRegistry.reload("crystalgui:ui/styles/base/reset.css"));
        assertEquals(coreRules, core.getRules().size());
    }

    @Test
    public void aFileTheBuiltInSheetImportsReadsTheWholeSheetAgain() {
        int rules = StyleSheet.DEFAULT.getRules().size();
        StyleSheet.DEFAULT.refill(StyleSheet.Source.of("@import \"desktop/desktop.css\";", "crystalgui:ui/styles/crystal.css"));
        assertTrue(StyleSheetRegistry.reload("crystalgui:ui/styles/desktop/desktop.css"));
        assertEquals(rules, StyleSheet.DEFAULT.getRules().size());
    }

    /** What {@link StyleSheetRegistry#reload} does with a file's new text: the sheet refilled, every document told. */
    private static void save(StyleSheet sheet, String css) {
        sheet.refill(StyleSheet.Source.of(css, "test:edited"));
        ThemeSet.PUBLISHED.update(ThemeSet::renewed);
    }

    private UIElement animated(StyleSheet sheet, String css) {
        save(sheet, css);
        document.styles().addStylesheet(sheet);
        UIElement probe = new UIElement();
        probe.addClass("probe");
        document.append(probe);
        frame();
        frame(0.4f);
        return probe;
    }

    private static float opacity(UIElement element) {
        return element.computedStyle().get(StylePropertyRegistry.OPACITY);
    }

    @Test
    public void anEditedKeyframesTakesHoldWhereTheAnimationIs() {
        StyleSheet sheet = StyleSheetRegistry.of("crystalgui:workbench/file-states");
        UIElement probe = animated(sheet, ".probe { animation: pulse 1000ms linear both; }"
                + " @keyframes pulse { from { opacity: 0; } to { opacity: 1; } }");
        assertEquals(0.4f, opacity(probe), 0.01f);
        Animation playing = probe.getAnimations().get(0);

        // Saved: the other way round, and twice as long
        save(sheet, ".probe { animation: pulse 2000ms linear both; }"
                + " @keyframes pulse { from { opacity: 1; } to { opacity: 0; } }");
        frame(0f);
        assertSame("the same animation, not started again", playing, probe.getAnimations().get(0));
        assertEquals("0.4 s into 2 s of the new keyframes", 0.8f, opacity(probe), 0.01f);
        frame(0.4f);
        assertEquals(0.6f, opacity(probe), 0.01f);
    }

    @Test
    public void aRenamedAnimationStartsAgain() {
        StyleSheet sheet = StyleSheetRegistry.of("crystalgui:workbench/file-states");
        String frames = " @keyframes %s { from { opacity: 0; } to { opacity: 1; } }";
        UIElement probe = animated(sheet, ".probe { animation: pulse 1000ms linear both; }" + String.format(frames, "pulse"));
        assertEquals(0.4f, opacity(probe), 0.01f);

        save(sheet, ".probe { animation: glow 1000ms linear both; }" + String.format(frames, "glow"));
        frame(0f);
        frame(0.2f);
        assertEquals("from its start, as a browser does", 0.2f, opacity(probe), 0.01f);
        assertEquals("glow", probe.getAnimations().get(0).animationName());
    }
}
