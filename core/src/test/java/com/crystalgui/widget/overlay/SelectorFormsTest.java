package com.crystalgui.widget.overlay;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.ShadowRoot;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.dom.UISlot;

/** {@code ::backdrop}, {@code :has-slotted}, {@code ::part(a b)} and the {@code *|} forms. */
public class SelectorFormsTest extends UiDocumentTestBase {

    private void sheet(String css) {
        document.styles().addStylesheet(StyleSheet.parse(css));
    }

    private void update() {
        frame();
        frame();
    }

    private static float opacity(UIElement element) {
        return element.computedStyle().get(StylePropertyRegistry.OPACITY);
    }

    @Test
    public void backdropChoosesTheScrimAndFollowsTheDialog() {
        sheet("dialog::backdrop { opacity: 0.5; } dialog.grave::backdrop { opacity: 0.25; }");
        Dialog dialog = new Dialog("t");
        document.append(dialog);
        dialog.showModal();
        update();
        UIElement scrim = (UIElement) document.querySelector("." + Dialog.BACKDROP_CLASS);
        assertEquals(0.5f, opacity(scrim), 0.01f);
        assertEquals(1f, opacity(dialog), 0.01f);
        dialog.addClass("grave");
        update();
        assertEquals(0.25f, opacity(scrim), 0.01f);
    }

    @Test
    public void aSlotKnowsWhetherSomethingIsInIt() {
        UIElement host = new UIElement().addClass("host");
        ShadowRoot root = host.attachShadow();
        UISlot slot = new UISlot();
        root.append(slot);
        document.styles().addStylesheet(StyleSheet.parse("slot { opacity: 0.5; } slot:has-slotted { opacity: 1; }"),
                root);
        document.append(host);
        update();
        assertEquals(0.5f, opacity(slot), 0.01f);
        UIElement child = new UIElement();
        host.append(child);
        update();
        assertEquals(1f, opacity(slot), 0.01f);
        host.remove(child);
        update();
        assertEquals(0.5f, opacity(slot), 0.01f);
    }

    @Test
    public void partTakesSeveralNamesAndTheStarFormsRead() {
        sheet(".host::part(row odd) { opacity: 0.5; } .host::part(row) { letter-spacing: 3px; } *|*.star { opacity: 0.25; }"
                + " [*|part] { opacity: 0.75; }");
        UIElement host = new UIElement().addClass("host");
        ShadowRoot root = host.attachShadow();
        UIElement both = new UIElement();
        both.set(Attribute.PART, "odd row");
        UIElement one = new UIElement();
        one.set(Attribute.PART, "row");
        root.append(both);
        root.append(one);
        UIElement star = new UIElement().addClass("star");
        document.append(host);
        document.append(star);
        update();
        assertEquals(0.5f, opacity(both), 0.01f);
        assertEquals(1f, opacity(one), 0.01f);
        assertEquals(3f, both.computedStyle().get(StylePropertyRegistry.LETTER_SPACING), 0.01f);
        assertEquals(0.25f, opacity(star), 0.01f);
    }
}
