package com.crystalgui.style.property.visual.text;

import com.crystalgui.style.property.StyleValue;
import org.jetbrains.annotations.Nullable;

/** CSS {@code line-clamp}: {@code none}, held as 0, or how many lines a wrapped text shows before an ellipsis. */
public final class LineClampValue extends StyleValue<Integer> {

    public LineClampValue(String raw) {
        super(raw);
    }

    @Override
    @Nullable
    protected Integer doCompute(String raw) {
        String text = raw.trim();
        if (text.equalsIgnoreCase("none")) return 0;
        if (!text.matches("[0-9]{1,6}")) return null;
        int lines = Integer.parseInt(text);
        return lines > 0 ? lines : null;
    }
}
