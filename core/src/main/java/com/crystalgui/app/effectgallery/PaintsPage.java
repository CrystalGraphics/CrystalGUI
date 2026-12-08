package com.crystalgui.app.effectgallery;

import com.crystalgraphics.api.material.CgBlendMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import javax.annotation.Nullable;

import com.crystalgraphics.api.material.CgMaterialDefinition;
import com.crystalgraphics.api.paint.effect.CgEffect;
import com.crystalgraphics.api.paint.effect.CgEffectPaint;
import com.crystalgraphics.render.draw.CgInstanceKind;
import com.crystalgraphics.render.precache.CgPipelinePrecache;
import com.crystalgraphics.text.style.CgTextStyle;
import com.crystalgui.app.gallery.GalleryChecks;
import com.crystalgui.app.gallery.GalleryChecks.Result;
import com.crystalgui.app.gallery.GalleryKit;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;

/** Gradients over a glyph, a line or the run; materials painting a fill and a shadow; materials drawing their own edge. */
final class PaintsPage extends UIElement {

    private static final String MAT = "crystalgraphics:demo/text_";
    /** The materials the CSS samples paint with. */
    static final String[] MATERIALS = {"galaxy", "fire", "rainbow", "plasma", "hologram"};
    private static final String SHAPE_FIRE = "crystalgraphics:shaders/demo/shape_fire.shader";
    /** Frames the live check lets a word settle on screen, then watches it. */
    private static final int SETTLE = 10, WATCH = 20;

    @Nullable
    private static volatile PaintsPage shown;
    /** The words whose material draws their own edge, painted from Java: watched for painting every frame. */
    private final List<JavaWord> edgeWords = new ArrayList<>();
    /** The word the live check is on, the frame it began it, its paints a frame ago, and each word's frames painted again. */
    private int word, wordFrom = -1, paintsBefore;
    private int[] live;

    PaintsPage() {
        addClass("gg-page");
        Samples s = new Samples("paints", this);
        append(GalleryKit.header(EffectPage.PAINTS));
        String gradient = " fill-color: transparent; fill-image: linear-gradient(to bottom, #FFF8D0, #FFC840 50%, #D08A10 52%, #FFE070);";
        String lines = "Two" + (char) 10 + "lines";
        UIElement breaks = GalleryKit.card("Gradients", "fill-break: across the run, again on each line, or on each glyph");
        breaks.append(GalleryKit.row("gg-tiles",
                s.word(lines, "The run", "fill-break: bounding-box;" + gradient),
                s.word(lines, "Each line", "fill-break: clone;" + gradient),
                s.word(lines, "Each glyph", "fill-break: glyph;" + gradient)));
        UIElement materials = GalleryKit.card("Materials", "material(): a UI material painting the fill, its time running");
        UIElement row = GalleryKit.element("gg-tiles");
        for (String m : MATERIALS) {
            row.append(s.word(Character.toUpperCase(m.charAt(0)) + m.substring(1), "stroke-width: 2.5px; stroke-color: #120820;"
                    + " paint-order: stroke; fill-color: transparent; fill-image: material(" + MAT + m + ");"));
        }
        materials.append(row);
        UIElement edges = GalleryKit.card("Materials that draw their own edge",
                "A stencil step: the material reads the shape's distance and decides where it covers (Java's CgEffect)");
        CgPipelinePrecache.request(p -> p.addPass(SHAPE_FIRE, CgInstanceKind.QUAD));
        edges.append(GalleryKit.row("gg-tiles",
                GalleryKit.tile(edge(style(CgEffect.of(
                        CgEffect.outerGlow("flames").paint(CgEffectPaint.material(fire("flames", 0, 0.12f))).stencil(true)
                                .blend(CgBlendMode.ADDITIVE),
                        CgEffect.fill("fill").paint(0xFFFFE6B0))), "FIRE"), "Flames off a glow",
                        "outerGlow(...).paint(material(shape_fire)).stencil(true)"),
                GalleryKit.tile(edge(style(CgEffect.of(
                        CgEffect.fill("fill").paint(CgEffectPaint.material(fire("burning", 1, 0.06f))).stencil(true))), "FIRE"),
                        "A burning fill", "fill(...).paint(material(shape_fire)).stencil(true)"),
                GalleryKit.tile(edge(style(CgEffect.of(
                        CgEffect.stroke("edge").width(3f).paint(CgEffectPaint.material(fire("flicker", 2, 0f))).stencil(true),
                        CgEffect.fill("fill").paint(0xFF101828))), "FIRE"), "A flickering stroke",
                        "stroke(...).paint(material(shape_fire)).stencil(true)")));
        append(breaks, materials, edges);
        onConnected(() -> shown = this);
    }

    /** An edge word, kept for the live check. */
    private JavaWord edge(CgTextStyle style, String text) {
        JavaWord word = new JavaWord(style, text);
        edgeWords.add(word);
        return word;
    }

    private static CgTextStyle style(CgEffect effect) {
        return CgTextStyle.builder(null).size(42f).effect(effect).build();
    }

    /** {@code demo/shape_fire.shader} as effect {@code effect}, reaching {@code reach} of an em. */
    private static CgMaterialDefinition fire(String name, int effect, float reach) {
        return CgMaterialDefinition.of("crystalgui:materials/effect_gallery_" + name, SHAPE_FIRE)
                .value("_Effect", effect).value("_Reach", reach).build();
    }

    static void checks() {
        String page = EffectPage.PAINTS.id();
        List<CgEffectPaint> paints = new ArrayList<>();
        for (String m : MATERIALS) paints.add(CgEffectPaint.material(MAT + m));
        GalleryChecks.add("effects.paints.materials", page, "Every material a CSS sample names loads as a UI material",
                frame -> {
                    List<String> waiting = new ArrayList<>();
                    for (int i = 0; i < paints.size(); i++) {
                        try {
                            if (paints.get(i).drawnMaterial() == null) waiting.add(MATERIALS[i]);
                        } catch (RuntimeException e) {
                            return Result.fail(MATERIALS[i] + ": " + e.getMessage());
                        }
                    }
                    if (waiting.isEmpty()) return Result.pass(MATERIALS.length + " materials loaded");
                    return frame < 900 ? null : Result.fail("still loading: " + waiting);
                });
        GalleryChecks.add("effects.paints.live", page,
                "A word painted with a material paints again every frame, its time running, never kept", frame -> {
                    PaintsPage p = shown;
                    if (p == null) return frame < 300 ? null : Result.fail("the page never showed");
                    // One word at a time, scrolled into view: a word off screen is culled and never paints
                    if (frame < 60) return null;   // the materials load and the page settles first
                    int n = p.edgeWords.size();
                    if (p.live == null) p.live = new int[n];
                    if (p.word < n) {
                        JavaWord w = p.edgeWords.get(p.word);
                        if (p.wordFrom < 0) p.wordFrom = frame;
                        int t = frame - p.wordFrom;
                        if (t < SETTLE) {
                            if (w.box() != null) w.box().scrollIntoView();
                        } else {
                            if (t > SETTLE && w.paints > p.paintsBefore) p.live[p.word]++;
                            if (t == SETTLE + WATCH) {
                                p.word++;
                                p.wordFrom = -1;
                            }
                        }
                        p.paintsBefore = w.paints;
                        return null;
                    }
                    boolean all = true;
                    for (int l : p.live) all &= l == WATCH;
                    String v = "each of " + n + " material words painted again in " + Arrays.toString(p.live) + " of "
                            + WATCH + " frames on screen";
                    return all ? Result.pass(v) : Result.fail(v);
                });
    }
}
