package com.crystalgui.gauntlet;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Two screens' frame cost measured in rounds of vanilla's, ours, ours, vanilla's and back (ABBA BAAB), so a client's
 * drift falls on both sides alike: the steady frames pooled per screen, compared by their medians.
 *
 * <pre>{@code
 * FrameCost cost = new FrameCost();
 * cost.add(FrameCost.ROUNDS[round], seconds * 1000f);   // each steady frame of a round
 * check("inventory.frames", cost.within(0.5f), cost.describe("the filled inventory"));
 * }</pre>
 */
final class FrameCost {

    /** The rounds, true for vanilla's screen: eight, as four could not resolve half a millisecond on a busy machine. */
    static final boolean[] ROUNDS = {true, false, false, true, false, true, true, false};
    /** Seconds a round's screen is measured. */
    static final double ROUND_SECONDS = 2.5;

    private final List<Float> vanilla = new ArrayList<>(), ours = new ArrayList<>();

    void add(boolean vanillas, float ms) {
        (vanillas ? vanilla : ours).add(ms);
    }

    /** Whether there are enough frames to say. */
    boolean measured() {
        return vanilla.size() >= 10 && ours.size() >= 10;
    }

    /** Whether ours costs no more than vanilla's, give or take {@code slackMs} on the median. */
    boolean within(float slackMs) {
        return middle(ours) <= middle(vanilla) + slackMs;
    }

    String describe(String what) {
        return String.format(Locale.ROOT, "%s: vanilla median %.2f ms, ours %.2f (%d and %d frames, four rounds each, ABBA BAAB)",
                what, middle(vanilla), middle(ours), vanilla.size(), ours.size());
    }

    void clear() {
        vanilla.clear();
        ours.clear();
    }

    private static float middle(List<Float> frames) {
        if (frames.isEmpty()) return 0f;
        List<Float> sorted = new ArrayList<>(frames);
        Collections.sort(sorted);
        return sorted.get(sorted.size() / 2);
    }
}
