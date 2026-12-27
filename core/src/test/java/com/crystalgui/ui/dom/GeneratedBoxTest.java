package com.crystalgui.ui.dom;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import org.junit.Test;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.widget.text.UIText;

/** {@code ::before} and {@code ::after} on a container: elements the engine makes, lays out and styles. */
public class GeneratedBoxTest extends UiDocumentTestBase {

    private static final Attribute<String> RANK = Attribute.of("loot-rank", String.class, "");

    private UIElement card;
    private UIElement body;

    private void build(String css) {
        document.styles().addStylesheet(StyleSheet.parse(
                ".card { width: 200px; align-items: flex-start; } .body { width: 100px; height: 30px; } " + css));
        card = new UIElement().addClass("card");
        body = new UIElement().addClass("body");
        card.append(body);
        document.append(card);
        update();
    }

    private void update() {
        frame();
        frame();
    }

    private UIElement before() {
        return card.composedChildren().get(0);
    }

    @Test
    public void theyAreLaidOutAroundTheChildrenAndNoProgramSeesThem() {
        build(".card::before { content: \"\"; width: 40px; height: 10px; }"
                + " .card::after { content: \"\"; width: 20px; height: 6px; }");
        assertEquals(3, card.composedChildren().size());
        assertSame(body, card.composedChildren().get(1));
        assertEquals(1, card.children().size());
        assertEquals(1, card.querySelectorAll("*").size());
        assertEquals(40f, before().box().width(), 0.01f);
        assertEquals(10f, body.box().y(), 0.01f);
        assertEquals(40f, card.composedChildren().get(2).box().y(), 0.01f);
        assertEquals(46f, card.box().height(), 0.01f);
    }

    @Test
    public void theyFollowTheOwnersClassesAndGoWithThem() {
        build(".card.new::before { content: \"New\"; font-size: 20px; color: red; }"
                + " .card.new.old::before { color: lime; }");
        assertEquals(1, card.composedChildren().size());
        card.addClass("new");
        update();
        assertEquals(2, card.composedChildren().size());
        assertEquals("New", ((UIText) before()).getText());
        assertEquals(Integer.valueOf(0xFFFF0000), before().computedStyle().get(StylePropertyRegistry.COLOR));
        card.addClass("old");
        update();
        assertEquals(Integer.valueOf(0xFF00FF00), before().computedStyle().get(StylePropertyRegistry.COLOR));
        card.removeClass("new");
        update();
        assertEquals(1, card.composedChildren().size());
        assertEquals(0f, body.box().y(), 0.01f);
    }

    /** {@code *} and a type rule never choose one, and the pointer over it is the pointer over its owner. */
    @Test
    public void onlyThePseudoElementsRulesAndItsOwnersEvents() {
        build("* { opacity: 0.5; } text { color: red; } .card::before { content: \"\"; width: 40px; height: 10px; }"
                + " .card:hover::before { width: 80px; }");
        assertEquals(1f, before().computedStyle().get(StylePropertyRegistry.OPACITY), 0.01f);
        assertSame(card, UINode.retarget(before(), card));
        before().setHovered(true);
        card.setHovered(true);
        update();
        assertEquals(80f, before().box().width(), 0.01f);
    }

    @Test
    public void attrFollowsTheOwnersAttribute() {
        build(".card::after { content: \"rank \" attr(loot-rank); }");
        card.set(RANK, "S");
        update();
        assertEquals("rank S", ((UIText) card.composedChildren().get(1)).getText());
    }

    @Test
    public void theyLeaveAndReturnWithTheirOwner() {
        build(".card::before { content: \"x\"; }");
        UIElement made = before();
        document.remove(card);
        update();
        assertNull(made.box());
        document.append(card);
        update();
        assertSame(made, before());
        assertEquals(true, made.box() != null);
    }

    @Test
    public void anEmptyOneHasNoHeightOfItsOwn() {
        build(".card::before { content: \"\"; width: 40px; }");
        assertEquals(0f, before().box().height(), 0.01f);
        assertEquals(0f, body.box().y(), 0.01f);
    }

    @Test
    public void aPartsBoxIsStyledThroughItsHost() {
        build(".host::part(frame)::before { content: \"\"; width: 12px; height: 12px; }");
        UIElement host = new UIElement().addClass("host");
        UIElement frame = new UIElement();
        frame.set(Attribute.PART, "frame");
        host.attachShadow().append(frame);
        document.append(host);
        update();
        assertEquals(1, frame.composedChildren().size());
        assertEquals(12f, frame.composedChildren().get(0).box().width(), 0.01f);
        assertEquals(1, host.composedChildren().size());
    }

    /** What is in a slot, styled from inside the shadow tree: its own box, and a box of a container's. */
    @Test
    public void aSlottedElementsBoxIsStyledFromItsSlotsTree() {
        UIElement host = new UIElement();
        ShadowRoot root = host.attachShadow();
        root.append(new UISlot());
        document.styles().addStylesheet(StyleSheet.parse(
                "::slotted(.item)::before { content: \"\"; width: 12px; height: 12px; }"), root);
        UIElement item = new UIElement().addClass("item");
        UIElement other = new UIElement();
        host.append(item);
        host.append(other);
        document.append(host);
        update();
        assertEquals(1, item.composedChildren().size());
        assertEquals(12f, item.composedChildren().get(0).box().width(), 0.01f);
        assertEquals(0, other.composedChildren().size());
    }

    /** Two owners that look alike still style their own boxes. */
    @Test
    public void eachOwnerStylesItsOwn() {
        build(".card::before { content: \"\"; width: 40px; height: 4px; } .card.wide::before { width: 90px; }");
        UIElement other = new UIElement().addClass("card").addClass("wide");
        document.append(other);
        update();
        assertEquals(40f, before().box().width(), 0.01f);
        assertEquals(90f, other.composedChildren().get(0).box().width(), 0.01f);
    }

    /** One owner's two boxes look alike, so neither may take the other's matched rules. */
    @Test
    public void beforeAndAfterNeverShare() {
        build(".card::before { content: \"\"; width: 40px; height: 4px; } .card::after { content: \"\"; width: 20px; height: 4px; }");
        UIElement before = before(), after = card.composedChildren().get(2);
        document.styles().markDirty(before);
        document.styles().markDirty(after);
        update();
        assertEquals(40f, before.box().width(), 0.01f);
        assertEquals(20f, after.box().width(), 0.01f);
    }

    /** Text splices the strings into its own, so it gets no element. */
    @Test
    public void textGetsNoBox() {
        build(".body { height: auto; } text::before { content: \"- \"; }");
        UIText text = new UIText("one");
        body.append(text);
        update();
        assertEquals(0, text.composedChildren().size());
    }
}
