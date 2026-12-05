package com.crystalgui.harness.scene;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import javax.imageio.ImageIO;

import com.crystalgraphics.harness.FrameInfo;
import com.crystalgraphics.harness.config.HarnessContext;
import com.crystalgraphics.harness.ui.UiDocumentScene;
import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

/**
 * The gate for {@code material()}'s arguments: a square per case, all drawn in one frame and read back at pixels each
 * argument decides. Prints {@code [ui-material-args]} lines ending PASS or the failures, and ends itself.
 */
public class CgUiMaterialArgsScene extends UiDocumentScene {

    private static final int SIZE = 60, STEP = 90, COLUMNS = 6;
    private static final String CARD = "material(cgui_harness:args_card", INK = "material(cgui_harness:args_ink";
    private static final int RED = 0xFF0000, GREEN = 0x00FF00, BLUE = 0x0000FF, BLACK = 0;

    /** A square's CSS, its text (null for none), and the pixels it must hold: x, y from its corner, then RGB. */
    private record Case(String name, String css, String text, int[]... at) {
    }

    private static final List<Case> CASES = new ArrayList<>();

    private static void add(String name, String css, String text, int[]... at) {
        CASES.add(new Case(name, css, text, at));
    }

    static {
        String box = "background-image: " + CARD;
        add("no arguments", box + ");", null, new int[]{30, 30, GREEN});
        add("a colour", box + ", _Tint #ff0000);", null, new int[]{30, 30, RED});
        add("another colour", box + ", _Tint blue);", null, new int[]{30, 30, BLUE});
        add("a number", box + ", _Amount 0);", null, new int[]{30, 30, BLACK});
        add("a variable", "--accent: #0000ff; " + box + ", _Tint var(--accent));", null, new int[]{30, 30, BLUE});
        add("a keyword", box + ", HALF on, _Tint red);", null, new int[]{10, 30, RED}, new int[]{50, 30, BLACK});
        add("a picture", box + ", _Tint white, _Map url(cgui_harness:textures/args_red.png));", null,
                new int[]{30, 30, RED});
        add("a name it has not", box + ", _Nope 4, _Tint red);", null, new int[]{30, 30, RED});
        add("a file refused", box + ", _Map url(\"C:/nothing.png\"));", null, new int[]{30, 30, GREEN});
        add("overlay", "overlay: " + CARD + ", _Tint red);", null, new int[]{30, 30, RED});
        add("in a mask", "background: #ff0000; mask: " + CARD + ", _Amount 1, HALF on);", null,
                new int[]{10, 30, RED});
        String ink = "color: #ffffff; font-size: 60px; ";
        add("text fill", ink + "fill-image: " + INK + ", _Tint red);", "█", new int[]{15, 30, RED});
        add("text fill, other", ink + "fill-image: " + INK + ", _Tint blue);", "█", new int[]{15, 30, BLUE});
        add("text fill, none", ink + "fill-image: " + INK + ");", "█", new int[]{15, 30, GREEN});
        add("text shadow", "color: transparent; font-size: 60px; text-shadow: 0 0 0 " + INK + ", _Tint red);", "█",
                new int[]{15, 30, RED});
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
        StringBuilder css = new StringBuilder(".root { background: #000000; }\n.box { position: absolute; width: " + SIZE
                + "px; height: " + SIZE + "px; }\n");
        for (int i = 0; i < CASES.size(); i++) {
            css.append(".c").append(i).append(" { left: ").append(x(i)).append("px; top: ").append(y(i))
                    .append("px; ").append(CASES.get(i).css()).append(" }\n");
        }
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
        for (int i = 0; i < CASES.size(); i++) {
            String text = CASES.get(i).text();
            UIElement square = text == null ? new UIElement() : new UIText(text);
            root.append(square.addClass("box").addClass("c" + i));
        }
        return root;
    }

    @Override
    protected void tick(HarnessContext ctx, FrameInfo frame) {
        // Materials and the picture have loaded by then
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
            for (int[] at : CASES.get(i).at()) {
                int got = shot.getRGB(x(i) + at[0], y(i) + at[1]);
                if (off(got, at[2], 16) <= 24 && off(got, at[2], 8) <= 24 && off(got, at[2], 0) <= 24) continue;
                failed++;
                System.out.println("[ui-material-args] FAIL " + CASES.get(i).name() + " at " + at[0] + "," + at[1]
                        + ": " + String.format("#%06x, not #%06x", got & 0xFFFFFF, at[2]));
            }
        }
        System.out.println("[ui-material-args] " + (failed == 0 ? "PASS " + CASES.size() + " cases" : failed + " failed"));
    }

    private static int off(int a, int b, int shift) {
        return Math.abs((a >> shift & 0xFF) - (b >> shift & 0xFF));
    }
}
