package com.crystalgui.app.effectgallery;

import com.crystalgraphics.api.material.CgBlendMode;
import com.crystalgraphics.api.paint.effect.CgEffect;
import com.crystalgraphics.api.paint.effect.CgEffectPaint;
import com.crystalgraphics.asset.codec.CgAssetVersions;
import com.crystalgraphics.asset.codec.CgAssetYaml;
import com.crystalgraphics.asset.kind.CgLookKinds;
import com.crystalgraphics.asset.tree.CgAssetData;
import com.crystalgraphics.demo.CgTextDemo;
import com.crystalgraphics.text.style.CgTextStyle;
import com.crystalgui.style.GeneralGroup;
import com.crystalgui.style.property.visual.text.FontStyle;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.lang.reflect.RecordComponent;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * CrystalGraphics' text demo's seventeen styles ({@link CgTextDemo#stations()}), each written in CSS: what the Effect
 * Gallery's styles page shows beside the demo's own, and what its check, and the exactness test, compare step by step.
 *
 * <pre>{@code
 * for (String[] s : EffectStations.STATIONS) sheet.append('.').append(s[0]).append(" { ").append(s[1]).append(" }");
 * List<CgTextStyle> java = EffectStations.java();                       // the demo's, in the same order
 * String wrong = EffectStations.differences(EffectStations.looks(css), EffectStations.looks(java.get(i)));
 * }</pre>
 *
 * <ul>
 *   <li>Lengths are px at each station's own size, where they equal the demo's units; a colour step's opacity is folded
 *       into its alpha, as CSS writes it, to the 8 bits a colour holds.</li>
 *   <li>A step's id (a name an asset variant overrides it by, which draws nothing) is not compared.</li>
 * </ul>
 */
public final class EffectStations {

    private EffectStations() {
    }

    private static final String MAT = "crystalgraphics:demo/text_";

    /** Each station's name and its CSS, in the demo's order: {@code {"neon", "color: ...; text-shadow: ..."}}. */
    public static final String[][] STATIONS = {
            {"damage", "font-family: \"Arial Black\"; font-style: oblique 29.7deg; font-size: 62.13333px;"
                    + " stroke-width: 2.2px; stroke-color: #350C01; stroke-linejoin: round;"
                    + " paint-order: stroke; text-shadow: " + extrusion() + ";"
                    + " fill-color: transparent; fill-break: clone; fill-image: linear-gradient(to bottom,"
                    + " #FECE30 26.4%, #FFC530 31.7%, #FF7124 52.7%, #FF2F13 68.4%, #FE120C 78.9%);"},
            {"neon", "font-weight: bold;"
                    + " color: #FFE6F6; text-shadow: 0 0 6px 1px #FF60C0 plus-lighter, 0 0 24px 3px #FF2AA0C0 plus-lighter;"},
            {"hollow", "font-weight: bold;"
                    + " fill-color: transparent; stroke-width: 3px; stroke-color: #60E8FF; stroke-align: center;"
                    + " stroke-linejoin: round; text-shadow: 0 0 12px #40E0FF60 plus-lighter fill;"},
            {"galaxy", "font-weight: bold;"
                    + " stroke-width: 2.5px; stroke-color: #E8D8FF; stroke-linejoin: round; paint-order: stroke;"
                    + " text-shadow: 0 0 24px 3px #7040FF90 plus-lighter fill;"
                    + " fill-color: transparent; fill-image: material(" + MAT + "galaxy);"},
            {"inferno", "font-weight: bold;"
                    + " stroke-width: 2.5px; stroke-color: #2A0600; stroke-linejoin: round; paint-order: stroke;"
                    + " text-shadow: 0 -8px 20px 2px #FF4A00C0 plus-lighter fill;"
                    + " fill-color: transparent; fill-image: material(" + MAT + "fire);"},
            {"rainbow", "font-weight: bold;"
                    + " stroke-width: 3px; stroke-color: #101010; stroke-linejoin: round; paint-order: stroke;"
                    + " text-shadow: 3px 4px 6px #00000090 fill;"
                    + " fill-color: transparent; fill-image: material(" + MAT + "rainbow);"},
            {"electric", "font-weight: bold; font-style: oblique 4.6deg;"
                    + " stroke-width: 2px; stroke-color: #020818; stroke-linejoin: round; paint-order: stroke;"
                    + " text-shadow: 0 0 20px 3px #40A0FFA0 plus-lighter fill;"
                    + " fill-color: transparent; fill-image: material(" + MAT + "electric);"},
            {"embossed", "font-weight: bold;"
                    + " color: #9AA0A8; text-shadow: inset -2px -2px 2px #202428C0, inset 2px 2px 2px #FFFFFFD0,"
                    + " 2px 3px 4px #00000070;"},
            {"comic", "font-weight: bold; font-style: oblique -6.8deg;"
                    + " color: #FFE030; stroke-width: 6px; stroke-color: #000; stroke-linejoin: round;"
                    + " text-shadow: 9px 9px #E01E3C;"},
            {"stacked", "font-weight: bold; color: #101830; stroke-width: 4px, 8px, 12px, 16px; stroke-linejoin: round;"
                    + " stroke-color: #FFF, #20D0F0, #2060E0, #5020A0;"},
            {"plasma", "font-weight: bold;"
                    + " stroke-width: 3.5px; stroke-color: #120820; stroke-linejoin: round; paint-order: stroke;"
                    + " text-shadow: 3px 4px 8px #000000A0 fill;"
                    + " fill-color: transparent; fill-image: material(" + MAT + "plasma);"},
            {"hologram", "font-weight: bold; text-shadow: 0 0 20px 2px #20C0FF60 plus-lighter;"
                    + " fill-color: transparent; fill-image: material(" + MAT + "hologram); fill-blend-mode: plus-lighter;"},
            {"level-up", "font-weight: bold;"
                    + " stroke-width: 2px; stroke-color: #6A4000; stroke-linejoin: round; paint-order: stroke;"
                    + " text-shadow: 0 0 18px 2px #FFC03090 plus-lighter fill; fill-color: transparent; fill-break: clone;"
                    + " fill-image: linear-gradient(to bottom, #FFF8D0, #FFC840 50%, #D08A10 52%, #FFE070);"},
            {"speed", "font-weight: bold; font-style: oblique 19.3deg;"
                    + " color: #FFF; stroke-width: 2px; stroke-color: #0A1A40; stroke-linejoin: round;"
                    + " text-shadow: -10px 0 #50A0FF99 fill, -20px 0 #3080FF59 fill, -30px 0 #3080FF2E fill;"},
            {"glitch", "font-weight: bold; text-shadow: 5px 1px #2080FFC0 plus-lighter, -5px 0 #FF2040C0 plus-lighter;"
                    + " fill-color: transparent; fill-image: material(" + MAT + "glitch);"},
            {"extrude", "font-weight: bold;"
                    + " stroke-width: 1.5px; stroke-color: #FFE0D0; stroke-linejoin: round; paint-order: stroke;"
                    + " fill-color: transparent; fill-break: glyph; fill-image: linear-gradient(to bottom, #FF8A60, #E03A20);"
                    + " text-shadow: " + depth() + ", 16px 18px 12px #00000080 fill;"},
            {"critical", "font-family: \"Segoe UI\"; font-weight: bold; font-style: oblique 24.2deg; font-size: 50px;"
                    + " stroke-width: 1.67px; stroke-color: #742C00; stroke-linejoin: round;"
                    + " text-shadow: inset 0 -4px 2.8px #FFA51B fill, 0 0 0.94px 1.87px #803400 fill,"
                    + " 0 0 0.94px 2.15px #914000 fill, 0 0 0.94px 2.82px #C96A00 fill, 0 0 1.06px 3.48px #EF9A40F0 fill;"
                    + " fill-color: transparent; fill-break: clone; fill-image:"
                    + " linear-gradient(to bottom, #FFF 34.8%, #FFFFF5 39.4%, #FFFFDB 44%, #FFFFC080 49%, #FFFF9A00 55%),"
                    + " linear-gradient(to bottom, #FFF 34.8%, #FFFFF5 39.4%, #FFFFDB 44%, #FFFFA6 53.3%, #FFFF76 62.6%,"
                    + " #FFFF42 71.8%, #FFFD42 76.5%);"
                    + " paint-order: shadow stroke fill(2) inset-shadow fill(1);"},
    };

    /** The damage number's five hard copies, top first, at the demo's own float steps. */
    private static String extrusion() {
        List<String> out = new ArrayList<>();
        for (int step = 1; step <= 5; step++) {
            float t = step / 5f;
            out.add(Float.toString(0.6f * t) + "px " + Float.toString(4.7f * t) + "px #350C01");
        }
        return String.join(", ", out);
    }

    /** The extrusion's twelve depth copies, top first. */
    private static String depth() {
        List<String> out = new ArrayList<>();
        for (int d = 1; d <= 12; d++) {
            int shade = 0x30 + d * 6;
            out.add(String.format("%dpx %dpx #%02X%02X00 fill", d, d, shade, shade / 3));
        }
        return String.join(", ", out);
    }

    /** What a step draws: every field but its id, a colour's opacity folded into its 8-bit alpha. */
    public record Look(CgEffect.Kind kind, CgEffectPaint paint, float opacity, CgBlendMode blend, float width,
                        CgEffect.Join join, CgEffect.Align align, float offsetX, float offsetY, boolean outlined,
                        float spread, float blur, boolean inset) {

        static Look of(CgEffect.Step l) {
            CgEffectPaint paint = l.paint();
            float opacity = l.opacity();
            if (paint.kind() == CgEffectPaint.Kind.COLOUR && opacity != 1f) {
                int argb = paint.colour();
                int alpha = Math.round((argb >>> 24) * opacity);
                paint = CgEffectPaint.colour(alpha << 24 | (argb & 0xFFFFFF));
                opacity = 1f;
            }
            return new Look(l.kind(), paint, opacity, l.blend(), l.width(), l.join(), l.align(), l.offsetX(),
                    l.offsetY(), l.outlined(), l.spread(), l.blur(), l.inset());
        }
    }

    public static List<Look> looks(CgTextStyle style) {
        List<Look> out = new ArrayList<>();
        for (CgEffect.Step layer : style.effect().steps()) out.add(Look.of(layer));
        return out;
    }

    /** Only what differs, layer by layer, as "layer 2 width 3.6 (demo 6.0)"; or both stacks when their sizes differ. */
    public static String differences(List<Look> css, List<Look> demo) {
        if (css.size() != demo.size()) return css.size() + " layers, the demo " + demo.size() + ": " + css + " / " + demo;
        List<String> out = new ArrayList<>();
        try {
            for (int i = 0; i < css.size(); i++) {
                for (RecordComponent field : Look.class.getRecordComponents()) {
                    Object a = field.getAccessor().invoke(css.get(i)), b = field.getAccessor().invoke(demo.get(i));
                    if (!a.equals(b)) out.add("layer " + i + " " + field.getName() + " " + a + " (demo " + b + ")");
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
        return String.join("; ", out);
    }

    /** What differs between a style built from a station's CSS and the demo's own; empty where they draw the same. */
    public static String compare(CgTextStyle css, CgTextStyle demo) {
        List<Look> a = looks(css), b = looks(demo);
        return a.equals(b) ? "" : differences(a, b);
    }

    /**
     * What differs between the face a station's CSS gives its word and the demo's: the family it names, bold, and the
     * slant ({@code oblique} at the angle whose tangent is the demo's skew); empty where they agree. The default face
     * counts as bold, as the gallery draws the demo's words. Spacing and case are not compared: no CSS property here
     * says them yet.
     *
     * <pre>{@code
     * String differs = EffectStations.faceDifferences(text.getStyle().getGeneralGroup(), EffectStations.java().get(0));
     * }</pre>
     */
    public static String faceDifferences(GeneralGroup css, CgTextStyle demo) {
        List<String> out = new ArrayList<>();
        String font = demo.font();
        if (font != null) {
            String family = font.substring(font.indexOf(':') + 1);
            if (!css.fontFamily().contains(family)) out.add("family " + css.fontFamily() + " (demo " + family + ")");
        }
        boolean bold = font == null || demo.bold();
        if (css.fontWeight().isBold() != bold) out.add("weight " + css.fontWeight().value() + " (demo bold " + bold + ")");
        float slant = (float) Math.toDegrees(Math.atan(demo.skew()));
        FontStyle style = css.fontStyle();
        if (style.italic() || Math.abs(style.angle() - slant) > 0.1f) {
            out.add("slant " + style.css() + " (demo oblique " + slant + "deg)");
        }
        return String.join("; ", out);
    }

    /** The demo's styles, in {@link #STATIONS}' order: its last, Critical!, from its asset file as the demo loads it. */
    public static List<CgTextStyle> java() {
        List<CgTextStyle> demo = new ArrayList<>(CgTextDemo.stations());
        demo.set(demo.size() - 1, critical());
        return demo;
    }

    private static CgTextStyle critical() {
        String path = "/assets/crystalgraphics/ui/text_styles/demo/critical.yaml";
        try (InputStream in = CgTextDemo.class.getResourceAsStream(path)) {
            String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            Map<?, ?> tree = CgAssetVersions.upgrade((Map<?, ?>) CgAssetYaml.read(text), CgLookKinds.TEXT_STYLE);
            CgAssetData asset = CgAssetData.of("crystalgraphics:demo/critical", CgLookKinds.TEXT_STYLE, tree, null);
            return CgTextStyle.compile(asset, (kind, id) -> null);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

}
