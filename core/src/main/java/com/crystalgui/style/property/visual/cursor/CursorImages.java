package com.crystalgui.style.property.visual.cursor;

import java.util.ArrayList;
import java.util.Comparator;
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
        String named = url.toLowerCase(Locale.ROOT);
        boolean set = named.startsWith("image-set(") || named.startsWith("-webkit-image-set(");
        if (!set && !named.startsWith("url(") || !url.endsWith(")")) return null;
        // An SVG is drawn, not a file of pixels a cursor can be made of
        CgUiImage image = ImageValue.parse(url);
        if (image instanceof CgUiImage.ImageSet options) image = actualSize(options);
        if (!(image instanceof CgUiImage.Picture file)) return null;
        if (tokens.size() == 1) return new CursorPicture(file.path(), CursorPicture.FROM_FILE, CursorPicture.FROM_FILE);
        try {
            return new CursorPicture(file.path(), Math.max(0, Math.round(Float.parseFloat(tokens.get(1)))),
                    Math.max(0, Math.round(Float.parseFloat(tokens.get(2)))));
        } catch (NumberFormatException notNumbers) {
            return null;
        }
    }

    /** A cursor is shown at its file's pixels, so the option nearest 1x. */
    private static CgUiImage actualSize(CgUiImage.ImageSet set) {
        return set.options().stream()
                .min(Comparator.comparingDouble(option -> Math.abs(Math.log(option.resolution()))))
                .orElseThrow().image();
    }

    public String write() {
        if (pictures.isEmpty()) return "none";
        StringJoiner out = new StringJoiner(", ");
        for (CursorPicture each : pictures) {
            String url = "url(\"" + each.path() + "\")";
            out.add(each.hotspotX() == CursorPicture.FROM_FILE ? url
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
