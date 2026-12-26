package com.crystalgui.style.property.layout.length;

import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.layout.LengthMix;
import dev.vfyjxf.taffy.style.LengthPercentageAuto;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class LPAProperty extends StyleProperty<LengthPercentageAuto> {
    public LPAProperty(String name, LengthPercentageAuto initialValue) {
        super(name, LengthPercentageAuto.class, initialValue, LPAValue::new);
        setAllowTransition(true);
        setInterpolator(this::interpolate);
    }


    private LengthPercentageAuto interpolate(LengthPercentageAuto from, LengthPercentageAuto to, float interpolation) {
        LengthPercentageAuto mixed = LengthMix.of(from, to, interpolation);
        // `auto` has nothing between it and a length
        return mixed != null ? mixed : interpolation < 0.5f ? from : to;
    }
}
