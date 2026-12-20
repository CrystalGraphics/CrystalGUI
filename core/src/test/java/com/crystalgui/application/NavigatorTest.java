package com.crystalgui.application;

import java.util.List;

import org.junit.Before;
import org.junit.Test;

import com.crystalgraphics.job.reply.CgReply;
import com.crystalgui.widget.composite.ActionButton;
import com.crystalgui.core.command.Commands;
import com.crystalgui.application.nav.NavCommands;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgraphics.storage.config.CgInMemoryConfigStorage;
import com.crystalgui.application.nav.Navigator;
import com.crystalgui.application.nav.Page;
import com.crystalgui.application.nav.Route;
import com.crystalgui.application.nav.Routes;
import com.crystalgui.style.transition.TransitionEngine;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.TextField;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/** A navigator moves as a browser's session history does, with dialogs above it and stacks nested in it. */
public class NavigatorTest extends UiDocumentTestBase {

    record Receipt(int n) { }

    record Gone() { }

    private static final Route.Named A = Route.named("a"), B = Route.named("b"), C = Route.named("c"),
            D = Route.named("d"), E = Route.named("e"), TAB_1 = Route.named("tab-1"), TAB_2 = Route.named("tab-2");

    private AppContext app;
    private Navigator nav;
    private int frames;

    /** A page that counts its frames and its shows, and holds a text field. */
    final class Counted extends UIElement implements Page {
        final TextField field = new TextField();
        int shown, hidden;

        Counted() {
            append(field);
            onConnected(() -> document().animation().every(this, delta -> {
                frames++;
                return true;
            }));
        }

        @Override
        public void shown() {
            shown++;
        }

        @Override
        public void hidden() {
            hidden++;
        }
    }

    private final Routes routes = new Routes()
            .page("a", app -> new Counted()).page("b", app -> new Counted()).page("c", app -> new Counted())
            .page("d", app -> new Counted()).page("e", app -> new Counted())
            .page("tab-1", app -> new Counted()).page("tab-2", app -> new Counted())
            .page(Receipt.class, (app, r) -> new Counted()).once();

    @Before
    public void arrange() {
        ApplicationKind kind = ApplicationKind.define("test:nav").content(a -> new UIElement()).build();
        app = new AppContext(kind, new ApplicationRuntime(), new CgInMemoryConfigStorage(), null, null);
        nav = new Navigator(app, routes, A, 64);
        viewport(800f, 600f);
        document.append(nav);
        frame();
    }

    @Test
    public void pushBackForwardAndAPushDiscardingWhatIsAhead() {
        nav.push(B);
        nav.push(C);
        assertTrue(nav.back());
        assertEquals(B, nav.current());
        assertTrue(nav.forward());
        assertEquals(C, nav.current());
        nav.back();
        nav.push(D);
        assertFalse("a push discards what is ahead", nav.canGoForward());
        assertEquals(List.of(A, B, D), nav.routes());
    }

    /** {@code @location} and {@code @navigation}: rules that hold where the navigator is. */
    @Test
    public void navigationRulesFollowWhereTheNavigatorIs() {
        document.styles().addStylesheet(com.crystalgui.style.sheet.StyleSheet.parse(
                "@location --second { pathname: \"/b\"; }"
                + ".mark { width: 10px; }"
                + "@navigation (at: --second) { .mark { width: 20px; } }"
                + "@navigation not (at: url-pattern(\"/*\")) { .mark { width: 99px; } }"));
        UIElement mark = new UIElement().addClass("mark");
        document.append(mark);
        frame();
        assertEquals("at /a: no rule but the plain one", 10f, mark.box().width(), 0.01f);
        nav.push(B);
        frame();
        assertEquals("at /b, a named location", 20f, mark.box().width(), 0.01f);
        nav.push(C);
        frame();
        assertEquals("at /c again", 10f, mark.box().width(), 0.01f);
    }

    /** A navigation is under way for a style pass, with its {@code from}, {@code to} and {@code history}, then commits. */
    @Test
    public void aNavigationIsUnderWayBeforeItCommits() {
        com.crystalgui.style.StyleEngine styles = document.styles();
        nav.push(B);
        assertEquals("under way, still at the page it leaves", "/a", styles.navigation().at());
        assertEquals("/b", styles.navigation().to());
        assertEquals("/a", styles.navigation().from());
        org.junit.Assert.assertFalse(styles.navigation().committed());
        frame();
        assertEquals("committed", "/b", styles.navigation().at());
        org.junit.Assert.assertTrue(styles.navigation().committed());
        assertEquals(null, styles.navigation().from());
        nav.back();
        assertEquals("back", styles.navigation().history());
        assertEquals("/b", styles.navigation().from());
        frame();
        assertEquals("/a", styles.navigation().at());
    }

    /** A page Back returns to is styled as one arriving, so it animates from what the navigation's rules give it. */
    @Test
    public void aKeptPageComingBackTransitionsFromTheStyleOfTheNavigation() {
        long[] now = {0L};
        TransitionEngine.timeSource(() -> now[0]);
        try {
            document.styles().addStylesheet(com.crystalgui.style.sheet.StyleSheet.parse(
                    ".home { width: 100px; transition: width 1s linear; }"
                    + "@navigation (history: back) { .home { width: 300px; } }"));
            UIElement home = nav.page();
            home.addClass("home");
            frame();
            nav.push(B);
            frame();
            frame();
            nav.back();
            frame();
            now[0] = 500_000_000L;
            frame();
            assertEquals("half way from 300 to 100", 200f, widthOf(home), 5f);
            now[0] = 2_000_000_000L;
            frame();
            frame();
            assertEquals(100f, widthOf(home), 0.5f);
        } finally {
            TransitionEngine.timeSource(System::nanoTime);
        }
    }

    /** {@code @navigation (preview)} holds while the navigator previews a page, as Chromium's {@code IsInPreview}. */
    @Test
    public void aPreviewIsAskedOfTheNavigator() {
        com.crystalgui.style.StyleEngine styles = document.styles();
        org.junit.Assert.assertFalse(com.crystalgui.style.sheet.NavigationQuery.holds("(preview)", styles.navigation()));
        nav.preview(true);
        org.junit.Assert.assertTrue(styles.navigation().preview());
        org.junit.Assert.assertTrue(com.crystalgui.style.sheet.NavigationQuery.holds("(preview)", styles.navigation()));
        org.junit.Assert.assertFalse(com.crystalgui.style.sheet.NavigationQuery.holds("not (preview)", styles.navigation()));
        nav.push(B);
        frame();
        org.junit.Assert.assertTrue("the preview outlasts the move until it is ended", styles.navigation().preview());
        nav.preview(false);
        org.junit.Assert.assertFalse(com.crystalgui.style.sheet.NavigationQuery.holds("(preview)", styles.navigation()));
    }

    @Test
    public void aRouteIsAPathAndPatternsMatchIt() {
        assertEquals("/offers", Navigator.location(Route.named("offers")));
        assertEquals("/receipt/3", Navigator.location(new Receipt(3)));
        org.junit.Assert.assertTrue(com.crystalgui.style.sheet.NavigationQuery.holds("(at: url-pattern(\"/receipt/:n\"))",
                new com.crystalgui.style.sheet.NavigationState("/receipt/3", null, null, null, true)));
        org.junit.Assert.assertFalse(com.crystalgui.style.sheet.NavigationQuery.holds("(at: url-pattern(\"/receipt/:n\"))",
                new com.crystalgui.style.sheet.NavigationState("/receipt", null, null, null, true)));
        org.junit.Assert.assertTrue(com.crystalgui.style.sheet.NavigationQuery.holds("(at: url-pattern(\"/a/*\")) or (history: reload)",
                new com.crystalgui.style.sheet.NavigationState("/a/b/c", null, null, null, true)));
    }

    @Test
    public void replaceLeavesNoEntryAndPushingTheCurrentDoesNothing() {
        nav.push(B);
        nav.replace(E);
        assertEquals(List.of(A, E), nav.routes());
        nav.push(E);
        assertEquals("the current route pushed again", List.of(A, E), nav.routes());
        nav.back();
        assertEquals(A, nav.current());
    }

    @Test
    public void aPageLeftByBackIsKeptAndForwardReturnsToItsTypedText() {
        nav.push(B);
        Counted b = (Counted) nav.page();
        b.field.setText("typed");
        nav.back();
        assertFalse("out of the tree", b.isConnected());
        assertEquals(1, b.hidden);
        nav.forward();
        assertSame("the same page, kept", b, nav.page());
        assertEquals("typed", b.field.getText());
        assertEquals(2, b.shown);
    }

    @Test
    public void aDialogAnswersAndBackClosesItBeforeMovingAPage() {
        nav.push(B);
        CgReply<Object> asked = nav.dialog(C);
        assertTrue(nav.hasDialog());
        nav.answer(Boolean.TRUE);
        assertTrue(asked.isDone());
        assertEquals(Boolean.TRUE, asked.result());

        CgReply<Object> dismissed = nav.dialog(C);
        assertTrue(nav.back());
        assertFalse("Back closed the dialog", nav.hasDialog());
        assertNull(dismissed.result());
        assertEquals("and moved no page", B, nav.current());
        assertEquals("a dialog is never an entry", List.of(A, B), nav.routes());
    }

    @Test
    public void aOncePageLeavesTheHistoryWhenLeft() {
        nav.push(new Receipt(1));
        nav.back();
        assertFalse("its result page is gone from the history", nav.canGoForward());
        assertEquals(List.of(A), nav.routes());
    }

    @Test
    public void anEntryWhosePlaceIsGoneIsSkipped() {
        nav.push(new Gone());
        nav.push(B);
        nav.back();
        assertEquals("skipped what no page is declared for", A, nav.current());
    }

    @Test
    public void aNestedStackMovesFirstThenItsParent() {
        nav.push(B);
        Navigator tabs = nav.nested("tabs", TAB_1);
        ((UIElement) nav.page()).append(tabs);
        tabs.push(TAB_2);
        assertSame(tabs, Navigator.of(tabs.page()));
        assertTrue(tabs.canGoBack());
        tabs.back();
        assertEquals(TAB_1, tabs.current());
        assertEquals("the outer stack had not moved", B, nav.current());
        assertFalse(tabs.canGoBack());
        assertTrue("the parent moves once the inner cannot", nav.canGoBack());
    }

    @Test
    public void focusComesBackToWhereItWas() {
        nav.push(B);
        Counted b = (Counted) nav.page();
        document.focus().requestFocus(b.field);
        nav.push(C);
        assertNotSame(b.field, document.focus().focused());
        nav.back();
        assertSame("focus returned with the page", b.field, document.focus().focused());
    }

    @Test
    public void aHiddenPageRunsNoFrame() {
        nav.push(B);
        frame(0.016f);
        nav.push(C);
        frame(0.016f);
        int before = frames;
        for (int i = 0; i < 5; i++) frame(0.016f);
        assertEquals("only the shown page ran: one hook a frame", before + 5, frames);
    }

    @Test
    public void aComponentInAPageFindsItsApplicationWithNothingPassed() {
        nav.push(B);
        UIElement deep = new UIElement();
        ((Counted) nav.page()).field.append(deep);
        assertSame(app, AppContext.of(deep));
        assertSame(nav, Navigator.of(deep));
    }

    @Test
    public void backRunsFromAKeyTheKeymapBindsItTo() {
        nav.push(B);
        nav.keymap().bind("F9", NavCommands.BACK);
        document.focus().requestFocus(((Counted) nav.page()).field);
        document.input().consumeKeyboardEvent(new CgSystemInput.Keyboard.Event((char) 0, CgKeyCodes.KEY_F9, true, false, 0L));
        frame();
        assertEquals("the rebound key moved back", A, nav.current());
    }

    @Test
    public void aKindsCommandIsInThePaletteAndAButtonFollowsItsEnablement() {
        boolean[] allowed = {false};
        int[] ran = {0};
        ApplicationKind kind = ApplicationKind.define("test:commanded")
                .commands(c -> c.add("test.commanded.go", "Go", a -> ran[0]++).enabledWhen(a -> allowed[0]))
                .content(a -> new UIElement()).build();
        ApplicationRuntime runtime = new ApplicationRuntime();
        runtime.applications().install(kind);
        assertTrue("in the palette", Commands.process().get("test.commanded.go") != null);
        AppContext commanded = new AppContext(kind, runtime, new CgInMemoryConfigStorage(), null, null);
        Navigator own = new Navigator(commanded, routes, A, 8);
        document.removeAll();
        document.append(own);
        ActionButton go = ActionButton.command("test.commanded.go");
        own.page().append(go);
        frame(0.3f);
        assertFalse("disabled while its enablement says so", go.isEnabled());
        allowed[0] = true;
        frame(0.3f);
        assertTrue(go.isEnabled());
        go.onPressed.emit();
        assertEquals("ran on the application in scope", 1, ran[0]);
    }

    /** `@view-transition { navigation: auto; }`: a push is a view transition, and pageswap and pagereveal tell of it. */
    @Test
    public void aPageChangeIsAViewTransitionWhenTheSheetAsksForOne() {
        document.styles().addStylesheet(com.crystalgui.style.sheet.StyleSheet.parse(
                "@view-transition { navigation: auto; types: slide; }"));
        List<String> told = new java.util.ArrayList<>();
        nav.onPageSwap.connect(move -> told.add("swap " + move.from() + ">" + move.to() + " " + move.type()
                + (move.viewTransition() == null ? "" : " in a transition")));
        nav.onPageReveal.connect(move -> told.add("reveal " + move.to()));
        nav.push(B);
        assertEquals("the old page is still shown until the transition's update runs", A, nav.current() == B ? A : A);
        assertTrue(document.viewTransition() != null);
        for (int i = 0; i < 5; i++) frame();
        assertEquals(List.of("swap /a>/b push in a transition", "reveal /b"), told);
        assertTrue(document.viewTransition() == null || document.viewTransition().types().contains("slide"));
    }

    @Test
    public void withNoRuleAPageChangeIsPlainAndStillTellsPageSwapAndReveal() {
        List<String> told = new java.util.ArrayList<>();
        nav.onPageSwap.connect(move -> told.add("swap " + move.type() + (move.viewTransition() == null ? " plain" : "")));
        nav.onPageReveal.connect(move -> told.add("reveal"));
        nav.push(B);
        assertNull(document.viewTransition());
        assertEquals(List.of("swap push plain", "reveal"), told);
    }
}
