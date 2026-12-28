package com.crystalgui.conformance.waapi;

import java.util.List;

import com.crystalgui.conformance.Score;

/** The rewritten pages, played into a score. */
public final class WaapiSuite {

    private WaapiSuite() {
    }

    public static void play(Score score) {
        List<WaapiPage> pages = List.of(new PlayStates(), new CancelingAnAnimation(), new FinishingAnAnimation(),
                new PlayingAnAnimation(), new PausingAnAnimation(), new ReversingAnAnimation());
        for (WaapiPage page : pages) {
            for (WaapiPage.Case each : page.cases) {
                score.check(page.path, each.name(), () -> {
                    page.fresh();
                    try {
                        each.body().run();
                        return null;
                    } catch (AssertionError e) {
                        return String.valueOf(e.getMessage());
                    }
                });
            }
        }
    }
}
