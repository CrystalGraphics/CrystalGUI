package com.crystalgui.app.effectgallery;

import com.crystalgui.app.gallery.GalleryKit;
import com.crystalgui.ui.dom.UIElement;

/** Every property, one sample each, written as you would write it. */
final class CssPage extends UIElement {

    private static final String TEXT = "color: #F4E9D8; ";

    private static final String NIGHT =
            "@font-palette-values --eg-night { font-family: Twemoji; override-colors: 1089 #7FD0FF, 792 #9B5CFF; }";
    private static final String FACES = "😀❤", SYMBOLS = "☺♥";

    /** {group, {property, its sample's CSS}...} */
    private static final String[][][] PROPERTIES = {
            {{"Fills"},
                    {"fill-color", "fill-color: #FFC840;"},
                    {"fill-image", "fill-color: transparent; fill-image: linear-gradient(to right, #FF4060, #FFD040);"},
                    {"fill-break", "fill-color: transparent; fill-break: glyph; fill-image: linear-gradient(to bottom, #FFF, #30A0FF);"},
                    {"fill-opacity", TEXT + "fill-opacity: 0.4;"},
                    {"fill-blend-mode", "color: #2040A0; fill-image: linear-gradient(#30A0FF, #30A0FF); fill-blend-mode: plus-lighter;"},
                    {"fill", "fill: linear-gradient(to bottom, #FFE070, #FF7A20);"}},
            {{"Strokes"},
                    {"stroke-color", TEXT + "stroke-color: #2060E0;"},
                    {"stroke-width", TEXT + "stroke-color: #2060E0; stroke-width: 5px;"},
                    {"stroke-image", TEXT + "stroke-width: 4px; stroke-image: linear-gradient(to right, #FF4060, #FFD040);"},
                    {"stroke-align", TEXT + "stroke-color: #2060E0; stroke-width: 4px; stroke-align: center;"},
                    {"stroke-linejoin", TEXT + "stroke-color: #2060E0; stroke-width: 6px; stroke-linejoin: miter;"},
                    {"stroke-break", TEXT + "stroke-width: 4px; stroke-break: glyph; stroke-image: linear-gradient(#FFF, #FF4060);"},
                    {"stroke-opacity", TEXT + "stroke-color: #2060E0; stroke-width: 5px; stroke-opacity: 0.4;"},
                    {"stroke-blend-mode", "color: #102040; stroke-color: #30A0FF; stroke-width: 4px; stroke-blend-mode: plus-lighter;"},
                    {"stroke", TEXT + "stroke: #2060E0; stroke-width: 3px;"},
                    {"text-stroke", TEXT + "text-stroke: 2px #FF4060;"}},
            {{"Order and shadows"},
                    {"paint-order", "color: #FFD040; stroke-color: #2A1060; stroke-width: 5px; paint-order: stroke;"},
                    {"text-shadow", TEXT + "text-shadow: 3px 4px 3px #000000B0, 0 0 10px 2px #FF60C0 plus-lighter;"},
                    {"material()", "fill-color: transparent; fill-image: material(crystalgraphics:demo/text_galaxy);"}},
    };

    CssPage() {
        addClass("gg-page");
        Samples s = new Samples("css", this);
        append(GalleryKit.header(EffectPage.CSS));
        for (String[][] group : PROPERTIES) {
            UIElement card = GalleryKit.card(group[0][0], null);
            UIElement row = GalleryKit.element("gg-tiles");
            for (int i = 1; i < group.length; i++) row.append(s.word(group[i][0], group[i][1]));
            card.append(row);
            append(card);
        }
        s.define(NIGHT);
        UIElement colour = GalleryKit.card("Colour fonts", NIGHT);
        colour.append(GalleryKit.row("gg-tiles",
                s.word(FACES, "font-palette: normal", "font-family: Twemoji; font-palette: normal;"),
                s.word(FACES, "font-palette: --eg-night", "font-family: Twemoji; font-palette: --eg-night;"),
                s.word(SYMBOLS, "font-variant-emoji: emoji",
                        TEXT + "font-family: Minecraft, Twemoji; font-variant-emoji: emoji;"),
                s.word(SYMBOLS, "font-variant-emoji: text",
                        TEXT + "font-family: Twemoji, Minecraft; font-variant-emoji: text;")));
        append(colour);
        UIElement pictures = GalleryKit.card("On a picture", "picture-shadow, and the strokes, on an overlay");
        pictures.append(GalleryKit.row("gg-tiles",
                s.picture("picture-shadow", KindsPage.STAR + "picture-shadow: 0 0 6px 2px #30C0FF plus-lighter;"),
                s.picture("stroke-* on a picture", KindsPage.STAR + "stroke-color: #2A1060; stroke-width: 3px;")));
        append(pictures);
    }
}
