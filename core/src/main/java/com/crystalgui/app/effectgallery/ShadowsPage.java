package com.crystalgui.app.effectgallery;

import java.util.List;

import javax.annotation.Nullable;

import com.crystalgraphics.api.paint.effect.CgEffect;
import com.crystalgui.app.gallery.GalleryChecks;
import com.crystalgui.app.gallery.GalleryChecks.Result;
import com.crystalgui.app.gallery.GalleryKit;
import com.crystalgui.ui.dom.UIElement;

/** Shadows and glows: offset or none, blurred, spread, several, from the fill alone, added, inset. */
final class ShadowsPage extends UIElement {

    private static final String TEXT = "color: #F4E9D8; stroke-color: #1A1030; stroke-width: 2px; ";

    @Nullable
    private static volatile ShadowsPage shown;
    private UIElement drop, glow, inner;

    ShadowsPage() {
        addClass("gg-page");
        Samples s = new Samples("shadows", this);
        append(GalleryKit.header(EffectPage.SHADOWS));
        UIElement cast = GalleryKit.card("Cast", "An offset, a blur, a spread: CSS's text-shadow");
        UIElement dropTile = s.word("Offset", TEXT + "text-shadow: 5px 6px #000000A0;");
        drop = dropTile.querySelector(".eg-word");
        cast.append(GalleryKit.row("gg-tiles", dropTile,
                s.word("Blurred", TEXT + "text-shadow: 4px 5px 6px #000000C0;"),
                s.word("Spread", TEXT + "text-shadow: 3px 3px 2px 3px #E01E3C;"),
                s.word("Several", TEXT + "text-shadow: 2px 2px #FF4060, 4px 4px #FFD040, 6px 6px #30A0FF;")));
        UIElement glows = GalleryKit.card("Glows", "No offset is a glow; plus-lighter adds it as light");
        UIElement glowTile = s.word("Outer glow", "color: #FFE6F6; text-shadow: 0 0 6px 1px #FF60C0 plus-lighter, 0 0 24px 3px #FF2AA0C0 plus-lighter;");
        glow = glowTile.querySelector(".eg-word");
        UIElement innerTile = s.word("Inner glow", "color: #3060C0; text-shadow: inset 0 0 5px #FFFFFF;");
        inner = innerTile.querySelector(".eg-word");
        glows.append(GalleryKit.row("gg-tiles", glowTile, innerTile,
                s.word("From the fill", "color: transparent; stroke-color: #60E8FF; stroke-width: 3px; stroke-align: center;"
                        + " text-shadow: 0 0 12px #40E0FF80 plus-lighter fill;")));
        UIElement insets = GalleryKit.card("Inset", "Inside the shape, over the fill: embossed");
        insets.append(GalleryKit.row("gg-tiles",
                s.word("Embossed", "color: #9AA0A8; text-shadow: inset -2px -2px 2px #202428C0, inset 2px 2px 2px #FFFFFFD0,"
                        + " 2px 3px 4px #00000070;"),
                s.word("Material", "color: #FFE8C0; text-shadow: 0 -6px 16px 2px material(crystalgraphics:demo/text_fire) plus-lighter;")));
        append(cast, glows, insets);
        onConnected(() -> shown = this);
    }

    static void checks() {
        String page = EffectPage.SHADOWS.id();
        GalleryChecks.add("effects.shadows.glow", page,
                "A shadow with an offset casts; with none it glows, outward or, inset, inward", frame -> {
                    ShadowsPage p = shown;
                    if (p == null || frame < 2) return frame < 300 ? null : Result.fail("the page never showed");
                    List<CgEffect.Kind> d = Built.kinds(p.drop), g = Built.kinds(p.glow), i = Built.kinds(p.inner);
                    boolean ok = d.contains(CgEffect.Kind.DROP_SHADOW) && g.contains(CgEffect.Kind.OUTER_GLOW)
                            && !g.contains(CgEffect.Kind.DROP_SHADOW) && i.contains(CgEffect.Kind.INNER_GLOW);
                    String v = "offset " + d + "; none " + g + "; inset none " + i;
                    return ok ? Result.pass(v) : Result.fail(v);
                });
    }
}
