package com.crystalgui.harness.scene;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import javax.imageio.ImageIO;

import com.crystalgraphics.harness.FrameInfo;
import com.crystalgraphics.harness.config.HarnessContext;
import com.crystalgraphics.harness.ui.UiDocumentScene;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.style.CssDefaults;
import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIElement;

/**
 * The gate for CSS {@code mask}: a blue square on black per kind of mask image, one frame read back and each checked at
 * pixels its mask keeps or hides. Prints {@code [ui-mask] PASS} or a line a failure, and ends itself.
 */
public class CgUiMaskScene extends UiDocumentScene {

    private static final int SIZE = 60, STEP = 90, COLUMNS = 5;
    private static final String RIM = "crystalgui:textures/gallery/rim.png";

    /** One square: what it is styled with, and what its picture must show. */
    private record Case(String name, String css, Check check) {
    }

    private interface Check {
        /** Null when {@code shot} is right for the square at ({@code x}, {@code y}), else what is wrong. */
        String wrong(BufferedImage shot, int x, int y);
    }

    private static final List<Case> CASES = new ArrayList<>();

    private static void add(String name, String css, Check check) {
        CASES.add(new Case(name, css, check));
    }

    /** The blue channel at ({@code dx}, {@code dy}) from the square's corner. */
    private static int blue(BufferedImage shot, int x, int y, int dx, int dy) {
        return shot.getRGB(x + dx, y + dy) & 0xFF;
    }

    /** Each of {@code at}'s {dx, dy, expected blue} within {@code by}. */
    private static Check pixels(int by, int[]... at) {
        return (shot, x, y) -> {
            for (int[] p : at) {
                int seen = blue(shot, x, y, p[0], p[1]);
                if (Math.abs(seen - p[2]) > by) return "at " + p[0] + "," + p[1] + " blue is " + seen + ", not " + p[2];
            }
            return null;
        };
    }

    /** Every pixel of the square as case {@code other}'s. */
    private static Check sameAs(int other) {
        return (shot, x, y) -> {
            for (int dy = 0; dy < SIZE; dy++) {
                for (int dx = 0; dx < SIZE; dx++) {
                    int seen = blue(shot, x, y, dx, dy), want = blue(shot, x(other), y(other), dx, dy);
                    if (Math.abs(seen - want) > 4) return "at " + dx + "," + dy + " blue is " + seen + ", not " + want;
                }
            }
            return null;
        };
    }

    /** The blue at the middle of each quarter of the square. */
    private static Check quarters(int topLeft, int topRight, int bottomLeft, int bottomRight) {
        return pixels(2, new int[]{15, 15, topLeft}, new int[]{45, 15, topRight}, new int[]{15, 45, bottomLeft},
                new int[]{45, 45, bottomRight});
    }

    /** Part of the square shows and part does not: between {@code least} and {@code most} of it. */
    private static Check partly(double least, double most) {
        return (shot, x, y) -> {
            int lit = 0;
            for (int dy = 0; dy < SIZE; dy++) {
                for (int dx = 0; dx < SIZE; dx++) if (blue(shot, x, y, dx, dy) > 128) lit++;
            }
            double share = lit / (double) (SIZE * SIZE);
            return share >= least && share <= most ? null : "shows " + Math.round(share * 100) + "% of itself";
        };
    }

    /** Each texel of the file's area shows as its alpha says, at the middle of the texel. */
    private static Check alphaOf(String texture, int rx, int ry, int rw, int rh) {
        BufferedImage file;
        try (InputStream in = CgUiMaskScene.class.getResourceAsStream("/assets/crystalgui/textures/" + texture)) {
            file = ImageIO.read(in);
        } catch (IOException e) {
            throw new IllegalStateException(texture, e);
        }
        List<int[]> at = new ArrayList<>();
        for (int ty = 0; ty < rh; ty++) {
            for (int tx = 0; tx < rw; tx++) {
                at.add(new int[]{(2 * tx + 1) * SIZE / (2 * rw), (2 * ty + 1) * SIZE / (2 * rh),
                        file.getRGB(rx + tx, ry + ty) >>> 24});
            }
        }
        return pixels(60, at.toArray(new int[0][]));
    }

    static {
        add("none", "", pixels(2, new int[]{30, 30, 255}, new int[]{2, 2, 255}));
        add("clear colour", "mask: rgba(0, 0, 0, 0);", pixels(2, new int[]{30, 30, 0}, new int[]{2, 2, 0}));
        add("half colour", "mask: rgba(0, 0, 0, 0.5);", pixels(40, new int[]{30, 30, 128}));
        add("gradient", "mask: linear-gradient(to right, #000000 50%, transparent 50%);",
                pixels(2, new int[]{15, 30, 255}, new int[]{45, 30, 0}));
        add("list", "mask: linear-gradient(to right, #000000 50%, transparent 50%),"
                        + " linear-gradient(to bottom, #000000 50%, transparent 50%);",
                pixels(2, new int[]{15, 15, 255}, new int[]{45, 15, 255}, new int[]{15, 45, 255}, new int[]{45, 45, 0}));
        add("shape", "mask: shape(checkmark);", partly(0.03, 0.7));
        add("icon", "mask: icon(\"crystalgui:files/folder\");", partly(0.1, 0.9));
        add("grid", "mask: grid(20, #000000, 4);", partly(0.1, 0.6));
        add("cross-fade", "mask: cross-fade(#000000 50%, rgba(0, 0, 0, 0));", pixels(40, new int[]{30, 30, 128}));
        add("sliced picture", "mask: sprite(\"" + RIM + "\", \"0 0 48 48\", \"16 16 16 16\");", partly(0.85, 0.99));
        add("picture region", "mask: image(\"crystalgui:textures/gui/ore_styles.png\", \"50 35 10 10\"); mask-size: 100% 100%;",
                alphaOf("gui/ore_styles.png", 50, 35, 10, 10));
        add("sheet entry", "mask: asset(\"crystalgui:ore\", \"checkbox-check\");",
                alphaOf("gui/ore_styles.png", 50, 35, 10, 10));
        add("material", "mask: material(cgui_harness:aurora);", partly(0.5, 1.0));
        // Turned, so rasterised each frame, and after a mask that filled its layer: nothing of that one may show
        add("svg after another mask", "transform: rotate(180deg); mask: icon(\"crystalgui:files/folder\");",
                pixels(2, new int[]{2, 2, 0}, new int[]{57, 2, 0}, new int[]{2, 57, 0}, new int[]{57, 57, 0}));
        add("missing picture", "mask: url(crystalgui:textures/gallery/none.png); mask-size: 100% 100%;", pixels(2, new int[]{30, 30, 255}));
        // The border and the outline are masked with the rest, and nothing past the mask's rect shows
        add("whole element", "border: 6px solid #0000ff; outline: 4px solid #0000ff; outline-offset: 2px;"
                        + " mask: linear-gradient(to right, #000000 50%, transparent 50%);",
                pixels(2, new int[]{3, 30, 255}, new int[]{57, 30, 0}, new int[]{-4, 30, 0}));
        // Composite: a left half on top of a top half. Pixels are the quarters: TL, TR, BL, BR
        String halves = "mask: linear-gradient(to right, #000000 50%, transparent 50%),"
                + " linear-gradient(to bottom, #000000 50%, transparent 50%); mask-composite: ";
        add("add", halves + "add;", quarters(255, 255, 255, 0));
        add("subtract", halves + "subtract;", quarters(0, 0, 255, 0));
        add("intersect", halves + "intersect;", quarters(255, 0, 0, 0));
        add("exclude", halves + "exclude;", quarters(0, 255, 255, 0));
        add("shorthand operator", "mask: linear-gradient(to right, #000000 50%, transparent 50%) exclude,"
                + " linear-gradient(to bottom, #000000 50%, transparent 50%);", quarters(0, 255, 255, 0));
        // The inversion idioms: a hole cut out of the whole, the hole being the left half
        add("inverted by exclude", "mask: linear-gradient(to right, #000000 50%, transparent 50%),"
                + " linear-gradient(#ffffff, #ffffff); mask-composite: exclude;", quarters(0, 255, 0, 255));
        add("inverted by subtract", "mask: linear-gradient(#ffffff, #ffffff),"
                + " linear-gradient(to right, #000000 50%, transparent 50%); mask-composite: subtract;",
                quarters(0, 255, 0, 255));
        // Three layers, the operators repeating: (TL half intersect (left half exclude top half))
        add("three layers", "mask: linear-gradient(#000000, #000000),"
                + " linear-gradient(to right, #000000 50%, transparent 50%),"
                + " linear-gradient(to bottom, #000000 50%, transparent 50%); mask-composite: intersect, exclude;",
                quarters(0, 255, 255, 0));
        add("none layer subtracting", "mask: none, linear-gradient(#000000, #000000); mask-composite: subtract;",
                quarters(0, 0, 0, 0));
        add("none layer excluding", "mask: none, linear-gradient(#000000, #000000); mask-composite: exclude;",
                quarters(255, 255, 255, 255));
        add("missing layer intersecting", "mask: url(crystalgui:textures/gallery/none.png),"
                + " linear-gradient(#000000, #000000); mask-composite: intersect;", quarters(0, 0, 0, 0));
        add("half alpha excluding", "mask: rgba(0, 0, 0, 0.5), linear-gradient(#000000, #000000);"
                + " mask-composite: exclude;", pixels(40, new int[]{30, 30, 128}));
        add("sliced hole", "mask: sprite(\"" + RIM + "\", \"0 0 48 48\", \"16 16 16 16\"),"
                + " linear-gradient(#ffffff, #ffffff); mask-composite: exclude;", partly(0.01, 0.15));
        // In a layer of its own: the composite lands in a layer, not the target
        add("composite faded", halves + "intersect; opacity: 0.5;",
                pixels(4, new int[]{15, 15, 128}, new int[]{45, 15, 0}, new int[]{15, 45, 0}));
        // A picture enlarged six times samples alike alone and in a list: smooth, or hard where asked
        String region = "image(\"crystalgui:textures/gui/ore_styles.png\", \"50 35 10 10\")";
        for (String sampling : new String[]{"auto", "pixelated"}) {
            int alone = CASES.size();
            add("alone " + sampling, "image-rendering: " + sampling + "; mask: " + region + ";", partly(0.05, 0.95));
            add("listed " + sampling, "image-rendering: " + sampling + "; mask: " + region + ", rgba(0, 0, 0, 0);",
                    sameAs(alone));
        }
        add("filtered", "filter: blur(4px); mask: linear-gradient(to right, #000000 50%, transparent 50%);",
                pixels(30, new int[]{29, 30, 255}, new int[]{31, 30, 0}));
    }

    @Override
    protected boolean bare() {
        return true;
    }

    @Override
    protected float scale() {
        return 1f;
    }

    @Override
    protected void style(StyleEngine styles) {
        StringBuilder css = new StringBuilder("* { box-sizing: border-box; }\n.root { background: #000000; color: #FFFFFF; }\n"
                + ".box { position: absolute; width: " + SIZE + "px; height: " + SIZE + "px; background: #0000ff; }\n"
                // Half out of its clip: the mask must stay on the box, not squash into what shows
                + ".half { position: absolute; width: " + SIZE + "px; height: 30px; overflow: hidden; }\n"
                + ".sunk { width: " + SIZE + "px; height: " + SIZE + "px; flex-shrink: 0; background: #0000ff;"
                + " mask: linear-gradient(to bottom, #000000 50%, transparent 50%); }\n");
        for (int i = 0; i < CASES.size(); i++) {
            css.append(".c").append(i).append(" { left: ").append(x(i)).append("px; top: ").append(y(i))
                    .append("px; ").append(CASES.get(i).css()).append(" }\n");
        }
        css.append(".half { left: ").append(x(CASES.size())).append("px; top: ").append(y(CASES.size())).append("px; }\n");
        styles.addStylesheet(StyleSheet.parse(css.toString()));
    }

    private static int x(int i) {
        return 20 + i % COLUMNS * STEP;
    }

    private static int y(int i) {
        return 20 + i / COLUMNS * STEP;
    }

    @Override
    protected UIElement build(HarnessContext ctx) {
        UIElement root = new UIElement().addClass("root");
        root.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        for (int i = 0; i < CASES.size(); i++) root.append(new UIElement().addClass("box").addClass("c" + i));
        root.append(new UIElement().addClass("half").append(new UIElement().addClass("sunk")));
        return root;
    }

    @Override
    protected void tick(HarnessContext ctx, FrameInfo frame) {
        // Pictures, icons and the material have loaded by then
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
        int failed = 0;
        for (int i = 0; i < CASES.size(); i++) {
            String wrong = CASES.get(i).check().wrong(shot, x(i), y(i));
            if (wrong == null) continue;
            failed++;
            System.out.println("[ui-mask] FAIL " + CASES.get(i).name() + ": " + wrong);
        }
        String wrong = pixels(2, new int[]{30, 22, 255}).wrong(shot, x(CASES.size()), y(CASES.size()));
        if (wrong != null) {
            failed++;
            System.out.println("[ui-mask] FAIL half clipped: " + wrong);
        }
        System.out.println("[ui-mask] " + (failed == 0 ? "PASS " + (CASES.size() + 1) + " cases" : failed + " failed"));
    }
}
