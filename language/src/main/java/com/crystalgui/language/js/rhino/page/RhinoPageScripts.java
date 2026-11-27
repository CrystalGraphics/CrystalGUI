package com.crystalgui.language.js.rhino.page;

import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import org.mozilla.javascript.BaseFunction;
import org.mozilla.javascript.Callable;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.ContextFactory;
import org.mozilla.javascript.EvaluatorException;
import org.mozilla.javascript.JavaScriptException;
import org.mozilla.javascript.NativeArray;
import org.mozilla.javascript.RhinoException;
import org.mozilla.javascript.Script;
import org.mozilla.javascript.ScriptRuntime;
import org.mozilla.javascript.Scriptable;
import org.mozilla.javascript.ScriptableObject;
import org.mozilla.javascript.Undefined;

import com.crystalgui.language.engine.bridge.PageScriptEngine;

/**
 * A server's page script in JavaScript: Rhino's interpreter with no Java in reach, every entry under a budget.
 *
 * <pre>{@code
 * PageScriptEngine js = host.adapter(RhinoPageScripts.class.getName(), PageScriptEngine.class);
 * PageScriptEngine.Instance s = js.load("mybank:ui/scripts/interest.js", "page.on('rate', 'change', v => ...)",
 *         Map.of("page", Map.of("on", (PageScriptEngine.HostFunction) args -> null)), PageScriptEngine.Budget.DEFAULT);
 * }</pre>
 *
 * <ul>
 *   <li>Only the language's safe standard objects and the facade are in scope: no {@code Packages}, {@code java},
 *       {@code Java}, {@code JavaImporter}, no typed arrays, no {@code ArrayBuffer}; the class shutter refuses every
 *       class, so no Java object can be reached even by a slip of ours.</li>
 *   <li>The facade's values are converted at the crossing: a script never holds a Java object, and a host function
 *       never receives a Rhino one.</li>
 *   <li>Built-ins that make large strings or walk long arrays in one native step are checked first (T9 of the step's
 *       review): a native loop runs no instruction the budget could count.</li>
 * </ul>
 */
public final class RhinoPageScripts implements PageScriptEngine {

    /** The longest string a script may make, in chars, and the most items an array it hands a built-in may have. */
    public static final int MAX_STRING = 1 << 20, MAX_ITEMS = 1 << 20;
    /** Instructions between two looks at the budget: small, so a big allocation is seen soon after it is made. */
    private static final int OBSERVE_EVERY = 1000;

    private static final ThreadMXBean THREADS = ManagementFactory.getThreadMXBean();
    private static final Object CALL_KEY = new Object();

    /** What one entry may still spend; on the context, read by the observer. */
    private static final class Spend {
        final PageScriptEngine.Budget budget;
        final long allocatedAtStart;
        long steps;

        Spend(PageScriptEngine.Budget budget) {
            this.budget = budget;
            this.allocatedAtStart = allocated();
        }
    }

    private static final ContextFactory FACTORY = new ContextFactory() {
        @Override
        protected Context makeContext() {
            Context cx = super.makeContext();
            cx.setLanguageVersion(Context.VERSION_ES6);
            cx.setOptimizationLevel(-1);
            cx.setInstructionObserverThreshold(OBSERVE_EVERY);
            cx.setClassShutter(className -> false);
            return cx;
        }

        @Override
        protected void observeInstructionCount(Context cx, int instructionCount) {
            Object at = cx.getThreadLocal(CALL_KEY);
            if (!(at instanceof Spend spend)) return;
            spend.steps += instructionCount;
            if (spend.steps > spend.budget.steps) throw new Budget("it ran " + spend.steps + " instructions in one call");
            long allocated = allocated() - spend.allocatedAtStart;
            if (spend.allocatedAtStart >= 0 && allocated > spend.budget.allocated) {
                throw new Budget("it allocated " + (allocated >> 20) + " MB in one call");
            }
        }
    };

    /** Thrown from the observer: a Java {@code Error}, which a script's {@code catch} never sees. */
    private static final class Budget extends Error {
        Budget(String why) {
            super(why, null, false, false);
        }
    }

    /** Public no-argument: {@code EngineHost.adapter} makes it. */
    public RhinoPageScripts() {
    }

    // this thread's allocated bytes, or -1 where the JVM cannot say
    private static long allocated() {
        if (THREADS instanceof com.sun.management.ThreadMXBean sun && sun.isThreadAllocatedMemorySupported()) {
            if (!sun.isThreadAllocatedMemoryEnabled()) sun.setThreadAllocatedMemoryEnabled(true);
            return sun.getThreadAllocatedBytes(Thread.currentThread().getId());
        }
        return -1;
    }

    /** Whether this JVM can cap a script's allocation; where it cannot, page scripts are refused. */
    public static boolean allocationMeasured() {
        return allocated() >= 0;
    }

    @Override
    public Instance load(String name, String source, Map<String, Object> facade, PageScriptEngine.Budget budget) {
        if (!allocationMeasured()) throw new Refused("this JVM cannot measure a script's allocation, so none runs");
        Page page = new Page(budget);
        page.enter(cx -> {
            Script compiled;
            try {
                compiled = cx.compileString(source, name, 1, null);
            } catch (EvaluatorException bad) {
                throw new Refused(name + ":" + bad.lineNumber() + ": " + bad.details());
            }
            page.scope = scope(cx);
            for (Map.Entry<String, Object> e : facade.entrySet()) {
                ScriptableObject.putProperty(page.scope, e.getKey(), page.toJs(cx, e.getValue()));
            }
            compiled.exec(cx, page.scope);
            return null;
        });
        return page;
    }

    // the language's safe objects, less what makes memory in one native step, plus checked built-ins
    private static ScriptableObject scope(Context cx) {
        ScriptableObject scope = cx.initSafeStandardObjects(null, false);
        for (String gone : new String[] {"ArrayBuffer", "SharedArrayBuffer", "DataView", "Int8Array", "Uint8Array",
                "Uint8ClampedArray", "Int16Array", "Uint16Array", "Int32Array", "Uint32Array", "Float32Array",
                "Float64Array", "BigInt64Array", "BigUint64Array", "Atomics", "WeakRef", "FinalizationRegistry",
                "Packages", "java", "javax", "org", "com", "edu", "net", "getClass", "JavaAdapter", "JavaImporter",
                "Continuation", "XML", "XMLList", "Namespace", "QName", "uneval"}) {
            scope.delete(gone);
        }
        Checked.install(cx, scope);
        return scope;
    }

    /** One loaded script: its scope, its budget, whether it was stopped. */
    private static final class Page implements Instance {
        final PageScriptEngine.Budget budget;
        ScriptableObject scope;
        volatile boolean stopped;

        Page(PageScriptEngine.Budget budget) {
            this.budget = budget;
        }

        @Override
        public boolean stopped() {
            return stopped;
        }

        @Override
        public Object call(Object handle, Object[] args) {
            if (!(handle instanceof Handle h) || h.page != this) throw new Failed("not a function of this script");
            return enter(cx -> {
                Object[] js = new Object[args.length];
                for (int i = 0; i < args.length; i++) js[i] = toJs(cx, args[i]);
                return toHost(h.function.call(cx, scope, scope, js), 0);
            });
        }

        <R> R enter(Function<Context, R> work) {
            if (stopped) throw new Stopped("the script was stopped");
            Context outer = Context.getCurrentContext();
            Context cx = outer != null ? outer : FACTORY.enterContext();
            Object was = cx.getThreadLocal(CALL_KEY);
            try {
                cx.setMaximumInterpreterStackDepth(budget.depth);
                // nested: a host function the script called runs a handler of the same script, on the same spend
                Spend spend = was == null ? new Spend(budget) : null;
                if (spend != null) cx.putThreadLocal(CALL_KEY, spend);
                R answer = work.apply(cx);
                // AS IT RETURNS TOO: one native step (a long string flattened) allocates between two observer ticks
                if (spend != null && spend.allocatedAtStart >= 0 && allocated() - spend.allocatedAtStart > budget.allocated) {
                    throw new Budget("it allocated " + ((allocated() - spend.allocatedAtStart) >> 20) + " MB in one call");
                }
                return answer;
            } catch (Budget over) {
                stopped = true;
                throw new Stopped(over.getMessage());
            } catch (StackOverflowError deep) {
                stopped = true;
                throw new Stopped("it recursed too deeply");
            } catch (OutOfMemoryError big) {
                stopped = true;
                throw new Stopped("it ran out of memory");
            } catch (JavaScriptException thrown) {
                throw new Failed(thrown.details() + " (" + thrown.sourceName() + ":" + thrown.lineNumber() + ")");
            } catch (RhinoException error) {
                if (error.getMessage() != null && error.getMessage().contains("stack depth")) {
                    stopped = true;
                    throw new Stopped("it recursed too deeply");
                }
                throw new Failed(error.details() + " (" + error.sourceName() + ":" + error.lineNumber() + ")");
            } finally {
                if (was == null) cx.removeThreadLocal(CALL_KEY);
                if (outer == null) Context.exit();
            }
        }

        // ── The crossing ──────────────────────────────────────────────────────────────────────────

        @SuppressWarnings("unchecked")
        Object toJs(Context cx, Object value) {
            if (value == null) return null;
            if (value instanceof String || value instanceof Boolean) return value;
            if (value instanceof Number n) return n.doubleValue();
            if (value instanceof Handle h && h.page == this) return h.function;
            if (value instanceof Function<?, ?> f) return new Host((Function<Object[], Object>) f);
            if (value instanceof Map<?, ?> m) {
                Scriptable object = cx.newObject(scope);
                for (Map.Entry<?, ?> e : m.entrySet()) ScriptableObject.putProperty(object, String.valueOf(e.getKey()), toJs(cx, e.getValue()));
                return object;
            }
            if (value instanceof List<?> l) {
                if (l.size() > MAX_ITEMS) throw new Failed("a list of " + l.size() + " items is over the cap");
                Object[] items = new Object[l.size()];
                for (int i = 0; i < items.length; i++) items[i] = toJs(cx, l.get(i));
                return cx.newArray(scope, items);
            }
            // NOTHING ELSE CROSSES: a Java object handed to a script is the whole of what this class exists to stop
            throw new Failed("the facade handed a " + value.getClass().getSimpleName() + ", which no script may hold");
        }

        Object toHost(Object value, int depth) {
            if (depth > 32) throw new Failed("a value nested over 32 deep");
            if (value == null || value instanceof Undefined) return null;
            if (value instanceof CharSequence s) {
                if (s.length() > MAX_STRING) throw new Failed("a string of " + s.length() + " chars is over the cap");
                return s.toString();
            }
            if (value instanceof Boolean) return value;
            if (value instanceof Number n) return n.doubleValue();
            if (value instanceof Callable c && value instanceof Scriptable) return new Handle(this, c);
            if (value instanceof NativeArray a) {
                long length = a.getLength();
                if (length > MAX_ITEMS) throw new Failed("an array of " + length + " items is over the cap");
                List<Object> out = new ArrayList<>((int) length);
                for (int i = 0; i < length; i++) out.add(toHost(a.get(i, a), depth + 1));
                return out;
            }
            if (value instanceof Scriptable o) {
                Map<String, Object> out = new LinkedHashMap<>();
                for (Object id : o.getIds()) {
                    if (out.size() >= MAX_ITEMS) throw new Failed("an object of over " + MAX_ITEMS + " keys is over the cap");
                    String key = String.valueOf(id);
                    Object v = id instanceof Integer i ? o.get(i, o) : o.get(key, o);
                    out.put(key, toHost(v, depth + 1));
                }
                return out;
            }
            throw new Failed("a " + value.getClass().getSimpleName() + " cannot leave a script");
        }

        /** A host function as the script sees it: arguments out as JDK values, its answer back as JavaScript. */
        private final class Host extends BaseFunction {
            private final Function<Object[], Object> function;

            Host(Function<Object[], Object> function) {
                this.function = function;
                ScriptRuntime.setFunctionProtoAndParent(this, scope);
            }

            @Override
            public Object call(Context cx, Scriptable callScope, Scriptable thisObj, Object[] args) {
                Object[] host = new Object[args.length];
                for (int i = 0; i < args.length; i++) host[i] = toHost(args[i], 0);
                Object answer;
                try {
                    answer = function.apply(host);
                } catch (Stopped | Failed | Refused ours) {
                    throw ours;
                } catch (RuntimeException refused) {
                    // a host function's refusal reaches the script as an error it can read, never a Java object
                    throw ScriptRuntime.typeError(refused.getMessage() == null ? refused.toString() : refused.getMessage());
                }
                return toJs(cx, answer);
            }

            @Override
            public int getArity() {
                return 0;
            }
        }
    }

    /** A function the script handed the host: opaque outside, callable only through its own script. */
    private static final class Handle {
        final Page page;
        final Callable function;

        Handle(Page page, Callable function) {
            this.page = page;
            this.function = function;
        }

        @Override
        public String toString() {
            return "a script function";
        }
    }
}
