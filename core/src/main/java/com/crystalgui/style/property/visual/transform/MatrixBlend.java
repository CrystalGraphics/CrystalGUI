package com.crystalgui.style.property.visual.transform;

import com.crystalgui.style.property.visual.border.LengthPercent;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector4f;

import javax.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Two runs of transform functions that do not pair up, blended as matrices: each taken apart into perspective,
 * translation, rotation, skew and scale, those blended, and put back together, as CSS Transforms' matrix
 * interpolation does.
 */
final class MatrixBlend {

    /** The size the percentage part of a translation is measured over. */
    private static final float PROBE = 1024f;

    private MatrixBlend() {
    }

    /**
     * The functions {@code t} of the way from {@code from} to {@code to}, or null where there is nothing between
     * them: a matrix that flattens, or a percentage translated onto the other axis.
     */
    @Nullable
    static List<Transform.Op> between(List<Transform.Op> from, List<Transform.Op> to, float t) {
        Matrix4f a = matrix(from, 0f, 0f), b = matrix(to, 0f, 0f);
        float[] pa = percentages(from, a), pb = percentages(to, b);
        Parts x = Parts.of(a), y = Parts.of(b);
        if (pa == null || pb == null || x == null || y == null) return null;

        List<Transform.Op> out = new ArrayList<>(2);
        float px = pa[0] + (pb[0] - pa[0]) * t, py = pa[1] + (pb[1] - pa[1]) * t;
        // In front, where it only adds to the matrix's own translation
        if (px != 0f || py != 0f) out.add(Transform.Op.translate(LengthPercent.percent(px), LengthPercent.percent(py)));
        float[] cells = x.towards(y, t).compose().get(new float[16]);
        List<Float> sixteen = new ArrayList<>(16);
        for (float cell : cells) sixteen.add(cell);
        out.add(Transform.Op.matrix3d(sixteen));
        return out;
    }

    /** Two matrices accumulated, or null where either cannot be taken apart. */
    @Nullable
    static Transform.Op accumulate(Transform.Op under, Transform.Op over) {
        return accumulate(List.of(under), List.of(over));
    }

    /** What is left of two lists, as two matrices accumulated; a percentage in either counts for nothing. */
    @Nullable
    static Transform.Op accumulate(List<Transform.Op> under, List<Transform.Op> over) {
        Parts x = Parts.of(matrix(under, 0f, 0f)), y = Parts.of(matrix(over, 0f, 0f));
        if (x == null || y == null) return null;
        List<Float> sixteen = new ArrayList<>(16);
        for (float cell : x.plus(y).compose().get(new float[16])) sixteen.add(cell);
        return Transform.Op.matrix3d(sixteen);
    }

    /** Whether {@code op} is a matrix that cannot be taken apart. */
    static boolean flattens(Transform.Op op) {
        return op.kind() == Transform.Kind.MATRIX_3D && Parts.of(matrix(List.of(op), 0f, 0f)) == null;
    }

    private static Matrix4f matrix(List<Transform.Op> ops, float width, float height) {
        return Transform.of(ops).applyTo(new Matrix4f(), 0f, 0f, width, height, 0f, 0f);
    }

    /** The share of the width moved along x and of the height along y, or null where a percentage goes elsewhere. */
    @Nullable
    private static float[] percentages(List<Transform.Op> ops, Matrix4f none) {
        Matrix4f wide = matrix(ops, PROBE, 0f), tall = matrix(ops, 0f, PROBE);
        if (Math.abs(wide.m31() - none.m31()) > 1e-3f || Math.abs(tall.m30() - none.m30()) > 1e-3f
                || Math.abs(wide.m32() - none.m32()) > 1e-3f || Math.abs(tall.m32() - none.m32()) > 1e-3f) {
            return null;
        }
        return new float[] {(wide.m30() - none.m30()) / PROBE, (tall.m31() - none.m31()) / PROBE};
    }

    private record Parts(Vector4f perspective, Vector3f translation, Quaternionf rotation, Vector3f skew, Vector3f scale) {

        /** Null for a matrix that flattens a direction. */
        @Nullable
        static Parts of(Matrix4f matrix) {
            if (Math.abs(matrix.m33()) < 1e-6f) return null;
            Matrix4f m = new Matrix4f(matrix);
            if (m.m33() != 1f) {
                float[] cells = m.get(new float[16]);
                for (int i = 0; i < 16; i++) cells[i] /= matrix.m33();
                m.set(cells);
            }
            // The matrix without its perspective, which is then solved for against the bottom row
            Matrix4f affine = new Matrix4f(m).m03(0f).m13(0f).m23(0f).m33(1f);
            if (Math.abs(affine.determinant()) < 1e-8f) return null;
            Vector4f perspective = new Vector4f(m.m03(), m.m13(), m.m23(), m.m33());
            new Matrix4f(affine).invert().transpose().transform(perspective);

            Vector3f translation = new Vector3f(m.m30(), m.m31(), m.m32());
            Vector3f c0 = new Vector3f(m.m00(), m.m01(), m.m02());
            Vector3f c1 = new Vector3f(m.m10(), m.m11(), m.m12());
            Vector3f c2 = new Vector3f(m.m20(), m.m21(), m.m22());

            // Gram-Schmidt: each column's length is its scale, and what it leans on the ones before is its skew
            float sx = c0.length();
            c0.div(sx);
            float xy = c0.dot(c1);
            c1.sub(c0.x * xy, c0.y * xy, c0.z * xy);
            float sy = c1.length();
            c1.div(sy);
            xy /= sy;
            float xz = c0.dot(c2);
            c2.sub(c0.x * xz, c0.y * xz, c0.z * xz);
            float yz = c1.dot(c2);
            c2.sub(c1.x * yz, c1.y * yz, c1.z * yz);
            float sz = c2.length();
            c2.div(sz);
            xz /= sz;
            yz /= sz;

            Vector3f scale = new Vector3f(sx, sy, sz);
            if (c0.dot(new Vector3f(c1).cross(c2)) < 0f) {
                scale.negate();
                c0.negate();
                c1.negate();
                c2.negate();
            }
            Quaternionf rotation = new Matrix3f(c0, c1, c2).getNormalizedRotation(new Quaternionf());
            return new Parts(perspective, translation, rotation, new Vector3f(xy, xz, yz), scale);
        }

        Parts towards(Parts other, float t) {
            return new Parts(new Vector4f(perspective).lerp(other.perspective, t),
                    new Vector3f(translation).lerp(other.translation, t),
                    new Quaternionf(rotation).slerp(other.rotation, t),
                    new Vector3f(skew).lerp(other.skew, t),
                    new Vector3f(scale).lerp(other.scale, t));
        }

        /** Part by part, as CSS accumulates two matrices: scales and the perspective's last term add less one. */
        Parts plus(Parts other) {
            return new Parts(new Vector4f(perspective).add(other.perspective).sub(0f, 0f, 0f, 1f),
                    new Vector3f(translation).add(other.translation),
                    new Quaternionf(rotation).mul(other.rotation),
                    new Vector3f(skew).add(other.skew),
                    new Vector3f(scale).add(other.scale).sub(1f, 1f, 1f));
        }

        Matrix4f compose() {
            Matrix4f out = new Matrix4f().m03(perspective.x).m13(perspective.y).m23(perspective.z).m33(perspective.w);
            out.translate(translation).rotate(rotation);
            out.mul(new Matrix4f().m10(skew.x).m20(skew.y).m21(skew.z));
            return out.scale(scale);
        }
    }
}
