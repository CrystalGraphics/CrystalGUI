package com.crystalgui.app.effectgallery;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.crystalgraphics.api.paint.effect.CgEffect;
import com.crystalgui.app.gallery.GalleryChecks;
import com.crystalgui.app.gallery.GalleryChecks.Result;
import com.crystalgui.app.gallery.GalleryKit;
import com.crystalgui.ui.dom.UIElement;

/** Each kind of step, on a word and on a picture, written the same way for both. */
final class KindsPage extends UIElement {

    static final String STAR = "overlay: image(\"crystalgui:textures/gallery/star.png\"); image-rendering: smooth; ";

    /** {title, what it is, the word's CSS, the picture's CSS (after the overlay), the kind it builds} */
    private static final String[][] KINDS = {
            {"Fill", "The shape's own paint", "fill-color: transparent; fill-image: linear-gradient(to bottom, #FFE070, #FF7A20);", "", "FILL"},
            {"Stroke", "A band along the edge", "stroke-color: #2A1060; stroke-width: 3px;", "stroke-color: #2A1060; stroke-width: 3px;", "STROKE"},
            {"Drop shadow", "The shape cast away from itself", "text-shadow: 4px 5px 3px #000000B0;", "picture-shadow: 4px 5px 3px #000000B0;", "DROP_SHADOW"},
            {"Inner shadow", "Cast inward, inside the shape", "text-shadow: inset 3px 3px 2px #00000090;", "picture-shadow: inset 3px 3px 2px #00000090;", "INNER_SHADOW"},
            {"Outer glow", "A shadow with no offset, added as light", "text-shadow: 0 0 6px 2px #30C0FF plus-lighter;", "picture-shadow: 0 0 6px 2px #30C0FF plus-lighter;", "OUTER_GLOW"},
            {"Inner glow", "A glow inward from the edge", "text-shadow: inset 0 0 4px #FFFFFFD0;", "picture-shadow: inset 0 0 4px #FFFFFFD0;", "INNER_GLOW"},
    };

    @Nullable
    private static volatile KindsPage shown;
    private final List<UIElement> words = new ArrayList<>(), pictures = new ArrayList<>();

    KindsPage() {
        addClass("gg-page");
        Samples samples = new Samples("kinds", this);
        append(GalleryKit.header(EffectPage.KINDS));
        for (String[] k : KINDS) {
            UIElement card = GalleryKit.card(k[0], k[1]);
            UIElement word = samples.word(k[0], k[2]);
            UIElement picture = samples.picture(k[0] + " on a picture", STAR + k[3]);
            words.add(word.querySelector(".eg-word"));
            pictures.add(picture.querySelector(".eg-picture"));
            card.append(GalleryKit.row("gg-tiles", word, picture));
            append(card);
        }
        onConnected(() -> shown = this);
    }

    static void checks() {
        String page = EffectPage.KINDS.id();
        GalleryChecks.add("effects.kinds.text", page, "Each word's CSS builds its kind of step, and the fill", frame -> {
            KindsPage p = shown;
            if (p == null || frame < 2) return frame < 300 ? null : Result.fail("the page never showed");
            List<String> wrong = new ArrayList<>();
            for (int i = 0; i < KINDS.length; i++) {
                List<CgEffect.Kind> kinds = Built.kinds(p.words.get(i));
                if (!kinds.contains(CgEffect.Kind.valueOf(KINDS[i][4]))) wrong.add(KINDS[i][0] + " built " + kinds);
            }
            return wrong.isEmpty() ? Result.pass(KINDS.length + " words, each its kind") : Result.fail(String.join("; ", wrong));
        });
        GalleryChecks.add("effects.kinds.pictures", page, "Each picture's CSS builds the same kind, the picture its fill",
                frame -> {
                    KindsPage p = shown;
                    if (p == null || frame < 2) return frame < 300 ? null : Result.fail("the page never showed");
                    List<String> wrong = new ArrayList<>();
                    for (int i = 1; i < KINDS.length; i++) {
                        CgEffect e = Built.picture(p.pictures.get(i));
                        List<CgEffect.Kind> kinds = new ArrayList<>();
                        if (e != null) for (CgEffect.Step s : e.steps()) kinds.add(s.kind());
                        if (!kinds.contains(CgEffect.Kind.valueOf(KINDS[i][4])) || !kinds.contains(CgEffect.Kind.FILL)) {
                            wrong.add(KINDS[i][0] + " built " + kinds);
                        }
                    }
                    return wrong.isEmpty() ? Result.pass((KINDS.length - 1) + " pictures, each its kind over the picture")
                            : Result.fail(String.join("; ", wrong));
                });
    }
}
