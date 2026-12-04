package com.crystalgui.app.effectgallery;

import java.util.List;
import java.util.Locale;

import com.crystalgui.app.gallery.GalleryRoute;

/**
 * The Effect Gallery's pages, in the order its rail lists them within each section: what CSS paints around text and
 * pictures, and the numbers behind it.
 */
public enum EffectPage implements GalleryRoute {
    KINDS("Every kind", Section.EFFECTS, "minecraft:glowstone_dust",
            "Fill, stroke, drop and inner shadow, outer and inner glow, each on a word and on a picture.",
            "CgEffect", "CssEffects"),
    STROKES("Strokes", Section.EFFECTS, "minecraft:string",
            "Where a stroke sits, how its corners join, a list of strokes, and paint order putting them under or over.",
            "stroke-*", "stroke-align", "paint-order"),
    SHADOWS("Shadows and glows", Section.EFFECTS, "minecraft:ender_eye",
            "Shadows cast and inset, blurred and spread, from the fill alone, added as light; a shadow with no offset glows.",
            "text-shadow", "picture-shadow"),
    PAINTS("Gradients and materials", Section.EFFECTS, "minecraft:blaze_powder",
            "Gradients across a glyph, a line or the run; materials painting a fill or a shadow; flames that draw their own edge.",
            "fill-image", "material()", "CgEffectPaint"),
    PICTURES("Pictures", Section.SHAPES, "minecraft:painting",
            "A file, an icon, an item and an entity Minecraft draws, outlined and glowing along their own shape.",
            "picture-shadow", "CgPictureFields"),
    ANIMATED("Animated pictures", Section.SHAPES, "minecraft:firework_rocket",
            "GIF, WebP and APNG playing wherever an image goes: url(), image(), sprite(), overlay, outline and mask.",
            "url()", "background-image", "CgImage"),
    CSS("CSS", Section.SHAPES, "minecraft:writable_book",
            "Every property, a sample beside it written as you would write it.",
            "fill-*", "stroke-*", "paint-order", "text-shadow", "picture-shadow"),
    STATIONS("The seventeen styles", Section.SHAPES, "minecraft:name_tag",
            "CrystalGraphics' text demo, each style drawn from its Java and again from its CSS: the two the same, step by step.",
            "CgTextStyle", "CssTextStyle"),
    PERFORMANCE("Performance", Section.LAB, "minecraft:redstone",
            "A page of many effects and the frame it costs, live: those painted with a material paint every frame.",
            "CgCanvas.live"),
    CHECKS("Checks", Section.LAB, "minecraft:writable_book",
            "Every claim the Effect Gallery makes, measured on this client. Run all checks proves them one after another.",
            "GalleryChecks");

    /** The rail's sections, in order. */
    enum Section {
        EFFECTS("Effects"),
        SHAPES("Shapes and styles"),
        LAB("Under the hood");

        final String title;

        Section(String title) {
            this.title = title;
        }
    }

    private final String title, icon, lead;
    private final Section section;
    private final List<String> apis;

    EffectPage(String title, Section section, String icon, String lead, String... apis) {
        this.title = title;
        this.section = section;
        this.icon = icon;
        this.lead = lead;
        this.apis = List.of(apis);
    }

    @Override
    public String title() {
        return title;
    }

    @Override
    public String section() {
        return section.title;
    }

    @Override
    public boolean built() {
        return true;
    }

    @Override
    public String icon() {
        return icon;
    }

    @Override
    public String lead() {
        return lead;
    }

    @Override
    public List<String> apis() {
        return apis;
    }

    /** Its checks' page id: {@code effects.<name>}, apart from the Game Gallery's. */
    @Override
    public String id() {
        return "effects." + name().toLowerCase(Locale.ROOT);
    }
}
