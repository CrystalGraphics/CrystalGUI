package com.crystalgui.core.image;

/**
 * Cuts a square out of a picture and scales it down, averaging the pixels each new one covers.
 *
 * <pre>{@code
 * byte[] icon = SquareCrop.of(rgba, 1920, 1080, 420, 0, 1080, 512);   // 512 x 512 RGBA8
 * }</pre>
 */
public final class SquareCrop {

    private SquareCrop() {
    }

    /**
     * @param rgba  RGBA8, rows top first, straight alpha
     * @param left  the square's left edge, in the picture's pixels; the square must lie inside the picture
     * @param side  the square's side
     * @param out   the result's side, at most {@code side}
     */
    public static byte[] of(byte[] rgba, int width, int height, int left, int top, int side, int out) {
        if (left < 0 || top < 0 || side < 1 || left + side > width || top + side > height || out < 1 || out > side) {
            throw new IllegalArgumentException("a square of " + side + " at " + left + "," + top + " of " + width + "x"
                    + height + ", to " + out);
        }
        byte[] result = new byte[out * out * 4];
        for (int y = 0; y < out; y++) {
            int fromY = top + (int) ((long) y * side / out), toY = top + (int) ((long) (y + 1) * side / out);
            for (int x = 0; x < out; x++) {
                int fromX = left + (int) ((long) x * side / out), toX = left + (int) ((long) (x + 1) * side / out);
                long red = 0, green = 0, blue = 0, alpha = 0;
                for (int row = fromY; row < toY; row++) {
                    for (int column = fromX; column < toX; column++) {
                        int at = (row * width + column) * 4;
                        int a = rgba[at + 3] & 0xFF;
                        // Weighted by alpha, or a see-through pixel's colour bleeds into an edge
                        red += (long) (rgba[at] & 0xFF) * a;
                        green += (long) (rgba[at + 1] & 0xFF) * a;
                        blue += (long) (rgba[at + 2] & 0xFF) * a;
                        alpha += a;
                    }
                }
                int at = (y * out + x) * 4;
                if (alpha > 0) {
                    result[at] = (byte) ((red + alpha / 2) / alpha);
                    result[at + 1] = (byte) ((green + alpha / 2) / alpha);
                    result[at + 2] = (byte) ((blue + alpha / 2) / alpha);
                }
                int count = (toY - fromY) * (toX - fromX);
                result[at + 3] = (byte) ((alpha + count / 2) / count);
            }
        }
        return result;
    }
}
