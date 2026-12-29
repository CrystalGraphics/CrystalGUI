package com.crystalgui.conformance.waapi;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.color.StyleColor;
import com.crystalgui.style.property.visual.rule.RuleList;
import static org.junit.Assert.assertEquals;

import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/responsive/column-rule-color-001.html}. */
final class CssResponsiveRuleColor extends CssPage {

    CssResponsiveRuleColor() {
        super("css/css-animations/responsive/column-rule-color-001.html",
                ".paused { animation-duration: 4s; animation-timing-function: linear; animation-delay: -2s; animation-play-state: paused } #container { color: rgb(80, 0, 0) } #first { animation-name: first-anim; color: rgb(60, 0, 0) } #second { animation-name: second-anim } @keyframes first-anim { from { column-rule-color: currentColor } to { column-rule-color: rgb(0, 60, 0) } } @keyframes second-anim { from { column-rule-color: inherit } to { column-rule-color: rgb(0, 0, 80) } }");
        css("column-rule-color responds to currentColor changes", () -> {
            UIElement container = addDiv();
            container.setId("container");
            UIElement first = addTo(container);
            first.setId("first");
            first.addClass("paused");
            UIElement second = addTo(container);
            second.setId("second");
            second.addClass("paused");
            assertRule(first, 30, 30, 0);
            style(first, "color", "rgb(0, 0, 60)");
            assertRule(first, 0, 30, 30);
        });
        css("column-rule-color responds to inherited changes", () -> {
            UIElement container = addDiv();
            container.setId("container");
            UIElement first = addTo(container);
            first.setId("first");
            first.addClass("paused");
            UIElement second = addTo(container);
            second.setId("second");
            second.addClass("paused");
            assertRule(second, 40, 0, 40);
            style(container, "column-rule-color", "rgb(0, 80, 0)");
            assertRule(second, 0, 40, 40);
        });
    }

    /** What paints, as {@code getComputedStyle} resolves a colour: the rule's share of {@code currentcolor} worked out. */
    private void assertRule(UIElement element, int red, int green, int blue) {
        frame(0);
        StyleColor rule = (StyleColor) ((RuleList<?>) element.getStyle()
                .getComputed(StylePropertyRegistry.byName("column-rule-color"))).first();
        assertEquals(0xFF000000 | red << 16 | green << 8 | blue,
                rule.resolve(element.getStyle().getComputed(StylePropertyRegistry.COLOR)));
    }
}
