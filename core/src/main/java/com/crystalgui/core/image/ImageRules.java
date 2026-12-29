package com.crystalgui.core.image;

import com.crystalgraphics.image.codec.CgDecodeRequest;
import com.crystalgraphics.image.codec.CgImageCodecs;
import com.crystalgraphics.image.codec.CgImageException;
import com.crystalgraphics.image.codec.CgImageInfo;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

/**
 * What a picture someone brings has to be: how large a file, how many pixels a side, and how much it unpacks to. The
 * picker asks it of what is dropped on it, and a server of what it finds on disk, so both agree.
 *
 * <pre>{@code
 * String why = ImageRules.ICON.refusal("icon.png", bytes);      // null: it may be used as it is
 * ImageRules banner = new ImageRules(4 << 20, 64, 1024, 32L << 20);
 * }</pre>
 *
 * <p>An SVG is judged by its file size alone, having no pixels of its own.</p>
 *
 * @param maxBytes    the largest file
 * @param minSide     the fewest pixels on either side
 * @param maxSide     the most pixels on either side
 * @param maxUnpacked the most bytes every frame may unpack to
 */
public record ImageRules(int maxBytes, int minSide, int maxSide, long maxUnpacked) {

    /** A square icon, such as a project's: up to 10 MB, 16 to 512 pixels a side. */
    public static final ImageRules ICON = new ImageRules(10 << 20, 16, 512, 256L << 20);

    public static boolean isSvg(String name) {
        return name.toLowerCase(Locale.ROOT).endsWith(".svg");
    }

    /**
     * Why {@code file} cannot be used as it is, as the end of a sentence about it ("is over 10 MB"), or null when it
     * can.
     */
    @Nullable
    public String refusal(String name, byte[] file) {
        String size = sizeRefusal(file.length);
        if (size != null || isSvg(name)) return size;
        CgImageInfo picture;
        try {
            picture = CgImageCodecs.info(file, CgDecodeRequest.of(name));
        } catch (CgImageException broken) {
            return "is not a picture: " + broken.getMessage();
        }
        return refusal(picture);
    }

    /** Why a file of {@code bytes} is too large, or null. */
    @Nullable
    public String sizeRefusal(long bytes) {
        return bytes > maxBytes ? "is over " + (maxBytes >> 20) + " MB" : null;
    }

    /** As {@link #refusal(String, byte[])}, for a header already read. */
    @Nullable
    public String refusal(CgImageInfo picture) {
        String size = picture.width() + " \u00d7 " + picture.height();
        if (Math.min(picture.width(), picture.height()) < minSide) {
            return "is " + size + ", under " + minSide + " on a side";
        }
        if (Math.max(picture.width(), picture.height()) > maxSide) {
            return "is " + size + ", over " + maxSide + " on a side";
        }
        if (4L * picture.width() * picture.height() * picture.frames() > maxUnpacked) {
            return "is " + picture.frames() + " frames of " + size + ", over " + (maxUnpacked >> 20) + " MB unpacked";
        }
        return null;
    }
}
