package com.crystalgui.app.effectgallery;

import java.util.concurrent.atomic.AtomicReference;

import com.crystalgraphics.image.CgImage;
import com.crystalgraphics.image.CgImages;
import com.crystalgui.app.gallery.GalleryChecks;
import com.crystalgui.app.gallery.GalleryChecks.Result;
import com.crystalgui.app.gallery.GalleryKit;
import com.crystalgui.ui.dom.UIElement;

/**
 * Every CSS property that takes an image, drawing an animated one: an animated GIF, WebP or APNG plays wherever a still
 * picture would sit, named by {@code url()}, {@code image()} or {@code sprite()}.
 */
final class AnimatedPage extends UIElement {

    static final String BOUNCE = "crystalgui:textures/gallery/bounce.webp";
    static final String BOUNCE_GIF = "crystalgui:textures/gallery/bounce.gif";
    static final String RIM = "crystalgui:textures/gallery/rim.png";
    static final String FLAME = "crystalgui:textures/gallery/flame.png";
    /** Four dots running a diagonal, a 12 px GIF written into the CSS itself. */
    static final String DOTS = "data:image/gif;base64,R0lGODlhDAAMAIEAAAAAAP/EQAAAAAAAACH/C05FVFNDQVBFMi4wAwEAAAAh+Q"
            + "QJDwAAACwAAAAADAAMAAAIJAABAAgQQKDBgwQJHjSYMOHCgQ0LPmz4kKHEihgzatzIsSPGgAAh+QQJDwAAACwCAAIABgAGAIEAAAD/YK"
            + "AAAAAAAAAIFQABAAgQQOBAggURKlx4kKBBhwACAgAh+QQJDwAAACwEAAQABgAGAIEAAABgyP8AAAAAAAAIFQABAAgQQOBAggURKlx4kK"
            + "BBhwACAgAh+QQJDwAAACwGAAYABgAGAIEAAAD/xEAAAAAAAAAIFQABAAgQQOBAggURKlx4kKBBhwACAgA7";

    AnimatedPage() {
        addClass("gg-page");
        Samples s = new Samples("animated", this);
        // First, where CSS takes an @import
        s.define("@import \"crystalgui:ui/styles/gallery-imported.css\";");
        append(GalleryKit.header(EffectPage.ANIMATED));

        UIElement formats = GalleryKit.card("background-image", "url(), a resource id, a data: URL or a path beside the sheet");
        formats.append(GalleryKit.row("gg-tiles",
                s.picture("Animated WebP", "background-image: url(" + BOUNCE + "); image-rendering: smooth;"),
                s.picture("GIF", "background-image: url(\"" + BOUNCE_GIF + "\"); image-rendering: smooth;"),
                s.picture("APNG, texel for texel", "background-image: url(" + FLAME + ");"),
                s.picture("data: URL", "background-image: url(\"" + DOTS + "\");",
                        "background-image: url(\"" + DOTS.substring(0, 30) + "...\");"),
                relative()));

        UIElement shapes = GalleryKit.card("Cut, sliced and shaped",
                "image() regions, sprite() nine-slices, rounded corners and borders");
        shapes.append(GalleryKit.row("gg-tiles",
                s.picture("A region", "background-image: image(\"" + FLAME + "\", \"4 0 8 8\");"),
                s.picture("A nine-slice", "background-image: sprite(\"" + RIM + "\", \"0 0 48 48\", \"16 16 16 16\");"),
                s.picture("Rounded", "background-image: url(" + BOUNCE + "); background-color: #FFFFFF;"
                        + " border-radius: 36px; border: 3px solid #5A8CFF; image-rendering: smooth;"),
                s.picture("Two layers", "background-image: url(" + BOUNCE + "), sprite(\"" + RIM
                        + "\", \"0 0 48 48\", \"16 16 16 16\"); image-rendering: smooth;"),
                s.picture("cross-fade()", "background-image: cross-fade(url(" + BOUNCE + ") 50%, url(" + FLAME + "));")));

        UIElement others = GalleryKit.card("overlay, outline and mask",
                "The same picture over the contents, as an outline, and masking a gradient");
        others.append(GalleryKit.row("gg-tiles",
                s.picture("overlay", "background-color: #2B2D30; overlay: url(" + BOUNCE + "); image-rendering: smooth;"),
                s.picture("outline", "background-color: #2B2D30; outline: sprite(\"" + RIM
                        + "\", \"0 0 48 48\", \"16 16 16 16\"); outline-offset: 8px;"),
                masked(s),
                s.picture("A missing file", "background-image: url(crystalgui:textures/gallery/none.gif);")));

        String frame = "border: 14px solid; background-color: #2B2D30; image-rendering: smooth; border-image: ";
        UIElement borders = GalleryKit.card("border-image", "A picture cut into nine over the border, animated too");
        borders.append(GalleryKit.row("gg-tiles",
                s.picture("stretch", frame + "url(" + RIM + ") 16;"),
                s.picture("round, filled", frame + "url(" + RIM + ") 16 fill round;"),
                s.picture("outset", frame + "url(" + RIM + ") 16 / 12px / 8px;"),
                s.picture("Animated, repeated", frame + "url(" + BOUNCE + ") 30% repeat;"),
                s.picture("A gradient", frame + "linear-gradient(45deg, #FF4080, #40C0FF) 30%;")));

        UIElement more = GalleryKit.card("mask-image, image-set(), @import and cursor",
                "image-set() picks by the GUI's scale; point at the last tile for its cursor");
        more.append(GalleryKit.row("gg-tiles",
                maskedBy(s, "mask-image", "mask-image: linear-gradient(90deg, #000000, transparent);"),
                s.picture("image-set()", "background-image: image-set(url(" + FLAME + ") 1x, url(" + BOUNCE + ") 2x);"),
                imported(),
                s.picture("cursor: url()", "background-color: #2B2D30; cursor: url(" + FLAME + ") 8 8, pointer;")));

        String outlined = " stroke-color: #2A1060; stroke-width: 3px; picture-shadow: 0 0 8px 3px #30C0FF;"
                + " image-rendering: smooth;";
        UIElement effects = GalleryKit.card("Effects on an animated picture",
                "stroke-* and picture-shadow follow the silhouette of the frame showing");
        effects.append(GalleryKit.row("gg-tiles",
                s.picture("A GIF", "overlay: url(\"" + BOUNCE_GIF + "\"); padding: 10px; overlay-origin: content-box;" + outlined),
                s.picture("A WebP", "overlay: url(" + BOUNCE + "); padding: 10px; overlay-origin: content-box;" + outlined),
                s.picture("A data: URL", "overlay: url(\"" + DOTS + "\"); padding: 10px; overlay-origin: content-box;" + outlined,
                        "overlay: url(\"" + DOTS.substring(0, 30) + "...\");" + outlined)));

        append(formats, effects, shapes, others, borders, more);
    }

    /** A mask is over what a clipping element holds: a gradient child, shown in the emoji's shape. */
    private static UIElement masked(Samples s) {
        return maskedBy(s, "mask", "mask: url(" + BOUNCE + ");");
    }

    private static UIElement maskedBy(Samples s, String caption, String declaration) {
        UIElement outer = s.styled(new UIElement(), declaration + " overflow: hidden;");
        outer.addClass("eg-picture");
        UIElement inner = s.styled(new UIElement(), "width: 100%; height: 100%;"
                + " background-image: linear-gradient(45deg, #FF4080, #FFC840, #40C0FF);");
        outer.append(inner);
        return GalleryKit.tile(outer, caption, "overflow: hidden; " + declaration + " over a gradient child");
    }

    /** Its rule is in the file this page's sheet imports. */
    private static UIElement imported() {
        UIElement shown = new UIElement();
        shown.addClass("eg-picture");
        shown.addClass("eg-imported");
        return GalleryKit.tile(shown, "@import", "@import \"crystalgui:ui/styles/gallery-imported.css\";");
    }

    /** Its rule is {@code ua/gallery.css}'s, which names the file relative to itself. */
    private static UIElement relative() {
        UIElement shown = new UIElement();
        shown.addClass("eg-picture");
        shown.addClass("eg-relative");
        return GalleryKit.tile(shown, "Beside the sheet", "background-image: url(../../../textures/gallery/flame.png)");
    }

    static void checks() {
        String page = EffectPage.ANIMATED.id();
        for (String[] each : new String[][] {{"webp", BOUNCE}, {"gif", BOUNCE_GIF}, {"apng", FLAME}, {"data", DOTS},
                {"rim", RIM}}) {
            // Held until it answers: a handle released between frames cancels its own load
            AtomicReference<CgImage> held = new AtomicReference<>();
            GalleryChecks.add("effects.animated." + each[0], page, "The " + each[0] + " picture loads and animates",
                    frame -> {
                        if (frame == 0) held.set(CgImages.of(each[1]));
                        Result result = plays(held.get(), frame);
                        if (result != null) held.getAndSet(null).release();
                        return result;
                    });
        }
    }

    private static Result plays(CgImage image, int frame) {
        if (image.error() != null) return Result.fail(image.error());
        if (!image.ready()) return frame < 900 ? null : Result.fail("not loaded");
        String what = image.width() + "x" + image.height() + ", " + image.count() + " frames";
        return image.count() > 1 && image.animating() ? Result.pass(what) : Result.fail(what + ", not animating");
    }
}
