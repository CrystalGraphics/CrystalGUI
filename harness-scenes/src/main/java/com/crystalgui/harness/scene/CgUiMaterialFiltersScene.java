package com.crystalgui.harness.scene;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;
import javax.imageio.ImageIO;

import com.crystalgraphics.harness.FrameInfo;
import com.crystalgraphics.harness.config.HarnessContext;
import com.crystalgraphics.harness.ui.UiDocumentScene;
import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIElement;

/**
 * The gate for {@code material()} in {@code filter}, {@code backdrop-filter}, {@code box-shadow} and {@code transition}: a
 * red square per case, all drawn in one
 * frame and read back at pixels the filter decides, inside the square and past it. A backdrop case's filter is on a
 * pane over its square. Prints {@code [ui-material-filters]} lines ending PASS or the failures, and ends itself.
 */
public class CgUiMaterialFiltersScene extends UiDocumentScene {

    private static final int SIZE = 60, STEP = 90, COLUMNS = 8;
    private static final String CARD = "filter: material(cgui_harness:filter_card";
    private static final int RED = 0xFF0000, GREEN = 0x00FF00, BLUE = 0x0000FF, BLACK = 0, HALF_RED = 0x800000;

    /** A square's CSS, or its pane's, and the pixels it must hold: x, y from its corner, then RGB. */
    private record Case(String name, boolean pane, String css, @Nullable String then, int[]... at) {
    }

    private static final List<Case> CASES = new ArrayList<>();
    /** The squares whose pane is in a filtered layer, which it then sees alone. */
    private static final List<Integer> ROOTED = new ArrayList<>();
    /** The case turned a second time. */
    private static int interrupted;

    private static void add(String name, String css, int[]... at) {
        CASES.add(new Case(name, false, css, null, at));
    }

    private static void behind(String name, String css, int[]... at) {
        CASES.add(new Case(name, true, "backdrop-filter: " + css + ";", null, at));
    }

    /** A pane whose backdrop-filter changes, held half way. */
    private static void behindChange(String name, String from, String to, int[]... at) {
        CASES.add(new Case(name, true, "backdrop-filter: " + from + "; transition: backdrop-filter 100s -50s linear;",
                "backdrop-filter: " + to + ";", at));
    }

    /** A square whose {@code property} changes once it is on screen, held half way through the change. */
    private static void change(String name, String property, String material, String from, String to, int[]... at) {
        CASES.add(new Case(name, false, property + ": " + from + "; transition: " + property
                + " 100s -50s linear material(" + material + ");", property + ": " + to + ";", at));
    }

    static {
        add("unchanged", CARD + ");", new int[]{30, 30, RED}, new int[]{66, 30, BLACK});
        add("a colour", CARD + ", _Tint black);", new int[]{30, 30, BLACK});
        add("a variable", "--accent: black; " + CARD + ", _Tint var(--accent));", new int[]{30, 30, BLACK});
        add("past the element", CARD + ", _Shift -12, _Reach 12);",
                new int[]{6, 30, BLACK}, new int[]{66, 30, RED}, new int[]{74, 30, BLACK});
        add("past it, no reach", CARD + ", _Shift -12);", new int[]{30, 30, RED}, new int[]{66, 30, BLACK});
        add("under opacity", "opacity: 0.5; " + CARD + ", _Shift -12, _Reach 12);",
                new int[]{30, 30, HALF_RED}, new int[]{66, 30, HALF_RED});
        add("after grayscale", "filter: grayscale(1) material(cgui_harness:filter_card);",
                new int[]{30, 30, 0x363636});
        add("before invert", "filter: material(cgui_harness:filter_card) invert(1);", new int[]{30, 30, 0x00FFFF});
        add("no such material", "filter: material(cgui_harness:nothing);", new int[]{30, 30, RED});
        add("not an element's", "filter: material(cgui_harness:args_ink);", new int[]{30, 30, RED});
        String card = "material(cgui_harness:filter_card";
        behind("backdrop unchanged", card + ")", new int[]{1, 1, RED}, new int[]{30, 30, RED});
        behind("backdrop a colour", card + ", _Tint black)", new int[]{30, 30, BLACK}, new int[]{66, 30, BLACK});
        behind("backdrop after grayscale", "grayscale(1) " + card + ")", new int[]{30, 30, 0x363636});
        behind("backdrop reads past", card + ", _Shift 40, _Reach 40)",
                new int[]{10, 30, RED}, new int[]{30, 30, BLACK});
        behind("backdrop round corners", card + ", _Tint black); border-radius: 20px",
                new int[]{1, 1, RED}, new int[]{30, 30, BLACK});
        int white = 0xFFFFFF, cyan = 0x00FFFF;
        behind("backdrop material not last", card + ", _Tint black) invert(1)", new int[]{30, 30, white});
        behind("backdrop without a material", "invert(1)", new int[]{30, 30, cyan}, new int[]{66, 30, BLACK});
        behind("backdrop blur and a lens alone", "blur(2px) bezel(8px) ior(1.5)", new int[]{30, 30, RED});
        behind("backdrop with a lens", "bezel(8px) ior(1.5) " + card + ", _Tint black)",
                new int[]{30, 30, BLACK}, new int[]{66, 30, BLACK});
        behind("backdrop two materials", card + ", _Tint #808080) " + card + ", _Tint #808080)",
                new int[]{30, 30, 0x400000});
        // Its output reaches past the box: a blur at the edge finds no red
        behind("backdrop blur after one", card + ", _Tint black) blur(8px)",
                new int[]{1, 30, BLACK}, new int[]{30, 30, BLACK});
        behind("backdrop box coordinates", card + ", _Shift 40, _Reach 40) invert(1)",
                new int[]{10, 30, cyan}, new int[]{30, 30, white});
        behind("backdrop chain turned", card + ", _Shift 40, _Reach 40) invert(1); transform: rotate(180deg)",
                new int[]{10, 30, white}, new int[]{50, 30, cyan});
        behind("backdrop chain round corners", card + ", _Tint black) invert(1); border-radius: 20px",
                new int[]{1, 1, RED}, new int[]{30, 30, white});
        ROOTED.add(CASES.size());
        behind("backdrop chain in a layer", card + ", _Tint black) invert(1)", new int[]{30, 30, white});
        String other = "material(cgui_harness:invert_card)";
        behindChange("backdrop material fading in", "none", card + ", _Tint black)", new int[]{30, 30, HALF_RED});
        behindChange("backdrop between two materials", card + ", _Tint black)", other, new int[]{30, 30, 0x008080});
        CASES.add(new Case("filter material fading out", false, CARD + ", _Tint black); transition: filter 100s"
                + " -50s linear;", "filter: none;",
                new int[]{30, 30, HALF_RED}));
        CASES.add(new Case("filter between two materials", false, CARD + ", _Tint black); transition: filter 100s"
                + " -50s linear;", "filter: " + other + ";", new int[]{30, 30, 0x008080}));
        behind("backdrop no such material", "material(cgui_harness:nothing)", new int[]{30, 30, RED});
        String shadow = " material(cgui_harness:shadow_card, _Tint #00ff00)";
        String wipe = "cgui_harness:change_card";
        String red = "linear-gradient(#ff0000, #ff0000)", green = "linear-gradient(#00ff00, #00ff00)";
        change("a change through a material", "background-image", wipe, red, green,
                new int[]{10, 30, GREEN}, new int[]{50, 30, RED});
        change("a change with round corners", "background-image", wipe + ", _Progress 0", red,
                green + "; border-radius: 20px", new int[]{1, 1, BLACK}, new int[]{10, 30, GREEN});
        change("a change with no such material", "background-image", "cgui_harness:nothing", red, green,
                new int[]{10, 30, 0x808000}, new int[]{50, 30, 0x808000});
        change("a mask changing", "mask", wipe, "linear-gradient(black, black)",
                "linear-gradient(transparent, transparent)", new int[]{10, 30, BLACK}, new int[]{50, 30, RED});
        // Held three quarters through
        CASES.add(new Case("a change three quarters through", false, "background-image: " + red + "; transition:"
                + " background-image 100s -75s linear material(" + wipe + ");", "background-image: " + green + ";",
                new int[]{40, 30, GREEN}, new int[]{50, 30, RED}));
        // Turned to blue a quarter through, over the half-way change then on screen
        interrupted = CASES.size();
        change("a change interrupted", "background-image", wipe, red, green,
                new int[]{10, 30, BLUE}, new int[]{20, 30, GREEN}, new int[]{50, 30, RED});
        change("a colour takes no material", "background-color", wipe, "#ff0000", "#00ff00",
                new int[]{10, 30, 0x808000}, new int[]{50, 30, 0x808000});
        // A filter's own transition mixes its arguments: a tint half way from white to black
        CASES.add(new Case("a filter's argument mid-change", false, CARD + ", _Tint white); transition: filter 100s"
                + " -50s linear;", CARD + ", _Tint black);", new int[]{30, 30, HALF_RED}));
        // Another keyword cannot blend: the two are drawn and cross-faded
        String half = "material(cgui_harness:args_card, _Tint white";
        CASES.add(new Case("filter another keyword", false, "filter: " + half + "); transition: filter 100s -50s"
                + " linear;", "filter: " + half + ", HALF on);", new int[]{10, 30, RED}, new int[]{50, 30, HALF_RED}));
        add("shadow around", "box-shadow: 0 0 0 10px" + shadow + ";",
                new int[]{30, 30, RED}, new int[]{66, 30, GREEN}, new int[]{74, 30, BLACK});
        add("shadow inset", "box-shadow: inset 0 0 0 10px" + shadow + ";",
                new int[]{30, 30, RED}, new int[]{5, 30, GREEN}, new int[]{66, 30, BLACK});
        add("two shadows", "box-shadow: 0 0 0 5px #0000ff, 0 0 0 10px" + shadow + ";",
                new int[]{62, 30, 0x0000FF}, new int[]{67, 30, GREEN});
        add("shadow no such material", "box-shadow: 0 0 0 10px material(cgui_harness:nothing);",
                new int[]{30, 30, RED}, new int[]{66, 30, BLACK});
    }

    private final UIElement[] squares = new UIElement[CASES.size()];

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
                + "px; height: " + SIZE
                + "px; background: #ff0000; }\n");
        for (int i = 0; i < CASES.size(); i++) {
            Case c = CASES.get(i);
            css.append(".c").append(i).append(" { left: ").append(x(i)).append("px; top: ").append(y(i))
                    .append("px; ").append(c.pane() ? "" : c.css()).append(" }\n");
            if (c.then() != null) {
                css.append(".c").append(i).append(".on").append(c.pane() ? " .p" + i : "").append(" { ")
                        .append(c.then()).append(" }\n");
            }
            if (ROOTED.contains(i)) css.append(".c").append(i).append(" { filter: grayscale(0) }\n");
            if (i == interrupted) {
                css.append(".c").append(i).append(".again { background-image: linear-gradient(#0000ff, #0000ff); ")
                        .append("transition: background-image 100s -25s linear material(cgui_harness:change_card); }")
                        .append('\n');
            }
            if (c.pane()) {
                css.append(".p").append(i).append(" { width: ").append(SIZE).append("px; height: ").append(SIZE)
                        .append("px; ").append(c.css()).append("; }\n");
            }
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
            UIElement box = new UIElement().addClass("box").addClass("c" + i);
            if (CASES.get(i).pane()) box.append(new UIElement().addClass("p" + i));
            squares[i] = box;
            root.append(box);
        }
        return root;
    }

    @Override
    protected void tick(HarnessContext ctx, FrameInfo frame) {
        if (frame.getFrameNumber() == 30) {
            document().execute(() -> {
                for (int i = 0; i < CASES.size(); i++) if (CASES.get(i).then() != null) squares[i].addClass("on");
            });
        }
        if (frame.getFrameNumber() == 60) document().execute(() -> squares[interrupted].addClass("again"));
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
                System.out.println("[ui-material-filters] FAIL " + CASES.get(i).name() + " at " + at[0] + "," + at[1]
                        + ": " + String.format("#%06x, not #%06x", got & 0xFFFFFF, at[2]));
            }
        }
        System.out.println("[ui-material-filters] " + (failed == 0 ? "PASS " + CASES.size() + " cases" : failed + " failed"));
    }

    private static int off(int a, int b, int shift) {
        return Math.abs((a >> shift & 0xFF) - (b >> shift & 0xFF));
    }
}
