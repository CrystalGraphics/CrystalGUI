package com.crystalgui.fs.client;

import com.crystalgraphics.job.CgJobKey;
import com.crystalgraphics.job.CgJobLane;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.core.async.JobScheduler;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Writes to the client's own stores, run off the caller's thread and always in the order they were asked for.
 *
 * <pre>{@code
 * StoreQueue writes = StoreQueue.background();
 * writes.run(() -> storage.write(name, text));   // returns at once
 * writes.flush();                                // before reading what was written, or on close
 * }</pre>
 *
 * <p>Call {@link #flush()} before a read, or the read may miss a write still waiting.</p>
 */
final class StoreQueue {

    private final Deque<Runnable> waiting = new ArrayDeque<>();
    /** Held while writes run, so a flush and the worker never run two at once or out of order. */
    private final ReentrantLock running = new ReentrantLock();
    private final AtomicBoolean scheduled = new AtomicBoolean();
    private final boolean inline;

    private StoreQueue(boolean inline) {
        this.inline = inline;
    }

    /** Runs each write where it is asked for: a test, or a store that costs nothing. */
    static StoreQueue inline() {
        return new StoreQueue(true);
    }

    /** Runs writes on the job pool, and finishes any left over when the process exits. */
    static StoreQueue background() {
        StoreQueue queue = new StoreQueue(false);
        Runtime.getRuntime().addShutdownHook(new Thread(queue::flush, "cgui-store-flush"));
        return queue;
    }

    void run(Runnable write) {
        if (inline) {
            write.run();
            return;
        }
        synchronized (waiting) {
            waiting.add(write);
        }
        if (scheduled.compareAndSet(false, true)) {
            JobScheduler.shared().job(CgJobKey.of(this, "write"), CgJobLane.BACKGROUND, context -> {
                scheduled.set(false);
                flush();
                return null;
            }).submit();
        }
    }

    /** Runs everything waiting, on this thread. */
    void flush() {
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
                    CrystalGuiCore.LOGGER.warn("[cgui] a backup or history write failed", failed);
                }
            }
        } finally {
            running.unlock();
        }
    }
}
