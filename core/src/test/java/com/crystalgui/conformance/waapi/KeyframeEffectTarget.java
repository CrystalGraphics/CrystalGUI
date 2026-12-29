package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;

import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIElement;

final class KeyframeEffectTarget extends WaapiPage {

    KeyframeEffectTarget() {
        super("web-animations/interfaces/KeyframeEffect/target.html");
        test("Test setting target from a valid target to another target", () -> {
            UIElement a = createDiv(), b = createDiv();
            inline(a, "margin-left", "10px");
            inline(b, "margin-left", "20px");
            frame(0);
            Animation animation = a.animate(List.of(Keyframe.at(0).set("margin-left", "0px"), Keyframe.at(1).set("margin-left", "100px")), EffectTiming.of(100 * SEC));
            animation.currentTime(50 * SEC);
            frame(0);
            assertStyle(a, "margin-left", "50px");
            assertStyle(b, "margin-left", "20px");
            effect(animation).target(b);
            frame(0);
            assertStyle(a, "margin-left", "10px");
            assertStyle(b, "margin-left", "50px");
            animation.currentTime(75 * SEC);
            frame(0);
            assertStyle(b, "margin-left", "75px");
        });
        test("Change target from an existing pseudo-element to the originating element.", () -> {
            document.styles().addStylesheet(StyleSheet.parse(".pseudo::before, .pseudo::after { content: \"x\"; margin-left: 10px }"));
            UIElement d = createDiv();
            d.addClass("pseudo");
            frame(0);
            Animation animation = d.animate(new KeyframeEffect(d, "::before", List.of(Keyframe.at(0).set("margin-left", "0px"), Keyframe.at(1).set("margin-left", "100px")), EffectTiming.of(100 * SEC)));
            animation.currentTime(50 * SEC);
            frame(0);
            effect(animation).pseudoElement(null);
            frame(0);
            assertEquals(d, effect(animation).target());
            assertNull(effect(animation).pseudoElement());
            assertStyle(pseudo(d, "::before"), "margin-left", "10px");
            assertStyle(d, "margin-left", "50px");
        });
        test("Change target from an existing to a different existing pseudo-element by setting target.", () -> {
            document.styles().addStylesheet(StyleSheet.parse(".pseudo::before, .pseudo::after { content: \"x\"; margin-left: 10px }"));
            UIElement d = createDiv();
            d.addClass("pseudo");
            frame(0);
            Animation animation = d.animate(new KeyframeEffect(d, "::before", List.of(Keyframe.at(0).set("margin-left", "0px"), Keyframe.at(1).set("margin-left", "100px")), EffectTiming.of(100 * SEC)));
            animation.currentTime(50 * SEC);
            frame(0);
            UIElement other = createDiv();
            other.addClass("pseudo");
            frame(0);
            effect(animation).target(other);
            frame(0);
            assertEquals(other, effect(animation).target());
            assertEquals("::before", effect(animation).pseudoElement());
            assertStyle(pseudo(d, "::before"), "margin-left", "10px");
            assertStyle(pseudo(other, "::before"), "margin-left", "50px");
        });
        test("Change target from an existing to a different existing pseudo-element by setting pseudoElement.", () -> {
            document.styles().addStylesheet(StyleSheet.parse(".pseudo::before, .pseudo::after { content: \"x\"; margin-left: 10px }"));
            UIElement d = createDiv();
            d.addClass("pseudo");
            frame(0);
            Animation animation = d.animate(new KeyframeEffect(d, "::before", List.of(Keyframe.at(0).set("margin-left", "0px"), Keyframe.at(1).set("margin-left", "100px")), EffectTiming.of(100 * SEC)));
            animation.currentTime(50 * SEC);
            frame(0);
            effect(animation).pseudoElement("::after");
            frame(0);
            assertEquals(d, effect(animation).target());
            assertEquals("::after", effect(animation).pseudoElement());
            assertStyle(pseudo(d, "::before"), "margin-left", "10px");
            assertStyle(pseudo(d, "::after"), "margin-left", "50px");
        });
        test("Changing pseudoElement to a non-null invalid pseudo-selector '' throws a SyntaxError", () -> {
            KeyframeEffect effect = new KeyframeEffect(createDiv(), List.of(Keyframe.at(0).set("margin-left", "0px"), Keyframe.at(1).set("margin-left", "100px")), EffectTiming.of(100 * SEC));
            assertThrows(IllegalArgumentException.class, () -> effect.pseudoElement(""));
        });
        test("Changing pseudoElement to a non-null invalid pseudo-selector 'before' throws a SyntaxError", () -> {
            KeyframeEffect effect = new KeyframeEffect(createDiv(), List.of(Keyframe.at(0).set("margin-left", "0px"), Keyframe.at(1).set("margin-left", "100px")), EffectTiming.of(100 * SEC));
            assertThrows(IllegalArgumentException.class, () -> effect.pseudoElement("before"));
        });
        test("Changing pseudoElement to a non-null invalid pseudo-selector ':abc' throws a SyntaxError", () -> {
            KeyframeEffect effect = new KeyframeEffect(createDiv(), List.of(Keyframe.at(0).set("margin-left", "0px"), Keyframe.at(1).set("margin-left", "100px")), EffectTiming.of(100 * SEC));
            assertThrows(IllegalArgumentException.class, () -> effect.pseudoElement(":abc"));
        });
        test("Changing pseudoElement to a non-null invalid pseudo-selector '::abc' throws a SyntaxError", () -> {
            KeyframeEffect effect = new KeyframeEffect(createDiv(), List.of(Keyframe.at(0).set("margin-left", "0px"), Keyframe.at(1).set("margin-left", "100px")), EffectTiming.of(100 * SEC));
            assertThrows(IllegalArgumentException.class, () -> effect.pseudoElement("::abc"));
        });
        leaveOut("Test setting target before constructing the associated animation", "an effect here always has a target");
        leaveOut("Test setting target from null to a valid target", "an effect here always has a target");
        leaveOut("Test setting target from a valid target to null", "an effect here always has a target");
        leaveOut("Target element can be set to a foreign element");
        leaveOut("Change target from a non-existing pseudo-element to the originating element.", "a pseudo-element with no content is never made here");
        leaveOut("Change target from null to an existing pseudoElement setting target first.", "an effect here always has a target");
        leaveOut("Change target from null to an existing pseudoElement setting pseudoElement first.", "an effect here always has a target");
        leaveOut("Change target from null to a non-existing pseudoElement setting target first.", "an effect here always has a target");
        leaveOut("Change target from null to a non-existing pseudoElement setting pseudoElement first.", "an effect here always has a target");
        leaveOut("Change target from an existing to a different non-existing pseudo-element by setting target.", "a pseudo-element with no content is never made here");
        leaveOut("Change target from an existing to a different non-existing pseudo-element by setting pseudoElement.", "a pseudo-element with no content is never made here");
        leaveOut("Change target from a non-existing to a different existing pseudo-element by setting target.", "a pseudo-element with no content is never made here");
        leaveOut("Change target from a non-existing to a different existing pseudo-element by setting pseudoElement.", "a pseudo-element with no content is never made here");
        leaveOut("Change target from a non-existing to a different non-existing pseudo-element by setting target.", "a pseudo-element with no content is never made here");
        leaveOut("Change target from a non-existing to a different non-existing pseudo-element by setting pseudoElement.", "a pseudo-element with no content is never made here");
        leaveOut("Changing pseudoElement to ::placeHOLDER works", "an effect here animates ::before, ::after and ::marker");
        leaveOut("Changing pseudoElement to ::view-transition-old(camelCase) preserves custom-ident case as ::view-transition-old(camelCase)", "an effect here animates ::before, ::after and ::marker");
        leaveOut("Changing pseudoElement to ::VIEW-TRANSITION-OLD(camelCase) preserves custom-ident case as ::view-transition-old(camelCase)", "an effect here animates ::before, ::after and ::marker");
        leaveOut("Changing pseudoElement to ::highlight(camelCase) preserves custom-ident case as ::highlight(camelCase)", "an effect here animates ::before, ::after and ::marker");
        leaveOut("Changing pseudoElement to ::HIGHLIGHT(camelCase) preserves custom-ident case as ::highlight(camelCase)", "an effect here animates ::before, ::after and ::marker");
    }

    private static KeyframeEffect effect(Animation animation) {
        return (KeyframeEffect) animation.effect();
    }

    private static UIElement pseudo(UIElement element, String name) {
        for (UIElement child : element.composedChildren()) {
            if (name.equals(child.generatedName())) return child;
        }
        throw new AssertionError(element + " has no " + name);
    }
}
