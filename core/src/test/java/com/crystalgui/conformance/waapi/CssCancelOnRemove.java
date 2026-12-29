package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import com.crystalgui.style.animation.AnimationEvent;
import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.AnimationPhase;
import com.crystalgui.ui.dom.UIElement;

/** {@code css/css-animations/cancel-events-on-remove.html}. */
final class CssCancelOnRemove extends CssPage {

    CssCancelOnRemove() {
        super("css/css-animations/cancel-events-on-remove.html",
                "@keyframes testAnim { from { margin-left: 0px } to { margin-left: 100px } }");
        css("CSS animation: animationcancel event is fired asynchronously on element remove", () -> {
            UIElement div = addDiv("animation", "testAnim 100s paused");
            events(div, "START 0");
            document.remove(div);
            assertTrue(heard(div).isEmpty());
            events(div, "CANCEL 0");
        });
        css("CSS transition: transitioncancel event is fired asynchronously on element remove", () -> {
            UIElement div = addDiv("transition", "margin-left 100s", "margin-left", "0px");
            List<String> heard = listen(div);
            moveTo(div, "100px");
            document.remove(div);
            assertTrue(heard.stream().noneMatch(each -> each.equals("CANCEL")));
            frame(16);
            frame(16);
            assertEquals("CANCEL", heard.get(heard.size() - 1));
        });
        css("Ancestor removal: animationcancel and transitioncancel are fired asynchronously", () -> {
            UIElement parent = addDiv();
            UIElement animated = addTo(parent, "animation", "testAnim 100s paused");
            UIElement moving = addTo(parent, "transition", "margin-left 100s", "margin-left", "0px");
            List<String> heard = listen(moving);
            events(animated, "START 0");
            moveTo(moving, "100px");
            document.remove(parent);
            assertTrue(heard(animated).isEmpty());
            assertTrue(heard.stream().noneMatch(each -> each.equals("CANCEL")));
            events(animated, "CANCEL 0");
            assertEquals("CANCEL", heard.get(heard.size() - 1));
        });
        leaveOut("Re-parenting: animationcancel is fired asynchronously",
                "a move within the document keeps the element's animations here, as moveBefore() does");
        leaveOut("Web Animations: cancel event on Animation object is fired asynchronously on element remove",
                "Java has no cancel event, only finished(), which the web rejects at once");
    }

    private List<String> listen(UIElement element) {
        List<String> heard = new ArrayList<>();
        element.onTransition.connect(event -> heard.add(event.phase().name()));
        return heard;
    }

    private void moveTo(UIElement element, String margin) {
        styleOf(element, "margin-left");
        style(element, "margin-left", margin);
        frame(16);
        frame(16);
    }
}
