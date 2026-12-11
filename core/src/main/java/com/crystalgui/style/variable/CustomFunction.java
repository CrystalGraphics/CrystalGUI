package com.crystalgui.style.variable;

import java.util.ArrayList;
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

    /** One local variable of the body, in the order written. */
    public record Local(String name, VarText value) {
    }

    private final String name;
    private final List<Parameter> parameters;
    @Nullable
    private final String returns;
    private final List<Local> locals;
    @Nullable
    private final VarText result;
    /** The variables the body reads that it does not set: what the element's own value changes the answer of. */
    private final Set<String> free;

    public CustomFunction(String name, List<Parameter> parameters, @Nullable String returns, List<Local> locals,
                          @Nullable VarText result) {
        this.name = name;
        this.parameters = List.copyOf(parameters);
        this.returns = returns;
        this.locals = List.copyOf(locals);
        this.result = result;
        Set<String> own = new HashSet<>();
        for (Parameter each : parameters) own.add(each.name());
        for (Local each : locals) own.add(each.name());
        Set<String> reads = new HashSet<>();
        for (Parameter each : parameters) if (each.fallback() != null) reads.addAll(each.fallback().names());
        for (Local each : locals) reads.addAll(each.value().names());
        if (result != null) reads.addAll(result.names());
        reads.removeAll(own);
        this.free = Set.copyOf(reads);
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

    /** {@code --name(arguments)} against {@code outer}'s variables, or null where the call is invalid. */
    @Nullable
    String evaluate(List<String> arguments, VarText.Lookup outer) {
        if (result == null || arguments.size() > parameters.size()) return null;
        Map<String, String> scope = new LinkedHashMap<>();
        Set<String> invalid = new HashSet<>();
        VarText.Lookup lookup = new Scoped(scope, invalid, outer);
        for (int i = 0; i < parameters.size(); i++) {
            Parameter parameter = parameters.get(i);
            String value = i < arguments.size() ? arguments.get(i).trim() : null;
            if (value == null && parameter.fallback() != null) value = parameter.fallback().substitute(lookup);
            if (value == null) return null;
            if (parameter.type() != null && !TypedValue.matches(parameter.type(), value)) return null;
            scope.put(parameter.name(), value);
        }
        for (Local local : locals) {
            String value = local.value().substitute(lookup);
            if (value == null) {
                scope.remove(local.name());
                invalid.add(local.name());
            } else {
                invalid.remove(local.name());
                scope.put(local.name(), value.trim());
            }
        }
        String out = result.substitute(lookup);
        if (out == null) return null;
        out = out.trim();
        if (returns != null && !TypedValue.matches(returns, out)) return null;
        return out;
    }

    /** The body's own names over the element's. */
    private record Scoped(Map<String, String> scope, Set<String> invalid, VarText.Lookup outer) implements VarText.Lookup {
        @Override
        @Nullable
        public String get(String key) {
            if (invalid.contains(key)) return null;
            String own = scope.get(key);
            return own != null ? own : outer.get(key);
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
