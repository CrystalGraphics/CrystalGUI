package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import java.util.ArrayList;
import java.util.List;

import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.KeyframeEffect;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/Document-getAnimations.tentative.html}. */
final class CssDocumentGetAnimations extends CssPage {

    CssDocumentGetAnimations() {
        super("css/css-animations/Document-getAnimations.tentative.html",
                "@keyframes animLeft { to { left: 100px } } @keyframes animTop { to { top: 100px } } @keyframes animBottom { to { bottom: 100px } } @keyframes animRight { to { right: 100px } } @keyframes anim1 { to { left: 100px } } @keyframes anim2 { to { top: 100px } } @keyframes anim3 { to { bottom: 100px } } @keyframes anim4 { to { right: 100px } }");
        css("getAnimations for non-animated content", () -> {
            assertEquals(0, document.getAnimations().size());
        });
        css("getAnimations for CSS Animations", () -> {
            UIElement div = addDiv();
            style(div, "animation", "animLeft 100s");
            assertEquals(1, document.getAnimations().size());
            style(div, "animation", "animLeft 100s, animTop 100s");
            assertEquals(2, document.getAnimations().size());
            style(div, "animation", "");
            assertEquals(0, document.getAnimations().size());
        });
        css("Order of CSS Animations - within an element unaffected by start time", () -> {
            UIElement div = addDiv("animation", "animLeft 100s");
            assertEquals(1, document.getAnimations().size());
            style(div, "animation", "animBottom 100s, animLeft 100s");
            assertEquals(2, document.getAnimations().size());
            assertEquals(List.of("animBottom", "animLeft"), names(document.getAnimations()));
        });
        css("Order of CSS Animations - within an element", () -> {
            UIElement div = addDiv("animation", "animLeft 100s, animTop 100s, animRight 100s, animBottom 100s");
            assertEquals(4, document.getAnimations().size());
            assertEquals(List.of("animLeft", "animTop", "animRight", "animBottom"), names(document.getAnimations()));
        });
        css("Order of CSS Animations - across elements", () -> {
            UIElement div1 = addDiv("animation", "animLeft 100s");
            UIElement div2 = addDiv("animation", "animLeft 100s");
            UIElement div3 = addDiv("animation", "animLeft 100s");
            UIElement div4 = addDiv("animation", "animLeft 100s");
            assertEquals(List.of(div1, div2, div3, div4), targets(document.getAnimations()));
            div2.append(div1);
            div2.append(div4);
            assertEquals(List.of(div2, div1, div4, div3), targets(document.getAnimations()));
        });
        css("Order of CSS Animations - across and within elements", () -> {
            UIElement div1 = addDiv("animation", "animLeft 100s, animTop 100s");
            UIElement div2 = addDiv("animation", "animBottom 100s");
            assertEquals(List.of(div1, div1, div2), targets(document.getAnimations()));
            assertEquals(List.of("animLeft", "animTop", "animBottom"), names(document.getAnimations()));
            div2.append(div1);
            style(div1, "animation", "animLeft 100s, animRight 100s, animTop 100s");
            assertEquals(List.of(div2, div1, div1, div1), targets(document.getAnimations()));
            assertEquals(List.of("animBottom", "animLeft", "animRight", "animTop"), names(document.getAnimations()));
        });
        css("Order of CSS Animations - markup-bound vs free animations", () -> {
            UIElement div = addDiv("animation", "animLeft 100s, animTop 100s");
            Animation left = document.getAnimations().get(0);
            assertEquals("animLeft", left.animationName());
            left.pause();
            style(div, "animation", "animTop 100s");
            assertEquals(List.of("animTop"), names(document.getAnimations()));
            left.play();
            assertEquals(List.of("animTop", "animLeft"), names(document.getAnimations()));
        });
        css("Order of CSS Animations - free animation vs CSS Transitions", () -> {
            UIElement div = addDiv("animation", "animLeft 100s");
            Animation left = document.getAnimations().get(0);
            style(div, "animation", "");
            assertEquals(0, document.getAnimations().size());
            left.play();
            style(div, "top", "0px");
            style(div, "transition", "all 100s");
            frame(0);
            style(div, "top", "100px");
            frame(0);
            assertEquals(2, document.getAnimations().size());
            assertEquals("top", document.getAnimations().get(0).transitionProperty());
            assertEquals("animLeft", document.getAnimations().get(1).animationName());
        });
        css("Order of CSS Animations and CSS Transitions", () -> {
            UIElement div = addDiv("animation", "animLeft 100s");
            style(div, "top", "0px");
            style(div, "transition", "all 100s");
            frame(0);
            style(div, "top", "100px");
            frame(0);
            assertEquals(2, document.getAnimations().size());
            assertEquals("top", document.getAnimations().get(0).transitionProperty());
            assertEquals("animLeft", document.getAnimations().get(1).animationName());
        });
        css("Finished but filling CSS Animations are returned", () -> {
            UIElement div = addDiv("animation", "animLeft 100s forwards");
            div.getAnimations().get(0).finish();
            assertEquals(1, document.getAnimations().size());
        });
        css("Finished but not filling CSS Animations are not returned", () -> {
            UIElement div = addDiv("animation", "animLeft 100s");
            div.getAnimations().get(0).finish();
            assertEquals(0, document.getAnimations().size());
        });
        css("Yet-to-start CSS Animations are returned", () -> {
            UIElement div = addDiv("animation", "animLeft 100s 100s");
            assertEquals(1, document.getAnimations().size());
        });
        css("CSS Animations canceled via the API are not returned", () -> {
            UIElement div = addDiv("animation", "animLeft 100s");
            div.getAnimations().get(0).cancel();
            assertEquals(0, document.getAnimations().size());
        });
        css("CSS Animations canceled and restarted via the API are returned", () -> {
            UIElement div = addDiv("animation", "animLeft 100s");
            Animation anim = div.getAnimations().get(0);
            anim.cancel();
            anim.play();
            assertEquals(1, document.getAnimations().size());
        });
        css("pseudo element with replaced target does not affect animation ordering", () -> {
            document.styles().addStylesheet(StyleSheet.parse("#parent::after { content: ''; animation: anim1 100s } "
                    + "#parent::before { content: ''; animation: anim2 100s } #child::after { content: ''; animation: anim3 100s } "
                    + "#child::before { content: ''; animation: anim4 100s }"));
            UIElement parent = addDiv();
            parent.setId("parent");
            UIElement child = addTo(parent);
            child.setId("child");
            frame(16);
            List<Animation> animations = document.getAnimations();
            assertEquals(List.of("parent::before anim2", "parent::after anim1", "child::before anim4", "child::after anim3"),
                    described(animations));
            Animation first = animations.get(0), third = animations.get(2);
            KeyframeEffect held = (KeyframeEffect) first.effect();
            first.effect((KeyframeEffect) third.effect());
            third.effect(held);
            assertEquals(List.of("child::before anim2", "parent::after anim1", "parent::before anim4", "child::after anim3"),
                    described(document.getAnimations()));
        });
        css("CSS Animations targetting (pseudo-)elements should have correct order after sorting", () -> {
            document.styles().addStylesheet(StyleSheet.parse("#parent::after { content: ''; animation: animLeft 100s } "
                    + "#parent::before { content: ''; animation: animRight 100s }"));
            UIElement parent = addDiv();
            parent.setId("parent");
            UIElement child = addTo(parent);
            child.setId("child");
            style(parent, "animation", "animBottom 100s");
            style(child, "animation", "animBottom 100s");
            frame(16);
            assertEquals(List.of("parent animBottom", "parent::before animRight", "parent::after animLeft", "child animBottom"), described(document.getAnimations()));
        });
        css("CSS Animations targetting (pseudo-)elements should have correct order after sorting (::marker)", () -> {
            document.styles().addStylesheet(StyleSheet.parse("#parent::after { content: ''; animation: animLeft 100s } "
                    + "#parent::before { content: ''; animation: animRight 100s }" + " #parent { display: list-item } #parent::marker { content: ''; animation: animLeft 100s }"));
            UIElement parent = addDiv();
            parent.setId("parent");
            UIElement child = addTo(parent);
            child.setId("child");
            style(parent, "animation", "animBottom 100s");
            style(child, "animation", "animBottom 100s");
            frame(16);
            assertEquals(List.of("parent animBottom", "parent::marker animLeft", "parent::before animRight", "parent::after animLeft", "child animBottom"), described(document.getAnimations()));
        });
        leaveOut("Order of CSS Animations - free animations", "Chrome fails it too");
    }

    private static List<String> names(List<Animation> animations) {
        List<String> out = new ArrayList<>();
        for (Animation each : animations) out.add(each.animationName());
        return out;
    }

    private static List<Object> targets(List<Animation> animations) {
        List<Object> out = new ArrayList<>();
        for (Animation each : animations) out.add(((KeyframeEffect) each.effect()).target());
        return out;
    }

    private static List<String> described(List<Animation> animations) {
        List<String> out = new ArrayList<>();
        for (Animation each : animations) {
            KeyframeEffect effect = (KeyframeEffect) each.effect();
            String pseudo = effect.pseudoElement();
            out.add(((UIElement) effect.target()).id() + (pseudo == null ? "" : pseudo) + " " + each.animationName());
        }
        return out;
    }
}
