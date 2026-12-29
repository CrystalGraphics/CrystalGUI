package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;

import java.util.ArrayList;
import java.util.List;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.animation.Animation;
import com.crystalgui.ui.dom.UIElement;

final class CancelEventOnElementRemoval extends WaapiPage {

    CancelEventOnElementRemoval() {
        super("web-animations/interfaces/Animation/cancel-event-on-element-removal.html");
        test("Animation.cancel event fires when element is removed", () -> {
            document.styles().addStylesheet(StyleSheet.parse("@keyframes anim { from { opacity: 0 } } .a { animation: anim 10s }"));
            UIElement div = createDiv();
            div.addClass("a");
            frame(16);
            Animation animation = div.getAnimations().get(0);
            ready(animation);
            List<Animation> cancels = new ArrayList<>();
            animation.onCancel.connect(cancels::add);
            document.remove(div);
            frames(2);
            assertEquals(1, cancels.size());
        });
    }
}
