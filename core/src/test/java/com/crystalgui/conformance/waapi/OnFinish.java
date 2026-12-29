package com.crystalgui.conformance.waapi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletionStage;

import com.crystalgui.style.animation.Animation;

final class OnFinish extends WaapiPage {

    OnFinish() {
        super("web-animations/interfaces/Animation/onfinish.html");
        test("onfinish event is fired when the currentTime < 0 and the playbackRate < 0", () -> {
            Animation animation = plain();
            List<Double> heard = heard(animation);
            animation.playbackRate(-1);
            frames(3);
            assertEquals(1, heard.size());
            assertTime(0, heard.get(0));
        });
        test("onfinish event is fired when the currentTime > 0 and the playbackRate > 0", () -> {
            Animation animation = plain();
            List<Double> heard = heard(animation);
            animation.currentTime(100 * SEC);
            frames(3);
            assertEquals(1, heard.size());
            assertTime(100 * SEC, heard.get(0));
        });
        test("onfinish event is fired when animation.finish() is called", () -> {
            Animation animation = plain();
            List<Double> heard = heard(animation);
            animation.finish();
            frames(3);
            assertEquals(1, heard.size());
            assertTime(100 * SEC, heard.get(0));
        });
        test("onfinish event is not fired when paused", () -> {
            Animation animation = plain();
            List<Double> heard = heard(animation);
            animation.currentTime(50 * SEC);
            animation.pause();
            ready(animation);
            animation.currentTime(100 * SEC);
            frames(3);
            assertTrue(heard.isEmpty());
        });
        test("onfinish event is not fired when the playbackRate is zero", () -> {
            Animation animation = plain();
            List<Double> heard = heard(animation);
            ready(animation);
            animation.playbackRate(0);
            animation.currentTime(100 * SEC);
            frames(3);
            assertTrue(heard.isEmpty());
        });
        test("onfinish event is not fired when the animation falls out finished state immediately", () -> {
            Animation animation = plain();
            List<Double> heard = heard(animation);
            ready(animation);
            animation.currentTime(100 * SEC);
            animation.currentTime(50 * SEC);
            frames(3);
            assertTrue(heard.isEmpty());
        });
        test("Animation can be restarted from the onfinish event", () -> {
            Animation animation = plain();
            List<CompletionStage<Animation>> readies = new ArrayList<>();
            animation.onFinish.connect(a -> {
                a.play();
                readies.add(a.ready());
            });
            ready(animation);
            readies.add(animation.ready());
            animation.finish();
            frames(2);
            assertNotSame(readies.get(0), readies.get(1));
        });
    }

    private Animation plain() {
        return animate(createDiv(), 100 * SEC);
    }

    private static List<Double> heard(Animation animation) {
        List<Double> heard = new ArrayList<>();
        animation.onFinish.connect(a -> heard.add(a.currentTime()));
        return heard;
    }
}
