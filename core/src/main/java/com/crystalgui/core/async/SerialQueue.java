package com.crystalgui.core.async;

import com.crystalgraphics.job.CgJobKey;
import com.crystalgraphics.job.CgJobLane;
import com.crystalgui.core.CrystalGuiCore;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

/**
 * Tasks run off the caller's thread, one at a time, in the order they were asked for: writes to a store, file
 * work for a connection.
 *
 * <pre>{@code
 * SerialQueue writes = SerialQueue.on(JobScheduler::shared);
 * writes.run(() -> storage.write(name, text));   // returns at once
 * writes.flush();                                // before reading what was written, or on close
 * }</pre>
 *
 * <p>A read that must see a queued write calls {@link #flush()} first. A task that throws is logged and the rest
 * still run.</p>
 */
public final class SerialQueue {

    private final Deque<Runnable> waiting = new ArrayDeque<>();
    /** Held while tasks run, so a flush and the worker never run two at once or out of order. */
    private final ReentrantLock running = new ReentrantLock();
    private final AtomicBoolean scheduled = new AtomicBoolean();
    private final Supplier<JobScheduler> jobs;

    private SerialQueue(Supplier<JobScheduler> jobs) {
        this.jobs = jobs;
    }

    /** Runs each task where it is asked for: a test, or work that costs nothing. */
    public static SerialQueue inline() {
        return new SerialQueue(null);
    }

    /** Runs tasks on {@code jobs}' workers. Whoever owns that scheduler drains it. */
    public static SerialQueue on(Supplier<JobScheduler> jobs) {
        return new SerialQueue(Objects.requireNonNull(jobs, "jobs"));
    }

    public void run(Runnable task) {
        if (jobs == null) {
            task.run();
            return;
        }
        synchronized (waiting) {
            waiting.add(task);
        }
        if (scheduled.compareAndSet(false, true)) {
            jobs.get().job(CgJobKey.of(this, "serial"), CgJobLane.LATENCY, context -> {
                scheduled.set(false);
                flush();
                return null;
            }).submit();
        }
    }

    /** Runs everything waiting, on this thread. */
    public void flush() {
        running.lock();
        try {
            while (true) {
                Runnable next;
                synchronized (waiting) {
                    next = waiting.poll();
                }
                if (next == null) return;
                try {
                    next.run();
                } catch (RuntimeException failed) {
                    CrystalGuiCore.LOGGER.warn("[cgui] a queued task failed", failed);
                }
            }
        } finally {
            running.unlock();
        }
    }
}
