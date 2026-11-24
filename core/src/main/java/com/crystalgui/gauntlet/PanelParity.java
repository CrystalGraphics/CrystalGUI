package com.crystalgui.gauntlet;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;

import javax.imageio.ImageIO;

/**
 * Two photographs of a container screen compared pixel for pixel over its panel, centred in the window as Minecraft
 * centres one: what a gauntlet's parity check counts.
 *
 * <pre>{@code
 * PanelParity.Result r = PanelParity.compare(vanilla, ours, 176, 166, scale, MASKS, diffPng);
 * check("inventory.parity", r.same(), r.detail());
 * }</pre>
 *
 * <ul>
 *   <li>{@code masks} are left out: x, y, width, height in GUI units from the panel's corner.</li>
 *   <li>The differing pixels are written magenta to {@code diff}.</li>
 * </ul>
 */
final class PanelParity {

    /** Whether the panels match, and the count and place of what differs. */
    record Result(boolean same, String detail) {
    }

    private PanelParity() {
    }

    static Result compare(Path vanilla, Path ours, int panelW, int panelH, int scale, int[][] masks, Path diff)
            throws IOException {
        BufferedImage a = ImageIO.read(vanilla.toFile()), b = ImageIO.read(ours.toFile());
        if (a.getWidth() != b.getWidth() || a.getHeight() != b.getHeight()) return new Result(false, "the captures differ in size");
        // Minecraft's GUI size rounds up, and its panel's corner is an integer division of it
        int gw = (a.getWidth() + scale - 1) / scale, gh = (a.getHeight() + scale - 1) / scale;
        int left = (gw - panelW) / 2 * scale, top = (gh - panelH) / 2 * scale;
        BufferedImage out = new BufferedImage(panelW * scale, panelH * scale, BufferedImage.TYPE_INT_ARGB);
        int compared = 0, differ = 0, minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, maxX = -1, maxY = -1;
        for (int y = 0; y < panelH * scale; y++) {
            for (int x = 0; x < panelW * scale; x++) {
                if (masked(masks, x / scale, y / scale)) continue;
                compared++;
                if ((a.getRGB(left + x, top + y) & 0xFFFFFF) == (b.getRGB(left + x, top + y) & 0xFFFFFF)) continue;
                differ++;
                out.setRGB(x, y, 0xFFFF00FF);
                minX = Math.min(minX, x / scale);
                minY = Math.min(minY, y / scale);
                maxX = Math.max(maxX, x / scale);
                maxY = Math.max(maxY, y / scale);
            }
        }
        ImageIO.write(out, "png", diff.toFile());
        String where = differ == 0 ? "" : ", units " + minX + "," + minY + " to " + maxX + "," + maxY + " (" + diff + ")";
        return new Result(differ == 0, differ + " of " + compared + " panel pixels differ at scale " + scale + where);
    }

    private static boolean masked(int[][] masks, int ux, int uy) {
        for (int[] m : masks) if (ux >= m[0] && ux < m[0] + m[2] && uy >= m[1] && uy < m[1] + m[3]) return true;
        return false;
    }
}
