package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.Animation.PlayState;
import com.crystalgui.style.animation.AnimationPhase;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/Element-getAnimations.tentative.html}. */
final class CssElementGetAnimations extends CssPage {

    CssElementGetAnimations() {
        super("css/css-animations/Element-getAnimations.tentative.html",
                "@keyframes anim1 { to { left: 100px } } @keyframes anim2 { to { top: 100px } } @keyframes multiPropAnim { to { background-color: green; opacity: 0.5; left: 100px; top: 100px } } ::before { content: '' } ::after { content: '' } @keyframes empty { }");
        css("getAnimations for non-animated content", () -> {
            UIElement div = addDiv();
            assertEquals(0, div.getAnimations().size());
        });
        css("getAnimations for CSS Animations", () -> {
            UIElement div = addDiv();
            style(div, "animation", "anim1 100s");
            assertEquals(1, div.getAnimations().size());
            ready(div.getAnimations().get(0));
            style(div, "animation", "anim1 100s, anim2 100s");
            assertEquals(2, div.getAnimations().size());
        });
        css("getAnimations returns CSSAnimation objects for CSS Animations", () -> {
            UIElement div = addDiv("animation", "anim1 100s");
            assertEquals("anim1", div.getAnimations().get(0).animationName());
        });
        css("getAnimations for multi-property animations", () -> {
            UIElement div = addDiv("animation", "multiPropAnim 100s");
            assertEquals(1, div.getAnimations().size());
        });
        css("getAnimations for both CSS Animations and CSS Transitions at once", () -> {
            UIElement div = addDiv("background-color", "red", "animation", "anim1 100s");
            ready(div.getAnimations().get(0));
            frame(16);
            style(div, "transition", "all 100s");
            style(div, "background-color", "green");
            List<Animation> animations = div.getAnimations();
            assertEquals(2, animations.size());
            assertEquals("background-color", animations.get(0).transitionProperty());
            assertEquals("anim1", animations.get(1).animationName());
        });
        css("getAnimations for CSS Animations that have finished", () -> {
            UIElement div = addDiv("animation", "anim1 0.01s");
            waitFor(div, AnimationPhase.START, AnimationPhase.END);
            assertEquals(0, div.getAnimations().size());
        });
        css("getAnimations for CSS Animations that have finished but are forwards filling", () -> {
            UIElement div = addDiv("animation", "anim1 0.01s forwards");
            waitFor(div, AnimationPhase.START, AnimationPhase.END);
            assertEquals(1, div.getAnimations().size());
        });
        css("getAnimations for CSS Animations with animation-name: none", () -> {
            UIElement div = addDiv();
            style(div, "animation", "none 100s");
            assertEquals(0, div.getAnimations().size());
            style(div, "animation", "none 100s, anim1 100s");
            assertEquals(1, div.getAnimations().size());
        });
        css("getAnimations for CSS Animations with animation-name: missing", () -> {
            UIElement div = addDiv();
            style(div, "animation", "missing 100s");
            assertEquals(0, div.getAnimations().size());
            style(div, "animation", "anim1 100s, missing 100s");
            assertEquals(1, div.getAnimations().size());
        });
        css("getAnimations for CSS Animations where the @keyframes rule is added later", () -> {
            UIElement div = addDiv("animation", "anim1 100s, notyet 100s");
            assertEquals(1, div.getAnimations().size());
            ready(div.getAnimations().get(0));
            frame(16);
            sheet.insertKeyframes("@keyframes notyet { to { left: 100px } }");
            frame(0);
            assertEquals(2, div.getAnimations().size());
            List<Animation> animations = div.getAnimations();
            ready(animations.get(1));
            assertTrue(animations.get(0).startTime() < animations.get(1).startTime());
        });
        css("getAnimations for CSS Animations with duplicated animation-name", () -> {
            UIElement div = addDiv("animation", "anim1 100s, anim1 100s");
            assertEquals(2, div.getAnimations().size());
        });
        css("getAnimations for CSS Animations with empty keyframes rule", () -> {
            UIElement div = addDiv("animation", "empty 100s");
            assertEquals(1, div.getAnimations().size());
        });
        css("getAnimations for CSS animations in delay phase", () -> {
            UIElement div = addDiv("animation", "anim1 100s 100s");
            Animation animation = div.getAnimations().get(0);
            ready(animation);
            frame(16);
            assertTrue(animation.startTime() <= timelineTime());
        });
        css("getAnimations for zero-duration CSS Animations", () -> {
            UIElement div = addDiv("animation", "anim1 0s 100s");
            assertEquals(1, div.getAnimations().size());
            document.remove(div);
        });
        css("getAnimations returns objects with the same identity", () -> {
            UIElement div = addDiv("animation", "anim1 100s");
            Animation animation = div.getAnimations().get(0);
            style(div, "animation-play-state", "paused");
            Animation pending = div.getAnimations().get(0);
            assertEquals(PlayState.PAUSED, pending.playState());
            assertSame(animation, pending);
            style(div, "animation-duration", "200s");
            Animation extended = div.getAnimations().get(0);
            assertEquals(200 * SEC, extended.effect().timing().duration(), 0);
            assertSame(animation, extended);
        });
        css("getAnimations for CSS Animations that are canceled", () -> {
            UIElement div = addDiv("animation", "anim1 100s");
            assertEquals(1, div.getAnimations().size());
            Animation animation = div.getAnimations().get(0);
            animation.cancel();
            assertEquals(0, div.getAnimations().size());
            animation.play();
            assertEquals(1, div.getAnimations().size());
        });
        css("getAnimations for CSS Animations follows animation-name order", () -> {
            UIElement div = addDiv("animation", "anim2 100s");
            ready(div.getAnimations().get(0));
            style(div, "animation", "anim1 100s, anim2 100s");
            assertEquals(List.of("anim1", "anim2"), names(div.getAnimations()));
            Animation first = div.getAnimations().get(0);
            first.cancel();
            first.play();
            assertEquals(List.of("anim1", "anim2"), names(div.getAnimations()));
        });
        css("{ subtree: false } on a leaf element returns the element's animations and ignore pseudo-elements", () -> {
            document.styles().addStylesheet(StyleSheet.parse("#target::after { animation: anim1 10s } #target::before { animation: anim1 10s } "));
            UIElement target = addDiv();
            target.setId("target");
            style(target, "animation", "anim1 100s");
            List<Animation> animations = target.getAnimations();
            assertEquals(1, animations.size());
            assertSame(target, ((KeyframeEffect) animations.get(0).effect()).target());
        });
        css("{ subtree: true } on a leaf element returns the element's animations and its pseudo-elements' animations", () -> {
            document.styles().addStylesheet(StyleSheet.parse("#target::after { animation: anim1 10s } #target::before { animation: anim1 10s } "));
            UIElement target = addDiv();
            target.setId("target");
            style(target, "animation", "anim1 100s");
            frame(16);
            List<Animation> animations = target.getAnimations(true);
            assertEquals(List.of("target", "target::before", "target::after"), described(animations));
        });
        css("{ subtree: false } on an element with a child returns only the element's animations", () -> {
            document.styles().addStylesheet(StyleSheet.parse("#parent::after { animation: anim1 10s } #parent::before { animation: anim1 10s } " + "#child::after { animation: anim1 10s } #child::before { animation: anim1 10s } "));
            UIElement parent = addDiv();
            parent.setId("parent");
            style(parent, "animation", "anim1 100s");
            UIElement child = addDiv();
            child.setId("child");
            style(child, "animation", "anim1 100s");
            parent.append(child);
            frame(16);
            List<Animation> animations = parent.getAnimations();
            assertEquals(List.of("parent"), described(animations));
        });
        css("{ subtree: true } on an element with a child returns animations from the element, its pseudo-elements, its child and its child pseudo-elements", () -> {
            document.styles().addStylesheet(StyleSheet.parse("#parent::after { animation: anim1 10s } #parent::before { animation: anim1 10s } " + "#child::after { animation: anim1 10s } #child::before { animation: anim1 10s } "));
            UIElement parent = addDiv();
            parent.setId("parent");
            style(parent, "animation", "anim1 100s");
            UIElement child = addDiv();
            child.setId("child");
            style(child, "animation", "anim1 100s");
            parent.append(child);
            frame(16);
            List<Animation> animations = parent.getAnimations(true);
            assertEquals(List.of("parent", "parent::before", "parent::after", "child", "child::before", "child::after"), described(animations));
        });
        css("{ subtree: true } on an element with many descendants returns animations from all the descendants", () -> {
            UIElement parent = addDiv();
            parent.setId("parent");
            style(parent, "animation", "anim1 100s");
            UIElement child1 = addDiv();
            child1.setId("child1");
            style(child1, "animation", "anim1 100s");
            UIElement grandchild1 = addDiv();
            grandchild1.setId("grandchild1");
            style(grandchild1, "animation", "anim1 100s");
            UIElement grandchild2 = addDiv();
            grandchild2.setId("grandchild2");
            style(grandchild2, "animation", "anim1 100s");
            UIElement child2 = addDiv();
            child2.setId("child2");
            style(child2, "animation", "anim1 100s");
            parent.append(child1);
            child1.append(grandchild1);
            child1.append(grandchild2);
            parent.append(child2);
            List<Animation> animations = parent.getAnimations(true);
            assertEquals(List.of("parent", "child1", "grandchild1", "grandchild2", "child2"), described(animations));
        });
    }

    private static List<String> names(List<Animation> animations) {
        List<String> out = new ArrayList<>();
        for (Animation each : animations) out.add(each.animationName());
        return out;
    }

    private static List<String> described(List<Animation> animations) {
        List<String> out = new ArrayList<>();
        for (Animation each : animations) {
            KeyframeEffect effect = (KeyframeEffect) each.effect();
            String pseudo = effect.pseudoElement();
            out.add(((UIElement) effect.target()).id() + (pseudo == null ? "" : pseudo));
        }
        return out;
    }
}
