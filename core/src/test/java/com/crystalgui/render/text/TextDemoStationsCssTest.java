package com.crystalgui.render.text;

import com.crystalgraphics.api.font.CgFontFamily;
import com.crystalgraphics.asset.codec.CgAssetVersions;
import com.crystalgraphics.asset.codec.CgAssetYaml;
import com.crystalgraphics.asset.kind.CgLookKinds;
import com.crystalgraphics.asset.tree.CgAssetData;
import com.crystalgraphics.demo.CgTextDemo;
import com.crystalgraphics.text.style.CgTextLayer;
import com.crystalgraphics.text.style.CgTextPaint;
import com.crystalgraphics.text.style.CgTextStyle;
import com.crystalgui.style.GeneralGroup;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;
import org.junit.Test;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.RecordComponent;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertTrue;

/**
 * Every station of {@link CgTextDemo}, written in CSS, builds the demo's own layers: what each draws, in its order,
 * everything but a layer's id (a name an asset variant overrides it by, which draws nothing).
 *
 * <p>Lengths are written in px at each station's own size, where they equal the demo's Slate units. A colour layer's
 * opacity is folded into its alpha, as CSS writes it, to the 8 bits a colour holds.</p>
 */
public class TextDemoStationsCssTest extends UiDocumentTestBase {

    /** A station not yet expressible, and the step that makes it so. Empty once the plan's FS4 is done. */
    private static final Map<String, String> PENDING = new LinkedHashMap<>();

    static {
        PENDING.put("neon", "FS4: plus-lighter in text-shadow");
        PENDING.put("hollow", "FS4: plus-lighter, fill");
        PENDING.put("galaxy", "FS4: plus-lighter, fill");
        PENDING.put("inferno", "FS4: plus-lighter, fill");
        PENDING.put("rainbow", "FS4: fill");
        PENDING.put("electric", "FS4: plus-lighter, fill");
        PENDING.put("plasma", "FS4: fill");
        PENDING.put("hologram", "FS4: plus-lighter");
        PENDING.put("level-up", "FS4: plus-lighter, fill");
        PENDING.put("speed", "FS4: fill");
        PENDING.put("glitch", "FS4: plus-lighter");
        PENDING.put("extrude", "FS4: fill");
        PENDING.put("critical", "FS4: paint-order, fill");
    }

    private static final String MAT = "crystalgraphics:materials/demo_text_";

    /** In the demo's order. */
    private static final String[][] STATIONS = {
            {"damage", "font-size: 62.13333px; stroke-width: 2.2px; stroke-color: #350C01; stroke-linejoin: round;"
                    + " paint-order: stroke; text-shadow: " + extrusion() + ";"
                    + " fill-color: transparent; fill-break: clone; fill-image: linear-gradient(to bottom,"
                    + " #FECE30 26.4%, #FFC530 31.7%, #FF7124 52.7%, #FF2F13 68.4%, #FE120C 78.9%);"},
            {"neon", "color: #FFE6F6; text-shadow: 0 0 6px 1px #FF60C0 plus-lighter, 0 0 24px 3px #FF2AA0C0 plus-lighter;"},
            {"hollow", "fill-color: transparent; stroke-width: 3px; stroke-color: #60E8FF; stroke-align: center;"
                    + " stroke-linejoin: round; text-shadow: 0 0 12px #40E0FF60 plus-lighter fill;"},
            {"galaxy", "stroke-width: 2.5px; stroke-color: #E8D8FF; stroke-linejoin: round; paint-order: stroke;"
                    + " text-shadow: 0 0 24px 3px #7040FF90 plus-lighter fill;"
                    + " fill-color: transparent; fill-image: material(" + MAT + "galaxy);"},
            {"inferno", "stroke-width: 2.5px; stroke-color: #2A0600; stroke-linejoin: round; paint-order: stroke;"
                    + " text-shadow: 0 -8px 20px 2px #FF4A00C0 plus-lighter fill;"
                    + " fill-color: transparent; fill-image: material(" + MAT + "fire);"},
            {"rainbow", "stroke-width: 3px; stroke-color: #101010; stroke-linejoin: round; paint-order: stroke;"
                    + " text-shadow: 3px 4px 6px #00000090 fill;"
                    + " fill-color: transparent; fill-image: material(" + MAT + "rainbow);"},
            {"electric", "stroke-width: 2px; stroke-color: #020818; stroke-linejoin: round; paint-order: stroke;"
                    + " text-shadow: 0 0 20px 3px #40A0FFA0 plus-lighter fill;"
                    + " fill-color: transparent; fill-image: material(" + MAT + "electric);"},
            {"embossed", "color: #9AA0A8; text-shadow: inset -2px -2px 2px #202428C0, inset 2px 2px 2px #FFFFFFD0,"
                    + " 2px 3px 4px #00000070;"},
            {"comic", "color: #FFE030; stroke-width: 6px; stroke-color: #000; stroke-linejoin: round;"
                    + " text-shadow: 9px 9px #E01E3C;"},
            {"stacked", "color: #101830; stroke-width: 4px, 8px, 12px, 16px; stroke-linejoin: round;"
                    + " stroke-color: #FFF, #20D0F0, #2060E0, #5020A0;"},
            {"plasma", "stroke-width: 3.5px; stroke-color: #120820; stroke-linejoin: round; paint-order: stroke;"
                    + " text-shadow: 3px 4px 8px #000000A0 fill;"
                    + " fill-color: transparent; fill-image: material(" + MAT + "plasma);"},
            {"hologram", "text-shadow: 0 0 20px 2px #20C0FF60 plus-lighter;"
                    + " fill-color: transparent; fill-image: material(" + MAT + "hologram); fill-blend-mode: plus-lighter;"},
            {"level-up", "stroke-width: 2px; stroke-color: #6A4000; stroke-linejoin: round; paint-order: stroke;"
                    + " text-shadow: 0 0 18px 2px #FFC03090 plus-lighter fill; fill-color: transparent; fill-break: clone;"
                    + " fill-image: linear-gradient(to bottom, #FFF8D0, #FFC840 50%, #D08A10 52%, #FFE070);"},
            {"speed", "color: #FFF; stroke-width: 2px; stroke-color: #0A1A40; stroke-linejoin: round;"
                    + " text-shadow: -10px 0 #50A0FF99 fill, -20px 0 #3080FF59 fill, -30px 0 #3080FF2E fill;"},
            {"glitch", "text-shadow: 5px 1px #2080FFC0 plus-lighter, -5px 0 #FF2040C0 plus-lighter;"
                    + " fill-color: transparent; fill-image: material(" + MAT + "glitch);"},
            {"extrude", "stroke-width: 1.5px; stroke-color: #FFE0D0; stroke-linejoin: round; paint-order: stroke;"
                    + " fill-color: transparent; fill-break: glyph; fill-image: linear-gradient(to bottom, #FF8A60, #E03A20);"
                    + " text-shadow: " + depth() + ", 16px 18px 12px #00000080 fill;"},
            {"critical", "font-size: 50px; stroke-width: 1.67px; stroke-color: #742C00; stroke-linejoin: round;"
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

    /** What a layer draws: every field but its id, a colour's opacity folded into its 8-bit alpha. */
    private record Look(CgTextLayer.Kind kind, CgTextPaint paint, float opacity, CgTextLayer.Blend blend, float width,
                        CgTextLayer.Join join, CgTextLayer.Align align, float offsetX, float offsetY, boolean outlined,
                        float spread, float blur, boolean inset) {

        static Look of(CgTextLayer l) {
            CgTextPaint paint = l.paint();
            float opacity = l.opacity();
            if (paint.kind() == CgTextPaint.Kind.COLOUR && opacity != 1f) {
                int argb = paint.at(0f);
                int alpha = Math.round((argb >>> 24) * opacity);
                paint = CgTextPaint.colour(alpha << 24 | (argb & 0xFFFFFF));
                opacity = 1f;
            }
            return new Look(l.kind(), paint, opacity, l.blend(), l.width(), l.join(), l.align(), l.offsetX(),
                    l.offsetY(), l.outlined(), l.spread(), l.blur(), l.inset());
        }
    }

    private static List<Look> looks(CgTextStyle style) {
        List<Look> out = new ArrayList<>();
        for (CgTextLayer layer : style.layers()) out.add(Look.of(layer));
        return out;
    }

    /** Only what differs, layer by layer, as "layer 2 width 3.6 (demo 6.0)"; or both stacks when their sizes differ. */
    private static String differences(List<Look> css, List<Look> demo) {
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

    private static CgTextStyle critical() throws IOException {
        String path = "/assets/crystalgraphics/text_styles/demo/critical.yaml";
        try (InputStream in = CgTextDemo.class.getResourceAsStream(path)) {
            String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            Map<?, ?> tree = CgAssetVersions.upgrade((Map<?, ?>) CgAssetYaml.read(text), CgLookKinds.TEXT_STYLE);
            CgAssetData asset = CgAssetData.of("crystalgraphics:demo/critical", CgLookKinds.TEXT_STYLE, tree, null);
            return CgTextStyle.compile(asset, (kind, id) -> null);
        }
    }

    @Test
    public void everyStationIsTheDemosStyleInCss() throws IOException {
        List<CgTextStyle> demo = new ArrayList<>(CgTextDemo.stations());
        demo.set(demo.size() - 1, critical());

        StringBuilder css = new StringBuilder("text { font-size: 64px; }\n");
        UIElement root = new UIElement();
        document.append(root);
        List<UIText> texts = new ArrayList<>();
        for (String[] station : STATIONS) {
            css.append('.').append(station[0]).append(" { ").append(station[1]).append(" }\n");
            UIText text = new UIText("Station");
            text.addClass(station[0]);
            root.append(text);
            texts.add(text);
        }
        document.styles().addStylesheet(StyleSheet.parse(css.toString()));
        frame();

        List<String> wrong = new ArrayList<>();
        for (int i = 0; i < STATIONS.length; i++) {
            String name = STATIONS[i][0];
            UIText text = texts.get(i);
            GeneralGroup general = text.getStyle().getGeneralGroup();
            CgFontFamily family = FontFamilyCache.resolve(general.fontFamily(), Math.round(general.fontSize()));
            CgTextStyle built = new CssTextStyle().styleFor(family, general, text.computedStyle(), general.color(),
                    List.of());
            boolean same = looks(built).equals(looks(demo.get(i)));
            String pending = PENDING.get(name);
            if (same && pending != null) wrong.add(name + " matches now: take it off PENDING (" + pending + ")");
            if (!same && pending == null) wrong.add(name + ": " + differences(looks(built), looks(demo.get(i))));
        }
        assertTrue(String.join("\n", wrong), wrong.isEmpty());
    }
}
