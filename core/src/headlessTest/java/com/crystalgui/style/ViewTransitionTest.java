package com.crystalgui.style;

import java.util.List;
import com.crystalgui.style.property.StylePropertyRegistry;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertNull;

import org.junit.Test;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.dom.ViewTransition;

/** CSS view transitions with nothing painting: what moves, what the temporary elements are, and that they go. */
public class ViewTransitionTest {

    private long now = 1_000_000_000L;
    private final UIDocument document = new UIDocument();
    private UIElement card;

    private void lay(String css) {
        document.timeline().virtualClock(() -> now);
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        document.styles().addStylesheet(StyleSheet.parse(
                ".card { width: 40px; height: 20px; align-self: flex-start; view-transition-name: card; } " + css));
        card = new UIElement().addClass("card");
        document.append(card);
        frame(0);
    }

    private void frame(long millis) {
        now += millis * 1_000_000L;
        document.frame(millis / 1000f, 300f, 200f);
    }

    /** Where the card is drawn, across: its group's box while it runs, as its picture rides there. */
    private float shownX() {
        UIElement group = (UIElement) document.querySelector("view-transition-group:not(._vt-root)");
        return (group != null ? group : card).box().localToWorld().m30();
    }

    @Test
    public void aNamedElementSlidesFromWhereItWas() {
        lay("::view-transition-group(card) { animation-duration: 1s; animation-timing-function: linear; }");
        ViewTransition transition = document.startViewTransition(
                () -> card.getStyle().getLayoutGroup().marginLeft(100f));
        for (int i = 0; i < 3; i++) frame(1);
        assertEquals("still where it was on the frame of the update", 0f, shownX(), 1f);
        assertEquals("the old picture fades over the group's time", List.of("1s"), ((UIElement) document
                .querySelector("view-transition-old._vt-card")).computedStyle().get(StylePropertyRegistry.ANIMATION_DURATION));
        frame(500);
        assertEquals(50f, shownX(), 3f);
        frame(600);
        frame(1);
        assertEquals(100f, shownX(), 0.5f);
        assertEquals(true, transition.isFinished());
        assertNull(document.viewTransition());
        assertNull(document.querySelector("view-transition-group"));
    }

    @Test
    public void aNamedElementIsAStackingContext() {
        lay("");
        assertEquals(true, card.box().isStackingContext());
    }

    @Test
    public void theRootHasANewPictureOnlyWhereASheetStylesIt() {
        lay("::view-transition-new(.page) { animation: none; }");
        assertNull("a class the root doesn't have", rootPicture(document.startViewTransition(() -> { })));
        document.viewTransition().skipTransition();
        document.styles().addStylesheet(StyleSheet.parse("::view-transition-new(root) { animation: none; }"));
        assertTrue(rootPicture(document.startViewTransition(() -> { })) != null);
    }

    private Object rootPicture(ViewTransition transition) {
        for (int i = 0; i < 2; i++) frame(1);
        for (ViewTransition.Capture capture : transition.allCaptures()) if (capture.isRoot()) return capture.live();
        throw new AssertionError("no root capture");
    }

    private int tint() {
        return card.computedStyle().get(StylePropertyRegistry.BACKGROUND_COLOR);
    }

    @Test
    public void theDocumentMatchesActiveViewTransitionAndItsTypesWhileOneRuns() {
        lay(":root:active-view-transition .card { background-color: #ff0000; }"
                + " :root:active-view-transition-type(back, forwards) .card { background-color: #00ff00; }");
        document.startViewTransition(() -> { });
        frame(1);
        assertEquals(0xFFFF0000, tint());
        document.startViewTransition(() -> { }, "forwards");
        frame(1);
        assertEquals(0xFF00FF00, tint());
        document.viewTransition().skipTransition();
        frame(1);
        assertEquals(0, tint());
    }

    @Test
    public void matchElementFollowsAnElementWithNoNameOfItsOwn() {
        lay(".card { view-transition-name: match-element; }");
        document.startViewTransition(() -> card.getStyle().getLayoutGroup().marginLeft(100f));
        for (int i = 0; i < 3; i++) frame(1);
        assertEquals("still where it was on the frame of the update", 0f, shownX(), 1f);
    }

    @Test
    public void aSkippedTransitionStillUpdates() {
        lay("");
        document.startViewTransition(() -> card.getStyle().getLayoutGroup().marginLeft(100f)).skipTransition();
        frame(1);
        assertEquals(100f, shownX(), 0.5f);
    }

    /** The old state is taken after the next frame's styles, as the web's: a press can name what it pressed. */
    @Test
    public void aClassAddedJustBeforeTheCallNamesAnElement() {
        lay(".thumb, .big { width: 10px; height: 10px; align-self: flex-start; } .pressed, .big { view-transition-name: cover; }"
                + " ::view-transition-group(cover) { animation-duration: 1s; animation-timing-function: linear; }");
        UIElement thumb = new UIElement().addClass("thumb");
        document.append(thumb);
        frame(0);
        UIElement big = new UIElement().addClass("big");
        big.getStyle().getLayoutGroup().marginLeft(100f);
        thumb.addClass("pressed");
        document.startViewTransition(() -> {
            thumb.removeSelf();
            document.append(big);
        });
        for (int i = 0; i < 4; i++) frame(1);
        frame(500);
        UIElement group = (UIElement) document.querySelector("view-transition-group._vt-cover");
        assertEquals("halfway from the thumb to the big one", 50f, group.box().localToWorld().m30(), 4f);
    }

    /** An element that only the new state has: its picture shows it, so nothing may make the element itself see-through. */
    @Test
    public void anElementThatOnlyComesIsLeftToItsPicture() {
        lay(".big { width: 10px; height: 10px; view-transition-name: cover; }");
        UIElement big = new UIElement().addClass("big");
        document.startViewTransition(() -> document.append(big));
        for (int i = 0; i < 4; i++) frame(1);
        assertEquals(true, document.viewTransition().hiddenBoxes().contains(big.box()));
        assertEquals(1f, big.box().opacity(), 0f);
    }

    /** Two elements with one name: Chromium skips the transition, and the update still runs. */
    @Test
    public void oneNameOnTwoElementsSkipsTheTransitionButNotTheUpdate() {
        lay("");
        UIElement twin = new UIElement().addClass("card");
        document.append(twin);
        frame(0);
        boolean[] ran = {false};
        ViewTransition transition = document.startViewTransition(() -> ran[0] = true);
        for (int i = 0; i < 4; i++) frame(1);
        assertEquals(true, ran[0]);
        assertEquals(true, transition.isFinished());
        assertNull(document.querySelector("view-transition-group"));
    }

    /** The update brings a second element with the name: the transition ends, the page stays as updated. */
    @Test
    public void aNameTheUpdateDuplicatesEndsTheTransition() {
        lay("");
        ViewTransition transition = document.startViewTransition(
                () -> document.append(new UIElement().addClass("card")));
        for (int i = 0; i < 4; i++) frame(1);
        assertEquals(true, transition.isFinished());
        assertNull(document.querySelector("view-transition-group"));
    }

    /** Chromium's tree: group, then image pair, then old and new; and `::view-transition-image-pair()` reaches it. */
    @Test
    public void eachGroupHoldsAnImagePairWithTheOldAndNewPictures() {
        lay("::view-transition-image-pair(card) { opacity: 0.5; }");
        document.startViewTransition(() -> card.getStyle().getLayoutGroup().marginLeft(100f));
        for (int i = 0; i < 4; i++) frame(1);
        UIElement pair = (UIElement) document.querySelector("view-transition-group._vt-card > view-transition-image-pair");
        assertEquals("the pair is reached by its pseudo-element", 0.5f,
                pair.computedStyle().get(StylePropertyRegistry.OPACITY), 0.001f);
        assertEquals(2, pair.children().size());
        assertEquals("crystalgui:view-transition-old", pair.children().get(0).name().toString());
        assertEquals("crystalgui:view-transition-new", pair.children().get(1).name().toString());
    }

    /** `view-transition-group: contain` on a named ancestor: the nested group goes in its group-children. */
    @Test
    public void aNestedGroupGoesInItsContainersGroupChildren() {
        lay(".card { view-transition-group: contain; } .badge { view-transition-name: badge; view-transition-group: nearest;"
                + " width: 10px; height: 10px; } ::view-transition-group(card) { animation-duration: 1s; animation-timing-function: linear; }");
        UIElement badge = new UIElement().addClass("badge");
        card.append(badge);
        frame(0);
        document.startViewTransition(() -> card.getStyle().getLayoutGroup().marginLeft(100f));
        for (int i = 0; i < 4; i++) frame(1);
        assertEquals("the badge's group is inside the card's group-children", true, document.querySelector(
                "view-transition-group._vt-card > view-transition-group-children > view-transition-group._vt-badge") != null);
        assertEquals("and not under the overlay", true, document.querySelector(
                "view-transition > view-transition-group._vt-badge") == null);
        // The card's group takes a second, the badge's a quarter: halfway, the badge is still on the card, not at its end
        frame(500);
        float cardX = ((UIElement) document.querySelector("view-transition-group._vt-card")).box().localToWorld().m30();
        float badgeX = ((UIElement) document.querySelector("view-transition-group._vt-badge")).box().localToWorld().m30();
        assertEquals("halfway along", 50f, cardX, 6f);
        assertEquals("the badge rides with the card", cardX, badgeX, 3f);
    }

    /** The picture stands in for the element: the page does not draw the real one while it runs. */
    @Test
    public void theRealElementIsHiddenWhileItsPictureRuns() {
        lay("::view-transition-group(card) { animation-duration: 1s; }");
        ViewTransition transition = document.startViewTransition(() -> card.getStyle().getLayoutGroup().marginLeft(100f));
        for (int i = 0; i < 4; i++) frame(1);
        assertEquals(true, transition.hiddenBoxes().contains(card.box()));
        frame(1200);
        frame(1);
        assertNull(transition.hiddenBoxes());
    }

    @Test
    public void readyAndUpdateCallbackDoneFireOnceAndATypeCanBeAddedWhileItRuns() {
        lay(":root:active-view-transition-type(quick) .card { background-color: #00ff00; }"
                + " ::view-transition-group(card) { animation-duration: 1s; }");
        List<String> seen = new java.util.ArrayList<>();
        ViewTransition transition = document.startViewTransition(() -> seen.add("update"));
        transition.onUpdateCallbackDone.connect(t -> seen.add("updated"));
        transition.onReady.connect(t -> seen.add("ready"));
        transition.onFinished.connect(t -> seen.add("finished"));
        for (int i = 0; i < 5; i++) frame(1);
        assertEquals(List.of("update", "updated", "ready"), seen);
        transition.types().add("quick");
        frame(1);
        assertEquals(0xff00ff00, tint());
        transition.types().remove("quick");
        assertEquals(java.util.Set.of(), transition.types());
        frame(1200);
        frame(1);
        assertEquals(List.of("update", "updated", "ready", "finished"), seen);
    }

    @Test
    public void waitUntilKeepsItRunningTillTheWorkIsDone() {
        lay("::view-transition-group(card) { animation-duration: 0.1s; }");
        java.util.concurrent.CompletableFuture<Void> work = new java.util.concurrent.CompletableFuture<>();
        ViewTransition transition = document.startViewTransition(() -> card.getStyle().getLayoutGroup().marginLeft(100f));
        transition.waitUntil(work);
        for (int i = 0; i < 4; i++) frame(1);
        frame(500);
        frame(1);
        assertEquals("the animation is over but the work is not", false, transition.isFinished());
        work.complete(null);
        frame(1);
        frame(1);
        assertEquals(true, transition.isFinished());
    }

    @Test
    public void aSkippedTransitionSendsSkippedAndNotReady() {
        lay("");
        List<String> seen = new java.util.ArrayList<>();
        ViewTransition transition = document.startViewTransition(() -> {
        });
        transition.onReady.connect(t -> seen.add("ready"));
        transition.onSkipped.connect(t -> seen.add("skipped"));
        transition.skipTransition();
        assertEquals(List.of("skipped"), seen);
    }

    /** An element with `view-transition-scope: all` has transitions of its own, over what it holds. */
    @Test
    public void aScopedTransitionCoversOnlyItsElement() {
        document.timeline().virtualClock(() -> now);
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        document.styles().addStylesheet(StyleSheet.parse(
                ".panel { view-transition-scope: all; width: 200px; height: 100px; margin-left: 20px; }"
                        + " .inside { view-transition-name: inside; width: 40px; height: 20px; align-self: flex-start; }"
                        + " .outside { view-transition-name: outside; width: 40px; height: 20px; align-self: flex-start; }"
                        + " .panel:active-view-transition .inside { background-color: #00ff00; }"));
        UIElement panel = new UIElement().addClass("panel");
        UIElement inside = new UIElement().addClass("inside");
        UIElement outside = new UIElement().addClass("outside");
        panel.append(inside);
        document.append(panel);
        document.append(outside);
        frame(0);
        ViewTransition transition = panel.startViewTransition(() -> inside.getStyle().getLayoutGroup().marginLeft(50f));
        assertEquals(transition, panel.activeViewTransition());
        assertNull("the document has none of its own", document.viewTransition());
        for (int i = 0; i < 4; i++) frame(1);
        assertEquals("its pictures are inside the panel", true,
                document.querySelector(".panel > view-transition > view-transition-group._vt-inside") != null);
        assertEquals("what is outside it is not captured", true,
                document.querySelector("view-transition-group._vt-outside") == null);
        assertEquals(0xff00ff00, (int) inside.computedStyle().get(StylePropertyRegistry.BACKGROUND_COLOR));
        assertEquals(panel, transition.transitionRoot());
        assertEquals("the scope is named root, as Chromium's built-in styles have it", true,
                document.querySelector("view-transition-group._vt-root") != null);
        frame(600);
        frame(1);
        assertEquals(true, transition.isFinished());
        assertNull(panel.activeViewTransition());
    }

    /** Once its state has changed, a named element is shown only by its pictures until the transition ends: never live. */
    @Test
    public void theNewStateIsNeverShownLiveBeforeTheTransitionEnds() {
        lay("::view-transition-group(card) { animation-duration: 200ms; }");
        boolean[] updated = {false};
        ViewTransition transition = document.startViewTransition(() -> {
            card.getStyle().getLayoutGroup().marginLeft(100f);
            updated[0] = true;
        });
        for (int i = 0; i < 40 && !transition.isFinished(); i++) {
            frame(16);
            if (!updated[0] || transition.isFinished()) continue;
            java.util.Set<com.crystalgui.ui.box.Box> hidden = transition.hiddenBoxes();
            assertEquals("frame " + i + ": updated, so the card is shown by its pictures", true,
                    hidden != null && hidden.contains(card.box()));
        }
        assertEquals(true, transition.isFinished());
    }

    /** The pictures are over everything in the scope, as the web's top layer is, whatever z-index its children carry. */
    @Test
    public void theOverlayStacksAboveTheScopesChildren() {
        document.timeline().virtualClock(() -> now);
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        document.styles().addStylesheet(StyleSheet.parse(
                ".layer { view-transition-scope: all; width: 200px; height: 100px; }"
                        + " .window { position: absolute; width: 80px; height: 40px; z-index: 40; }"
                        + " .moving { view-transition-name: moving; z-index: 41; }"));
        UIElement layer = new UIElement().addClass("layer");
        UIElement behind = new UIElement().addClass("window");
        UIElement moving = new UIElement().addClass("window").addClass("moving");
        layer.append(behind, moving);
        document.append(layer);
        frame(0);
        layer.startViewTransition(() -> moving.getStyle().getLayoutGroup().width(160f));
        for (int i = 0; i < 4; i++) frame(1);
        UIElement overlay = (UIElement) document.querySelector(".layer > view-transition");
        int above = overlay.computedStyle().get(StylePropertyRegistry.Z_INDEX).orZero();
        assertEquals(true, above > 41);
    }

    @Test(expected = IllegalStateException.class)
    public void anElementThatIsNoScopeHasNoTransitionOfItsOwn() {
        lay("");
        card.startViewTransition(() -> {
        });
    }

    /** Animations on the temporary elements reach the scope's onAnimation, with the pseudo-element's name. */
    @Test
    public void animationEventsOfThePseudoElementsNameThemAndReachTheRoot() {
        lay("::view-transition-group(card) { animation-duration: 1s; }");
        List<String> seen = new java.util.ArrayList<>();
        document.onAnimation.connect(event -> {
            if (event.pseudoElement() != null) seen.add(event.pseudoElement() + " " + event.phase());
        });
        document.startViewTransition(() -> card.getStyle().getLayoutGroup().marginLeft(100f));
        for (int i = 0; i < 5; i++) frame(1);
        assertEquals(true, seen.contains("::view-transition-old(card) START"));
        assertEquals(true, seen.contains("::view-transition-new(card) START"));
    }

    /** Names inside shadow trees, and class selectors in the pseudo-elements. */
    @Test
    public void shadowContentTakesANameAndClassesChooseGroups() {
        lay("::view-transition-group(*.fancy) { animation-duration: 3s; }");
        UIElement host = new UIElement();
        UIElement inner = new UIElement();
        host.attachShadow(false).append(inner);
        document.append(host);
        // A sheet of the document does not reach into a shadow tree, so the element says it itself
        inner.generalStyle(g -> {
            g.set(StylePropertyRegistry.VIEW_TRANSITION_NAME, "deep");
            g.set(StylePropertyRegistry.VIEW_TRANSITION_CLASS, List.of("fancy"));
        });
        inner.getStyle().getLayoutGroup().width(5f).height(5f);
        host.getStyle().getLayoutGroup().width(20f).height(20f);
        frame(0);
        document.startViewTransition(() -> card.getStyle().getLayoutGroup().marginLeft(100f));
        for (int i = 0; i < 4; i++) frame(1);
        UIElement deep = (UIElement) document.querySelector("view-transition-group._vt-deep");
        assertEquals("an element in a shadow tree has a group", true, deep != null);
        assertEquals("the class chooses it", List.of("3s"), deep.computedStyle().get(StylePropertyRegistry.ANIMATION_DURATION));
    }

    @Test
    public void aGroupStyledWithASpringBouncesPastWhereItGoes() {
        lay("::view-transition-group(card) { animation-duration: 1s; animation-timing-function: spring(0.5); }");
        ViewTransition transition = document.startViewTransition(
                () -> card.getStyle().getLayoutGroup().marginLeft(100f));
        float furthest = 0f;
        for (int i = 0; i < 24 && !transition.isFinished(); i++) {
            frame(50);
            furthest = Math.max(furthest, shownX());
        }
        assertTrue("an ordinary animation of the group, so its own easing moves it: past 100 and back",
                furthest > 101f);
        assertEquals(true, transition.isFinished());
        assertEquals(100f, card.box().localToWorld().m30(), 0.5f);
    }
}
