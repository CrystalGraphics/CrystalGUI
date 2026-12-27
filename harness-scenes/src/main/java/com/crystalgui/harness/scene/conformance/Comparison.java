package com.crystalgui.harness.scene.conformance;

/**
 * How two 800 by 600 pictures, as RGB ints top row first, are held against each other. Each is box-averaged down, so
 * glyph edges count little, in two rounded passes as Pillow's {@code Image.BOX} does it.
 *
 * <pre>{@code
 * Comparison.Verdict verdict = Comparison.CSS.compare(ours, chrome);
 * }</pre>
 */
enum Comparison {
    /** 200x150; match: at most 2% of the inked cells differ, or 6; close: at most 15%, or 24. */
    CSS,
    /** 100x75; match: at most 75 cells differ; close: at most 375. */
    SVG;

    static final int WIDTH = 800, HEIGHT = 600;
    private static final int WHITE = 0xFFFFFF;

    record Verdict(String status, int differs, int ink) {
    }

    Verdict compare(int[] ours, int[] chrome) {
        int factor = this == CSS ? 4 : 8;
        int[] a = shrink(chrome, factor), b = shrink(ours, factor);
        int differs = 0, ink = 0;
        for (int i = 0; i < a.length; i++) {
            if (apart(a[i], b[i]) > (this == CSS ? 56 : 40)) differs++;
            if (this == CSS && (apart(a[i], WHITE) > 24 || apart(b[i], WHITE) > 24)) ink++;
        }
        boolean match = this == CSS ? differs <= Math.max(6, 0.02 * ink) : differs <= 75;
        boolean close = this == CSS ? differs <= Math.max(24, 0.15 * ink) : differs <= 375;
        return new Verdict(match ? "match" : close ? "close" : "off", differs, ink);
    }

    /** Whether Chrome draws a CSS test as its reference: a test it fails says nothing about matching it. */
    static boolean passes(int[] test, int[] reference) {
        int[] a = shrink(test, 4), b = shrink(reference, 4);
        int differs = 0;
        for (int i = 0; i < a.length; i++) if (apart(a[i], b[i]) > 56) differs++;
        return differs <= 6;
    }

    /** The largest difference of the three channels. */
    private static int apart(int a, int b) {
        return Math.max(Math.abs((a >> 16 & 255) - (b >> 16 & 255)),
                Math.max(Math.abs((a >> 8 & 255) - (b >> 8 & 255)), Math.abs((a & 255) - (b & 255))));
    }

    /** {@code factor} is a power of two. */
    private static int[] shrink(int[] pixels, int factor) {
        int w = WIDTH / factor, h = HEIGHT / factor, shift = Integer.numberOfTrailingZeros(factor), half = factor / 2;
        int[] wide = new int[w * HEIGHT];
        for (int y = 0; y < HEIGHT; y++) {
            for (int x = 0; x < w; x++) {
                int r = half, g = half, b = half;
                for (int k = 0; k < factor; k++) {
                    int p = pixels[y * WIDTH + x * factor + k];
                    r += p >> 16 & 255;
                    g += p >> 8 & 255;
                    b += p & 255;
                }
                wide[y * w + x] = (r >> shift) << 16 | (g >> shift) << 8 | b >> shift;
            }
        }
        int[] small = new int[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int r = half, g = half, b = half;
                for (int k = 0; k < factor; k++) {
                    int p = wide[(y * factor + k) * w + x];
                    r += p >> 16 & 255;
                    g += p >> 8 & 255;
                    b += p & 255;
                }
                small[y * w + x] = (r >> shift) << 16 | (g >> shift) << 8 | b >> shift;
            }
        }
        return small;
    }
}
