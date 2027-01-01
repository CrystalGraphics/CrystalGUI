package com.crystalgui.desktop.window;

import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgraphics.api.canvas.CgKeptLayer;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.render.Surface;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;

import javax.annotation.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * How an application looks, drawn over a window it is opening: a window of it that is open now ({@link #live}), or as
 * its window last closed ({@link Looks}). What {@link LoadingView} shows first: the picture blurred by its sheet, and
 * {@link #sharp()} faintly over it. At another shape than its window, the picture covers it from the top left.
 *
 * <pre>{@code
 * looks.take(ctx, kind.id(), theme, picture, width, height);   // as its window closes, within the paint that shows it
 * LastLook look = looks.of(kind.id(), theme);                  // null: nothing kept, or not in this theme
 * }</pre>
 *
 * <p>A {@link Caption} is kept sharp beside it, for a window whose application fills its title bar: the loading window
 * adopts it where the application will adopt its own, so the title bar doesn't change as it takes over.</p>
 *
 * <pre>{@code
 * looks.takeCaption(ctx, frame.key(), theme, titleShown, bar, actions);   // either picture may be null
 * LastLook.Caption caption = looks.caption(key, theme);
 * if (caption != null) frame.adoptChrome(caption);
 * }</pre>
 *
 * <p>Where a window of the application is already open, nothing needs keeping:</p>
 *
 * <pre>{@code
 * loading.look(LastLook.live(portal::picture));
 * }</pre>
 *
 * <p>Kept in memory while the desktop lives, never written anywhere.</p>
 */
public final class LastLook extends UIElement {

    public static final String LOOK_CLASS = "last-look";
    /** The same picture over the blurred one, which the sheet leaves in focus. */
    public static final String SHARP_CLASS = "last-look-sharp";
    /** A title bar part's picture cut round what named another window's own. */
    public static final String CAPTION_ROW_CLASS = "last-caption-row";
    /** One side of it. */
    public static final String CAPTION_SLICE_CLASS = "last-caption-slice";
    /** A caption's picture: sharp, at the size it was shown. */
    public static final String CAPTION_LOOK_CLASS = "last-caption";
    /** The smallest window worth a picture. */
    private static final float SMALLEST = 16f;

    /** One of the two: a picture that was kept, or one another window is showing. */
    @Nullable
    private final Kept kept;
    @Nullable
    private final Supplier<Surface> live;

    /** One application's picture, the shape it was taken at and the theme it was in. */
    private record Kept(CgKeptLayer layer, float width, float height, @Nullable String theme, @Nullable Span own) {
    }

    private LastLook(@Nullable Kept kept, @Nullable Supplier<Surface> live, String className) {
        this.kept = kept;
        this.live = live;
        addClass(className);
        setHitTest(false);
    }

    /** What {@code picture} shows at each paint; nothing while it gives null or a surface without a picture. */
    public static LastLook live(Supplier<Surface> picture) {
        return new LastLook(null, picture, LOOK_CLASS);
    }

    /** {@link #live} for a part of a title bar, at the size it is shown. */
    public static LastLook liveCaption(Supplier<Surface> picture, float width, float height) {
        LastLook look = new LastLook(null, picture, CAPTION_LOOK_CLASS);
        look.layout(l -> l.width(width).height(height));
        return look;
    }

    /**
     * One part of a title bar as it was shown: its picture, its size in the units it was laid out in, and where in it
     * the window's own part lies ({@link WindowChrome#OWN_PART_CLASS}), or null.
     */
    public record Part(Surface picture, float width, float height, @Nullable Span own) {
    }

    /** A stretch across a picture, as fractions of its width. */
    public record Span(float from, float to) {
    }

    /**
     * A title bar part without another window's own stretch of it: what is left of {@code own}, then {@code inPlace},
     * then what is right of it. A null {@code inPlace} leaves the stretch empty.
     *
     * <pre>{@code
     * UIElement bar = LastLook.around(() -> LastLook.liveCaption(portal::picture, w, h), w, h, own, projectName);
     * }</pre>
     */
    public static UIElement around(Supplier<LastLook> picture, float width, float height, Span own,
                                   @Nullable UIElement inPlace) {
        UIElement row = new UIElement();
        row.addClass(CAPTION_ROW_CLASS).setHitTest(false);
        row.layout(l -> l.height(height));
        row.append(slice(picture.get(), 0f, width * own.from));
        if (inPlace != null) {
            row.append(inPlace);
        } else {
            UIElement gap = new UIElement();
            gap.layout(l -> l.width(width * (own.to - own.from)).height(height));
            row.append(gap);
        }
        row.append(slice(picture.get(), width * own.to, width * (1f - own.to)));
        return row;
    }

    private static UIElement slice(LastLook picture, float from, float width) {
        UIElement slice = new UIElement();
        slice.addClass(CAPTION_SLICE_CLASS);
        slice.layout(l -> l.width(width));
        picture.layout(l -> l.marginLeft(-from));
        slice.append(picture);
        return slice;
    }

    /**
     * A title bar as it was last closed: what its application had put there, and whether it showed a title.
     * Its parts are new elements at each call of {@link Looks#caption}.
     */
    public record Caption(@Nullable UIElement captionChrome, @Nullable UIElement captionActions, boolean titleShown)
            implements WindowChrome {
    }

    private record KeptCaption(@Nullable Kept bar, @Nullable Kept actions, boolean titleShown, @Nullable String theme) {
    }

    /** Another element drawing the same picture, for over this one. */
    public LastLook sharp() {
        return new LastLook(kept, live, SHARP_CLASS);
    }

    @Override
    public List<UIElement> describedChildren() {
        return List.of();
    }

    @Override
    public void paintContent(CgUiPaintContext ctx, Box box) {
        if (box.width() <= 0f || box.height() <= 0f) return;
        if (live != null) {
            Surface picture = live.get();
            if (picture == null || !picture.hasPicture()) return;
            float scale = Math.max(box.width() / picture.pictureWidth(), box.height() / picture.pictureHeight());
            picture.drawPicture(ctx, 0f, 0f, picture.pictureWidth() * scale, picture.pictureHeight() * scale);
            return;
        }
        // Half a texel in: spread this far, an edge would sample what lies outside the picture
        float pw = kept.layer.pictureWidth() - 1f, ph = kept.layer.pictureHeight() - 1f;
        if (pw <= 0f || ph <= 0f) return;
        // The units it was taken in may not be its texels: the shape is the one it was shown at
        float wide = box.width() / box.height() / (kept.width / kept.height);
        CgCanvas canvas = ctx.canvas();
        canvas.picture(kept.layer, 0.5f, 0.5f, pw * Math.min(1f, wide), ph * Math.min(1f, 1f / wide),
                0f, 0f, box.width(), box.height());
    }

    /** Every application's, by its kind's id: a desktop's. */
    public static final class Looks {
        private final Map<String, Kept> kept = new HashMap<>();
        private final Map<String, KeptCaption> captions = new HashMap<>();
        /** The key each kind's title bar was last kept under, by the kind's id. */
        private final Map<String, String> lastCaptions = new HashMap<>();
        private long taken;

        /** Keeps {@code picture}, shown {@code width} by {@code height} in the units now, as {@code id}'s. */
        public void take(CgUiPaintContext ctx, String id, @Nullable String theme, Surface picture, float width, float height) {
            if (!picture.hasPicture() || width < SMALLEST || height < SMALLEST) return;
            Kept was = kept.get(id);
            CgKeptLayer layer = was != null ? was.layer : new CgKeptLayer().keep(true);
            kept.put(id, new Kept(layer, width, height, theme, null));
            keep(ctx, layer, picture, width, height);
        }

        /** Keeps a title bar's parts as {@code key}'s and {@code id}'s latest, within the paint that shows its window. */
        public void takeCaption(CgUiPaintContext ctx, String id, String key, @Nullable String theme, boolean titleShown,
                                @Nullable Part bar, @Nullable Part actions) {
            lastCaptions.put(id, key);
            KeptCaption was = captions.get(key);
            Kept keptBar = part(ctx, was == null ? null : was.bar, bar, theme);
            Kept keptActions = part(ctx, was == null ? null : was.actions, actions, theme);
            if (keptBar == null && keptActions == null) captions.remove(key);
            else captions.put(key, new KeptCaption(keptBar, keptActions, titleShown, theme));
        }

        /** The title bar kept for {@code key} in {@code theme}, or null. */
        @Nullable
        public Caption caption(String key, @Nullable String theme) {
            KeptCaption at = captions.get(key);
            if (at == null || !Objects.equals(at.theme, theme)) return null;
            return new Caption(shown(at.bar), shown(at.actions), at.titleShown);
        }

        /**
         * The title bar last kept for any window of {@code id}, in {@code theme}, with {@code name} where that window
         * named its own, or null.
         */
        @Nullable
        public Caption lastCaption(String id, @Nullable String theme, @Nullable UIElement name) {
            String key = lastCaptions.get(id);
            KeptCaption at = key == null ? null : captions.get(key);
            if (at == null || !Objects.equals(at.theme, theme)) return null;
            return new Caption(borrowed(at.bar, name), shown(at.actions), at.titleShown);
        }

        @Nullable
        private static UIElement borrowed(@Nullable Kept part, @Nullable UIElement name) {
            if (part == null || part.own == null || !part.layer.hasPicture()) return shown(part);
            return around(() -> shown(part), part.width, part.height, part.own, name);
        }

        @Nullable
        private Kept part(CgUiPaintContext ctx, @Nullable Kept was, @Nullable Part part, @Nullable String theme) {
            if (part == null || !part.picture.hasPicture() || part.width < 1f || part.height < 1f) return null;
            CgKeptLayer layer = was != null ? was.layer : new CgKeptLayer().keep(true);
            keep(ctx, layer, part.picture, part.width, part.height);
            return new Kept(layer, part.width, part.height, theme, part.own);
        }

        private void keep(CgUiPaintContext ctx, CgKeptLayer layer, Surface picture, float width, float height) {
            try (CgKeptLayer.Walk walk = ctx.canvas().kept(layer, 0f, 0f, width, height, ++taken)) {
                walk.opacity(0f);   // kept, not shown
                if (walk.draws()) picture.drawThumbnail(ctx, 0f, 0f, width, height);
            }
        }

        @Nullable
        private static LastLook shown(@Nullable Kept part) {
            if (part == null || !part.layer.hasPicture()) return null;
            LastLook look = new LastLook(part, null, CAPTION_LOOK_CLASS);
            look.layout(l -> l.width(part.width).height(part.height));
            return look;
        }

        /** How {@code id} looked in {@code theme}, or null when nothing of it is kept. */
        @Nullable
        public LastLook of(String id, @Nullable String theme) {
            Kept at = kept.get(id);
            return at == null || !at.layer.hasPicture() || !Objects.equals(at.theme, theme) ? null : new LastLook(at, null, LOOK_CLASS);
        }
    }
}
