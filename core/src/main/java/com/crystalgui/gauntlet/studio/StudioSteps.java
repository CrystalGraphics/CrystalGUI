package com.crystalgui.gauntlet.studio;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BooleanSupplier;

/**
 * Things to do one after another, each asked once a frame until it answers true: a batch has one list, and each of its
 * cards has one of its own, so cards set up side by side.
 *
 * <pre>{@code
 * StudioSteps steps = new StudioSteps();
 * steps.then("open the window", () -> open());                 // then a frame for it to show
 * steps.until("the window is in place", () -> inPlace());
 * // once a frame:
 * if (steps.run(seconds)) finished();
 * }</pre>
 *
 * <p>A step may add more at the end while it runs. One that takes too long throws {@link StudioFault}.</p>
 */
final class StudioSteps {

    /** Seconds of the wall a step has before its shot fails. */
    static final double SECONDS = 20;

    private record Step(String name, double seconds, int after, BooleanSupplier done) {
    }

    private final Deque<Step> steps = new ArrayDeque<>();
    private double spent;
    /** What each step cost: wall milliseconds and frames, from when it reached the front. Null unless asked for. */
    private Map<String, long[]> costs;
    private long reached;
    private int wait;
    /** What a step is waiting for, where it can say: the reason it gives when it runs out of time. */
    String waitingFor = "";

    /** {@code work}, then a frame for what it changed to show. */
    void then(String name, BooleanSupplier work) {
        add(name, SECONDS, 1, work);
    }

    /** Waits for {@code done}, and goes on the frame it answers. */
    void until(String name, BooleanSupplier done) {
        add(name, SECONDS, 0, done);
    }

    void add(String name, double seconds, int framesAfter, BooleanSupplier done) {
        steps.add(new Step(name, seconds, framesAfter, done));
    }

    /** Frames to let pass before the next step is asked; for use from inside one. */
    void pause(int frames) {
        wait = Math.max(wait, frames);
    }

    /** From here, notes what each step costs, and answers it when asked: for finding where a batch's time goes. */
    String costs() {
        StringBuilder out = new StringBuilder();
        if (costs != null) {
            costs.forEach((name, cost) -> out.append(String.format("%n    %6d ms %4d frames  %s",
                    cost[0] / 1_000_000, cost[1], name)));
        }
        costs = new LinkedHashMap<>();
        reached = 0;
        return out.toString();
    }

    private void spend(String name, boolean over) {
        if (costs == null) return;
        long now = System.nanoTime();
        // A card's id in brackets and any number are dropped, so a step's name adds up across cards and frames
        int card = name.indexOf(" (");
        String kind = (card < 0 ? name : name.substring(0, card)).replaceAll("[0-9]+", "#");
        long[] cost = costs.computeIfAbsent(kind, k -> new long[2]);
        if (reached != 0) cost[0] += now - reached;
        if (!over) cost[1]++;
        reached = now;
    }

    /** One frame. True once there is nothing left to do. */
    boolean run(double seconds) {
        if (wait > 0) {
            wait--;
            if (!steps.isEmpty()) spend("(frames after a step)", false);
            return false;
        }
        // As many as can go this frame: a step that changed nothing costs no frame
        while (true) {
            Step step = steps.peek();
            if (step == null) return true;
            if (step.done().getAsBoolean()) {
                spend(step.name(), true);
                steps.remove(step);
                spent = 0;
                waitingFor = "";
                wait = Math.max(wait, step.after());
                if (wait > 0) return false;
                continue;
            }
            spend(step.name(), false);
            spent += seconds;
            if (spent > step.seconds()) {
                throw new StudioFault("'" + step.name() + "' took longer than " + (int) step.seconds() + " seconds"
                        + (waitingFor.isEmpty() ? "" : ": " + waitingFor));
            }
            return false;
        }
    }

    boolean isEmpty() {
        return steps.isEmpty();
    }

    void clear() {
        steps.clear();
        spent = 0;
        wait = 0;
        waitingFor = "";
    }

    @Override
    public String toString() {
        Step step = steps.peek();
        return step == null ? "no step" : "'" + step.name() + "' for " + (int) spent + " s of " + (int) step.seconds()
                + (waitingFor.isEmpty() ? "" : ": " + waitingFor);
    }
}
