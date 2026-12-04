package com.crystalgui.style.property.visual.cursor;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.StringJoiner;

import org.jetbrains.annotations.Nullable;

import com.crystalgui.core.cursor.CursorPicture;
import com.crystalgui.render.image.CgUiImage;
import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.StyleValue;
import com.crystalgui.style.property.visual.image.ImageValue;

/**
 * The pictures of CSS {@code cursor: url(a.png) 4 4, url(b.png), pointer}, in the order they are tried; the keyword
 * after them is {@code cursor} itself, shown where none can be.
 *
 * <pre>{@code
 * CursorImages images = CursorImages.parse("url(mymod:textures/hand.png) 6 2, url(mymod:textures/hand-small.png)");
 * images.pictures().get(0).hotspotX();   // 6
 * }</pre>
 */
public record CursorImages(List<CursorPicture> pictures) {

    public static final CursorImages NONE = new CursorImages(List.of());

    public CursorImages {
        pictures = List.copyOf(pictures);
    }

    /** {@code none}, or a comma list of {@code url() [x y]}; null for anything else. */
    @Nullable
    public static CursorImages parse(String raw) {
        if (raw.trim().toLowerCase(Locale.ROOT).equals("none")) return NONE;
        List<CursorPicture> pictures = new ArrayList<>();
        for (String part : CssParsingUtil.splitTopLevelCommas(raw)) {
            CursorPicture picture = picture(part.trim());
            if (picture == null) return null;
            pictures.add(picture);
        }
        return pictures.isEmpty() ? null : new CursorImages(pictures);
    }

    @Nullable
    private static CursorPicture picture(String part) {
        List<String> tokens = CssParsingUtil.splitTopLevelSpaces(part);
        if (tokens.size() != 1 && tokens.size() != 3) return null;
        String url = tokens.get(0);
        if (!url.regionMatches(true, 0, "url(", 0, 4) || !url.endsWith(")")) return null;
        // An SVG is drawn, not a file of pixels a cursor can be made of
        if (!(ImageValue.parse(url) instanceof CgUiImage.Picture file)) return null;
        if (tokens.size() == 1) return new CursorPicture(file.path(), 0, 0);
        try {
            return new CursorPicture(file.path(), Math.round(Float.parseFloat(tokens.get(1))),
                    Math.round(Float.parseFloat(tokens.get(2))));
        } catch (NumberFormatException notNumbers) {
            return null;
        }
    }

    public String write() {
        if (pictures.isEmpty()) return "none";
        StringJoiner out = new StringJoiner(", ");
        for (CursorPicture each : pictures) {
            String url = "url(\"" + each.path() + "\")";
            out.add(each.hotspotX() == 0 && each.hotspotY() == 0 ? url
                    : url + " " + each.hotspotX() + " " + each.hotspotY());
        }
        return out.toString();
    }

    public static final class Value extends StyleValue<CursorImages> {

        public Value(String raw) {
            super(raw);
        }

        @Override
        protected @Nullable CursorImages doCompute(String raw) {
            return CursorImages.parse(raw);
        }
    }
}
