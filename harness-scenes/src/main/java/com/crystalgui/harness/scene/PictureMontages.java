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
                        + " 5px 6px 4px #00000099, inset -3px -3px 2px #FFFFFF90;"));
        asContent("stress-image", "stress");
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
