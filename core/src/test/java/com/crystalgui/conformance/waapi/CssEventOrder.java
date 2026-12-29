package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import java.util.ArrayList;
import java.util.List;

import com.crystalgui.style.animation.AnimationEvent;
import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/event-order.tentative.html}. */
final class CssEventOrder extends CssPage {

    CssEventOrder() {
        super("css/css-animations/event-order.tentative.html",
                "@keyframes anim { from { margin-left: 0px } to { margin-left: 100px } } @keyframes color-anim { from { color: red } to { color: green } }");
        css("Same events are ordered by elements", () -> {
            UIElement div1 = addDiv("animation", "anim 100s 2 paused");
            UIElement div2 = addDiv("animation", "anim 100s 2 paused");
            Animation first = div1.getAnimations().get(0), second = div2.getAnimations().get(0);
            List<String> heard = listen(div1, "1", div2, "2");
            assertHeard(heard, "START 1 0", "START 2 0");
            first.currentTime(100 * SEC);
            second.currentTime(100 * SEC);
            assertHeard(heard, "ITERATION 1 100", "ITERATION 2 100");
            first.finish();
            second.finish();
            assertHeard(heard, "END 1 200", "END 2 200");
        });
        css("Same events on pseudo-elements follow the prescribed order", () -> {
            document.styles().addStylesheet(StyleSheet.parse("#parent::after { content: ''; animation: anim 100s } #parent::before { content: ''; animation: anim 100s }"));
            UIElement parent = addDiv("animation", "anim 100s");
            parent.setId("parent");
            UIElement child = addTo(parent, "animation", "anim 100s");
            List<String> heard = listen(parent, "parent", child, "child");
            assertHeard(heard, "START parent 0", "START parent::before 0", "START parent::after 0", "START child 0");
        });
        css("Same events on pseudo-elements follow the prescribed order (::marker)", () -> {
            document.styles().addStylesheet(StyleSheet.parse("#parent::after { content: ''; animation: anim 100s } #parent::before { content: ''; animation: anim 100s } #parent { display: list-item } #parent::marker { content: ''; animation: color-anim 100s }"));
            UIElement parent = addDiv("animation", "anim 100s");
            parent.setId("parent");
            UIElement child = addTo(parent, "animation", "anim 100s");
            List<String> heard = listen(parent, "parent", child, "child");
            assertHeard(heard, "START parent 0", "START parent::marker 0", "START parent::before 0", "START parent::after 0", "START child 0");
        });
        css("Start and iteration events are ordered by time", () -> {
            UIElement div1 = addDiv("animation", "anim 200s 400s");
            UIElement div2 = addDiv("animation", "anim 300s 2");
            Animation first = div1.getAnimations().get(0), second = div2.getAnimations().get(0);
            List<String> heard = listen(div1, "1", div2, "2");
            frame(16);
            frame(16);
            first.currentTime(400 * SEC);
            second.currentTime(400 * SEC);
            heard.clear();
            assertHeard(heard, "ITERATION 2 300", "START 1 0");
        });
        css("Iteration and end events are ordered by time", () -> {
            UIElement div1 = addDiv("animation", "anim 150s");
            UIElement div2 = addDiv("animation", "anim 100s 2");
            Animation first = div1.getAnimations().get(0), second = div2.getAnimations().get(0);
            List<String> heard = listen(div1, "1", div2, "2");
            frame(16);
            frame(16);
            first.currentTime(150 * SEC);
            second.currentTime(150 * SEC);
            heard.clear();
            assertHeard(heard, "ITERATION 2 100", "END 1 150");
        });
        css("Start and end events are sorted correctly when fired simultaneously", () -> {
            UIElement div1 = addDiv("animation", "anim 100s 100s");
            UIElement div2 = addDiv("animation", "anim 100s 2");
            Animation first = div1.getAnimations().get(0), second = div2.getAnimations().get(0);
            List<String> heard = listen(div1, "1", div2, "2");
            first.finish();
            second.finish();
            assertHeard(heard, "START 2 0", "START 1 0", "END 1 100", "END 2 200");
        });
    }

    /** Both elements' events in one list, as they arrive: its phase, who, and its elapsed time in seconds. */
    private List<String> listen(UIElement first, String one, UIElement second, String two) {
        List<String> heard = new ArrayList<>();
        first.onAnimation.connect(event -> heard.add(said(event, one)));
        second.onAnimation.connect(event -> heard.add(said(event, two)));
        return heard;
    }

    private static String said(AnimationEvent event, String who) {
        String pseudo = event.pseudoElement() == null ? "" : event.pseudoElement();
        return event.phase() + " " + who + pseudo + " " + Math.round(event.elapsedTime() / 1000);
    }

    private void assertHeard(List<String> heard, String... expected) {
        frame(16);
        frame(16);
        assertEquals(List.of(expected), heard);
        heard.clear();
    }
}
