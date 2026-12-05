package com.crystalgui.style.property.visual;

import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.image.MaskComposite;
import com.crystalgui.style.sheet.StyleRule;

import java.util.ArrayList;
import java.util.List;

/**
 * CSS {@code mask}: image layers, each with its {@code mask-composite} operator, every omitted part reset.
 *
 * <pre>
 *   mask: url(mymod:fade.png);                                  one layer
 *   mask: url(mymod:hole.png) exclude, linear-gradient(#fff, #fff);   the hole cut out of the whole
 *   mask: none;                                                 no mask
 * </pre>
 *
 * <p>{@code mask-size}, {@code mask-position} and the rest of this engine's mask geometry are not part of it.</p>
 */
public final class MaskShorthand implements Shorthand {

    @Override
    public String name() {
        return "mask";
    }

    @Override
    public List<StyleProperty<?>> longhands() {
        return List.of(StylePropertyRegistry.MASK, StylePropertyRegistry.MASK_COMPOSITE);
    }

    @Override
    public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
        List<String> images = new ArrayList<>();
        List<String> operators = new ArrayList<>();
        for (String layer : CssParsingUtil.splitTopLevelCommas(value)) {
            String image = null;
            MaskComposite.Operator operator = null;
            for (String token : CssParsingUtil.splitTopLevelSpaces(layer.trim())) {
                MaskComposite.Operator o = MaskComposite.operator(token);
                if (o != null && operator == null) operator = o;
                else if (o == null && image == null) image = token;
                else return false;
            }
            if (image == null && operator == null) return false;
            images.add(image == null ? "none" : image);
            operators.add((operator == null ? MaskComposite.Operator.ADD : operator).css());
        }
        StyleRule.Declaration mask = Shorthand.declaration(StylePropertyRegistry.MASK, String.join(", ", images), important);
        if (mask.value().compute() == null) return false;
        out.add(mask);
        out.add(Shorthand.declaration(StylePropertyRegistry.MASK_COMPOSITE, String.join(", ", operators), important));
        return true;
    }
}
