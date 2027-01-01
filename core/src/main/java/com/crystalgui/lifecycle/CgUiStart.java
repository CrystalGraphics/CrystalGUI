package com.crystalgui.lifecycle;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

import javax.annotation.Nullable;

import com.crystalgraphics.job.CgJob;
import com.crystalgraphics.job.CgJobLane;
import com.crystalgraphics.loading.task.CgLoadPlan;
import com.crystalgui.app.frameprofiler.ProfilerSettings;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.desktop.manager.SessionRecord;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.theme.ThemeRegistry;
import com.crystalgui.ui.dom.UIElementRegistry;

/**
 * CrystalGUI's start, on workers ahead of the first UI: the style properties declared, every widget kind registered,
 * the user-agent stylesheet parsed and the built-in themes registered (a host calling this ships the workbench, whose
 * theme picker registers them at its first use anyway). Half a second to two on the render thread otherwise, at the first UI built;
 * started at a host's client install, it runs while the host loads, as the loading screen's task {@code crystalgui:start}.
 *
 * <pre>{@code
 * CgUiStart.ahead();                     // a host's client install, as early as it can: any thread, once
 * if (CgUiStart.done()) buildFirstUi();  // a host with frames to draw meanwhile asks
 * CgUiStart.await();                     // one with none waits, before it builds its first UI
 * }</pre>
 *
 * <ul>
 *   <li>Everything it runs also starts itself at its first use, so a host that never calls it pays the start there.</li>
 *   <li>GL-free, so it may run before the graphics start; nothing in it touches a texture or a material.</li>
 *   <li>Build no UI on another thread while it runs: a widget's class initialising beside it could wait on a class it
 *       holds. {@link #await} first, or ask {@link #done}.</li>
 * </ul>
 */
public final class CgUiStart {

    @Nullable private static CompletableFuture<Void> started;

    private CgUiStart() {
    }

    /** Starts it on background workers, the first call; the start either way. */
    public static synchronized CompletableFuture<Void> ahead() {
        if (started == null) {
            CgLoadPlan.Span task = CgLoadPlan.get().begin("crystalgui:start");
            started = run().whenComplete((done, failed) -> task.close());
        }
        return started;
    }

    /** Whether it has ended, or was never started. Any thread. */
    public static synchronized boolean done() {
        return started == null || started.isDone();
    }

    /** Waits for it, if it was started. */
    public static void await() {
        CompletableFuture<Void> f;
        synchronized (CgUiStart.class) {
            f = started;
        }
        if (f != null) f.join();
    }

    private static CompletableFuture<Void> run() {
        long begun = System.nanoTime();
        Executor worker = CgJob.executor(CgJobLane.BACKGROUND);
        return CompletableFuture.supplyAsync(() -> step("style properties", () -> touch(StylePropertyRegistry.class)), worker)
                .thenCompose(properties -> {
                    // SIDE BY SIDE, which holds only while neither names the other's classes: nothing in style/ reads
                    // the element registry or a widget, so no two class initializers can wait on each other
                    CompletableFuture<String> widgets = CompletableFuture.supplyAsync(
                            () -> step("widget kinds", UIElementRegistry::bootstrap), worker);
                    CompletableFuture<String> sheet = CompletableFuture.supplyAsync(
                            () -> step("user-agent sheet", () -> touch(StyleSheet.class)), worker);
                    return widgets.thenCombine(sheet, (w, s) -> properties + w + s);
                })
                .thenAcceptAsync(took -> {
                    took += step("built-in themes", ThemeRegistry::registerBuiltins);
                    // The first screen's open read it on the render thread: 146 ms of class loading
                    took += step("desktop record", SessionRecord::ahead);
                    // The frame profiler's autostart reads them at the same open: 136 ms more
                    took += step("profiler settings", () -> touch(ProfilerSettings.class));
                    CrystalGuiCore.LOGGER.info("[start] CrystalGUI, on workers:{} ({} ms)", took,
                            (System.nanoTime() - begun) / 1_000_000L);
                }, worker);
    }

    /** One part, timed; a failure is logged and left to that part's own first use, which reports it again. */
    private static String step(String what, Runnable part) {
        long at = System.nanoTime();
        try {
            part.run();
        } catch (RuntimeException | LinkageError e) {
            CrystalGuiCore.LOGGER.warn("CrystalGUI's start: {} failed ahead; it starts at its first use", what, e);
        }
        return " " + what + " " + (System.nanoTime() - at) / 1_000_000L;
    }

    /** {@code type}'s class initializer, run now. */
    private static void touch(Class<?> type) {
        try {
            Class.forName(type.getName(), true, type.getClassLoader());
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException(e);
        }
    }
}
