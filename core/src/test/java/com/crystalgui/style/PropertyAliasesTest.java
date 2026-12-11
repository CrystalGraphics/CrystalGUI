package com.crystalgui.style;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.junit.Test;

import com.crystalgui.style.property.PropertyAliases;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.property.Shorthands;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

/** The prefixed names Chromium accepts for a property are another spelling of it, wherever a name is read. */
public class PropertyAliasesTest extends UiDocumentTestBase {

    /** Aliases whose target this engine has no property for yet; each leaves this list in the step that adds it. */
    private static final Set<String> TARGET_NOT_BUILT = Set.of(
            "appearance", "app-region", "print-color-adjust", "caption-side", "text-size-adjust", "shape-image-threshold",
            "shape-margin", "shape-outside", "-webkit-text-combine", "-webkit-text-orientation", "-webkit-writing-mode",
            "min-inline-size", "min-block-size", "max-inline-size", "max-block-size", "inline-size", "block-size",
            "text-combine-upright", "text-orientation", "writing-mode", "ruby-position", "box-decoration-break");

    @Test
    public void everyAliasNamesAPropertyOrShorthandOrOneStillToBuild() {
        List<String> dangling = new ArrayList<>();
        for (var alias : PropertyAliases.all().entrySet()) {
            String target = alias.getValue();
            boolean built = StylePropertyRegistry.byName(target) != null || Shorthands.byName(target) != null;
            if (!built && !TARGET_NOT_BUILT.contains(target)) dangling.add(alias.getKey() + " -> " + target);
        }
        assertTrue("aliases of nothing: " + dangling, dangling.isEmpty());
    }

    @Test
    public void anAliasIsTheSamePropertyAsItsTarget() {
        assertSame("-webkit-opacity", "opacity");
        assertSame("-webkit-transform", "transform");
        assertSame("-webkit-box-shadow", "box-shadow");
        assertSame("-webkit-border-top-left-radius", "border-top-left-radius");
        assertSame("-webkit-flex-grow", "flex-grow");
        assertSame("word-wrap", "overflow-wrap");
        assertSame("-webkit-column-count", "column-count");
    }

    private static void assertSame(String alias, String target) {
        StyleProperty<?> plain = StylePropertyRegistry.byName(target);
        if (plain != null) {
            assertTrue(alias, StylePropertyRegistry.byName(alias) == plain);
        } else {
            assertNotNull(alias, Shorthands.byName(alias));
            assertTrue(alias, Shorthands.byName(alias) == Shorthands.byName(target));
        }
    }

    @Test
    public void anAliasIsNotInTheRegistry() {
        for (StyleProperty<?> property : StylePropertyRegistry.all()) {
            // `word-wrap` and the `grid-*-gap` names are properties here as well: the name a property has wins
            assertTrue(property.name, !property.name.startsWith("-") || PropertyAliases.target(property.name) == null);
        }
        assertTrue(Shorthands.all().stream().noneMatch(s -> s.name().startsWith("-") && PropertyAliases.target(s.name()) != null));
    }

    @Test
    public void aDeclarationOfAnAliasSetsItsTarget() {
        document.styles().addStylesheet(StyleSheet.parse(
                ".a { -webkit-opacity: 0.25; -webkit-transform: scale(2); -webkit-flex-grow: 3; }"
                        + " .b { -webkit-flex: 2; -webkit-border-radius: 6px; }"));
        UIElement a = new UIElement().addClass("a"), b = new UIElement().addClass("b");
        document.append(a);
        document.append(b);
        frame();
        assertEquals(0.25f, a.getStyle().getComputed(StylePropertyRegistry.OPACITY), 0f);
        assertTrue(!a.getStyle().getComputed(StylePropertyRegistry.TRANSFORM).isIdentity());
        assertEquals(3f, a.getStyle().getComputed(LayoutProperties.FLEX_GROW), 0f);
        assertEquals(2f, b.getStyle().getComputed(LayoutProperties.FLEX_GROW), 0f);
    }

    @Test
    public void aTransitionNamesAnAliasAndAnimatesItsTarget() {
        document.styles().addStylesheet(StyleSheet.parse(
                ".a { transition: -webkit-transform 1s; } .b { -webkit-transition-property: -webkit-opacity;"
                        + " transition-duration: 2s; }"));
        UIElement a = new UIElement().addClass("a"), b = new UIElement().addClass("b");
        document.append(a);
        document.append(b);
        frame();
        var specs = com.crystalgui.style.transition.TransitionSpec.overlay(
                a.getStyle().getComputed(StylePropertyRegistry.TRANSITION), null, null, null, null);
        assertEquals("transform", specs.get(0).propertyNameOrAll());
        var named = com.crystalgui.style.transition.TransitionSpec.overlay(
                b.getStyle().getComputed(StylePropertyRegistry.TRANSITION),
                b.getStyle().getComputed(StylePropertyRegistry.TRANSITION_PROPERTY),
                b.getStyle().getComputed(StylePropertyRegistry.TRANSITION_DURATION), null, null);
        assertEquals("opacity", named.get(0).propertyNameOrAll());
    }

    @Test
    public void aPrefixedKeyframesRuleIsAKeyframesRule() {
        StyleSheet sheet = StyleSheet.parse("@-webkit-keyframes pulse { from { -webkit-opacity: 0 } to { opacity: 1 } }");
        assertNotNull(sheet.keyframes("pulse"));
        assertEquals(2, sheet.keyframes("pulse").frames().size());
    }

    @Test
    public void supportsAsksAnAliasToo() {
        document.styles().addStylesheet(StyleSheet.parse(
                "@supports (-webkit-transform: none) { .a { opacity: 0.5 } }"
                        + " @supports (-webkit-no-such: none) { .a { opacity: 0.1 } }"));
        UIElement a = new UIElement().addClass("a");
        document.append(a);
        frame();
        assertEquals(0.5f, a.getStyle().getComputed(StylePropertyRegistry.OPACITY), 0f);
    }
}
