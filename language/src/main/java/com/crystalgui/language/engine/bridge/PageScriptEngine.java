package com.crystalgui.language.engine.bridge;

import java.util.Map;
import java.util.function.Function;

/**
 * A server's page script, run behind the band bridge: what a document's {@code script} becomes on a client. Its facade
 * crosses as JDK types only, and nothing of the engine's or the host's reaches the script but that facade.
 *
 * <pre>{@code
 * PageScriptEngine js = host.adapter("com.crystalgui.language.js.rhino.page.RhinoPageScripts", PageScriptEngine.class);
 * PageScriptEngine.Instance script = js.load("mybank:ui/scripts/interest.js", source, facade, PageScriptEngine.Budget.DEFAULT);
 * script.call(handler, new Object[] {42.0});      // a function the script handed the facade, under the budget
 * }</pre>
 *
 * <ul>
 *   <li>The facade is a map of names to values: a {@code Function<Object[], Object>} is a host function, a map is
 *       an object of more names. Values crossing either way are {@code null}, {@link Boolean}, {@link Number},
 *       {@link String}, {@link java.util.List} and {@link Map} of those; a function the script hands back arrives as
 *       an opaque handle {@link Instance#call} takes.</li>
 *   <li>Every entry into the script (its top level, each {@link Instance#call}) runs under {@link Budget}; one over it
 *       throws {@link Stopped}, and the instance refuses every call after.</li>
 *   <li>A script that will not compile, or reaches for what it may not, throws {@link Refused} from {@link #load}.</li>
 * </ul>
 */
public interface PageScriptEngine {

    /** Compiles {@code source} and runs its top level with {@code facade} as its only globals beside the language's own. */
    Instance load(String name, String source, Map<String, Object> facade, Budget budget);

    /** A loaded script: its handlers, callable under its budget. */
    interface Instance {
        /**
         * Calls {@code handle}, a function the script handed the facade, with {@code args}; its answer as JDK values.
         *
         * @throws Stopped  over the budget, or this instance stopped before
         * @throws Failed   the script threw
         */
        Object call(Object handle, Object[] args);

        /** Whether a budget stopped it. */
        boolean stopped();
    }

    /** What one entry into a script may spend. */
    final class Budget {
        /** The engine's defaults: what an event handler of a UI needs, with room. */
        public static final Budget DEFAULT = new Budget(2_000_000, 32L << 20, 256);

        /** Interpreted instructions (JavaScript) or checkpoints (Java) a call may run. */
        public final long steps;
        /** Bytes a call may allocate on its thread. */
        public final long allocated;
        /** How deep a call may nest. */
        public final int depth;

        public Budget(long steps, long allocated, int depth) {
            this.steps = steps;
            this.allocated = allocated;
            this.depth = depth;
        }
    }

    /** A budget ran out: the script is stopped for good. Its message names what ran out. */
    final class Stopped extends RuntimeException {
        public Stopped(String message) {
            super(message);
        }
    }

    /** The script threw; its message and the script's line. */
    final class Failed extends RuntimeException {
        public Failed(String message) {
            super(message);
        }
    }

    /** The script was refused before it ran: a compile error, or a reach it may not make. */
    final class Refused extends RuntimeException {
        public Refused(String message) {
            super(message);
        }
    }

    /** A host function, as the facade holds one. */
    interface HostFunction extends Function<Object[], Object> {
    }
}
