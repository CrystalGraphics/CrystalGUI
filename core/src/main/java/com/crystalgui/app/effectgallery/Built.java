package com.crystalgui.app.effectgallery;

import java.util.ArrayList;
import java.util.List;

import com.crystalgraphics.api.paint.effect.CgEffect;
import com.crystalgui.render.effect.CssEffects;
import com.crystalgui.style.GeneralGroup;
import com.crystalgui.ui.dom.UIElement;

/** What CSS built for a sample, read the way its paint reads it: what the pages' checks judge. */
final class Built {

    private Built() {
    }

    /** The steps a text sample's CSS builds, bottom to top, with no highlight. */
    static List<CgEffect.Step.Builder> text(UIElement sample) {
        GeneralGroup general = sample.getStyle().getGeneralGroup();
        return CssEffects.layers(CssEffects.Inputs.text(general, sample.computedStyle(), general.color(), List.of()))
                .steps();
    }

    /** The kinds of {@link #text}'s steps, bottom to top. */
    static List<CgEffect.Kind> kinds(UIElement sample) {
        List<CgEffect.Kind> out = new ArrayList<>();
        for (CgEffect.Step step : CgEffect.of(text(sample).toArray(new CgEffect.Step.Builder[0])).steps()) out.add(step.kind());
        return out;
    }

    /** A picture sample's effect, its first fill the picture; null where it draws the picture alone. */
    static CgEffect picture(UIElement sample) {
        return new CssEffects().pictureEffectOrNull(sample.getStyle().getGeneralGroup(), sample.computedStyle(),
                0xFFFFFFFF);
    }
}
