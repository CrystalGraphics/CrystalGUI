package com.crystalgui.style.property.layout.length;

import dev.vfyjxf.taffy.style.CalcExpression;
import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.CssMath;
import com.crystalgui.style.CssLength;
import com.crystalgui.style.property.StyleValue;
import dev.vfyjxf.taffy.geometry.TaffySize;
import dev.vfyjxf.taffy.style.LengthPercentage;

import javax.annotation.Nullable;

/**
 * Parses CSS gap/size shorthand syntax using LengthPercentage.
 *
 * Supported syntax (following CSS):
 * <pre>
 * gap: 10px;              // Both dimensions
 * gap: 10px 20px;         // Width Height
 * gap: 50% 100px;         // Width Height with mixed units
 * </pre>
 */
public class LPSizeValue extends StyleValue<LPSize> {

    public LPSizeValue(String rawValue) {
        super(rawValue);
    }

    @Override
    protected @Nullable LPSize doCompute(String rawValue) {
        return parse(rawValue);
    }

    public static LPSize parse(String rawValue) {
        if (rawValue == null || rawValue.trim().isEmpty()) {
            return LPSize.ZERO;
        }

        try {
            // By the spaces outside brackets: a calc() has its own
            String[] parts = CssParsingUtil.splitTopLevelSpaces(rawValue.trim()).toArray(new String[0]);

            if (parts.length == 0) {
                return LPSize.ZERO;
            }

            // ROW FIRST, which is CSS's order for `gap` and the REVERSE of the Size this parses into:
            // Taffy's width is the COLUMN gap and its height is the row gap, so `gap: 8px 4px` is a row
            // gap of 8 and a column gap of 4. The only LPSize property is `gap`, which is why the CSS
            // order can live here rather than in a parser of its own.
            LengthPercentage row = parseLengthPercentage(parts[0]);
            if (row == null) {
                return null;
            }

            LengthPercentage column;
            if (parts.length >= 2) {
                column = parseLengthPercentage(parts[1]);
                if (column == null) {
                    return null;
                }
            } else {
                // One value is both, as it is in CSS.
                column = row;
            }

            return new LPSize(new TaffySize<>(column, row), parts[0].equalsIgnoreCase("normal"),
                    parts[parts.length - 1].equalsIgnoreCase("normal"));
        } catch (Exception e) {
            return null;
        }
    }

    private static LengthPercentage parseLengthPercentage(String value) {
        if (value == null || value.trim().isEmpty() || value.equalsIgnoreCase("normal")) return LengthPercentage.ZERO;
        CssLength length = CssLength.parse(value);
        if (length == null) {
            CalcExpression mixed = CssMath.mixed(value);
            return mixed == null ? null : LengthPercentage.calc(mixed);
        }
        if (length.unit() == CssLength.Unit.EM) return null;
        return length.unit() == CssLength.Unit.PERCENT ? LengthPercentage.percent(length.fraction())
                : LengthPercentage.length(length.value());
    }

    // ==================== Serialization to CSS String ====================

    public static String toString(LPSize value) {
        if (value == null || value.size() == null) {
            return "0";
        }

        TaffySize<LengthPercentage> size = value.size();

        String widthStr = toLengthPercentageString(size.width);
        String heightStr = toLengthPercentageString(size.height);

        // Optimize output: if both are same, only output once
        if (widthStr.equals(heightStr)) {
            return widthStr;
        }

        return widthStr + " " + heightStr;
    }

    private static String toLengthPercentageString(LengthPercentage lp) {
        if (lp == null) {
            return "0";
        }

        if (lp.isLength()) {
            return lp.getValue() + "px";
        }

        if (lp.isPercent()) {
            // Convert 0.0-1.0 to 0-100
            return (lp.getValue() * 100) + "%";
        }

        if (lp.isCalc()) return lp.getCalcExpression().toString();

        return "0";
    }
}
