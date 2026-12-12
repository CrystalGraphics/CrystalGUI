package com.crystalgui.style.variable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

/**
 * A custom function, {@code @function --name(parameters) returns <type> { ... }} (CSS Functions and Mixins): a value
 * that is computed from arguments, called anywhere a value is written, {@code --name(a, b)}.
 *
 * <pre>{@code
 * @function --double(--x <length>) returns <length> { result: calc(var(--x) * 2); }
 * @function --pair(--a, --b: 4px) {
 *   --sum: calc(var(--a) + var(--b));       // a local variable, seen by what follows it
 *   result: var(--sum);
 * }
 * .card { padding: --double(8px); margin: --pair(1px); }       // 16px, 5px
 * }</pre>
 *
 * <ul>
 *   <li>A parameter is a name, optionally a type ({@link TypedValue}) and a default after a colon. An argument that is
 *       not of the type, one too many, or one missing with no default makes the call invalid, as an unset
 *       {@code var()} does: the declaration holding it is dropped.</li>
 *   <li>A custom property in the body is local; it shadows the element's own of the name, and the parameters.</li>
 *   <li>{@code result} is the value, the last one written; it must be of the return type when there is one.</li>
 *   <li>A function calling itself, directly or through another, is invalid.</li>
 * </ul>
 */
public final class CustomFunction {

    /** One parameter: its type is null for any value, its default null for none. */
    public record Parameter(String name, @Nullable String type, @Nullable VarText fallback) {
    }

    /** One step of the body, in the order written: a local variable, the result, or a block that holds on a condition. */
    public sealed interface Step permits Local, Result, When {
    }

    /** A local variable. */
    public record Local(String name, VarText value) implements Step {
    }

    /** {@code result}: the value, the last that runs. */
    public record Result(VarText value) implements Step {
    }

    /**
     * {@code @media (query) { ... }} or {@code @container [name] (query) { ... }}: its steps run when the screen
     * being styled, or the container around the element, holds the query.
     */
    public record When(String media, boolean container, List<Step> steps) implements Step {
    }

    private final String name;
    private final List<Parameter> parameters;
    @Nullable
    private final String returns;
    private final List<Step> steps;
    /** The variables the body reads that it does not set: what the element's own value changes the answer of. */
    private final Set<String> free;

    public CustomFunction(String name, List<Parameter> parameters, @Nullable String returns, List<Step> steps) {
        this.name = name;
        this.parameters = List.copyOf(parameters);
        this.returns = returns;
        this.steps = List.copyOf(steps);
        Set<String> own = new HashSet<>();
        for (Parameter each : parameters) own.add(each.name());
        Set<String> reads = new HashSet<>();
        for (Parameter each : parameters) if (each.fallback() != null) reads.addAll(each.fallback().names());
        collect(steps, own, reads);
        reads.removeAll(own);
        this.free = Set.copyOf(reads);
    }

    private static void collect(List<Step> steps, Set<String> own, Set<String> reads) {
        for (Step step : steps) {
            if (step instanceof Local local) {
                own.add(local.name());
                reads.addAll(local.value().names());
            } else if (step instanceof Result result) {
                reads.addAll(result.value().names());
            } else if (step instanceof When when) {
                collect(when.steps(), own, reads);
            }
        }
    }

    public String name() {
        return name;
    }

    public List<Parameter> parameters() {
        return parameters;
    }

    @Nullable
    public String returns() {
        return returns;
    }

    Set<String> free() {
        return free;
    }

    /**
     * {@code --name(arguments)} against {@code outer}'s variables, or null where the call is invalid. An argument that is
     * null is one that came to nothing at the call (a {@code var()} with no value): its parameter takes its default.
     *
     * <p>The body is a block of declarations: the last of each name wins whatever its place, and a local is worked out
     * when something asks for it, so one may be used before it is written. A name the body does not set is the
     * caller's: the function that called this one, or the element.</p>
     */
    @Nullable
    String evaluate(List<String> arguments, VarText.Lookup outer) {
        if (arguments.size() > parameters.size()) return null;
        Frame frame = new Frame(outer);
        collect(steps, frame.declared);
        for (int i = 0; i < parameters.size(); i++) {
            Parameter parameter = parameters.get(i);
            String type = parameter.type();
            // An argument not written, with no default, makes the call invalid; one written that comes to nothing does not
            if (i >= arguments.size() && parameter.fallback() == null) return null;
            String value = i < arguments.size() ? arguments.get(i) : null;
            if (value != null && type != null) value = TypedValue.compute(type, value.trim());
            if (value == null && parameter.fallback() != null) {
                // A default sees the parameters before it, and nothing of the caller
                String written = parameter.fallback().substitute(new Defaults(frame.bound, outer));
                if (written != null) {
                    written = written.trim();
                    String keyword = written.toLowerCase(java.util.Locale.ROOT);
                    if (keyword.equals("inherit") || keyword.equals("unset")) written = outer.get(parameter.name());
                    else if (keyword.equals("initial") || keyword.startsWith("revert")) written = null;
                }
                if (written != null && type != null) written = TypedValue.compute(type, written);
                value = written;
            }
            frame.parameters.add(parameter.name());
            if (type != null) frame.types.put(parameter.name(), type);
            if (value != null) frame.bound.put(parameter.name(), value.trim());
        }
        // Every local is worked out, used or not: a cycle through an unused one still makes the call invalid
        for (String local : new ArrayList<>(frame.declared.keySet())) if (!local.equals(RESULT)) frame.get(local);
        VarText written = frame.declared.get(RESULT);
        if (written == null) return null;
        String result = written.substitute(frame);
        if (result == null) return null;
        result = result.trim();
        if (returns != null) result = TypedValue.compute(returns, result);
        return result;
    }

    /** The declarations that apply, the last of each name; a block holds only where its condition does. */
    private static void collect(List<Step> steps, Map<String, VarText> into) {
        for (Step step : steps) {
            if (step instanceof Local local) {
                into.put(local.name(), local.value());
            } else if (step instanceof Result result) {
                into.put(RESULT, result.value());
            } else if (step instanceof When when
                    && (when.container() ? Conditions.container(when.media()) : Conditions.media(when.media()))) {
                collect(when.steps(), into);
            }
        }
    }

    private static final String RESULT = "result";

    /** What a parameter's default sees: the parameters before it. {@code inherit()} reaches the caller. */
    private record Defaults(Map<String, String> bound, VarText.Lookup outer) implements VarText.Lookup {
        @Override
        @Nullable
        public String get(String key) {
            return bound.get(key);
        }

        @Override
        @Nullable
        public String inherit(String key) {
            return outer.get(key);
        }

        @Override
        @Nullable
        public String attribute(String key) {
            return outer.attribute(key);
        }
    }

    /** One call's scope: its parameters and locals, worked out when asked for, over the caller's. */
    private final class Frame implements VarText.Lookup {
        final VarText.Lookup outer;
        final Map<String, VarText> declared = new LinkedHashMap<>();
        /** What each parameter was given, after its type: what {@code initial} means for it. */
        final Map<String, String> bound = new LinkedHashMap<>();
        final Set<String> parameters = new HashSet<>();
        final Map<String, String> types = new HashMap<>();
        private final Map<String, String> values = new HashMap<>();
        private final Set<String> invalid = new HashSet<>();
        private final java.util.ArrayList<String> working = new java.util.ArrayList<>();
        private final Set<String> cyclic = new HashSet<>();

        Frame(VarText.Lookup outer) {
            this.outer = outer;
        }

        @Override
        @Nullable
        public String get(String name) {
            if (values.containsKey(name)) return values.get(name);
            if (invalid.contains(name)) return null;
            boolean own = declared.containsKey(name) && !name.equals(RESULT) || parameters.contains(name);
            if (!own) return outer.get(name);
            int at = working.indexOf(name);
            if (at >= 0) {
                // Everything from the name's first ask round to here is one cycle
                cyclic.addAll(working.subList(at, working.size()));
                return null;
            }
            working.add(name);
            String value;
            try {
                VarText written = declared.get(name);
                String substituted = written != null ? written.substitute(this) : bound.get(name);
                value = keyword(name, substituted);
                String type = types.get(name);
                if (value != null && type != null) value = TypedValue.compute(type, value);
            } finally {
                working.remove(working.size() - 1);
            }
            if (cyclic.contains(name)) value = null;
            if (value == null) invalid.add(name);
            else values.put(name, value);
            return value;
        }

        /** A local that is a CSS-wide keyword: {@code initial} is what the parameter was given, {@code inherit} the caller's. */
        @Nullable
        private String keyword(String name, @Nullable String written) {
            if (written == null) return null;
            String trimmed = written.trim();
            switch (trimmed.toLowerCase(java.util.Locale.ROOT)) {
                case "initial":
                    return bound.get(name);
                case "inherit":
                case "unset":
                    return outer.get(name);
                case "revert":
                case "revert-layer":
                case "revert-rule":
                    return null;
                default:
                    return trimmed;
            }
        }

        @Override
        @Nullable
        public String inherit(String name) {
            return outer.get(name);
        }

        @Override
        @Nullable
        public String attribute(String name) {
            return outer.attribute(name);
        }

        @Override
        public boolean stopped() {
            return outer.stopped();
        }
    }

    static List<Parameter> noParameters() {
        return new ArrayList<>();
    }
}
