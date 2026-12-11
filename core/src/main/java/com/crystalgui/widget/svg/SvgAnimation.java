package com.crystalgui.widget.svg;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIElement;

/**
 * SMIL's {@code <animate>}, {@code <set>} and {@code <animateTransform>}: a property of the element it sits in (or
 * {@link #target names}) moving between values over time, on the clock of its {@link SvgElement}.
 *
 * <pre>{@code
 * SvgAnimation pulse = SvgAnimation.animate("r").values("5", "12", "5").dur(2f).repeatIndefinitely();
 * circle.append(pulse);
 *
 * circle.append(SvgAnimation.animateTransform("rotate").values("0 50 50", "360 50 50").dur(4f).repeatIndefinitely());
 * circle.append(SvgAnimation.set("fill-color", "gold").begin(1f));
 * }</pre>
 *
 * <ul>
 *   <li>{@code attributeName} is any property the engine has, by its CSS name: {@code r}, {@code cx}, {@code opacity},
 *       {@code fill-color}, {@code stroke-dashoffset}, {@code d}. It animates as the property does in CSS, so a value that
 *       does not interpolate (a keyword) switches halfway, and {@code d} between paths of one shape morphs.</li>
 *   <li>The value is written where a CSS animation writes it, above every rule: when the animation ends and {@code fill}
 *       is not {@link #freeze}, the property goes back to what the cascade says.</li>
 *   <li>Times are offsets in seconds from when the {@code svg} began. Other timing (syncbase, events, {@code end},
 *       {@code min}/{@code max}), {@code keySplines}, {@code additive} and {@code accumulate} are not read.</li>
 *   <li>{@code calcMode} is {@code linear} or {@code discrete}; {@code paced} and {@code spline} are linear.</li>
 * </ul>
 *
 * <p>Tags: {@code animate}, {@code set} and {@code animatetransform}.</p>
 */
public final class SvgAnimation extends SvgNode {

    /** What drives it. */
    public enum Kind { ANIMATE, SET, TRANSFORM }

    private static final int SOURCE_ORDER = 1_000_000;

    private final Kind kind;
    private String attribute = "";
    private String transformType = "translate";
    private List<String> values = new ArrayList<>();
    private float[] keyTimes = new float[0];
    private float begin;
    private float dur = Float.NaN;           // NaN: indefinite
    private float repeatCount = 1f;          // Infinity: indefinite
    private boolean freeze, discrete;
    @Nullable
    private String targetId;

    @Nullable
    private StyleProperty<Object> property;
    private List<Object> parsed = new ArrayList<>();
    private boolean parsedAll, started, warned;
    @Nullable
    private UIElement writing;

    private SvgAnimation(Name name, Kind kind) {
        super(name);
        this.kind = kind;
    }

    /** {@code <animate attributeName="...">}. */
    public static SvgAnimation animate(String attributeName) {
        SvgAnimation a = new SvgAnimation(Name.of("animate"), Kind.ANIMATE);
        a.attribute = attributeName;
        return a;
    }

    /** {@code <set attributeName="..." to="...">}: the value from {@link #begin} on. */
    public static SvgAnimation set(String attributeName, String to) {
        SvgAnimation a = new SvgAnimation(Name.of("set"), Kind.SET);
        a.attribute = attributeName;
        a.values.add(to);
        a.freeze = true;
        return a;
    }

    /** {@code <animateTransform type="rotate|translate|scale|skewX|skewY">}: values as the attribute writes them ({@code "30 50 50"}). */
    public static SvgAnimation animateTransform(String type) {
        SvgAnimation a = new SvgAnimation(Name.of("animatetransform"), Kind.TRANSFORM);
        a.attribute = "transform";
        a.transformType = type;
        return a;
    }

    public SvgAnimation values(String... values) {
        this.values = new ArrayList<>(List.of(values));
        invalidate();
        return this;
    }

    /** {@code from} and {@code to}. */
    public SvgAnimation fromTo(String from, String to) {
        return values(from, to);
    }

    /** {@code keyTimes}: 0 to 1 for each value, ascending. */
    public SvgAnimation keyTimes(float... keyTimes) {
        this.keyTimes = keyTimes.clone();
        return this;
    }

    /** Seconds after the {@code svg} began. */
    public SvgAnimation begin(float seconds) {
        begin = seconds;
        return this;
    }

    /** The length of one run in seconds. */
    public SvgAnimation dur(float seconds) {
        dur = seconds;
        return this;
    }

    public SvgAnimation repeatCount(float count) {
        repeatCount = count;
        return this;
    }

    public SvgAnimation repeatIndefinitely() {
        repeatCount = Float.POSITIVE_INFINITY;
        return this;
    }

    /** {@code fill="freeze"}: keep the last value after the end. */
    public SvgAnimation freeze(boolean on) {
        freeze = on;
        return this;
    }

    public SvgAnimation discrete(boolean on) {
        discrete = on;
        return this;
    }

    /** The id of the element it animates, in place of the one it sits in. */
    public SvgAnimation target(String id) {
        targetId = id == null || id.isEmpty() ? null : id.startsWith("#") ? id.substring(1) : id;
        return this;
    }

    @Override
    protected void connected() {
        super.connected();
        SvgElement root = svg();
        if (root != null) root.wakeClock();
    }

    private void invalidate() {
        parsedAll = false;
        parsed.clear();
        property = null;
    }

    /** The value the animation gives at {@code time}, or none to let the cascade show; called by the {@code svg}'s clock. */
    void apply(float time) {
        UIElement target = resolveTarget();
        if (target == null) return;
        if (!parsedAll && !parse(target)) return;
        StyleProperty<Object> p = property;
        if (p == null) return;
        float local = time - begin;
        float active = kind == Kind.SET || Float.isNaN(dur) || dur <= 0f ? Float.POSITIVE_INFINITY : dur * repeatCount;
        boolean before = local < 0f;
        boolean after = !before && local >= active;
        if (before || after && !freeze) {
            if (started) end(target, p);
            return;
        }
        Object value;
        if (after) {
            value = parsed.get(parsed.size() - 1);
        } else if (kind == Kind.SET || Float.isNaN(dur) || dur <= 0f) {
            value = parsed.get(parsed.size() - 1);
        } else {
            float t = (local % dur) / dur;
            value = at(p, t);
        }
        if (value == null) return;
        if (!started) {
            target.getStyle().startAnimationSlot(p, value, SOURCE_ORDER);
            started = true;
        } else {
            target.getStyle().tickAnimationSlot(p, value, SOURCE_ORDER);
        }
        writing = target;
        target.repaint();
    }

    private void end(UIElement target, StyleProperty<Object> p) {
        target.getStyle().endAnimationSlot(p);
        started = false;
        target.repaint();
    }

    /** Gives the property back to the cascade: what leaving the tree does. */
    @Override
    protected void disconnected() {
        super.disconnected();
        if (started && writing != null && property != null) end(writing, property);
    }

    @Nullable
    private UIElement resolveTarget() {
        if (targetId != null) {
            SvgElement root = svg();
            return root == null ? null : root.find(targetId);
        }
        return parent() instanceof UIElement up ? up : null;
    }

    @SuppressWarnings("unchecked")
    private boolean parse(UIElement target) {
        String name = attribute.toLowerCase(Locale.ROOT);
        StyleProperty<Object> found;
        try {
            found = (StyleProperty<Object>) StylePropertyRegistry.byName(name);
        } catch (RuntimeException unknown) {
            found = null;
        }
        if (found == null) {
            warnOnce("attributeName '" + attribute + "' is not a property here");
            return false;
        }
        List<Object> out = new ArrayList<>();
        for (String text : values) {
            String css = kind == Kind.TRANSFORM ? SvgReader.transform(transformType + "(" + text + ")") : text.trim();
            if (found.name.equals("d") && !css.startsWith("path(")) css = "path(\"" + css + "\")";
            // A bare number is pixels, as in an SVG attribute
            if ((Object) found.type == com.crystalgui.style.property.visual.border.LengthPercent.class && css.matches("[+-]?(\\d+\\.?\\d*|\\.\\d+)")) {
                css += "px";
            }
            var value = found.valueParser.parse(css);
            Object computed = value == null ? null : value.compute();
            if (computed == null) {
                warnOnce("value '" + text + "' for " + attribute + " does not read");
                return false;
            }
            out.add(computed);
        }
        if (out.isEmpty()) return false;
        property = found;
        parsed = out;
        parsedAll = true;
        return true;
    }

    /** The value {@code t} of the way through one run: the segment the key times pick, interpolated. */
    @Nullable
    private Object at(StyleProperty<Object> p, float t) {
        int n = parsed.size();
        if (n == 1) return parsed.get(0);
        float[] times = keyTimes.length == n ? keyTimes : null;
        int segment = n - 2;
        float local = 1f;
        for (int i = 0; i < n - 1; i++) {
            float a = times != null ? times[i] : (float) i / (n - 1), b = times != null ? times[i + 1] : (float) (i + 1) / (n - 1);
            if (t < b || i == n - 2) {
                segment = i;
                local = b > a ? Math.max(0f, Math.min(1f, (t - a) / (b - a))) : 1f;
                break;
            }
        }
        if (discrete || kind == Kind.SET) return parsed.get(segment);
        return p.getInterpolator().interpolate(parsed.get(segment), parsed.get(segment + 1), local);
    }

    private void warnOnce(String what) {
        if (!warned) {
            warned = true;
            CrystalGuiCore.LOGGER.warn("[cgui] svg animation: {}", what);
        }
    }

    public Kind kind() {
        return kind;
    }
}
