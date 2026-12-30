package com.crystalgui.fs.server;

import com.crystalgraphics.platform.service.CgGameThreads;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.core.async.JobScheduler;
import com.crystalgui.core.async.SerialQueue;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * The server's file thread: disk work runs off the server's tick, one piece at a time, and what follows it runs
 * back on the tick.
 *
 * <pre>{@code
 * FileLane files = FileLane.background();
 * files.run(() -> { String etag = write(); files.onServer(() -> reply(etag)); });
 * files.deliver();   // every server tick
 * files.finish();    // before the server stops
 * }</pre>
 *
 * <p>One thread for every connection, so a check and the write that follows it are never split by another's.</p>
 */
public final class FileLane {

    private final SerialQueue work;
    /** The work's own scheduler: a dedicated server has no frame to drain the shared one. */
    private final JobScheduler jobs;
    private final Queue<Runnable> back = new ConcurrentLinkedQueue<>();

    private FileLane(SerialQueue work, JobScheduler jobs) {
        this.work = work;
        this.jobs = jobs;
    }

    /** Everything runs where it is asked for. */
    public static FileLane inline() {
        return new FileLane(SerialQueue.inline(), null);
    }

    public static FileLane background() {
        JobScheduler jobs = new JobScheduler();
        return new FileLane(SerialQueue.on(() -> jobs), jobs);
    }

    void run(Runnable onFileThread) {
        work.run(onFileThread);
    }

    /** Runs {@code then} on the server's thread: posted to it, or at the next {@link #deliver} where none is bound. */
    void onServer(Runnable then) {
        if (jobs == null) {
            then.run();
            return;
        }
        back.add(then);
        CgGameThreads.Binding server = CgGameThreads.server();
        // From the file thread only: a game's executor runs its own thread's work at once, inside whatever is delivering
        if (server != null && server.isAvailable() && !server.isCurrent()) server.execute(this::deliver);
    }

    /** Runs what finished work left for the server thread. */
    public void deliver() {
        if (jobs == null) return;
        jobs.drain();
        for (Runnable next = back.poll(); next != null; next = back.poll()) {
            try {
                next.run();
            } catch (RuntimeException failed) {
                CrystalGuiCore.LOGGER.error("[cgui-fs] could not finish a file request", failed);
            }
        }
    }

    /** Waits for the work still queued, and delivers it. */
    public void finish() {
        work.flush();
        deliver();
    }
}
