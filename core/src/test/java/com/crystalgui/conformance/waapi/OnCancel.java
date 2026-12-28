package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.util.ArrayList;
import java.util.List;

import com.crystalgui.style.animation.Animation;

final class OnCancel extends WaapiPage {

    OnCancel() {
        super("web-animations/interfaces/Animation/oncancel.html");
        test("oncancel event is fired when animation.cancel() is called.", () -> {
            Animation animation = plain();
            List<Double> heard = new ArrayList<>();
            animation.onCancel.connect(a -> heard.add(a.currentTime()));
            animation.cancel();
            frames(2);
            assertEquals(1, heard.size());
            assertNull(heard.get(0));
        });
    }

    private Animation plain() {
        return animate(createDiv(), 100 * SEC);
    }
}
