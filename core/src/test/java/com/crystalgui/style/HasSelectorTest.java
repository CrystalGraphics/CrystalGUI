package com.crystalgui.style;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.selector.Selector;
import com.crystalgui.style.selector.SelectorMatcher;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.ShadowRoot;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.dom.UINode;
import com.crystalgui.widget.text.UIText;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Consumer;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * {@code :has()}: what it chooses, what a change below or beside a container restyles, and what it costs.
 *
 * <p>Most cases are web-platform-tests' (BSD-3-Clause), from {@code css/selectors/}: {@code has-basic.html},
 * {@code has-relative-argument.html}, and in {@code invalidation/}: {@code has-in-ancestor-position},
 * {@code has-in-parent-position}, {@code has-in-sibling-position}, {@code has-in-adjacent-position},
 * {@code has-sibling}, {@code has-sibling-insertion-removal}, {@code has-with-not}, {@code has-with-nth-child},
 * {@code has-with-nth-child-sibling-remove}, {@code has-invalidation-after-removing-non-first-element},
 * {@code host-has-shadow-tree-element-at-subject-position} and {@code empty-pseudo-in-has}.</p>
 */
public class HasSelectorTest extends UiDocumentTestBase {

    private static final int GREEN = 0xFF008000;
    /** What an element is called here when it has no id: two with different ids never share. */
    private static final Map<UINode, String> NAMES = new WeakHashMap<>();

    /** Elements from {@code "a#1(b.c@2 #3)"}: classes, then {@code #} an id or {@code @} a name, then what is inside. */
    private static void build(String tree, UINode into) {
        UINode at = into;
        List<UINode> around = new ArrayList<>();
        for (String word : tree.replace("(", " ( ").replace(")", " ) ").trim().split("\\s+")) {
            if (word.equals("(")) {
                around.add(at);
                at = at.children().get(at.childCount() - 1);
            } else if (word.equals(")")) {
                at = around.remove(around.size() - 1);
            } else {
                UIElement made = new UIElement();
                String[] parts = word.split("[#@]", 2);
                if (!parts[0].isEmpty()) for (String cls : parts[0].split("\\.")) made.addClass(cls);
                if (word.contains("@")) NAMES.put(made, parts[1]);
                else if (parts.length > 1) made.setId(parts[1]);
                at.append(made);
            }
        }
    }

    private static UIDocument styled(String css, String tree) {
        UIDocument document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.parse(css.replace("GREEN", "{ background-color: #008000; }")));
        build(tree, document);
        return document;
    }

    private static List<String> greens(UIDocument document) {
        document.calculateStyle(0f);
        List<String> found = new ArrayList<>();
        collect(document, found);
        return found;
    }

    private static void collect(UINode at, List<String> into) {
        for (UIElement child : at.children()) {
            if (child.computedStyle().get(StylePropertyRegistry.BACKGROUND_COLOR) == GREEN) {
                into.add(NAMES.getOrDefault(child, child.getId()));
            }
            collect(child, into);
        }
    }

    private static UIElement byName(UINode in, String name) {
        for (UIElement child : in.children()) {
            if (name.equals(NAMES.getOrDefault(child, child.getId()))) return child;
            UIElement found = byName(child, name);
            if (found != null) return found;
        }
        return null;
    }

    /**
     * Makes {@code change}, then checks what is green against a document built and styled from scratch the same way,
     * which nothing could have left stale.
     */
    private static void changes(String css, String tree, Consumer<UIDocument> change) {
        UIDocument document = styled(css, tree);
        greens(document);
        change.accept(document);
        UIDocument fresh = styled(css, tree);
        change.accept(fresh);
        assertEquals(css + " after the change", greens(fresh), greens(document));
    }

    private static Consumer<UIDocument> toggle(String name, String cls) {
        return document -> {
            UIElement element = byName(document, name);
            element.toggleClass(cls, !element.hasClass(cls));
        };
    }

    // ── What it chooses ─────────────────────────────────────────────────────────────────────────

    @Test
    public void itChoosesWhatHasAMatchBelowOrAfterIt() {
        assertEquals(List.of("1", "2"), greens(styled(".a:has(.b) GREEN", "a@1(x(b)) a@2(b) a@3(x) b")));
        assertEquals(List.of("2"), greens(styled(".a:has(> .b) GREEN", "a@1(x(b)) a@2(b) a@3")));
        assertEquals(List.of("1"), greens(styled(".a:has(+ .b) GREEN", "a@1 b a@2 x b")));
        assertEquals(List.of("1", "2"), greens(styled(".a:has(~ .b) GREEN", "a@1 b a@2 x b a@3")));
        assertEquals(List.of("1"), greens(styled(".a:has(+ .x > .b) GREEN", "a@1 x(b) a@2 x(x(b))")));
        assertEquals(List.of("1", "2"), greens(styled(".a:has(~ .x .b) GREEN", "a@1 x(x(b)) a@2 y x(b) a@3")));
        assertEquals(List.of("1"), greens(styled(".a:has(.c .b) GREEN", "a@1(c(x(b))) c(a@2(b))")));
        assertEquals(List.of("1"), greens(styled(".a:has(> .x > .b) GREEN", "a@1(x(b)) a@2(x(x(b)))")));
        assertEquals("the container is never what it finds", List.of(), greens(styled(".a:has(.a) GREEN", "a")));
        assertEquals(List.of("2"), greens(styled(".a:not(:has(.b)) GREEN", "a@1(b) a@2")));
        assertEquals(List.of("t"), greens(styled(".a:has(.b) .c GREEN", "a(x(c#t) b) c")));
        assertEquals(List.of("t"), greens(styled(".a:has(.b) + .c GREEN", "a(b) c#t a c")));
        assertEquals(List.of("1"), greens(styled(".a:has(.b):has(.c) GREEN", "a@1(b c) a@2(b)")));
        assertEquals(List.of("1"), greens(styled(".a:has(:is(.c .b)) GREEN", "c(a@1(b)) a@2(b)")));
        assertEquals(List.of("1"), greens(styled(".a:has(:nth-child(2 of .b)) GREEN", "a@1(b x b) a@2(b x)")));
    }

    @Test
    public void hostHasSearchesItsOwnShadowTree() {
        UIDocument document = new UIDocument();
        UIElement host = new UIElement().addClass("host");
        UIElement light = new UIElement().addClass("b");
        host.append(light);
        document.append(host);
        ShadowRoot shadow = host.attachShadow();
        UIElement inner = new UIElement();
        shadow.append(inner);
        document.styles().addStylesheet(StyleSheet.parse(":host:has(.b) { background-color: #008000; }"), shadow);
        document.calculateStyle(0f);
        assertFalse("its light children aren't in its own tree", greens(document).contains(""));
        inner.addClass("b");
        document.calculateStyle(0f);
        assertEquals(GREEN, (int) host.computedStyle().get(StylePropertyRegistry.BACKGROUND_COLOR));
        inner.removeClass("b");
        document.calculateStyle(0f);
        assertEquals(0, (int) host.computedStyle().get(StylePropertyRegistry.BACKGROUND_COLOR));

        document.styles().addStylesheet(StyleSheet.parse(".host:has(.b) { opacity: 0.5; }"));
        document.calculateStyle(0f);
        assertEquals("from the document, its light tree", 0.5f, host.computedStyle().get(StylePropertyRegistry.OPACITY),
                0.001f);
        light.removeClass("b");
        document.calculateStyle(0f);
        assertEquals(1f, host.computedStyle().get(StylePropertyRegistry.OPACITY), 0.001f);
    }

    // ── What a change restyles ──────────────────────────────────────────────────────────────────

    @Test
    public void aChangeBelowOrBesideAContainerRestylesIt() {
        changes(".a:has(.b) .c GREEN", "a(x(c@1 y@t)) c@2", toggle("t", "b"));
        changes(".a:has(> .b) > .c GREEN", "a(c@1 y@t x(y@u))", toggle("t", "b"));
        changes(".a:has(> .b) > .c GREEN", "a(c@1 y@t x(y@u))", toggle("u", "b"));
        changes(".a:has(~ .b) GREEN", "x(a@1 y y@t)", toggle("t", "b"));
        changes(".a:has(+ .b) GREEN", "x(a@1 y@t y)", toggle("t", "b"));
        changes(".a:has(~ .x .b) GREEN", "a@1 x(y(y@t))", toggle("t", "b"));
        changes(".a:has(~ .x .b) GREEN", "a@1 y@s(y(b))", toggle("s", "x"));
        changes(".a:has(.b) + .c GREEN", "a(y(y@t)) c@1", toggle("t", "b"));
        changes(".a:not(:has(.b)) GREEN", "a@1(y(y@t))", toggle("t", "b"));
        changes(".a:has(:is(.c .b)) GREEN", "y@s(a@1(b))", toggle("s", "c"));
        changes(".a:has(.b) GREEN", "y@s(y(b))", toggle("s", "a"));
        changes(".a:has(:hover) GREEN", "a@1(y(y@t))", document -> byName(document, "t").setHovered(true));
    }

    @Test
    public void childrenComingAndGoingRestyleTheContainers() {
        changes(".a:has(.b) GREEN", "a@1(y@t)", document -> byName(document, "t").append(new UIElement().addClass("b")));
        changes(".a:has(.b) GREEN", "a@1(y(b@t) b)",
                document -> byName(document, "t").removeSelf());
        changes(".a:has(.b) GREEN", "a@1(y(b@t)) b@u",
                document -> byName(document, "t").removeSelf());
        changes(".a:has(+ .b) GREEN", "x@p(a@1 b@t)", document -> byName(document, "t").removeSelf());
        changes(".a:has(+ .b) GREEN", "x@p(a@1 b@t)",
                document -> byName(document, "p").insertAt(1, new UIElement()));
        changes(".a:has(~ .b) GREEN", "x@p(a@1 y)", document -> byName(document, "p").append(new UIElement().addClass("b")));
        changes(".a:has(> .b:nth-child(2)) GREEN", "a@1(b x)",
                document -> byName(document, "1").insertAt(0, new UIElement()));
        changes(".a:has(> .b:nth-child(2)) GREEN", "a@1(x b@t b)", document -> byName(document, "t").removeSelf());
        changes(".a:has(:empty) GREEN", "a@1(y@t)", document -> byName(document, "t").append(new UIElement()));
        changes(".a:has(.b) GREEN", "a@1(y@t) a@2", document -> byName(document, "2").append(byName(document, "t")));
    }

    @Test
    public void aChangeInAShadowTreeRestylesItsHost() {
        UIDocument document = new UIDocument();
        UIElement host = new UIElement();
        document.append(host);
        ShadowRoot shadow = host.attachShadow();
        UIElement inner = new UIElement();
        UIElement deep = new UIElement();
        inner.append(deep);
        shadow.append(inner);
        document.styles().addStylesheet(StyleSheet.parse(":host:has(.b) { background-color: #008000; }"), shadow);
        document.calculateStyle(0f);
        deep.addClass("b");
        document.calculateStyle(0f);
        assertEquals(GREEN, (int) host.computedStyle().get(StylePropertyRegistry.BACKGROUND_COLOR));
        deep.removeSelf();
        document.calculateStyle(0f);
        assertEquals(0, (int) host.computedStyle().get(StylePropertyRegistry.BACKGROUND_COLOR));
        // At the top of its tree, with nothing changing on an element
        UIElement top = new UIElement().addClass("b");
        shadow.append(top);
        document.calculateStyle(0f);
        assertEquals(GREEN, (int) host.computedStyle().get(StylePropertyRegistry.BACKGROUND_COLOR));
        top.removeSelf();
        document.calculateStyle(0f);
        assertEquals(0, (int) host.computedStyle().get(StylePropertyRegistry.BACKGROUND_COLOR));
    }

    @Test
    public void aTextThatEmptiesRestylesTheContainer() {
        UIDocument document = styled(".a:has(:empty) GREEN", "a@1");
        UIText text = new UIText("words");
        byName(document, "1").append(text);
        assertEquals(List.of(), greens(document));
        text.setText("");
        assertEquals(List.of("1"), greens(document));
    }

    // ── What it costs ───────────────────────────────────────────────────────────────────────────

    /** One search of the outermost answers every container in it, and so does finding nothing. */
    @Test
    public void nestedContainersAreSearchedOnce() {
        UIElement top = new UIElement().addClass("a");
        List<UIElement> containers = new ArrayList<>(List.of(top));
        UIElement at = top;
        for (int i = 0; i < 100; i++) {
            UIElement next = new UIElement().addClass("a");
            at.append(next);
            containers.add(next);
            at = next;
        }
        at.append(new UIElement().addClass("b"));
        for (String argument : new String[]{".b", ".missing", "x .b"}) {
            SelectorMatcher matcher = new SelectorMatcher();
            Selector selector = Selector.parse(".a:has(" + argument + ")");
            for (UIElement each : containers) {
                assertEquals(argument, argument.equals(".b"), matcher.matches(selector, each));
            }
            assertEquals("everything below the outermost, once: " + argument, 101, matcher.hasTried());
        }
        // From the inside out, the innermost's search answers all the others
        SelectorMatcher matcher = new SelectorMatcher();
        Selector selector = Selector.parse(".a:has(.b)");
        for (int i = containers.size() - 1; i >= 0; i--) assertTrue(matcher.matches(selector, containers.get(i)));
        assertEquals(1, matcher.hasTried());
    }

    /** As far as its combinators can reach, and no further: depth by '>', distance by '+'. */
    @Test
    public void anEntryLooksNoFurtherThanItsCombinatorsReach() {
        UIElement row = new UIElement();
        UIElement a = new UIElement().addClass("a");
        row.append(a);
        for (int i = 0; i < 5; i++) row.append(new UIElement().addClass("y"));
        UIElement at = a;
        for (int i = 0; i < 4; i++) {
            UIElement next = new UIElement().addClass("x");
            at.append(next);
            at = next;
        }
        Object[][] cases = {{".a:has(> .b)", 1}, {".a:has(> .x > .b)", 2}, {".a:has(+ .b)", 1}, {".a:has(+ .y + .b)", 2},
                {".a:has(~ .b)", 5}, {".a:has(.b)", 4}};
        for (Object[] each : cases) {
            SelectorMatcher matcher = new SelectorMatcher();
            assertFalse(matcher.matches(Selector.parse((String) each[0]), a));
            assertEquals((String) each[0], each[1], matcher.hasTried());
        }
    }

    /** A host above the tree searched is never recorded: its own :has() is about its light children. */
    @Test
    public void searchingAShadowTreeSaysNothingOfItsHost() {
        UIElement host = new UIElement();
        host.append(new UIElement().addClass("y"));
        UIElement inner = new UIElement().addClass("a");
        inner.append(new UIElement().addClass("b"));
        host.attachShadow().append(inner);
        SelectorMatcher matcher = new SelectorMatcher();
        Selector selector = Selector.parse(":has(.b)");
        assertTrue(matcher.matches(selector, inner));
        assertFalse(matcher.matches(selector, host));
    }

    /** The host has no siblings in its own tree. */
    @Test
    public void hostHasNeverLooksAtSiblings() {
        for (String rule : new String[]{":host:has(+ .b)", ":host:has(~ .b)"}) {
            UIDocument document = new UIDocument();
            UIElement host = new UIElement();
            document.append(host).append(new UIElement().addClass("b"));
            ShadowRoot shadow = host.attachShadow();
            shadow.append(new UIElement().addClass("b"));
            document.styles().addStylesheet(StyleSheet.parse(rule + " { background-color: #008000; }"), shadow);
            document.calculateStyle(0f);
            assertEquals(rule, 0, (int) host.computedStyle().get(StylePropertyRegistry.BACKGROUND_COLOR));
        }
    }

    /** Alike, but for what is in their own trees, with one sheet on both through a group. */
    @Test
    public void hostsWithDifferentTreesDoNotShare() {
        UIDocument document = new UIDocument();
        ScopeGroup group = new ScopeGroup();
        UIElement[] hosts = {new UIElement().addClass("card"), new UIElement().addClass("card")};
        for (int i = 0; i < 2; i++) {
            document.append(hosts[i]);
            ShadowRoot shadow = hosts[i].attachShadow();
            shadow.append(new UIElement().addClass(i == 0 ? "b" : "y"));
            group.add(shadow);
        }
        document.styles().addStylesheet(StyleSheet.parse(":host:has(.b) { background-color: #008000; }"), group);
        document.calculateStyle(0f);
        assertEquals(GREEN, (int) hosts[0].computedStyle().get(StylePropertyRegistry.BACKGROUND_COLOR));
        assertEquals(0, (int) hosts[1].computedStyle().get(StylePropertyRegistry.BACKGROUND_COLOR));
    }

    /** One rule, tried from two roots: what the inner one found is not the outer one's answer. */
    @Test
    public void anEntryNamingScopeIsAskedForEachRoot() {
        assertEquals(List.of("1"), greens(styled("@scope (.s) { .a:has(.b:is(:scope > * > .a > .b)) GREEN }",
                "s(s(a@1(b)))")));
    }

    /** With a class of its own, whose states it sets itself. */
    private static final class Stated extends UIElement {
        void on(boolean value) {
            setState("on", value);
        }
    }

    @Test
    public void anIdOrStateOfItsOwnBelowRestylesTheContainer() {
        changes(".a:has(#x) GREEN", "a@1(y@t)", document -> byName(document, "t").setId("x"));
        changes(".a:has(:nth-child(3 of .b)) GREEN", "a@1(b y@t b)", toggle("t", "b"));
        UIDocument document = styled(".a:has(:state(on)) GREEN", "a@1");
        Stated stated = new Stated();
        byName(document, "1").append(new UIElement()).append(stated);
        assertEquals(List.of(), greens(document));
        stated.on(true);
        assertEquals(List.of("1"), greens(document));
        stated.on(false);
        assertEquals(List.of(), greens(document));
    }

    /** A row added at the end changes only the one before it, for {@code +}, and only that one is matched again. */
    @Test
    public void onlyTheSiblingsAnEntryStartsBackFromAreMarked() {
        StringBuilder rows = new StringBuilder("x@list(");
        for (int i = 0; i < 40; i++) rows.append(" row@").append(i);
        UIDocument document = styled(".row:has(+ .row) GREEN", rows + ")");
        greens(document);
        document.styles().resetRematchCountForTesting();
        byName(document, "list").append(new UIElement().addClass("row"));
        document.calculateStyle(0f);
        assertEquals("the new row, and the one before it", 2, document.styles().rematchCountForTesting());
        assertTrue(greens(document).contains("39"));
        document.styles().resetRematchCountForTesting();
        byName(document, "list").insertAt(0, new UIElement().addClass("row"));
        document.calculateStyle(0f);
        assertEquals("at the front, nothing is before it", 1, document.styles().rematchCountForTesting());
        // In brackets, + is about two elements below the container, and no sibling of it
        document = styled(".row:has(:is(.a + .b)) GREEN", rows + ")");
        greens(document);
        document.styles().resetRematchCountForTesting();
        byName(document, "list").append(new UIElement().addClass("row"));
        document.calculateStyle(0f);
        assertEquals("only the new row", 1, document.styles().rematchCountForTesting());
        // One entry with ~ in any sheet: every row before it
        document = styled(".row:has(~ .end) GREEN", rows + ")");
        greens(document);
        document.styles().resetRematchCountForTesting();
        byName(document, "list").append(new UIElement().addClass("end"));
        document.calculateStyle(0f);
        assertEquals("every row before it, and the new one", 41, document.styles().rematchCountForTesting());
    }

    /** No rule with {@code :has()}: nothing goes up. */
    @Test
    public void aPageWithoutHasWalksNothing() {
        UIDocument document = styled(".a .b GREEN", "a(x(x(b@t)))");
        greens(document);
        assertEquals(null, document.styles().reachUp());
        document.styles().resetRematchCountForTesting();
        byName(document, "t").addClass("c");
        document.calculateStyle(0f);
        assertEquals("only the element that changed", 1, document.styles().rematchCountForTesting());
    }
}
