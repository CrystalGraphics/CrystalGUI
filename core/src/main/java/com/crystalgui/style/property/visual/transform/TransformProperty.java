package com.crystalgui.style.property.visual.transform;

import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.visual.border.LengthPercent;

import java.util.ArrayList;
import java.util.List;

/**
 * The {@code transform} property. Transitionable, with CSS's list-matching interpolation rule.
 *
 * <h3>Interpolation</h3>
 * <p>CSS interpolates two transforms component-wise when their function lists line up, a shorter list (and
 * {@code none}) padded with the longer one's functions doing nothing, and otherwise falls back to decomposing both
 * into matrices and interpolating those. Only the first half is implemented: mismatched lists snap at the halfway
 * point.</p>
 *
 * <p>The fallback is the harder and rarer case — it needs a full matrix decomposition into
 * translate/rotate/scale/skew and a quaternion slerp — and the mismatch it covers (animating
 * {@code scale(1)} to {@code rotate(45deg) scale(2)}) is one an author can always avoid by writing both
 * ends with the same functions, which is the standard advice for CSS transform animations anyway.</p>
 */
public class TransformProperty extends StyleProperty<Transform> {

    public TransformProperty(String name, Transform initialValue) {
        super(name, Transform.class, initialValue, TransformValue::new);
        setAllowTransition(true);
        setInterpolator(TransformProperty::interpolate);
    }

    private static final List<Float> IDENTITY_CELLS = List.of(1f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 1f);

    static Transform interpolate(Transform from, Transform to, float t) {
        // The ends as written: padding `none` would otherwise start a blend as `scale(1)`, which is not identity
        // Two functions of different kinds are one matrix from the start: a turn of 360 degrees is then no turn
        if (t == 0f && alike(from.ops(), to.ops())) return from;
        if (t == 1f) return to;
        List<Transform.Op> a = from.ops();
        List<Transform.Op> b = to.ops();
        if (a.size() < b.size()) a = padded(a, b);
        else if (b.size() < a.size()) b = padded(b, a);

        List<Transform.Op> out = new ArrayList<>(a.size());
        for (int i = 0; i < a.size(); i++) {
            Transform.Op fromOp = a.get(i);
            Transform.Op toOp = b.get(i);
            // Even against itself: CSS takes each pair of matrices apart, and the whole list flips where it cannot
            if (fromOp.equals(toOp) && MatrixBlend.flattens(fromOp)) return snap(from, to, t);
            float[] turn = turnAxis(fromOp), other = turnAxis(toOp);
            if (turn != null && other != null && fromOp.kind() != Transform.Kind.ROTATE) {
                // Two turns about one axis, or from no turn at all, blend their angles
                boolean shared = fromOp.fx() == 0f || toOp.fx() == 0f || sameAxis(turn, other);
                if (shared && (fromOp.kind() != toOp.kind() || fromOp.kind() == Transform.Kind.ROTATE_AXIS)) {
                    Transform.Op axis = fromOp.fx() == 0f ? toOp : fromOp;
                    out.add(new Transform.Op(axis.kind(), axis.lx(), axis.ly(),
                            lerp(fromOp.fx(), toOp.fx(), t), axis.fy()));
                    continue;
                }
            }
            boolean sixteen = fromOp.kind() == Transform.Kind.MATRIX_3D && !fromOp.equals(toOp);
            boolean axes = turn != null && other != null && !sameAxis(turn, other);
            // skew(), skewX() and skewY() are three functions to CSS
            if (sixteen || axes || fromOp.kind() != toOp.kind() || fromOp.skewAs() != toOp.skewAs()) {
                // One function against one of its own family blends alone; otherwise all that is left does
                boolean alone = sixteen && toOp.kind() == fromOp.kind() || turn != null && other != null;
                List<Transform.Op> mixed = MatrixBlend.between(
                        a.subList(i, alone ? i + 1 : a.size()), b.subList(i, alone ? i + 1 : b.size()), t);
                if (mixed == null) return snap(from, to, t);
                out.addAll(mixed);
                if (alone) continue;
                break;
            }
            LengthPercent lx = LengthPercent.lerp(fromOp.lx(), toOp.lx(), t);
            LengthPercent ly = LengthPercent.lerp(fromOp.ly(), toOp.ly(), t);
            // A perspective blends as its nearness, so `none` is infinitely far
            if (fromOp.kind() == Transform.Kind.PERSPECTIVE) {
                float near = lerp(nearness(fromOp.fx()), nearness(toOp.fx()), t);
                out.add(Transform.Op.perspective(near <= 0f ? 0f : 1f / near));
                continue;
            }
            out.add(new Transform.Op(fromOp.kind(), lx, ly,
                    lerp(fromOp.fx(), toOp.fx(), t),
                    lerp(fromOp.fy(), toOp.fy(), t), fromOp.cells(), fromOp.skewAs()));
        }
        return Transform.of(out);
    }

    private static boolean alike(List<Transform.Op> from, List<Transform.Op> to) {
        for (int i = 0; i < Math.min(from.size(), to.size()); i++) {
            Transform.Op a = from.get(i), b = to.get(i);
            if (a.kind() != b.kind() && (turnAxis(a) == null || turnAxis(b) == null)) return false;
        }
        return true;
    }

    /** The axis a rotation turns about, or null for any other function. */
    static float[] turnAxis(Transform.Op op) {
        return switch (op.kind()) {
            case ROTATE -> new float[] {0f, 0f, 1f};
            case ROTATE_X -> new float[] {1f, 0f, 0f};
            case ROTATE_Y -> new float[] {0f, 1f, 0f};
            case ROTATE_AXIS -> new float[] {op.lx().value, op.ly().value, op.fy()};
            default -> null;
        };
    }

    static boolean sameAxis(float[] a, float[] b) {
        return Math.abs(a[0] - b[0]) < 1e-5f && Math.abs(a[1] - b[1]) < 1e-5f && Math.abs(a[2] - b[2]) < 1e-5f;
    }

    private static float nearness(float distance) {
        return distance == 0f ? 0f : 1f / distance;
    }

    /** {@code shorter} with each function it lacks from {@code longer}, doing nothing. */
    private static List<Transform.Op> padded(List<Transform.Op> shorter, List<Transform.Op> longer) {
        List<Transform.Op> out = new ArrayList<>(shorter);
        for (int i = shorter.size(); i < longer.size(); i++) {
            Transform.Op op = longer.get(i);
            out.add(nothing(op));
        }
        return out;
    }

    /** {@code op}'s function doing nothing. */
    static Transform.Op nothing(Transform.Op op) {
        return switch (op.kind()) {
            case SCALE -> new Transform.Op(op.kind(), zero(op.lx()), zero(op.ly()), 1f, 1f);
            case SCALE_Z -> Transform.Op.scaleZ(1f);
            case ROTATE_AXIS -> new Transform.Op(op.kind(), op.lx(), op.ly(), 0f, op.fy());
            case MATRIX_3D -> Transform.Op.matrix3d(IDENTITY_CELLS);
            default -> new Transform.Op(op.kind(), zero(op.lx()), zero(op.ly()), 0f, 0f, null, op.skewAs());
        };
    }

    private static LengthPercent zero(LengthPercent like) {
        return like.percent ? LengthPercent.percent(0f) : LengthPercent.px(0f);
    }

    /** {@link com.crystalgui.style.property.IValueInterpolator#BINARY}'s rule, named for the reason. */
    private static Transform snap(Transform from, Transform to, float t) {
        return t < 0.5f ? from : to;
    }

    private static float lerp(float from, float to, float t) {
        return from + (to - from) * t;
    }
}
