package com.crystalgui.application.page.script;

import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;

/**
 * What one entry into a Java page script may spend, counted on its thread: checkpoints (each method entry and backward
 * branch of the script's classes), bytes allocated, and the size of each array it makes. A server's Java has calls to
 * {@link #checkpoint} and {@link #items} written into it by the language mod; nothing else calls them.
 *
 * <pre>{@code
 * try (ScriptBudget.Entry entry = ScriptBudget.enter(ScriptBudget.DEFAULT_STEPS, ScriptBudget.DEFAULT_BYTES)) {
 *     handler.run(value);              // the script's code, checked as it runs
 * } catch (ScriptBudget.Exceeded over) {
 *     // stop the script for the session
 * }
 * }</pre>
 *
 * <ul>
 *   <li>{@link Exceeded} is an {@code Error}, and a server's script is refused at load if it catches {@code Throwable},
 *       {@code Error} or this type, so it cannot swallow its own stop.</li>
 *   <li>Outside an entry the checks do nothing: a host calling the script's class never counts.</li>
 *   <li>Entries nest: a host function the script calls may run another of its handlers, on the same spend.</li>
 * </ul>
 */
public final class ScriptBudget {

    /** Checkpoints one entry may pass. */
    public static final long DEFAULT_STEPS = 2_000_000;
    /** Bytes one entry may allocate. */
    public static final long DEFAULT_BYTES = 32L << 20;
    /** The most items one array a script makes may hold. */
    public static final int MAX_ITEMS = 1 << 20;

    private static final ThreadMXBean THREADS = ManagementFactory.getThreadMXBean();
    private static final ThreadLocal<Spend> SPEND = new ThreadLocal<>();
    /** How many checkpoints between two looks at the thread's allocation. */
    private static final int POLL_EVERY = 4;

    private ScriptBudget() {
    }

    private static final class Spend {
        final long steps, bytes, allocatedAtStart;
        long passed;
        int depth;

        Spend(long steps, long bytes) {
            this.steps = steps;
            this.bytes = bytes;
            this.allocatedAtStart = allocated();
        }
    }

    /** An entry's budget ran out. */
    public static final class Exceeded extends Error {
        Exceeded(String why) {
            super(why, null, false, false);
        }
    }

    /** One entry, closed as the call returns. */
    public static final class Entry implements AutoCloseable {
        private final boolean outermost;

        Entry(boolean outermost) {
            this.outermost = outermost;
        }

        @Override
        public void close() {
            Spend spend = SPEND.get();
            if (spend == null) return;
            if (outermost) {
                SPEND.remove();
                // AS IT RETURNS TOO: one library call can allocate between two checkpoints
                check(spend);
            } else {
                spend.depth--;
            }
        }
    }

    /** Opens an entry on this thread, or joins the one open. */
    public static Entry enter(long steps, long bytes) {
        Spend open = SPEND.get();
        if (open != null) {
            open.depth++;
            return new Entry(false);
        }
        SPEND.set(new Spend(steps, bytes));
        return new Entry(true);
    }

    /** Whether this JVM can measure a thread's allocation: where it cannot, no server Java runs. */
    public static boolean measured() {
        return allocated() >= 0;
    }

    /** Written at every method entry and backward branch of a server's Java. */
    public static void checkpoint() {
        Spend spend = SPEND.get();
        if (spend == null) return;
        if (++spend.passed > spend.steps) throw new Exceeded("it ran " + spend.passed + " steps in one call");
        if ((spend.passed & (POLL_EVERY - 1)) == 0) check(spend);
    }

    /** Written before every array a server's Java makes: its length, checked before the array exists. */
    public static int items(int count) {
        if (SPEND.get() != null && (count < 0 || count > MAX_ITEMS)) throw new Exceeded("an array of " + count + " items");
        return count;
    }

    private static void check(Spend spend) {
        if (spend.allocatedAtStart < 0) return;
        long used = allocated() - spend.allocatedAtStart;
        if (used > spend.bytes) throw new Exceeded("it allocated " + (used >> 20) + " MB in one call");
    }

    private static long allocated() {
        if (THREADS instanceof com.sun.management.ThreadMXBean sun && sun.isThreadAllocatedMemorySupported()) {
            if (!sun.isThreadAllocatedMemoryEnabled()) sun.setThreadAllocatedMemoryEnabled(true);
            return sun.getThreadAllocatedBytes(Thread.currentThread().getId());
        }
        return -1;
    }
}
