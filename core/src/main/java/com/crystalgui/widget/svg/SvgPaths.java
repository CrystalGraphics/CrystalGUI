package com.crystalgui.widget.svg;

import org.joml.Matrix4f;

import com.crystalgraphics.api.vector.CgVectorPath;

/** Paths moved by a matrix and joined. */
final class SvgPaths {

    private SvgPaths() {
    }

    /** {@code path}, every point through {@code m}'s 2D part, added to {@code into}. */
    static void append(CgVectorPath.Builder into, CgVectorPath path, Matrix4f m) {
        path.forEach(new CgVectorPath.Visitor() {
            private float x(float px, float py) {
                return m.m00() * px + m.m10() * py + m.m30();
            }

            private float y(float px, float py) {
                return m.m01() * px + m.m11() * py + m.m31();
            }

            @Override
            public void moveTo(float px, float py) {
                into.moveTo(x(px, py), y(px, py));
            }

            @Override
            public void lineTo(float px, float py) {
                into.lineTo(x(px, py), y(px, py));
            }

            @Override
            public void quadTo(float cx, float cy, float px, float py) {
                into.quadTo(x(cx, cy), y(cx, cy), x(px, py), y(px, py));
            }

            @Override
            public void cubicTo(float c1x, float c1y, float c2x, float c2y, float px, float py) {
                into.cubicTo(x(c1x, c1y), y(c1x, c1y), x(c2x, c2y), y(c2x, c2y), x(px, py), y(px, py));
            }

            @Override
            public void close() {
                into.close();
            }
        });
    }
}
