package com.crystalgui.style.variable;

import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StyleValue;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A custom property as something an animation can move: its value is its text, blended by the {@code syntax} its
 * {@code @property} gives it.
 *
 * <pre>{@code
 * VariableProperty.of("--hours", "<integer>").getInterpolator().interpolate("0", "10", 0.5f);   // "5"
 * VariableProperty.of("--name", "*");       // no type: it changes halfway through
 * }</pre>
 *
 * <ul>
 *   <li>It has no slot in {@code ElementStyle}: what an animation shows of it goes over the element's environment.</li>
 *   <li>One instance for each name and syntax, so it compares by identity as every property does.</li>
 *   <li>{@code StylePropertyRegistry} does not list it.</li>
 * </ul>
 */
public final class VariableProperty extends StyleProperty<String> {

    private static final Map<String, VariableProperty> KNOWN = new ConcurrentHashMap<>();

    public final String syntax;

    private VariableProperty(String name, String syntax) {
        super(name, String.class, "", raw -> StyleValue.of(raw, raw.trim()));
        this.syntax = syntax;
        setAllowTransition(true);
        setInterpolator((from, to, t) -> {
            String between = TypedValue.mix(syntax, from, to, t);
            return between != null ? between : t < 0.5f ? from : to;
        });
    }

    public static VariableProperty of(String name, String syntax) {
        return KNOWN.computeIfAbsent(name + '\n' + syntax, key -> new VariableProperty(name, syntax));
    }

    /** As a keyframe names it, before the document says what {@code @property} makes of it. */
    public static VariableProperty of(String name) {
        return of(name, "*");
    }

    public static boolean isName(String name) {
        return name.length() > 2 && name.startsWith("--");
    }
}
