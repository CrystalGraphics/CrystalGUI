package com.crystalgui.harness.scene;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.imageio.ImageIO;

import com.crystalgraphics.harness.FrameInfo;
import com.crystalgraphics.harness.config.HarnessContext;
import com.crystalgraphics.harness.ui.UiDocumentScene;
import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.animation.Animation;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

/**
 * The gate for text that moves: rows of text in every way it is drawn (8px to 64px, bitmap and distance field, snap on
 * and off, shadow, stroke, on half pixels) under a box that slides, grows and turns in small steps. Each step is read
 * back, and every letter must be where the transform puts it, move evenly from the step before, and leave the picture
 * exactly as it was once the box is back at rest. Prints {@code [text-motion] PASS} or a line a failure, and ends
 * itself.
 *
 * <pre>{@code
 * ./gradlew :gl-debug-harness:runHarness --args="--mode=cgui-text-motion"
 * }</pre>
 */
public class CgUiTextMotionScene extends UiDocumentScene {

    /** Frames a step is given: the document records beside the render thread, so a pose is on screen a frame or two later. */
    private static final int WARM = 90, EVERY = 6;
    private static final int STAGE_X = 40, STAGE_Y = 30, STAGE_W = 700, STAGE_H = 520;
    /**
     * How far a letter may be from where the transform puts it, and how far that may change in one step, in px. Bitmap
     * text is held close: a snap or a quarter-pixel flip lands there. Large, distance-field and outlined text measures
     * less evenly, text gamma weighting a thin edge by where it falls in its pixel.
     */
    private static final double CLOSE = 0.45, LOOSE = 0.95;

    /** A row: where it is in the stage, its height, what makes it different, and what it says. */
    private static final String[][] ROWS = {
            {"8", "18", "font-size: 8px; text-raster: bitmap", "Hamgo"},
            {"32", "22", "font-size: 11px", "Hamgo"},
            {"60.5", "24", "font-size: 14px", "Hamgo"},
            {"90.25", "28", "font-size: 18px; font-weight: bold", "Hamgo"},
            {"124", "36", "font-size: 24px", "Hamgo"},
            {"166.5", "70", "font-size: 48px", "Hamgo"},
            {"240", "90", "font-size: 64px; text-raster: msdf", "Hamgo"},
            {"336.5", "24", "font-size: 14px; text-raster: msdf", "Hamgo"},
            {"366.25", "24", "font-size: 14px; pixel-snap: none", "Hamgo"},
            {"396.5", "26", "font-size: 14px; text-shadow: 2px 2px 0 #808080", "Hamgo"},
            {"430", "28", "font-size: 16px; -webkit-text-stroke: 1px #808080", "Hamgo"},
            {"466", "30", "font-size: 18px", "\u2B50\uD83D\uDD25\uD83C\uDF40\uD83D\uDE00"},
    };

    private static double allowed(int row) {
        String css = ROWS[row][2];
        return css.contains("msdf") || css.contains("stroke") || css.contains("48px") ? LOOSE : CLOSE;
    }

    /** A step: what the stage's transform is, as CSS, and as the numbers a letter's place is predicted from. */
    private record Step(String name, String css, double dx, double dy, double scale, double degrees) {
    }

    private final List<Step> steps = new ArrayList<>();
    private UIElement stage;
    private Animation posed;

    public CgUiTextMotionScene() {
        steps.add(new Step("rest", "none", 0, 0, 1, 0));
        for (int i = 1; i <= 16; i++) add("slide", i * 0.13, i * 0.07, 1, 0);
        for (int i = 0; i <= 24; i++) add("grow", 0, 0, 0.95 + i * 0.05 / 24, 0);
        for (int i = 1; i <= 12; i++) add("swell", 0, 0, 1 + i * 0.008, 0);
        for (int i = 1; i <= 12; i++) add("turn", 0, 0, 1, i * 0.3);
        steps.add(new Step("landed", "none", 0, 0, 1, 0));
    }

    private void add(String name, double dx, double dy, double scale, double degrees) {
        String css = String.format(Locale.ROOT, "translate(%.4fpx, %.4fpx) rotate(%.4fdeg) scale(%.6f)", dx, dy, degrees, scale);
        steps.add(new Step(name, css, dx, dy, scale, degrees));
    }

    @Override
    protected float scale() {
        return 1f;
    }

    @Override
    protected void style(StyleEngine styles) {
        StringBuilder css = new StringBuilder(".root { background: #202020; }\n"
                + ".stage { position: absolute; left: " + STAGE_X + "px; top: " + STAGE_Y + "px; width: " + STAGE_W
                + "px; height: " + STAGE_H + "px; transform-origin: 50% 50%; }\n"
                + ".row { position: absolute; left: 20.5px; color: #FFFFFF; letter-spacing: 24px; }\n");
        for (int i = 0; i < ROWS.length; i++) {
            css.append(".r").append(i).append(" { top: ").append(ROWS[i][0]).append("px; ").append(ROWS[i][2]).append("; }\n");
        }
        styles.addStylesheet(StyleSheet.parse(css.toString()));
    }

    @Override
    protected UIElement build(HarnessContext ctx) {
        UIElement root = new UIElement().addClass("root");
        stage = new UIElement().addClass("stage");
        for (int i = 0; i < ROWS.length; i++) stage.append(new UIText(ROWS[i][3]).addClass("row").addClass("r" + i));
        return root.append(stage);
    }

    @Override
    protected void tick(HarnessContext ctx, FrameInfo frame) {
        int at = (int) frame.getFrameNumber() - WARM;
        if (at < 0) return;
        int step = at / EVERY;
        if (step < steps.size()) {
            if (at % EVERY == 0) pose(steps.get(step));
            else if (at % EVERY == EVERY - 1) ctx.getArtifactService().requestCapture("s" + step);
        } else if (at == steps.size() * EVERY + 2) {
            check(ctx);
            finish();
        }
    }

    /** As a tween written from Java does it: a transform set afresh, with no running animation to say it moves. */
    private void pose(Step step) {
        inDocument(() -> {
            if (posed != null) posed.cancel();
            posed = null;
            if (step.css().equals("none")) return;
            posed = stage.animate(1000, Keyframe.at(0).set("transform", step.css()), Keyframe.at(1).set("transform", step.css()));
            posed.pause();
        });
    }

    // ── Judging ─────────────────────────────────────────────────────────────────────────────────

    /** One letter at rest: the pixels it covers, and its weight's centre. */
    private record Letter(int row, int index, int x0, int y0, int x1, int y1, double cx, double cy) {
    }

    private void check(HarnessContext ctx) {
        List<BufferedImage> shots = new ArrayList<>();
        for (int i = 0; i < steps.size(); i++) {
            File file = new File(ctx.getOutputSettings().getOutputDir(), ctx.getOutputSettings().getOutputName() + "-s" + i + ".png");
            try {
                shots.add(ImageIO.read(file));
            } catch (IOException e) {
                throw new IllegalStateException("no capture at " + file, e);
            }
        }
        BufferedImage rest = shots.get(0), landed = shots.get(shots.size() - 1);
        List<Letter> letters = letters(rest);
        int failed = 0;
        if (letters.size() < ROWS.length * 4) {
            System.out.println("[text-motion] FAIL only " + letters.size() + " letters found at rest");
            failed++;
        }
        double centreX = STAGE_X + STAGE_W / 2.0, centreY = STAGE_Y + STAGE_H / 2.0;
        for (Letter letter : letters) {
            double worst = 0, worstUneven = 0, lastX = 0, lastY = 0;
            String worstAt = "", unevenAt = "", last = "";
            for (int s = 1; s < steps.size() - 1; s++) {
                Step step = steps.get(s);
                double radians = Math.toRadians(step.degrees()), cos = Math.cos(radians) * step.scale(),
                        sin = Math.sin(radians) * step.scale();
                double rx = letter.cx - centreX, ry = letter.cy - centreY;
                double wantX = centreX + cos * rx - sin * ry + step.dx(), wantY = centreY + sin * rx + cos * ry + step.dy();
                double[] got = measure(shots.get(s), letter, wantX - letter.cx, wantY - letter.cy, step.scale());
                double offX = got == null ? 99 : got[0] - wantX, offY = got == null ? 99 : got[1] - wantY;
                double far = Math.hypot(offX, offY);
                if (far > worst) {
                    worst = far;
                    worstAt = step.name() + " step " + s;
                }
                if (step.name().equals(last)) {
                    double uneven = Math.hypot(offX - lastX, offY - lastY);
                    if (uneven > worstUneven) {
                        worstUneven = uneven;
                        unevenAt = step.name() + " step " + s;
                    }
                }
                lastX = offX;
                lastY = offY;
                last = step.name();
            }
            if (worst <= allowed(letter.row()) && worstUneven <= allowed(letter.row())) continue;
            failed++;
            System.out.printf(Locale.ROOT, "[text-motion] FAIL row %d (%s) letter %d: %.2f px off at %s, jumps %.2f px at %s%n",
                    letter.row(), ROWS[letter.row()][2], letter.index(), worst, worstAt, worstUneven, unevenAt);
        }
        int changed = 0;
        for (int y = 0; y < rest.getHeight(); y++) {
            for (int x = 0; x < rest.getWidth(); x++) {
                if (Math.abs(grey(rest, x, y) - grey(landed, x, y)) > 8) changed++;
            }
        }
        if (changed > 0) {
            failed++;
            System.out.println("[text-motion] FAIL back at rest " + changed + " pixels differ from before it moved");
        }
        System.out.println("[text-motion] " + (failed == 0 ? "PASS " + letters.size() + " letters over " + steps.size()
                + " steps" : failed + " failed of " + letters.size() + " letters"));
    }

    /** The letters of each row at rest: runs of inked columns, the letter spacing keeping them apart. */
    private static List<Letter> letters(BufferedImage shot) {
        List<Letter> out = new ArrayList<>();
        for (int row = 0; row < ROWS.length; row++) {
            int top = STAGE_Y + (int) Float.parseFloat(ROWS[row][0]), bottom = Math.min(shot.getHeight(), top + Integer.parseInt(ROWS[row][1]) + 2);
            int from = -1, index = 0;
            for (int x = STAGE_X; x < Math.min(shot.getWidth(), STAGE_X + STAGE_W); x++) {
                boolean ink = false;
                for (int y = top; y < bottom && !ink; y++) ink = weight(shot, x, y) > 40;
                if (ink && from < 0) from = x;
                if (!ink && from >= 0) {
                    int y0 = bottom, y1 = top;
                    double sum = 0, sx = 0, sy = 0;
                    for (int px = from - 2; px < x + 2; px++) {
                        for (int y = top - 1; y < bottom; y++) {
                            double w = weight(shot, px, y);
                            if (w <= 0) continue;
                            sum += w;
                            sx += w * (px + 0.5);
                            sy += w * (y + 0.5);
                            y0 = Math.min(y0, y);
                            y1 = Math.max(y1, y + 1);
                        }
                    }
                    out.add(new Letter(row, index++, from - 2, y0 - 1, x + 2, y1 + 1, sx / sum, sy / sum));
                    from = -1;
                }
            }
        }
        return out;
    }

    /** The weight's centre of {@code letter} in {@code shot}, looked for where it should be; null where nothing is. */
    private static double[] measure(BufferedImage shot, Letter letter, double movedX, double movedY, double scale) {
        int grow = 2 + (int) Math.ceil(Math.max(letter.x1 - letter.x0, letter.y1 - letter.y0) * Math.abs(scale - 1) / 2);
        double sum = 0, sx = 0, sy = 0;
        for (int y = (int) Math.floor(letter.y0 + movedY) - grow; y < letter.y1 + movedY + grow; y++) {
            for (int x = (int) Math.floor(letter.x0 + movedX) - grow; x < letter.x1 + movedX + grow; x++) {
                double w = weight(shot, x, y);
                sum += w;
                sx += w * (x + 0.5);
                sy += w * (y + 0.5);
            }
        }
        return sum == 0 ? null : new double[]{sx / sum, sy / sum};
    }

    private static int grey(BufferedImage shot, int x, int y) {
        int c = shot.getRGB(x, y);
        return ((c >> 16 & 0xFF) + (c >> 8 & 0xFF) + (c & 0xFF)) / 3;
    }

    /** How much lighter than the ground: the ground's own level, and its noise, count for nothing. */
    private static double weight(BufferedImage shot, int x, int y) {
        if (x < 0 || y < 0 || x >= shot.getWidth() || y >= shot.getHeight()) return 0;
        return Math.max(0, grey(shot, x, y) - 0x22);
    }
}
