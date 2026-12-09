package com.crystalgui.harness.scene;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The montages {@code cgui-picture-montage} draws, by name: a list of looks each, written by hand to show what an
 * effect makes possible.
 *
 * <pre>{@code
 * put("neon", look("Tube", "stroke-color: white; stroke-width: 1px; %s: 0 0 6px #FF40C0;"),
 *             look("Halo", "%s: 0 0 14px 6px gold plus-lighter;"));
 * }</pre>
 *
 * <ul>
 *   <li>{@code %s} in a look's declarations is the shadow property: {@code picture-shadow} on a picture,
 *       {@code text-shadow} on the text row.</li>
 *   <li>A montage's own {@code sheet} adds rules for the whole page, such as a backdrop on {@code .cell}; {@code .c0},
 *       {@code .c1} name a column's cells.</li>
 * </ul>
 */
final class PictureMontages {

    private PictureMontages() {
    }

    /** The rows: the stress shapes, the gallery's star and a warning icon. */
    static final String[] SHAPES = {
            "crystalgui:textures/gallery/star.png", "icon:crystalgui:general/warningDialog",
            "cgui_stress:textures/cat.png", "cgui_stress:textures/tree.png", "cgui_stress:textures/gear.png",
            "cgui_stress:textures/leaf.png", "cgui_stress:textures/horse.png", "cgui_stress:textures/skull.png",
            "cgui_stress:textures/hand.png", "cgui_stress:textures/bolt.png", "cgui_stress:textures/snowflake.png"};

    record Look(String name, String declarations) {
    }

    /** @param content whether each shape is an {@code image} element, rather than an element's {@code overlay} */
    record Montage(String sheet, List<Look> looks, boolean content) {
        int size() {
            return looks.size();
        }

        String name(int i) {
            return looks.get(i).name();
        }

        String css(int i, String shadowProperty) {
            return looks.get(i).declarations().replace("%s", shadowProperty);
        }
    }

    private static final Map<String, Montage> MONTAGES = new LinkedHashMap<>();

    static Montage get(String name) {
        Montage montage = MONTAGES.get(name);
        if (montage == null) {
            throw new IllegalArgumentException("no montage '" + name + "': there are " + MONTAGES.keySet());
        }
        return montage;
    }

    private static Look look(String name, String declarations) {
        return new Look(name, declarations);
    }

    private static void put(String name, String sheet, Look... looks) {
        MONTAGES.put(name, new Montage(sheet, List.of(looks), false));
    }

    private static void content(String name, String sheet, Look... looks) {
        MONTAGES.put(name, new Montage(sheet, List.of(looks), true));
    }

    /** {@code of}'s looks with each shape as an {@code image} element: the pictures should match. */
    private static void asContent(String name, String of) {
        Montage montage = get(of);
        MONTAGES.put(name, new Montage(montage.sheet() + " .pic { object-fit: contain; }", montage.looks(), true));
    }

    static {
        // Every effect kind, one a column: the picture stress test, and the before-picture of the layer-style work
        put("stress", "",
                look("Plain", ""),
                look("Stroke out", "stroke-color: #140A30; stroke-width: 3px; stroke-align: outset;"),
                look("Stroke centre", "stroke-color: #140A30; stroke-width: 3px; stroke-align: center;"),
                look("Stroke in", "stroke-color: #140A30; stroke-width: 3px; stroke-align: inset;"),
                look("Outer glow", "%s: 0 0 8px 2px #FFB020 plus-lighter;"),
                look("Drop shadow", "%s: 6px 7px 6px #000000C0;"),
                look("Hard spread", "%s: 4px 4px 0 3px #E01E3C;"),
                look("Inner shadow", "%s: inset 4px 4px 4px #000000C0;"),
                look("Inner glow", "%s: inset 0 0 6px 1px #FFFFFF;"),
                look("All", "stroke-color: #FFFFFF; stroke-width: 2px; %s: 0 0 10px 2px #FF60C0 plus-lighter,"
                        + " 5px 6px 4px #00000099, inset -3px -3px 2px #FFFFFF90; satin: 19deg 10px 8px #300060 50%;"
                        + " bevel: inner 5px 150%;"));
        asContent("stress-image", "stress");
        put("gradients", ".txt { color: #FFFFFF; }",
                look("Rainbow burst", "stroke-width: 4px; stroke-color: white; stroke-image: distance-gradient(#FF2040,"
                        + " #FF9000, #FFE000, #30D060, #2090FF, #9040FF);"),
                look("Fire glow", "%s: 0 0 5px 5px distance-gradient(#FFFFFF, #FFE040 25%, #FF4010 60%,"
                        + " #80000000);"),
                look("Holo rim", "stroke-width: 3px; stroke-color: white; stroke-image: conic-gradient(#60F0FF,"
                        + " #FF80E0, #FFF080, #80FFB0, #60F0FF);"),
                look("Metal bar", "fill-image: reflected-gradient(#FFFFFF 0%, #B8C4D0 15%, #3A4450 45%, #E0E8F0 70%,"
                        + " #50586A); stroke-width: 1px; stroke-color: #20242C;"),
                look("Spotlight", "fill-image: radial-gradient(circle at 30% 25%, #FFFFFFF0, #FFFFFF00 40%,"
                        + " #000000D0);"),
                look("Sparkle", "%s: 0 0 5px 3px diamond-gradient(#FFFFFF, #80E0FF 60%, #2040FF00) plus-lighter;"),
                look("Candy cane", "fill-image: linear-gradient(45deg, #E01030 0% 10%, #FFF 10% 20%, #E01030 20% 30%,"
                        + " #FFF 30% 40%, #E01030 40% 50%, #FFF 50% 60%, #E01030 60% 70%, #FFF 70% 80%,"
                        + " #E01030 80% 90%, #FFF 90% 100%); stroke-width: 2px; stroke-color: #500010;"),
                look("Sunset drop", "%s: 6px 7px 3px linear-gradient(#FF2060, #6020C0);"));
        put("patterns", ".txt { color: #FFFFFF; }",
                look("Checker", "fill-image: pattern(url(cgui_stress:patterns/checker.png));"),
                look("Hazard stroke", "stroke-width: 3px; stroke-color: white;"
                        + " stroke-image: pattern(url(cgui_stress:patterns/hazard.png));"),
                look("Scales", "fill-image: pattern(url(cgui_stress:patterns/scales.png), 0.75, 30deg);"
                        + " stroke-width: 2px; stroke-color: #06281C;"),
                look("Glitter glow", "%s: 0 0 6px 2px pattern(url(cgui_stress:patterns/glitter.png));"),
                look("On the shape", "fill-image: pattern(url(cgui_stress:patterns/weave.png));"),
                look("On the canvas", "fill-image: pattern(url(cgui_stress:patterns/weave.png), fixed);"),
                look("Shifted weave", "fill-image: pattern(url(cgui_stress:patterns/weave.png), 2, 8px 8px);"),
                look("Stretched art", "fill-image: url(crystalgui:textures/gallery/star.png);"));
        // Blend modes over a colourful backdrop, which each cell paints behind its shape
        put("blend-modes", ".txt { color: #FFFFFF; }"
                        + " .cell { background-image: linear-gradient(135deg, #2060C0, #E04080, #F0C020, #30B070); }",
                look("Multiply shadow", "%s: 7px 8px 3px #9060E0 multiply;"),
                look("Screen leak", "%s: 0 0 12px 5px #FF9040 screen;"),
                look("Overlay tint", "fill-image: linear-gradient(#FF3000, #FF3000); fill-blend-mode: overlay;"),
                look("Dodge glow", "%s: 0 0 10px 5px #A08040 color-dodge;"),
                look("Difference stroke", "stroke-width: 4px; stroke-color: white; stroke-blend-mode: difference;"),
                look("Recolour", "fill-image: linear-gradient(#20D0C0, #20D0C0); fill-blend-mode: color;"),
                look("Hard mix", "fill-image: linear-gradient(90deg, #303030, #D0D0D0); fill-blend-mode: hard-mix;"),
                look("Hard light element", "mix-blend-mode: hard-light;"),
                look("Difference element", "mix-blend-mode: difference;"));
        // A falloff through a curve: halos, tubes and ripples a plain glow cannot make
        put("contours", ".txt { color: #FFFFFF; }",
                look("Neon tube", "stroke-width: 1px; stroke-color: white;"
                        + " %s: 0 0 14px 2px #FF30C0 contour(ring-double anti-aliased);"),
                look("Halo", "%s: 0 0 16px 2px #40E0FF contour(ring);"),
                look("Sonar", "%s: 0 0 22px 2px #60FF90 contour(sawtooth anti-aliased);"),
                look("Pinstripe", "%s: inset 0 0 10px 1px #FFFFFF contour(ring);"),
                look("Chrome", "%s: inset 0 0 14px 2px #FFFFFF contour(rolling-slope);"),
                look("Own curve", "%s: 0 0 18px 3px gold contour(0 0, 20% 100% corner, 40% 10% corner, 100% 60%);"),
                look("Smoke", "%s: 6px 8px 10px 2px #000000 noise(60%);"),
                look("Stardust", "%s: 0 0 18px 6px #FFD87080 noise(90%);"));
        // One light at six angles over one look: every cast part turns together
        put("light", ".txt { color: #E8E0D0; } .cell { background-color: #8A93A6; }"
                        + " .pic, .txt { stroke-width: 1px; stroke-color: #20242C; }",
                look("0", "light-angle: 0deg; %s: light(7px) 3px #000000B0, inset light(3px) 2px #FFFFFF;"),
                look("60", "light-angle: 60deg; %s: light(7px) 3px #000000B0, inset light(3px) 2px #FFFFFF;"),
                look("120", "light-angle: 120deg; %s: light(7px) 3px #000000B0, inset light(3px) 2px #FFFFFF;"),
                look("180", "light-angle: 180deg; %s: light(7px) 3px #000000B0, inset light(3px) 2px #FFFFFF;"),
                look("240", "light-angle: 240deg; %s: light(7px) 3px #000000B0, inset light(3px) 2px #FFFFFF;"),
                look("300", "light-angle: 300deg; %s: light(7px) 3px #000000B0, inset light(3px) 2px #FFFFFF;"));
        // A raised surface: facets, grooves and glints no shadow can fake
        put("bevel", ".txt { color: #C8CCD8; } .cell { background-color: #8A93A6; }",
                look("Rounded", "bevel: inner 7px;"),
                look("Chisel", "bevel: inner 8px chisel 200%;"),
                look("Gold", "fill-image: linear-gradient(#FFE080, #B07810); bevel: inner 6px chisel 200%"
                        + " gloss(ring) highlight(#FFF8D0 screen) shadow(#603800 80% multiply);"),
                look("Plinth", "stroke-width: 1px; stroke-color: #20242C; bevel: outer 6px 200%;"),
                look("Emboss", "bevel: emboss 8px 200%;"),
                look("Pressed", "bevel: inner 6px down 150%;"),
                look("Groove", "bevel: pillow 8px 200%;"),
                look("Rim", "stroke-width: 6px; stroke-color: #C0A050; bevel: stroke 6px 250%;"),
                look("Candy", "fill-image: linear-gradient(#FF6090, #C01050); bevel: inner 10px soften(2px) 200%"
                        + " highlight(white 100% screen) shadow(#600028 multiply);"));
        // Folds of light that follow the outline
        put("satin", ".txt { color: #FFFFFF; }",
                look("Silk", "fill-image: linear-gradient(#E04080, #E04080); satin: 19deg 14px 10px #400020 70%;"),
                look("Brushed metal", "fill-image: reflected-gradient(#FFFFFF, #8890A0 40%, #E8ECF4 70%, #606878);"
                        + " satin: 90deg 10px 8px #202830 60% contour(gaussian);"),
                look("Mercury", "fill-image: linear-gradient(#C8D0DC, #707888); satin: 45deg 12px 8px white 90% screen"
                        + " contour(ring) invert; bevel: inner 6px 200%;"),
                look("Oil slick", "fill-image: conic-gradient(#40F0C0, #6060FF, #F040C0, #FFC040, #40F0C0);"
                        + " satin: 135deg 16px 10px #101828 80% multiply contour(ring-double);"),
                look("Velvet", "fill-image: linear-gradient(#601080, #601080); satin: 0deg 6px 12px #E0A0FF 80% screen"
                        + " invert;"),
                look("Marble", "fill-image: radial-gradient(circle at 35% 30%, #C0F0FF, #2060A0);"
                        + " satin: 60deg 14px 6px white 80% screen contour(rolling-slope);"));
        // What the rest of Photoshop's glow and shadow settings add
        put("glows", ".txt { color: #283048; }",
                look("Rim light", "%s: 0 0 14px 2px #A0E0FF range(40%) plus-lighter;"),
                look("Fairy dust", "%s: 0 0 10px 8px distance-gradient(#FFFFFF, #FFD040 40%, #FF406000)"
                        + " jitter(60%) plus-lighter;"),
                look("From within", "%s: inset 0 0 18px #FFE080 from-center;"),
                look("Softer", "%s: 0 0 14px 3px #FF60C0;"),
                look("Precise", "%s: 0 0 14px 3px #FF60C0 precise;"),
                look("Cut out", "fill-opacity: 0.3; color: #FFFFFF50; %s: 6px 8px 5px #000000E0 knockout;"),
                look("Not cut", "fill-opacity: 0.3; color: #FFFFFF50; %s: 6px 8px 5px #000000E0;"));
        // What the image element does that an overlay cannot: fits, corners, padding and its own size
        content("image-fit", ".pic { background-color: #00000040; }",
                look("Contain", "object-fit: contain; width: 80px; height: 48px;"),
                look("Cover", "object-fit: cover; width: 80px; height: 48px;"),
                look("Fill", "object-fit: fill; width: 80px; height: 48px;"),
                look("None, cut", "object-fit: none; width: 56px; height: 56px;"),
                look("Round", "object-fit: cover; border-radius: 36px;"),
                look("Padded", "padding: 10px; border: 2px solid white; border-radius: 16px;"),
                look("Cover, stroked", "object-fit: cover; width: 80px; height: 48px; stroke: white; stroke-width: 2px;"),
                look("Natural", "width: auto; height: auto; max-width: 96px;"),
                look("Width only", "width: 56px; height: auto;"));
    }
}
