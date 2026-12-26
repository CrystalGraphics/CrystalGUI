package com.crystalgui.style;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** {@code accent-color} sets the accent variables, which reach what is inside. */
public class AccentColorTest extends UiDocumentTestBase {

    @Test
    public void theAccentVariablesFollowItIntoChildren() {
        document.styles().addStylesheet(StyleSheet.parse(".item { color: var(--accent, white);"
                + " background-color: var(--accent-hover, white); border-top-color: var(--slider-fill, white); }"
                + " .gold { accent-color: #804000; } .reset { accent-color: initial; }"
                + " @supports (accent-color: red) { .item { opacity: 0.5; } }"));
        UIElement panel = new UIElement().addClass("gold");
        UIElement item = new UIElement().addClass("item");
        panel.append(item);
        document.append(panel);
        // what the theme gives with no accent-color: another test may have left one loaded
        UIElement plain = new UIElement().addClass("item");
        document.append(plain);
        frame();
        assertEquals(Integer.valueOf(0xFF804000), item.computedStyle().get(StylePropertyRegistry.COLOR));
        // 15% of the way to white
        assertEquals(Integer.valueOf(0xFF935C26), item.computedStyle().get(StylePropertyRegistry.BACKGROUND_COLOR));
        assertEquals(0xFF804000, item.computedStyle().argb(StylePropertyRegistry.BORDER_TOP_COLOR));
        assertEquals(0.5f, item.computedStyle().get(StylePropertyRegistry.OPACITY), 0.01f);
        // initial puts the theme's own back under an accent from above
        item.addClass("reset");
        frame();
        assertEquals(plain.computedStyle().get(StylePropertyRegistry.COLOR), item.computedStyle().get(StylePropertyRegistry.COLOR));
        item.removeClass("reset");
        panel.removeClass("gold");
        frame();
        assertEquals(plain.computedStyle().get(StylePropertyRegistry.COLOR), item.computedStyle().get(StylePropertyRegistry.COLOR));
    }
}
