package com.crystalgui.harness;

import com.crystalgraphics.job.reply.CgReply;
import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.Resource;
import com.crystalgui.workbench.Workbench;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * Times the file actions of an open editor: how long the server takes to answer, and how long until the
 * explorer's model shows the change.
 *
 * <pre>{@code
 * FileActionProbe probe = new FileActionProbe(editor.workbench(), "scratch");
 * onEditor(probe::frame);   // every host frame, on the editor's thread
 * if (probe.done()) running = false;
 * }</pre>
 *
 * <p>Creates, reads, renames and deletes a file of its own {@value #ROUNDS} times and prints
 * {@code [actions]} lines. Add delay with {@code -Dcrystalgraphics.net.latency}.</p>
 */
public final class FileActionProbe {

    private static final int ROUNDS = 20;
    private static final int WARMUP = 120;

    private final Workbench workbench;
    private final CgPath root;
    private final Map<String, List<double[]>> results = new LinkedHashMap<>();

    private int frames;
    private int wait = WARMUP;
    private int step;
    private int round;
    private String running;
    private long started;
    private double answered = -1;
    private double seen = -1;
    private int seenFrame;
    private int startedFrame;
    private BooleanSupplier shown;
    private volatile boolean done;

    public FileActionProbe(Workbench workbench, String project) {
        this.workbench = workbench;
        this.root = CgPath.of(project, "");
    }

    public boolean done() {
        return done;
    }

    public void frame() {
        if (done) return;
        frames++;
        if (running != null) {
            // The listing may change before the answer or after it
            if (seen < 0 && shown.getAsBoolean()) see();
            if (answered >= 0 && seen >= 0) finish();
            return;
        }
        if (--wait > 0) return;
        next();
    }

    private void next() {
        CgPath made = root.resolve("probe-" + round + ".txt");
        CgPath moved = root.resolve("probe-" + round + "-renamed.txt");
        byte[] content = "probe\n".getBytes(StandardCharsets.UTF_8);
        switch (step) {
            case 0 -> start("create", () -> workbench.files().create(Resource.of(made), content), () -> listed(made));
            case 1 -> start("read", () -> workbench.files().readWhole(Resource.of(made)), () -> answered >= 0);
            case 2 -> start("read again", () -> workbench.files().readWhole(Resource.of(made)), () -> answered >= 0);
            case 3 -> start("rename", () -> workbench.files().rename(Resource.of(made), Resource.of(moved), false),
                    () -> listed(moved) && !listed(made));
            default -> start("delete", () -> workbench.files().delete(Resource.of(moved)), () -> !listed(moved));
        }
    }

    private boolean listed(CgPath path) {
        return workbench.projects().children(root).contains(path);
    }

    private void start(String name, Supplier<? extends CgReply<?>> action, BooleanSupplier visible) {
        running = name;
        shown = visible;
        answered = -1;
        seen = -1;
        startedFrame = frames;
        started = System.nanoTime();
        action.get()
                .then(answer -> answered = millis())
                .onError(error -> {
                    System.out.println("[actions] " + name + " failed: " + error);
                    done = true;
                });
    }

    private void see() {
        seen = millis();
        seenFrame = frames;
    }

    private double millis() {
        return (System.nanoTime() - started) / 1e6;
    }

    private void finish() {
        results.computeIfAbsent(running, key -> new ArrayList<>()).add(new double[] {
                answered, seen, seenFrame - startedFrame});
        running = null;
        // A different gap each time, so actions start at different points of the server's tick
        wait = 7 + (round * 3 + step) % 5;
        if (++step < 5) return;
        step = 0;
        if (++round == ROUNDS) report();
    }

    private void report() {
        System.out.println("[actions] " + ROUNDS + " rounds; median (worst) from input");
        for (Map.Entry<String, List<double[]>> each : results.entrySet()) {
            System.out.printf(Locale.ROOT, "[actions] %-10s reply %s ms, shown %s ms, %s frames%n", each.getKey(),
                    spread(each.getValue(), 0), spread(each.getValue(), 1), spread(each.getValue(), 2));
        }
        done = true;
    }

    private static String spread(List<double[]> rows, int column) {
        List<Double> values = new ArrayList<>(rows.size());
        for (double[] row : rows) values.add(row[column]);
        Collections.sort(values);
        return String.format(Locale.ROOT, "%.0f (%.0f)", values.get(values.size() / 2), values.get(values.size() - 1));
    }
}
