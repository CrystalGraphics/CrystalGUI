package com.crystalgui.app.effectgallery;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.crystalgraphics.api.font.CgFontFamily;
import com.crystalgraphics.text.style.CgTextStyle;
import com.crystalgui.app.gallery.GalleryChecks;
import com.crystalgui.app.gallery.GalleryChecks.Result;
import com.crystalgui.app.gallery.GalleryKit;
import com.crystalgui.render.text.CssTextStyle;
import com.crystalgui.render.text.FontFamilyCache;
import com.crystalgui.style.GeneralGroup;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

/** CrystalGraphics' text demo's styles, each from its Java and again from its CSS. */
final class StationsPage extends UIElement {

    @Nullable
    private static volatile StationsPage shown;
    private final List<UIText> css = new ArrayList<>();

    StationsPage() {
        addClass("gg-page");
        Samples s = new Samples("stations", this);
        append(GalleryKit.header(EffectPage.STATIONS));
        List<CgTextStyle> java = EffectStations.java();
        for (int i = 0; i < EffectStations.STATIONS.length; i++) {
            String name = EffectStations.STATIONS[i][0];
            String word = Character.toUpperCase(name.charAt(0)) + name.substring(1);
            UIElement card = GalleryKit.card(word, null);
            UIElement fromCss = s.word(word, "From CSS", "font-size: 64px; " + EffectStations.STATIONS[i][1]);
            css.add((UIText) fromCss.querySelector(".eg-word"));
            card.append(GalleryKit.row("gg-tiles",
                    GalleryKit.tile(new JavaWord(java.get(i), word), "From Java", "CgTextDemo.stations()"), fromCss));
            append(card);
        }
        onConnected(() -> shown = this);
    }

    static void checks() {
        GalleryChecks.add("effects.stations.equal", EffectPage.STATIONS.id(),
                "Every demo style written in CSS builds the demo's own steps", frame -> {
                    StationsPage p = shown;
                    if (p == null || frame < 2) return frame < 300 ? null : Result.fail("the page never showed");
                    List<CgTextStyle> java = EffectStations.java();
                    List<String> wrong = new ArrayList<>();
                    for (int i = 0; i < p.css.size(); i++) {
                        UIText text = p.css.get(i);
                        GeneralGroup general = text.getStyle().getGeneralGroup();
                        CgFontFamily family = FontFamilyCache.resolve(general.fontFamily(), Math.round(general.fontSize()));
                        CgTextStyle built = new CssTextStyle().styleFor(family, general, text.computedStyle(),
                                general.color(), List.of());
                        String differs = EffectStations.compare(built, java.get(i));
                        if (!differs.isEmpty()) wrong.add(EffectStations.STATIONS[i][0] + ": " + differs);
                    }
                    return wrong.isEmpty() ? Result.pass(p.css.size() + " styles the same")
                            : Result.fail(String.join("; ", wrong));
                });
    }
}
