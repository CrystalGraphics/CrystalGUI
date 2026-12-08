package com.crystalgui.harness.scene;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

import javax.imageio.ImageIO;

import com.crystalgraphics.harness.FrameInfo;
import com.crystalgraphics.harness.config.HarnessContext;
import com.crystalgraphics.harness.ui.UiDocumentScene;
import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.property.visual.paint.PaintBlend;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

/**
 * The gate for blend modes: a row a mode, each drawn over a known colour by the web's formulas worked out here, one frame
 * read back and every cell compared. Columns: {@code mix-blend-mode} with two colour pairs, the same at half opacity,
 * {@code background-blend-mode}, and a text fill layer's {@code fill-blend-mode}. Prints {@code [ui-blend] PASS} or a
 * line a failure, and ends itself.
 */
public class CgUiBlendScene extends UiDocumentScene {

    private static final int SIZE = 18, STEP = 22, COLUMNS = 6, TOLERANCE = 3;
    private static final int[][] BEHIND = {{0xCC, 0x73, 0x33}, {0x33, 0xCC, 0x66}};
    private static final int[][] SOURCE = {{0x4D, 0x99, 0xE6}, {0xE6, 0x4D, 0xB3}};
    private static final PaintBlend[] MODES = PaintBlend.values();

    @Override
    protected float scale() {
        return 1f;
    }

    private static String hex(int[] c) {
        return String.format("#%02X%02X%02X", c[0], c[1], c[2]);
    }

    private static int x(int column) {
        return 10 + column * STEP;
    }

    private static int y(int row) {
        return 8 + row * STEP;
    }

    @Override
    protected void style(StyleEngine styles) {
        StringBuilder css = new StringBuilder(".root { background: #000000; }\n"
                + ".cell { position: absolute; width: " + SIZE + "px; height: " + SIZE + "px; }\n"
                + ".over { width: " + SIZE + "px; height: " + SIZE + "px; }\n"
                + ".word { font-size: 60px; line-height: 1; margin-left: -8px; margin-top: -22px; }\n");
        for (int pair = 0; pair < 2; pair++) {
            css.append(".behind").append(pair).append(" { background: ").append(hex(BEHIND[pair])).append("; }\n");
            css.append(".source").append(pair).append(" { background: ").append(hex(SOURCE[pair])).append("; }\n");
        }
        for (int row = 0; row < MODES.length; row++) {
            String mode = MODES[row].css();
            css.append(".m").append(row).append(" { mix-blend-mode: ").append(mode).append("; }\n");
            css.append(".b").append(row).append(" { background-color: ").append(hex(BEHIND[0]))
                    .append("; background-image: linear-gradient(").append(hex(SOURCE[0])).append(", ")
                    .append(hex(SOURCE[0])).append("); background-blend-mode: ").append(mode).append("; }\n");
            css.append(".t").append(row).append(" { fill-color: ").append(hex(BEHIND[0]))
                    .append("; fill-image: linear-gradient(").append(hex(SOURCE[0])).append(", ")
                    .append(hex(SOURCE[0])).append("); fill-blend-mode: ").append(mode).append("; }\n");
            String layer = "linear-gradient(" + hex(SOURCE[0]) + ", " + hex(SOURCE[0]) + ")";
            css.append(".s").append(row).append(" { fill-color: ").append(hex(BEHIND[0])).append("; fill-image: ")
                    .append(layer).append(", ").append(layer).append("; fill-blend-mode: ").append(mode).append("; }\n");
            for (int column = 0; column < COLUMNS; column++) {
                css.append(".at").append(row).append('_').append(column).append(" { left: ").append(x(column))
                        .append("px; top: ").append(y(row)).append("px; }\n");
            }
        }
        css.append(".half { opacity: 0.5; }\n.clipped { overflow: hidden; }\n");
        styles.addStylesheet(StyleSheet.parse(css.toString()));
    }

    @Override
    protected UIElement build(HarnessContext ctx) {
        UIElement root = new UIElement().addClass("root");
        for (int row = 0; row < MODES.length; row++) {
            // Two pairs, then the first again at half opacity
            for (int column = 0; column < 3; column++) {
                int pair = column == 1 ? 1 : 0;
                UIElement over = new UIElement().addClass("over").addClass("source" + pair).addClass("m" + row);
                if (column == 2) over.addClass("half");
                root.append(cell(row, column).addClass("behind" + pair).append(over));
            }
            root.append(cell(row, 3).addClass("b" + row));
            root.append(cell(row, 4).addClass("clipped").append(new UIText("█").addClass("word").addClass("t" + row)));
            root.append(cell(row, 5).addClass("clipped").append(new UIText("█").addClass("word").addClass("s" + row)));
        }
        return root;
    }

    private static UIElement cell(int row, int column) {
        return new UIElement().addClass("cell").addClass("at" + row + "_" + column);
    }

    @Override
    protected void tick(HarnessContext ctx, FrameInfo frame) {
        if (frame.getFrameNumber() == 90) ctx.getArtifactService().requestCapture("frame");
        if (frame.getFrameNumber() == 93) {
            check(new File(ctx.getOutputSettings().getOutputDir(), ctx.getOutputSettings().getOutputName() + "-frame.png"));
            finish();
        }
    }

    private void check(File file) {
        BufferedImage shot;
        try {
            shot = ImageIO.read(file);
        } catch (IOException e) {
            throw new IllegalStateException("no capture at " + file, e);
        }
        int failed = 0, cases = 0;
        String[] columns = {"mix", "mix, second pair", "mix at half", "background", "text fill", "two text fills"};
        for (int row = 0; row < MODES.length; row++) {
            for (int column = 0; column < COLUMNS; column++) {
                int pair = column == 1 ? 1 : 0;
                int[] want = expected(MODES[row], BEHIND[pair], SOURCE[pair], column == 2 ? 0.5f : 1f, column < 3);
                if (column == 5) want = expected(MODES[row], want, SOURCE[0], 1f, false);
                int got = shot.getRGB(x(column) + SIZE / 2, y(row) + SIZE / 2);
                cases++;
                if (Math.abs((got >> 16 & 0xFF) - want[0]) <= TOLERANCE && Math.abs((got >> 8 & 0xFF) - want[1]) <= TOLERANCE
                        && Math.abs((got & 0xFF) - want[2]) <= TOLERANCE) continue;
                failed++;
                System.out.println("[ui-blend] FAIL " + MODES[row].css() + ", " + columns[column] + ": "
                        + String.format("#%06X", got & 0xFFFFFF) + " is not " + hex(want));
            }
        }
        System.out.println("[ui-blend] " + (failed == 0 ? "PASS " + cases + " cases" : failed + " of " + cases + " failed"));
    }

    // ── Compositing and Blending 1, and Photoshop's formulas, worked out apart from the shader ──────────────────

    /** {@code element}: an element's plus-lighter adds coverage too, which over an opaque backdrop is the same colour. */
    private static int[] expected(PaintBlend mode, int[] behind, int[] source, float alpha, boolean element) {
        double[] b = new double[3], s = new double[3];
        for (int i = 0; i < 3; i++) {
            b[i] = behind[i] / 255.0;
            s[i] = source[i] / 255.0;
        }
        double[] mixed = blend(mode, b, s);
        int[] out = new int[3];
        for (int i = 0; i < 3; i++) {
            double v = mode == PaintBlend.PLUS_LIGHTER ? Math.min(1, b[i] + alpha * s[i]) : (1 - alpha) * b[i] + alpha * mixed[i];
            out[i] = (int) Math.round(255 * Math.max(0, Math.min(1, v)));
        }
        return out;
    }

    private static double[] blend(PaintBlend mode, double[] b, double[] s) {
        switch (mode) {
            case HUE: return setLum(setSat(s, sat(b)), lum(b));
            case SATURATION: return setLum(setSat(b, sat(s)), lum(b));
            case COLOR: return setLum(s, lum(b));
            case LUMINOSITY: return setLum(b, lum(s));
            case DARKER_COLOR: return lum(s) < lum(b) ? s : b;
            case LIGHTER_COLOR: return lum(s) > lum(b) ? s : b;
            default: break;
        }
        double[] out = new double[3];
        for (int i = 0; i < 3; i++) out[i] = channel(mode, b[i], s[i]);
        return out;
    }

    private static double channel(PaintBlend mode, double b, double s) {
        double multiply = b * s, screen = b + s - b * s;
        double dodge = b == 0 ? 0 : s == 1 ? 1 : Math.min(1, b / (1 - s));
        double burn = b == 1 ? 1 : s == 0 ? 0 : 1 - Math.min(1, (1 - b) / s);
        return switch (mode) {
            case MULTIPLY -> multiply;
            case SCREEN -> screen;
            case OVERLAY -> hardLight(s, b);
            case HARD_LIGHT -> hardLight(b, s);
            case DARKEN -> Math.min(b, s);
            case LIGHTEN -> Math.max(b, s);
            case COLOR_DODGE -> dodge;
            case COLOR_BURN -> burn;
            case SOFT_LIGHT -> s <= 0.5 ? b - (1 - 2 * s) * b * (1 - b)
                    : b + (2 * s - 1) * ((b <= 0.25 ? ((16 * b - 12) * b + 4) * b : Math.sqrt(b)) - b);
            case DIFFERENCE -> Math.abs(b - s);
            case EXCLUSION -> b + s - 2 * b * s;
            case LINEAR_BURN -> Math.max(0, b + s - 1);
            case LINEAR_DODGE, PLUS_LIGHTER -> Math.min(1, b + s);
            case VIVID_LIGHT -> vivid(b, s);
            case LINEAR_LIGHT -> Math.max(0, Math.min(1, b + 2 * s - 1));
            case PIN_LIGHT -> s <= 0.5 ? Math.min(b, 2 * s) : Math.max(b, 2 * s - 1);
            case HARD_MIX -> vivid(b, s) >= 0.5 ? 1 : 0;
            case SUBTRACT -> Math.max(0, b - s);
            case DIVIDE -> s == 0 ? (b == 0 ? 0 : 1) : Math.min(1, b / s);
            default -> s;
        };
    }

    private static double hardLight(double b, double s) {
        if (s <= 0.5) return 2 * s * b;
        double t = 2 * s - 1;
        return b + t - b * t;
    }

    private static double vivid(double b, double s) {
        if (s <= 0.5) {
            double t = 2 * s;
            return b == 1 ? 1 : t == 0 ? 0 : 1 - Math.min(1, (1 - b) / t);
        }
        double t = 2 * s - 1;
        return b == 0 ? 0 : t == 1 ? 1 : Math.min(1, b / (1 - t));
    }

    private static double lum(double[] c) {
        return 0.3 * c[0] + 0.59 * c[1] + 0.11 * c[2];
    }

    private static double sat(double[] c) {
        return Math.max(c[0], Math.max(c[1], c[2])) - Math.min(c[0], Math.min(c[1], c[2]));
    }

    private static double[] setLum(double[] c, double l) {
        double d = l - lum(c);
        double[] out = {c[0] + d, c[1] + d, c[2] + d};
        double at = lum(out);
        double low = Math.min(out[0], Math.min(out[1], out[2])), high = Math.max(out[0], Math.max(out[1], out[2]));
        for (int i = 0; i < 3; i++) {
            if (low < 0) out[i] = at + (out[i] - at) * at / (at - low);
            if (high > 1) out[i] = at + (out[i] - at) * (1 - at) / (high - at);
        }
        return out;
    }

    private static double[] setSat(double[] c, double s) {
        double low = Math.min(c[0], Math.min(c[1], c[2])), high = Math.max(c[0], Math.max(c[1], c[2]));
        double[] out = new double[3];
        if (high > low) for (int i = 0; i < 3; i++) out[i] = (c[i] - low) * s / (high - low);
        return out;
    }
}
