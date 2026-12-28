package com.crystalgui.style;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.ShadowRoot;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.dom.UISlot;
import com.crystalgui.widget.control.Button;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

/**
 * {@code :host}, {@code ::slotted()}, and which tree's rule wins.
 *
 * <p>Many cases are web-platform-tests' (BSD-3-Clause), from {@code css/css-shadow/}:
 * {@code shadow-cascade-order-001.html}, {@code css-scoping-shadow-slotted-nested.html},
 * {@code css-scoping-shadow-host-functional-rule.html}, {@code host-specificity-002.html},
 * {@code slotted-specificity-002.html}, {@code host-is-featureless.html}, {@code host-not-001.html},
 * {@code host-descendant-003.html}, {@code host-is-001.html} to {@code host-is-005.html} and
 * {@code host-multiple-002.html} to {@code host-multiple-005.html}.</p>
 */
public class ShadowCascadeTest extends UiDocumentTestBase {

    private static final int GREEN = 0xFF008000;
    private static final int RED = 0xFFFF0000;

    private final UIDocument page = new UIDocument();

    private static String rules(String css) {
        return css.replace("GREEN", "{ background-color: #008000; }").replace("RED", "{ background-color: #ff0000; }");
    }

    private static int colour(UIElement element) {
        return element.computedStyle().get(StylePropertyRegistry.BACKGROUND_COLOR);
    }

    /** As a browser's own sheet does: a built-in widget's rules reach it in any shadow tree, on the web's values. */
    @Test
    public void builtInRulesReachAWidgetInAShadowTreeOnTheWebsValues() {
        page.styles().addStylesheet(StyleSheet.DEFAULT);
        UIElement today = new UIElement(), web = new UIElement();
        web.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        Button unreached = new Button("a"), reached = new Button("b");
        today.attachShadow().append(unreached);
        web.attachShadow().append(reached);
        page.append(today);
        page.append(web);

        page.calculateStyle(0f);
        assertEquals("today's look is as it was", 0, colour(unreached) >>> 24);
        assertNotEquals("the built-in button rules reach it", 0, colour(reached) >>> 24);
        web.set(Attribute.CSS_DEFAULTS, CssDefaults.TODAY);
        assertColour("and stop when its values change", colour(unreached), reached);
    }

    private void assertColour(String why, int expected, UIElement element) {
        page.calculateStyle(0f);
        assertEquals(why, expected, colour(element));
    }

    private UIElement host(String... classes) {
        UIElement host = new UIElement();
        for (String each : classes) host.addClass(each);
        page.append(host);
        return host;
    }

    // ── Which tree wins ─────────────────────────────────────────────────────────────────────────

    /** A list with an item in its slot, where the item is a host too. In the same order as the file. */
    @Test
    public void theOuterTreeWinsUnlessTheyAreImportant() {
        String green = "{ background-color: #008000 }";
        String red = "{ background-color: #ff0000 }";
        String important = " !important }";
        String[][] cases = {
                {"A1", ".item" + green, "::slotted(.item)" + red, "", ""},
                {"A2", ".item" + green, "", ":host" + red, ""},
                {"A3", ".item" + red, "", "", "green"},
                {"A4", "", "::slotted(.item)" + green, ":host" + red, ""},
                {"A5", "", "::slotted(.item)" + red, "", "green"},
                {"A6", "", "", ":host" + red, "green"},
                {"B1", ".item" + green.replace(" }", important), "::slotted(.item)" + red, "", ""},
                {"B2", ".item" + green.replace(" }", important), "", ":host" + red, ""},
                {"B3", ".item" + red, "", "", "green!"},
                {"B4", "", "::slotted(.item)" + green.replace(" }", important), ":host" + red, ""},
                {"B5", "", "::slotted(.item)" + red, "", "green!"},
                {"B6", "", "", ":host" + red, "green!"},
                {"C1", ".item" + red, "::slotted(.item)" + green.replace(" }", important), "", ""},
                {"C2", ".item" + red, "", ":host" + green.replace(" }", important), ""},
                {"C3", ".item" + green.replace(" }", important), "", "", "red"},
                {"C4", "", "::slotted(.item)" + red, ":host" + green.replace(" }", important), ""},
                {"C5", "", "::slotted(.item)" + green.replace(" }", important), "", "red"},
                {"C6", "", "", ":host" + green.replace(" }", important), "red"},
                {"D1", ".item" + red.replace(" }", important), "::slotted(.item)" + green.replace(" }", important), "", ""},
                {"D2", ".item" + red.replace(" }", important), "", ":host" + green.replace(" }", important), ""},
                // D3 is an app's rule against what Java sets, both important and in one tree: specificity decides here
                {"D4", "", "::slotted(.item)" + red.replace(" }", important), ":host" + green.replace(" }", important), ""},
                {"D5", "", "::slotted(.item)" + green.replace(" }", important), "", "red!"},
                {"D6", "", "", ":host" + green.replace(" }", important), "red!"},
                {"E1", ".item" + red, "::slotted(.item)" + red, ":host" + red, "green"},
                {"E2", ".item" + red.replace(" }", important), "::slotted(.item)" + red.replace(" }", important),
                        ":host" + green.replace(" }", important), "red!"},
        };
        for (String[] each : cases) {
            UIDocument document = new UIDocument();
            UIElement list = new UIElement();
            UIElement item = new UIElement().addClass("item");
            ShadowRoot listTree = list.attachShadow();
            listTree.append(new UISlot());
            ShadowRoot itemTree = item.attachShadow();
            itemTree.append(new UISlot());
            list.append(item);
            document.append(list);
            // Backwards, so that the order they are added in would give the wrong answer
            document.styles().addStylesheet(StyleSheet.parse(each[3]), itemTree);
            document.styles().addStylesheet(StyleSheet.parse(each[2]), listTree);
            document.styles().addStylesheet(StyleSheet.parse(each[1]));
            if (!each[4].isEmpty()) {
                int value = each[4].startsWith("green") ? GREEN : RED;
                StyleOrigin origin = each[4].endsWith("!") ? StyleOrigin.IMPORTANT : StyleOrigin.INLINE;
                StyleGroup.pipeline(origin, item.getStyle().getGeneralGroup(), s -> s.backgroundColor(value));
            }
            document.calculateStyle(0f);
            assertEquals(each[0], GREEN, colour(item));
        }
    }

    /** The app's rule wins whatever the specificity, and the template's when both are important. */
    @Test
    public void theTreeIsComparedBeforeSpecificity() {
        UIElement host = host("card");
        ShadowRoot shadow = host.attachShadow();
        UIElement part = new UIElement().addClass("title").setId("title");
        part.set(Attribute.PART, "title");
        shadow.append(part);
        page.styles().addStylesheet(StyleSheet.parse(rules("::part(title) GREEN")));
        page.styles().addStylesheet(StyleSheet.parse(rules("#title.title RED")), shadow);
        assertColour("the app's", GREEN, part);

        page.styles().addStylesheet(StyleSheet.parse("#title.title { background-color: #0000ff !important; }"
                + " .title { opacity: 0.5 !important; }"), shadow);
        page.styles().addStylesheet(StyleSheet.parse("element.card::part(title) { opacity: 0.25 !important; }"));
        page.calculateStyle(0f);
        assertEquals(0.5f, part.computedStyle().get(StylePropertyRegistry.OPACITY), 0.001f);
    }

    /** What a widget sets as IMPORTANT is in its own tree, so an app's {@code ::part()} cannot beat it. */
    @Test
    public void whatJavaSetsIsInTheElementsOwnTree() {
        Button button = new Button("Accept");
        page.append(button);
        UIElement label = button.composedSubtree().iterator().next();
        for (UIElement each : button.composedSubtree()) if ("label".equals(each.partName())) label = each;
        UIElement target = label;
        StyleGroup.importantPipeline(target.getStyle().getGeneralGroup(), s -> s.backgroundColor(GREEN));
        page.styles().addStylesheet(StyleSheet.parse("button::part(label) { background-color: #ff0000 !important; }"));
        assertColour("the widget's", GREEN, target);
    }

    @Test
    public void variablesAndHighlightsFollowTheTreeToo() {
        UIElement host = host("card");
        ShadowRoot shadow = host.attachShadow();
        shadow.append(new UIElement());
        page.styles().addStylesheet(StyleSheet.parse("element { --made: #008000; background-color: var(--made); }"));
        page.styles().addStylesheet(StyleSheet.parse(":host(.card) { --made: #ff0000; }"), shadow);
        assertColour("the outer one", GREEN, host);
    }

    // ── :host ───────────────────────────────────────────────────────────────────────────────────

    @Test
    public void onlyHostChoosesTheHost() {
        String[] green = {":host", ":host(.card)", ":host(element.card)", ":is(.x, :host)", ":is(:host, .x)", ":where(:host)",
                ":is(:host):host", ":host:is(:host)", ":host:not(:host(.open))", ":is(:host(.x), :host(.card))",
                ":host(:not(.open))", ":host(:first-child)", ":host(.page .card)", "element, :host"};
        String[] not = {"element", "*", ".card", ":not(.x)", "element:host", ":not(element):host", ":host:not(element)",
                ":host:is(element)", ":is(element):host", ":host:not(:hover)", ":host.card", ":host(.open)", ":host(.inner)",
                ":host:not(:host(.card))", ":host:not(:host)", ":host:first-child", ".page :host", ":host :host",
                ":host + :host", ":not(:host)", ":is(:host.card, :host(.x))", ":is(:host:hover, :host(.x))"};
        for (String each : green) {
            if (each.equals(":host(.page .card)")) continue;        // not a compound: it can't be read
            assertEquals(each, GREEN, hostColour(each));
        }
        for (String each : not) assertNotEquals(each, GREEN, hostColour(each));
        assertNotEquals("no combinator goes in its brackets", GREEN, hostColour(":host(.page .card)"));
    }

    private static int hostColour(String selector) {
        UIDocument document = new UIDocument();
        UIElement around = new UIElement().addClass("page");
        UIElement host = new UIElement().addClass("card");
        around.append(host);
        document.append(around);
        ShadowRoot shadow = host.attachShadow();
        shadow.append(new UIElement().addClass("inner"));
        document.styles().addStylesheet(StyleSheet.parse(rules(selector + " GREEN")), shadow);
        document.calculateStyle(0f);
        return colour(host);
    }

    /** The host is above what is at the top of its tree, and nothing is above the host. */
    @Test
    public void hostIsAboveItsTree() {
        UIElement host = host("card");
        ShadowRoot shadow = host.attachShadow();
        UIElement top = new UIElement().addClass("top");
        UIElement deep = new UIElement().addClass("deep");
        top.append(deep);
        shadow.append(top);
        String[] green = {":host > .top", ":host .top", ":host(.card) > .top", ":host > *", ":host > :not(.x)",
                ":is(:host) > .top", ":is(:host(.x), :host) .top", ":host > :first-child"};
        String[] not = {".card > .top", ".card .top", "* > .top", ":host(.x) > .top", ":is(:host(.x), .card) .top",
                "* :host > .top", ":host > .deep > .top", ":host.card .top", ":host + .top", ":root .top"};
        for (String each : green) assertEquals(each, GREEN, with(shadow, each, top));
        for (String each : not) assertNotEquals(each, GREEN, with(shadow, each, top));
        assertEquals(GREEN, with(shadow, ":host .deep", deep));
        assertNotEquals(GREEN, with(shadow, ":host > .deep", deep));
        assertNotEquals("in a sheet that is not on a shadow tree", GREEN, with(null, ":host", host));
        assertNotEquals(GREEN, with(null, ":host > .card", host));
    }

    private int with(ShadowRoot on, String selector, UIElement element) {
        StyleSheet sheet = StyleSheet.parse(rules(selector + " GREEN"));
        page.styles().addStylesheet(sheet, on);
        page.calculateStyle(0f);
        int colour = colour(element);
        page.styles().removeStylesheet(sheet);
        return colour;
    }

    @Test
    public void hostCountsAsAClassAndWhatIsInItsBrackets() {
        UIElement host = host("card");
        ShadowRoot shadow = host.attachShadow();
        UIElement foo = new UIElement().addClass("foo");
        UIElement inner = new UIElement().addClass("s");
        foo.append(inner);
        shadow.append(foo);
        page.styles().addStylesheet(StyleSheet.parse(rules(".foo .s RED :host .s GREEN")), shadow);
        assertColour("the same, so the later one", GREEN, inner);
        page.styles().addStylesheet(StyleSheet.parse(rules(":host(.card) .s RED :host .s GREEN")), shadow);
        assertColour("one more", RED, inner);
    }

    @Test
    public void aHostsOwnSheetCanStyleItsParts() {
        UIElement host = host("card");
        ShadowRoot shadow = host.attachShadow();
        UIElement part = new UIElement().set(Attribute.PART, "title");
        shadow.append(part);
        page.styles().addStylesheet(StyleSheet.parse(rules(":host::part(title) GREEN :host(.x)::part(title) RED")), shadow);
        assertColour("", GREEN, part);
        host.addClass("x");
        assertColour("", RED, part);
        page.styles().addStylesheet(StyleSheet.parse(rules("::part(title) GREEN")));
        assertColour("the page's tree is further out", GREEN, part);
    }

    /** One sheet on both trees, through a group, so only what they are told apart by is left. */
    @Test
    public void treesInAGroupShareOnlyWhatIsAlike() {
        ScopeGroup group = new ScopeGroup();
        UIElement[] hosts = {host("card"), host("card")};
        UIElement[] parts = new UIElement[2];
        for (int i = 0; i < 2; i++) {
            ShadowRoot shadow = hosts[i].attachShadow();
            UIElement inner = new UIElement().addClass("inner");
            parts[i] = new UIElement().set(Attribute.PART, "title");
            inner.attachShadow().append(parts[i]);
            shadow.append(inner);
            group.add(shadow);
        }
        StyleSheet byPosition = StyleSheet.parse(rules(":host(:nth-child(1)) GREEN"));
        page.styles().addStylesheet(byPosition, group);
        assertColour("the first", GREEN, hosts[0]);
        assertEquals("the second", 0, colour(hosts[1]));
        page.styles().removeStylesheet(byPosition);

        hosts[0].addClass("open");
        page.styles().addStylesheet(StyleSheet.parse(rules(":host(.open) .inner::part(title) GREEN")), group);
        assertColour("the host of its host", GREEN, parts[0]);
        assertEquals("the other's", 0, colour(parts[1]));
    }

    /** Two alike, and only one has a sheet on its shadow tree. */
    @Test
    public void hostsWithDifferentSheetsDoNotShare() {
        UIElement first = host("card");
        UIElement second = host("card");
        ShadowRoot shadow = first.attachShadow();
        shadow.append(new UIElement());
        second.attachShadow().append(new UIElement());
        page.styles().addStylesheet(StyleSheet.parse(rules(":host GREEN")), shadow);
        assertColour("", GREEN, first);
        assertNotEquals(GREEN, colour(second));
    }

    @Test
    public void aChangeToAHostRestylesItsTree() {
        UIElement around = new UIElement();
        UIElement host = new UIElement().addClass("card");
        around.append(host);
        page.append(around);
        ShadowRoot shadow = host.attachShadow();
        UIElement top = new UIElement();
        UIElement menu = new UIElement().addClass("menu");
        top.append(menu);
        shadow.append(top);
        page.styles().addStylesheet(StyleSheet.parse(rules(":host(.open) .menu, :host(:is(.page .card)) .menu,"
                + " :host(:hover) .menu, :host(:disabled) .menu GREEN")), shadow);
        assertColour("", 0, menu);
        host.addClass("open");
        assertColour("its class", GREEN, menu);
        host.removeClass("open");
        assertColour("", 0, menu);
        around.addClass("page");
        assertColour("what is around it", GREEN, menu);
        around.removeClass("page");
        assertColour("", 0, menu);
        host.setHovered(true);
        assertColour("its state", GREEN, menu);
        host.setHovered(false);
        host.setEnabled(false);
        assertColour("a state that does not say which it was", GREEN, menu);
    }

    // ── ::slotted() ─────────────────────────────────────────────────────────────────────────────

    @Test
    public void slottedChoosesWhatIsInTheSlot() {
        UIElement host = host("card");
        ShadowRoot shadow = host.attachShadow();
        UIElement frame = new UIElement().addClass("frame");
        UISlot slot = new UISlot();
        frame.append(slot);
        shadow.append(frame);
        UIElement title = new UIElement().addClass("title");
        UIElement inside = new UIElement().addClass("title");
        title.append(inside);
        host.append(title);
        String[] green = {"::slotted(*)", "::slotted(.title)", "::slotted(element.title)", "::slotted(:not(.x))",
                "slot::slotted(.title)", ".frame ::slotted(.title)", ".frame > slot::slotted(*)",
                ":host ::slotted(.title)", ":host(.card) .frame ::slotted(*)", "::slotted(:first-child)"};
        String[] not = {"::slotted(.x)", ".x ::slotted(.title)", ".frame::slotted(.title)", "::slotted(.card .title)",
                "::slotted(.frame)", "::slotted(slot)", ":host(.x) ::slotted(.title)", "::slotted(.title):hover",
                "::slotted(.title) .title", ".title"};
        for (String each : green) {
            assertEquals(each, GREEN, with(shadow, each, title));
            assertNotEquals("only what is in the slot itself: " + each, GREEN, with(shadow, each, inside));
        }
        for (String each : not) assertNotEquals(each, GREEN, with(shadow, each, title));
        assertNotEquals("in a sheet that is not on the tree", GREEN, with(null, "::slotted(.title)", title));
    }

    @Test
    public void slottedCountsAsATypeAndWhatIsInItsBrackets() {
        UIElement host = host();
        ShadowRoot shadow = host.attachShadow();
        shadow.append(new UISlot());
        UIElement title = new UIElement().addClass("title");
        host.append(title);
        page.styles().addStylesheet(StyleSheet.parse(rules(":host ::slotted(*) GREEN ::slotted(*) RED")), shadow);
        assertColour("", GREEN, title);
        page.styles().addStylesheet(StyleSheet.parse(rules("::slotted(element.title) RED :host ::slotted(*) GREEN")), shadow);
        assertColour("", RED, title);
    }

    /** Slotted into one tree's slot, which is itself in another's: both can choose it, and the outer one wins. */
    @Test
    public void slottedGoesThroughNestedSlots() {
        UIElement outer = host();
        ShadowRoot outerTree = outer.attachShadow();
        UIElement inner = new UIElement();
        outerTree.append(inner);
        ShadowRoot innerTree = inner.attachShadow();
        innerTree.append(new UISlot());
        UISlot through = new UISlot();
        inner.append(through);
        UIElement title = new UIElement().addClass("title");
        outer.append(title);

        page.styles().addStylesheet(StyleSheet.parse("::slotted(.title) { background-color: #008000; opacity: 0.5; }"),
                innerTree);
        assertColour("through both", GREEN, title);
        page.styles().addStylesheet(StyleSheet.parse("::slotted(*) { background-color: #ff0000; }"), outerTree);
        assertColour("the outer tree's", RED, title);
        page.calculateStyle(0f);
        assertEquals(0.5f, title.computedStyle().get(StylePropertyRegistry.OPACITY), 0.001f);
        page.styles().addStylesheet(StyleSheet.parse("::slotted(*) { background-color: #008000 !important; }"), innerTree);
        page.styles().addStylesheet(StyleSheet.parse("::slotted(.title) { background-color: #ff0000 !important; }"),
                outerTree);
        assertColour("the inner tree's, when both are important", GREEN, title);
    }

    @Test
    public void aChangeToASlotRestylesWhatIsInIt() {
        UIElement host = host();
        ShadowRoot shadow = host.attachShadow();
        UIElement frame = new UIElement();
        UISlot first = new UISlot();
        UISlot second = new UISlot("second");
        UIElement other = new UIElement().addClass("other");
        frame.append(first);
        shadow.append(frame, other, second);
        UIElement title = new UIElement();
        host.append(title);
        page.styles().addStylesheet(StyleSheet.parse(rules(".open ::slotted(*), slot.lit::slotted(*),"
                + " .other > slot::slotted(*), .other + slot::slotted(*), ::slotted(.x + *) GREEN")), shadow);
        assertColour("", 0, title);
        frame.addClass("open");
        assertColour("what is around the slot", GREEN, title);
        frame.removeClass("open");
        assertColour("", 0, title);
        first.addClass("lit");
        assertColour("the slot's class", GREEN, title);
        first.removeClass("lit");
        assertColour("", 0, title);
        title.set(Attribute.SLOT, "second");
        assertColour("another slot", GREEN, title);
        title.set(Attribute.SLOT, "");
        assertColour("back again", 0, title);
        first.moveTo(other, 0);
        assertColour("the slot moved", GREEN, title);
        first.moveTo(frame, 0);
        assertColour("", 0, title);
        first.setSlotName("none");
        second.setSlotName("");
        assertColour("the slots' names", GREEN, title);
    }

    /** With no rule for a slot's siblings, which would restyle them anyway. */
    @Test
    public void aSlotThatMovesRestylesWhatIsInIt() {
        UIElement host = host();
        ShadowRoot shadow = host.attachShadow();
        UIElement from = new UIElement();
        UIElement to = new UIElement().addClass("to");
        UISlot slot = new UISlot();
        from.append(slot);
        shadow.append(from, to);
        UIElement title = new UIElement();
        host.append(title);
        page.styles().addStylesheet(StyleSheet.parse(rules(".to > slot::slotted(*) GREEN")), shadow);
        assertColour("", 0, title);
        slot.moveTo(to, 0);
        assertColour("", GREEN, title);
    }

    /** Its slots are assigned when the move ends, so one pass styles what the slot now holds. */
    @Test
    public void aSlotMovedInFromOutsideTheDocumentRestylesWhatItHolds() {
        UIElement host = host();
        ShadowRoot shadow = host.attachShadow();
        UIElement frame = new UIElement();
        shadow.append(frame);
        UIElement title = new UIElement();
        host.append(title);
        page.styles().addStylesheet(StyleSheet.parse(rules("::slotted(*) GREEN")), shadow);
        assertColour("no slot yet", 0, title);
        UIElement outside = new UIElement();
        UISlot slot = new UISlot();
        outside.append(slot);
        slot.moveTo(frame, 0);
        assertEquals("assigned when the move ends, before any pass asks", slot, title.slottedInto());
        assertColour("in one pass", GREEN, title);
    }

    /** What is in a slot that is itself in a slot hears of changes to both. */
    @Test
    public void aChangeToASlotGoesThroughTheSlotsInIt() {
        UIElement outer = host();
        UIElement inner = new UIElement();
        outer.attachShadow().append(inner);
        ShadowRoot innerTree = inner.attachShadow();
        UISlot plain = new UISlot();
        UISlot other = new UISlot("other");
        other.addClass("lit");
        innerTree.append(plain, other);
        UISlot through = new UISlot();
        inner.append(through);
        UIElement title = new UIElement();
        outer.append(title);
        page.styles().addStylesheet(StyleSheet.parse(rules(".lit::slotted(*) GREEN")), innerTree);
        assertColour("", 0, title);
        plain.addClass("lit");
        assertColour("the inner slot's class", GREEN, title);
        plain.removeClass("lit");
        assertColour("", 0, title);
        through.set(Attribute.SLOT, "other");
        assertColour("the slot it is in went to another", GREEN, title);
        through.set(Attribute.SLOT, "");
        assertColour("", 0, title);
        // Nothing is marked but by the new assignment: the slot that goes has no rule, and the other is as it was
        UISlot next = new UISlot();
        next.addClass("lit");
        innerTree.append(next);
        assertColour("the first of two with one name", 0, title);
        plain.removeSelf();
        assertColour("the other, now that the first is gone", GREEN, title);
    }

    /** An element that left its host keeps the slot it was in, until another host assigns it one. */
    @Test
    public void anElementThatLeftItsHostIsNotInItsSlot() {
        UIElement host = host();
        ShadowRoot shadow = host.attachShadow();
        shadow.append(new UISlot());
        UIElement title = new UIElement();
        host.append(title);
        UIElement elsewhere = host();
        page.styles().addStylesheet(StyleSheet.parse(rules("::slotted(*) GREEN")), shadow);
        assertColour("", GREEN, title);
        title.moveTo(elsewhere, 0);
        assertColour("", 0, title);
        UIElement another = host();
        another.attachShadow();
        title.moveTo(another, 0);
        assertColour("a host with no slot", 0, title);
    }

    /** It can be inside what it held, so a walk through both would never end. */
    @Test(timeout = 20000)
    public void aSlotOutsideAShadowTreeHoldsNothing() {
        UIElement host = host();
        ShadowRoot shadow = host.attachShadow();
        UISlot slot = new UISlot();
        shadow.append(slot);
        UIElement title = new UIElement();
        host.append(title);
        page.styles().addStylesheet(StyleSheet.parse(rules("::slotted(*) GREEN")), shadow);
        assertColour("", GREEN, title);
        slot.moveTo(title, 0);
        assertEquals(0, slot.assignedNodes().size());
        for (UIElement each : title.composedSubtree()) assertEquals(each == slot || each == title, true);
        assertColour("", 0, title);
    }

    @Test
    public void elementsInOneSlotShareOnlyWhatIsAlike() {
        UIElement host = host();
        ShadowRoot shadow = host.attachShadow();
        UIElement near = new UIElement();
        UIElement far = new UIElement();
        near.append(new UISlot());
        far.append(new UISlot("far"));
        shadow.append(near, far);
        UIElement first = new UIElement();
        UIElement second = new UIElement();
        UIElement third = new UIElement().set(Attribute.SLOT, "far");
        host.append(first, second, third);
        StyleSheet byPosition = StyleSheet.parse(rules("::slotted(:first-child) GREEN"));
        page.styles().addStylesheet(byPosition, shadow);
        assertColour("", GREEN, first);
        assertEquals(0, colour(second));
        page.styles().removeStylesheet(byPosition);

        page.styles().addStylesheet(StyleSheet.parse(rules("::slotted(*) GREEN")), near);
        assertColour("its slot is in the scope", GREEN, second);
        assertEquals("the other slot isn't", 0, colour(third));
    }

    /** In one place, and slotted in different slots. */
    @Test
    public void elementsInDifferentSlotsDoNotShare() {
        UIElement host = host();
        ShadowRoot shadow = host.attachShadow();
        UISlot lit = new UISlot("lit");
        lit.addClass("lit");
        shadow.append(new UISlot(), lit);
        UIElement plain = new UIElement();
        UIElement bright = new UIElement().set(Attribute.SLOT, "lit");
        host.append(plain, bright);
        page.styles().addStylesheet(StyleSheet.parse(rules(".lit::slotted(*) GREEN")), shadow);
        assertColour("", GREEN, bright);
        assertEquals(0, colour(plain));
    }
}
