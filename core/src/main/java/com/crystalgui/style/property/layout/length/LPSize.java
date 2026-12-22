package com.crystalgui.style.property.layout.length;

import dev.vfyjxf.taffy.geometry.TaffySize;
import dev.vfyjxf.taffy.style.LengthPercentage;

/**
 * {@code gap}: the column gap as the width, the row gap as the height.
 *
 * @param rowNormal    whether the row gap is {@code normal}, which is zero except in a subgrid, where it is the parent's
 * @param columnNormal whether the column gap is
 */
public record LPSize(TaffySize<LengthPercentage> size, boolean rowNormal, boolean columnNormal) {

    public static final LPSize ZERO = new LPSize(TaffySize.all(LengthPercentage.ZERO));

    public LPSize(TaffySize<LengthPercentage> size) {
        this(size, false, false);
    }
}
