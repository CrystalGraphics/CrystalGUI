package com.crystalgui.app.effectgallery;

import java.util.List;

import javax.annotation.Nullable;

import com.crystalgraphics.api.paint.effect.CgEffect;
import com.crystalgui.app.gallery.GalleryChecks;
import com.crystalgui.app.gallery.GalleryChecks.Result;
import com.crystalgui.app.gallery.GalleryKit;
import com.crystalgui.ui.dom.UIElement;

/** Where a stroke sits, how it turns a corner, several at once, and paint order. */
final class StrokesPage extends UIElement {

    private static final String BASE = "color: #F4E9D8; stroke-color: #2060E0; ";

    @Nullable
    private static volatile StrokesPage shown;
    private UIElement under, over;

    StrokesPage() {
        addClass("gg-page");
        Samples s = new Samples("strokes", this);
        append(GalleryKit.header(EffectPage.STROKES));

        UIElement align = GalleryKit.card("Where it sits", "stroke-align: outside the edge, centred on it, or inside it");
        align.append(GalleryKit.row("gg-tiles",
                s.word("Outset", BASE + "stroke-width: 4px; stroke-align: outset;"),
                s.word("Centre", BASE + "stroke-width: 4px; stroke-align: center;"),
                s.word("Inset", BASE + "stroke-width: 4px; stroke-align: inset;")));
        UIElement join = GalleryKit.card("How it turns a corner", "stroke-linejoin: rounded, or mitred to a point");
        join.append(GalleryKit.row("gg-tiles",
                s.word("WAVE", "Round", BASE + "stroke-width: 6px; stroke-linejoin: round;"),
                s.word("WAVE", "Mitre", BASE + "stroke-width: 6px; stroke-linejoin: miter;")));
        UIElement list = GalleryKit.card("Several strokes", "A list, the first on top: each wider one shows around the last");
        list.append(GalleryKit.row("gg-tiles",
                s.word("Two", "color: #101830; stroke-width: 4px, 10px; stroke-color: #FFFFFF, #2060E0; stroke-linejoin: round;"),
                s.word("Four", "color: #101830; stroke-width: 4px, 8px, 12px, 16px; stroke-color: #FFF, #20D0F0, #2060E0, #5020A0;"
                        + " stroke-linejoin: round;"),
                s.word("Web's", "color: #F4E9D8; text-stroke: 2px #FF4060;")));
        UIElement paint = GalleryKit.card("Paint order", "paint-order: the stroke over the fill (normal), or under it. A"
                + " centred stroke shows it: an outset one sits under an opaque fill whatever the order");
        String centred = "color: #FFD040; stroke-color: #2A1060; stroke-width: 5px; stroke-align: center;";
        UIElement normal = s.word("Over the fill", centred);
        UIElement first = s.word("Under the fill", centred + " paint-order: stroke;");
        over = normal.querySelector(".eg-word");
        under = first.querySelector(".eg-word");
        paint.append(GalleryKit.row("gg-tiles", normal, first));
        UIElement looks = GalleryKit.card("Its paint", "stroke-opacity, stroke-image, stroke-blend-mode");
        looks.append(GalleryKit.row("gg-tiles",
                s.word("Faint", BASE + "stroke-width: 5px; stroke-opacity: 0.4;"),
                s.word("Gradient", "color: #101010; stroke-width: 4px; stroke-image: linear-gradient(to right, #FF4060, #FFD040);"),
                s.word("Added", "color: #102040; stroke-color: #30A0FF; stroke-width: 4px; stroke-blend-mode: plus-lighter;")));
        append(align, join, list, paint, looks);
        onConnected(() -> shown = this);
    }

    static void checks() {
        String page = EffectPage.STROKES.id();
        GalleryChecks.add("effects.strokes.order", page, "paint-order: stroke puts the stroke under the fill; normal, over it",
                frame -> {
                    StrokesPage p = shown;
                    if (p == null || frame < 2) return frame < 300 ? null : Result.fail("the page never showed");
                    List<CgEffect.Kind> normal = Built.kinds(p.over), stroke = Built.kinds(p.under);
                    boolean ok = normal.indexOf(CgEffect.Kind.STROKE) > normal.indexOf(CgEffect.Kind.FILL)
                            && stroke.indexOf(CgEffect.Kind.STROKE) < stroke.indexOf(CgEffect.Kind.FILL);
                    String v = "normal " + normal + ", stroke " + stroke;
                    return ok ? Result.pass(v) : Result.fail(v);
                });
    }
}
