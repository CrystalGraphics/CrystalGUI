package com.crystalgui.language.run;

import com.crystalgraphics.job.reply.CgReply;
import com.crystalgui.application.Application;
import com.crystalgui.application.ApplicationRegistry;
import com.crystalgui.application.ApplicationRuntime;
import com.crystalgui.application.ApplicationView;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.fs.Resource;

import javax.annotation.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The applications scripts have open: what keeps a script running once its code has returned, and what stopping it
 * closes. Any thread.
 */
final class ScriptApps {

    private static final class Held {
        Resource script;
        /** Null until it has opened. */
        @Nullable Application application;
        @Nullable ApplicationRuntime runtime;
        @Nullable Connection watch;
        /** Its script was stopped, perhaps before it had opened. */
        boolean closing;
    }

    private final List<Held> held = new ArrayList<>();
    @Nullable private RunSessions sessions;
    @Nullable private Connection renames;

    synchronized void reportTo(@Nullable RunSessions sessions) {
        if (renames != null) renames.disconnect();
        this.sessions = sessions;
        renames = sessions == null ? null : sessions.onDidRetarget.connect(this::retarget);
    }

    private synchronized void retarget(Resource from, Resource to) {
        for (Held one : held) if (one.script.equals(from)) one.script = to;
    }

    /** {@code script} is opening an application. Counted from now, since its code may return before it has opened. */
    void opening(Resource script, CgReply<ApplicationView> opening) {
        Held one = new Held();
        one.script = script;
        RunSessions told;
        synchronized (this) {
            held.add(one);
            told = sessions;
        }
        if (told != null) told.opened(script);
        opening.then(view -> opened(one, view)).onError(failed -> gone(one));
    }

    private void opened(Held one, ApplicationView view) {
        ApplicationRuntime runtime = view.app().runtime();
        runtime.host().execute(() -> {
            boolean close;
            synchronized (this) {
                one.application = view.application();
                one.runtime = runtime;
                close = one.closing;
            }
            ApplicationRegistry registry = runtime.applications();
            one.watch = registry.onDidChange.connect(() -> look(one));
            look(one);
            if (close) runtime.host().close(view.application());
        });
    }

    private void look(Held one) {
        if (one.runtime.applications().lifeOf(one.application) == ApplicationRegistry.Life.DESTROYED) gone(one);
    }

    private void gone(Held one) {
        RunSessions told;
        synchronized (this) {
            if (!held.remove(one)) return;
            told = sessions;
        }
        if (one.watch != null) one.watch.disconnect();
        if (told != null) told.closed(one.script);
    }

    synchronized boolean any() {
        return !held.isEmpty();
    }

    synchronized boolean any(Resource script) {
        for (Held one : held) if (one.script.equals(script)) return true;
        return false;
    }

    /** The scripts with an application open. */
    synchronized Set<Resource> scripts() {
        Set<Resource> found = new HashSet<>();
        for (Held one : held) found.add(one.script);
        return found;
    }

    /** Closes everything {@code script} has open, as each window's own button would. Whether there was anything. */
    boolean close(Resource script) {
        List<Held> going = new ArrayList<>();
        RunSessions told;
        synchronized (this) {
            for (Held one : held) {
                if (!one.script.equals(script)) continue;
                one.closing = true;
                going.add(one);
            }
            told = sessions;
        }
        if (going.isEmpty()) return false;
        if (told != null) told.set(script, RunState.STOPPED);
        for (Held one : going) {
            ApplicationRuntime runtime = one.runtime;
            if (runtime != null) runtime.host().execute(() -> runtime.host().close(one.application));
        }
        return true;
    }
}
