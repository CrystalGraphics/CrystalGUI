package com.crystalgui.language.run.view;

import com.crystalgraphics.serialization.CgStateMap;
import com.crystalgui.fs.Resource;
import com.crystalgui.workbench.extension.SessionSlice;
import com.google.gson.JsonElement;

import javax.annotation.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The script Run runs whatever is in front, chosen in the title bar, or none for the file in front. Kept with the
 * workbench's session, with the scripts run lately.
 *
 * <pre>{@code
 * target.choose(Resource.of(path));     // Run and Shift+F10 now run it from any file
 * target.choose(null);                  // and now the file in front
 * }</pre>
 *
 * <p>Any thread: a script reports its failure on its own.</p>
 */
public final class RunTarget implements SessionSlice {

    /** Why a script isn't doing what it should. */
    public enum Failure {
        /** Its code doesn't compile. */
        COMPILE,
        /** It threw, or wasn't allowed to run. */
        RUN
    }

    private static final int MOST_RECENT = 10;
    private static final String TARGET = "runTarget", RECENT = "runRecent", PATH = "path";

    @Nullable private Resource chosen;
    private final List<Resource> recent = new ArrayList<>();
    private final Map<Resource, Failure> failures = new HashMap<>();
    private int version;

    /** The script chosen, or null while Run follows the file in front. */
    @Nullable
    public synchronized Resource chosen() {
        return chosen;
    }

    public synchronized void choose(@Nullable Resource script) {
        chosen = script;
        if (script != null) remember(script);
        version++;
    }

    /** What to offer: scripts run or chosen lately, newest first. */
    public synchronized List<Resource> recent() {
        return List.copyOf(recent);
    }

    /** Counts changes, so a reader can compare a number each frame. */
    public synchronized int version() {
        return version;
    }

    /** {@code script} compiled, and is about to run. */
    synchronized void ran(Resource script) {
        remember(script);
        failures.remove(script);
        version++;
    }

    synchronized void failed(Resource script, Failure why) {
        failures.put(script, why);
        version++;
    }

    /** What went wrong the last time {@code script} was run, or null. */
    @Nullable
    public synchronized Failure failureOf(@Nullable Resource script) {
        return failures.get(script);
    }

    /** Follows a renamed file. */
    synchronized void retarget(Resource from, Resource to) {
        if (from.equals(chosen)) chosen = to;
        int at = recent.indexOf(from);
        if (at >= 0) recent.set(at, to);
        Failure why = failures.remove(from);
        if (why != null) failures.put(to, why);
        version++;
    }

    /** Lets go of a file that was deleted. */
    synchronized void forget(Resource file) {
        if (file.equals(chosen)) chosen = null;
        recent.remove(file);
        failures.remove(file);
        version++;
    }

    private void remember(Resource script) {
        recent.remove(script);
        recent.add(0, script);
        while (recent.size() > MOST_RECENT) recent.remove(recent.size() - 1);
    }

    @Override
    public String id() {
        return ScriptWorkbench.ID;
    }

    @Override
    public synchronized void write(CgStateMap<JsonElement> into) {
        if (chosen != null) into.putString(TARGET, chosen.toString());
        into.putList(RECENT, recent, (entry, script) -> entry.putString(PATH, script.toString()));
    }

    @Override
    public synchronized void read(CgStateMap<JsonElement> from) {
        chosen = parsed(from.getString(TARGET, ""));
        recent.clear();
        for (String each : from.getList(RECENT, entry -> entry.getString(PATH, ""))) {
            Resource script = parsed(each);
            if (script != null) recent.add(script);
        }
        version++;
    }

    @Nullable
    private static Resource parsed(String written) {
        if (written.isEmpty()) return null;
        try {
            Resource script = Resource.parse(written);
            return script.asPath() == null ? null : script;
        } catch (RuntimeException unreadable) {
            return null;
        }
    }
}
