package com.crystalgui.style.node;

import com.crystalgui.style.animation.AnimationEngine;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.style.StyleOrigin;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.property.StyleSlot;
import com.crystalgui.style.property.general.floats.FloatProperty;
import com.crystalgui.ui.dom.UIElement;
import org.junit.Test;

import static org.junit.Assert.*;

public class TransitionEngineTest extends UiDocumentTestBase {

    @Test
    public void fontSizeTransitionsThroughTheSizesBetween() {
        var property = StylePropertyRegistry.FONT_SIZE;
        var element = new UIElement();
        element.getStyle().getGeneralGroup().transition("font-size 10s");

        assertTrue(new AnimationEngine(name -> null, System::nanoTime).transition(element, property, 18f, 96f));
        assertEquals(57f, property.getInterpolator().interpolate(18f, 96f, 0.5f), 1e-4f);
    }

    @Test
    public void declinesWhenNoTransitionSpecCoversTheProperty() {
        var property = new FloatProperty("test-float-a", 0f);
        var element = new UIElement();
        var engine = new AnimationEngine(name -> null, System::nanoTime);

        assertFalse(engine.transition(element, property, 0f, 100f));
    }

    @Test
    public void startsAndShadowsRealWinnerWhenApplicableSpecExists() {
        var property = new FloatProperty("test-float-b", 0f);
        var element = new UIElement();
        element.getStyle().getGeneralGroup().transition(property.name + " 10s"); // long, won't finish mid-test

        var engine = new AnimationEngine(name -> null, System::nanoTime);
        assertTrue(engine.transition(element, property, 0f, 100f));

        // Immediately after starting, the shadowed value should be at (or extremely near) fromValue.
        assertEquals(0f, element.getStyle().getComputed(property), 5f);
    }

    @Test
    public void tickCompletesTinyDurationTransitionAndRestoresRealValue() throws InterruptedException {
        var property = new FloatProperty("test-float-c", 0f);
        var element = new UIElement();
        element.getStyle().putCandidate(property, StyleSlot.of(property, StyleOrigin.STYLESHEET, 0, 0, 100f));
        element.getStyle().getGeneralGroup().transition(property.name + " 1ms");

        var engine = new AnimationEngine(name -> null, System::nanoTime);
        assertTrue(engine.transition(element, property, 0f, 100f));
        engine.tick(); // the frame it starts at, as the web's pending transition

        Thread.sleep(5); // comfortably longer than the 1ms transition duration
        engine.tick();

        assertEquals(100f, element.getStyle().getComputed(property), 0.001f);
    }

    @Test
    public void retargetMidFlightAnimatesFromCurrentValueNotTheLiteralArgument() {
        var property = new FloatProperty("test-float-d", 0f);
        var element = new UIElement();
        element.getStyle().getGeneralGroup().transition(property.name + " 10s"); // won't finish mid-test

        var engine = new AnimationEngine(name -> null, System::nanoTime);
        engine.transition(element, property, 0f, 100f);
        // Essentially no time has passed, so the in-flight value is still ~0. Pass an obviously-wrong
        // fromValue (999f) to prove the engine ignores it and uses the transition's live value instead.
        assertTrue(engine.transition(element, property, 999f, 50f));

        assertEquals(0f, element.getStyle().getComputed(property), 5f);
    }

    @Test
    public void allKeywordAppliesToAnyPropertyWithoutASpecificEntry() {
        var property = new FloatProperty("test-float-e", 0f);
        var element = new UIElement();
        element.getStyle().getGeneralGroup().transition("all 10s");

        var engine = new AnimationEngine(name -> null, System::nanoTime);
        assertTrue(engine.transition(element, property, 0f, 100f));
    }

    @Test
    public void declinesGracefullyOnNullFromValue() {
        var property = new FloatProperty("test-float-null-a", 0f);
        var element = new UIElement();
        element.getStyle().getGeneralGroup().transition(property.name + " 10s");

        var engine = new AnimationEngine(name -> null, System::nanoTime);
        assertFalse(engine.transition(element, property, null, 100f));
    }

    @Test
    public void declinesGracefullyOnNullToValue() {
        var property = new FloatProperty("test-float-null-b", 0f);
        var element = new UIElement();
        element.getStyle().getGeneralGroup().transition(property.name + " 10s");

        var engine = new AnimationEngine(name -> null, System::nanoTime);
        assertFalse(engine.transition(element, property, 0f, null));
    }

    @Test
    public void declinesGracefullyWhenBothValuesAreNull() {
        var property = new FloatProperty("test-float-null-c", 0f);
        var element = new UIElement();
        element.getStyle().getGeneralGroup().transition(property.name + " 10s");

        var engine = new AnimationEngine(name -> null, System::nanoTime);
        assertFalse(engine.transition(element, property, null, null));
    }

    @Test
    public void inlineOriginPermanentlyBlocksAStylesheetOverrideRegardlessOfSpecificity() {
        // Not an engine bug — real CSS cascade semantics: an INLINE-origin value (e.g. set via
        // UIElement's normal .layout()/.generalStyle() Java construction API) always outranks a
        // plain STYLESHEET-origin value regardless of selector specificity, matching how a real
        // `style=""` attribute outranks any non-!important stylesheet rule. If a property was set
        // via inline Java code, a stylesheet rule targeting the same property (even a highly
        // specific one, e.g. an #id:hover match) can never win — so its computed value never
        // changes, and no transition ever triggers, because resolveOne() never sees a diff.
        var property = new FloatProperty("test-float-inline-blocks-stylesheet", 0f);
        var element = new UIElement();

        element.getStyle().putCandidate(property, StyleSlot.of(property, StyleOrigin.INLINE, 0, 0, 32f));
        assertEquals(32f, element.getStyle().getComputed(property), 0.001f);

        // High-specificity STYLESHEET candidate — still loses to INLINE's higher origin priority.
        element.getStyle().putCandidate(property, StyleSlot.of(property, StyleOrigin.STYLESHEET, 100, 0, 60f));

        assertEquals("INLINE wins regardless of STYLESHEET specificity", 32f, element.getStyle().getComputed(property), 0.001f);
    }

    @Test
    public void onElementDetachedDropsActiveTransitionsAndClearsTheAnimationCandidate() {
        var property = new FloatProperty("test-float-f", 0f);
        var element = new UIElement();
        element.getStyle().getGeneralGroup().transition(property.name + " 10s");

        var engine = new AnimationEngine(name -> null, System::nanoTime);
        engine.transition(element, property, 0f, 100f);
        assertEquals(0f, element.getStyle().getComputed(property), 0.001f); // animation shadow active

        engine.onElementDetached(element);

        // Ticking after detach must not throw and must not keep animating the detached element.
        engine.tick();
        // The ANIMATION-origin candidate must actually be removed, not just dropped from tracking —
        // this test never gave the property any other (real) candidate, so once the animation shadow
        // is gone there's nothing left to compute at all. Leaving it orphaned (the bug this guards
        // against) would instead leave getComputed() permanently frozen at the stale shadow value.
        assertNull(element.getStyle().getComputed(property));
    }

    @Test
    public void aTransitionBackToAnInheritedValueRunsTowardTheParentsValue() {
        long[] now = {0L};
        document.timeline().virtualClock(() -> now[0]);
        document.styles().addStylesheet(StyleSheet.parse(".board { color: #000000; }"
                + " .title { transition: color 1s linear; } .title.hot { color: #802020; }"));
        UIElement board = new UIElement().addClass("board");
        UIElement title = new UIElement().addClass("title").addClass("hot");
        board.append(title);
        document.append(board);
        document.calculateStyle(0f);
        assertEquals(0xFF802020, (int) title.getStyle().getComputed(StylePropertyRegistry.COLOR));

        title.removeClass("hot");
        document.calculateStyle(0f);
        now[0] = 500_000_000L;
        document.calculateStyle(0.5f);
        int halfway = title.getStyle().getComputed(StylePropertyRegistry.COLOR);
        assertEquals("halfway to the board's black, never toward the initial white", 0x40, (halfway >> 16) & 0xFF, 2);
        assertEquals(0x10, (halfway >> 8) & 0xFF, 2);
        now[0] = 2_000_000_000L;
        document.calculateStyle(1.5f);
        assertEquals(0xFF000000, (int) title.getStyle().getComputed(StylePropertyRegistry.COLOR));
    }

    @Test
    public void aPropertyNoRuleSetBeforeTransitionsFromItsInitialValue() {
        long[] now = {0L};
        document.timeline().virtualClock(() -> now[0]);
        document.styles().addStylesheet(StyleSheet.parse(".card { transition: opacity 1s linear; }"
                + " .card.hot { opacity: 0.2; }"));
        UIElement card = new UIElement().addClass("card");
        document.append(card);
        document.calculateStyle(0f);

        card.addClass("hot");
        document.calculateStyle(0f);
        now[0] = 500_000_000L;
        document.calculateStyle(0.5f);
        assertEquals("halfway from the initial 1, not already at 0.2", 0.6f,
                card.getStyle().getComputed(StylePropertyRegistry.OPACITY), 0.01f);
    }

    @Test
    public void anElementsFirstStyleDoesNotTransition() {
        document.styles().addStylesheet(StyleSheet.parse(".card { transition: opacity 1s linear; opacity: 0.2; }"));
        UIElement card = new UIElement().addClass("card");
        document.append(card);
        document.calculateStyle(0f);
        assertEquals(0.2f, card.getStyle().getComputed(StylePropertyRegistry.OPACITY), 0f);
    }

    @Test
    public void decliningANullTargetCancelsAnyStaleInFlightTransition() {
        var property = new FloatProperty("test-float-g", 0f);
        var element = new UIElement();
        element.getStyle().getGeneralGroup().transition(property.name + " 10s"); // won't finish mid-test

        var engine = new AnimationEngine(name -> null, System::nanoTime);
        assertTrue(engine.transition(element, property, 0f, 100f));
        assertEquals(0f, element.getStyle().getComputed(property), 0.001f); // animation shadow active

        // The real target disappeared entirely (e.g. the matching rule stopped applying, nothing
        // else claims the property) — tryStart must decline (null toValue) AND clean up the stale
        // shadow, not leave it ticking forever toward the old target.
        assertFalse(engine.transition(element, property, 0f, null));

        engine.tick();
        assertNull("the stale ANIMATION candidate must be gone, not stuck at its last value",
                element.getStyle().getComputed(property));
    }
}
