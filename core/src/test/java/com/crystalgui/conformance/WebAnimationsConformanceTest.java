package com.crystalgui.conformance;

import java.io.IOException;

import org.junit.Test;

import com.crystalgui.conformance.waapi.WaapiSuite;

/** The web platform's Web Animations tests, the ones rewritten in Java so far. */
public class WebAnimationsConformanceTest {

    @Test
    public void webAnimations() throws IOException {
        Score score = new Score("webanimations");
        WaapiSuite.play(score);
        score.hold();
    }
}
