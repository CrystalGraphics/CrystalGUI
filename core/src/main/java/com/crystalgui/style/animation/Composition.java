package com.crystalgui.style.animation;

import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.visual.color.ColorProperty;
import com.crystalgui.style.property.visual.transform.Transform;
import dev.vfyjxf.taffy.style.LengthPercentageAuto;
import dev.vfyjxf.taffy.style.TaffyDimension;

/** {@code animation-composition: add}: one value on top of another. */
final class Composition {

    private Composition() {
    }

    static Object add(StyleProperty<?> property, Object under, Object over) {
        if (under == null) return over;
        if (over instanceof Float f && under instanceof Float u) return u + f;
        if (property instanceof ColorProperty && over instanceof Integer c && under instanceof Integer u) {
            int sum = 0;
            for (int shift = 0; shift < 32; shift += 8) {
                sum |= Math.min(255, ((u >>> shift) & 0xFF) + ((c >>> shift) & 0xFF)) << shift;
            }
            return sum;
        }
        if (over instanceof Transform t && under instanceof Transform u) {
            Transform sum = u;
            for (Transform.Op op : t.ops()) sum = sum.then(op);
            return sum;
        }
        if (over instanceof TaffyDimension d && under instanceof TaffyDimension u && d.isLength() && u.isLength()) {
            return TaffyDimension.length(u.getValue() + d.getValue());
        }
        if (over instanceof LengthPercentageAuto d && under instanceof LengthPercentageAuto u && d.isLength() && u.isLength()) {
            return LengthPercentageAuto.length(u.getValue() + d.getValue());
        }
        return over;
    }
}
