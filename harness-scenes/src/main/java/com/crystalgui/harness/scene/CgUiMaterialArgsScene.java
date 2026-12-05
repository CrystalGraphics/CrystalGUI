package com.crystalgui.harness.scene;

import com.crystalgraphics.render.draw.CgPipeline;
import com.crystalgraphics.material.CgMaterialShader;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.imageio.ImageIO;

import com.crystalgraphics.harness.FrameInfo;
import com.crystalgraphics.harness.config.HarnessContext;
import com.crystalgraphics.harness.ui.UiDocumentScene;
import com.crystalgraphics.render.CgFrameClock;
import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.transition.TransitionEngine;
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
    private static final int PURPLE = 0x800080, GREY = 0x808080, WHITE = 0xFFFFFF;

    /** A square's CSS, its text (null for none), and the pixels it must hold: x, y from its corner, then RGB. */
    private record Case(String name, String css, String text, int[]... at) {
    }

    private static final List<Case> CASES = new ArrayList<>();
    /** The cases read from a second capture, once their programs have had time to build: a cold driver takes a second. */
    private static int late, lateEnd;
    /** Squares that change at frame {@value #CHANGE}, 60 frames before the capture: halfway through two seconds. */
    private static final int CHANGE = 30;
    private static final Map<Integer, String> CHANGES = new LinkedHashMap<>();
    private final List<UIElement> squares = new ArrayList<>();
    private int driven = -1;
    /** Frames that had to wait for a compile, and draws that found nothing built, as of the change. */
    private long waits, misses;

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
        add("a missing file", box + ", _Map url(\"C:/nothing.png\"));", null, new int[]{30, 30, GREEN});
        // Top red, bottom blue: a resource's texture and a data: address's read the same way up
        add("a resource, halves", box + ", _Tint white, _Map url(cgui_harness:textures/args_halves.png));", null,
                new int[]{30, 15, RED}, new int[]{30, 45, BLUE});
        add("a data address, halves", box + ", _Tint white, _Map url(\"data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAIAAAACCAYAAABytg0kAAAAEklEQVR4nGP4z8DwH4QZoPR/AEPOB/n6gUr9AAAAAElFTkSuQmCC\"));", null,
                new int[]{30, 15, RED}, new int[]{30, 45, BLUE});
        add("overlay", "overlay: " + CARD + ", _Tint red);", null, new int[]{30, 30, RED});
        add("in a mask", "background: #ff0000; mask: " + CARD + ", _Amount 1, HALF on);", null,
                new int[]{10, 30, RED});
        String ink = "color: #ffffff; font-size: 60px; ";
        add("text fill", ink + "fill-image: " + INK + ", _Tint red);", "█", new int[]{15, 30, RED});
        add("text fill, other", ink + "fill-image: " + INK + ", _Tint blue);", "█", new int[]{15, 30, BLUE});
        add("text fill, none", ink + "fill-image: " + INK + ");", "█", new int[]{15, 30, GREEN});
        add("text shadow", "color: transparent; font-size: 60px; text-shadow: 0 0 0 " + INK + ", _Tint red);", "█",
                new int[]{15, 30, RED});
        change(box + ", _Tint red); transition: background-image 2s linear;", "background-image: " + CARD
                + ", _Tint blue);");
        add("halfway on a box", before(), null, new int[]{30, 30, PURPLE});
        change(ink + "fill-image: " + INK + ", _Tint red); transition: fill-image 2s linear;", "fill-image: " + INK
                + ", _Tint blue);");
        add("halfway on text", before(), "█", new int[]{15, 30, PURPLE});
        change(ink + "color: transparent; text-shadow: 0 0 0 " + INK + ", _Tint red); transition: text-shadow 2s linear;",
                "text-shadow: 0 0 0 " + INK + ", _Tint blue);");
        add("halfway on a text shadow", before(), "█", new int[]{15, 30, PURPLE});
        change("box-shadow: 0 0 0 8px " + CARD + ", _Tint red); transition: box-shadow 2s linear;",
                "box-shadow: 0 0 0 8px " + CARD + ", _Tint blue);");
        add("halfway on a box shadow", before(), null, new int[]{-4, 30, PURPLE});
        // Plain keywords, first asked for at the change: nothing has built them
        late = CASES.size();
        change(box + ", _Tint red);", "background-image: " + CARD + ", _Tint red, RIGHT on);");
        add("an unbuilt keyword", before(), null, new int[]{10, 30, BLACK}, new int[]{50, 30, RED});
        change("background: #ff0000;", "mask: " + CARD + ", RIGHT on);");
        add("one in a mask", before(), null, new int[]{10, 30, BLACK}, new int[]{50, 30, RED});
        change("background: #ff0000;", "filter: material(cgui_harness:filter_card, SWAP on);");
        add("one in a filter", before(), null, new int[]{30, 30, BLUE});
        change("", "backdrop-filter: material(cgui_harness:invert_card, GREY on);");
        add("one in a backdrop-filter", before(), null, new int[]{30, 30, GREY});
        lateEnd = CASES.size();
        add("a file's hex value", "background-image: material(cgui_harness:args_hex);", null, new int[]{30, 30, RED});
        add("driven from Java", box + ", _Tint white, _Amount var(--amount, 1));", null, new int[]{30, 30, GREY});
        add("beside it, still", box + ", _Tint white, _Amount 1);", null, new int[]{30, 30, WHITE});
    }

    private static String before() {
        return CHANGES.get(CASES.size()).split("\n")[0];
    }

    /** The next case's two states. */
    private static void change(String before, String after) {
        CHANGES.put(CASES.size(), before + "\n" + after);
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
        CHANGES.forEach((i, states) -> css.append(".c").append(i).append(".go { ").append(states.split("\n")[1])
                .append(" }\n"));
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
        // Transitions by the frames' own time, so frame 90 is the same instant on every machine
        TransitionEngine.timeSource(() -> (long) (CgFrameClock.seconds() * 1e9));
        UIElement root = new UIElement().addClass("root");
        for (int i = 0; i < CASES.size(); i++) {
            String text = CASES.get(i).text();
            UIElement square = text == null ? new UIElement() : new UIText(text);
            root.append(square.addClass("box").addClass("c" + i));
            squares.add(square);
            if (CASES.get(i).name().startsWith("driven")) driven = i;
        }
        return root;
    }

    @Override
    protected void tick(HarnessContext ctx, FrameInfo frame) {
        int at = (int) frame.getFrameNumber();
        if (at == CHANGE) {
            waits = CgMaterialShader.compileWaits();
            misses = CgPipeline.misses();
            document().execute(() -> CHANGES.keySet().forEach(i -> squares.get(i).addClass("go")));
        }
        // A new value every frame, ending at a half before the capture
        if (at <= 80) document().execute(() -> squares.get(driven).setVariable("--amount", Float.toString(at / 160f)));
        // Materials and the picture have loaded by then
        if (frame.getFrameNumber() == 90) ctx.getArtifactService().requestCapture("frame");
        if (frame.getFrameNumber() == 600) ctx.getArtifactService().requestCapture("late");
        if (frame.getFrameNumber() == 603) {
            check(capture(ctx, "frame"), capture(ctx, "late"));
            finish();
        }
    }

    private static BufferedImage capture(HarnessContext ctx, String name) {
        File file = new File(ctx.getOutputSettings().getOutputDir(),
                ctx.getOutputSettings().getOutputName() + "-" + name + ".png");
        try {
            return ImageIO.read(file);
        } catch (IOException e) {
            throw new IllegalStateException("no capture at " + file, e);
        }
    }

    private void check(BufferedImage first, BufferedImage second) {
        int failed = 0;
        for (int i = 0; i < CASES.size(); i++) {
            BufferedImage shot = i >= late && i < lateEnd ? second : first;
            for (int[] at : CASES.get(i).at()) {
                int got = shot.getRGB(x(i) + at[0], y(i) + at[1]);
                if (off(got, at[2], 16) <= 24 && off(got, at[2], 8) <= 24 && off(got, at[2], 0) <= 24) continue;
                failed++;
                System.out.println("[ui-material-args] FAIL " + CASES.get(i).name() + " at " + at[0] + "," + at[1]
                        + ": " + String.format("#%06x, not #%06x", got & 0xFFFFFF, at[2]));
            }
        }
        // A keyword set first asked for mid-run is built in the background, never at its draw
        long waited = CgMaterialShader.compileWaits() - waits, missed = CgPipeline.misses() - misses;
        System.out.println("[ui-material-args] after the change: " + waited + " compile waits, " + missed
                + " pipeline misses");
        if (waited != 0) {
            failed++;
            System.out.println("[ui-material-args] FAIL a frame waited for a compile");
        }
        System.out.println("[ui-material-args] " + (failed == 0 ? "PASS " + CASES.size() + " cases" : failed + " failed"));
    }

    private static int off(int a, int b, int shift) {
        return Math.abs((a >> shift & 0xFF) - (b >> shift & 0xFF));
    }
}
