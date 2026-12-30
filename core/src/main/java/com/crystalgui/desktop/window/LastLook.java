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

/**
 * How an application looked as its window last closed: a picture a quarter of its size, blurred by its sheet, drawn over
 * the window it opens in again. What {@link LoadingView} shows first.
 *
 * <pre>{@code
 * looks.take(ctx, kind.id(), theme, picture, width, height);   // as its window closes, within the paint that shows it
 * LastLook look = looks.of(kind.id(), theme);                  // null: nothing kept, or not in this theme
 * }</pre>
 *
 * <p>Kept in memory while the desktop lives, never written anywhere.</p>
 */
public final class LastLook extends UIElement {

    public static final String LOOK_CLASS = "last-look";
    /** How much smaller than the window its picture is kept: the sheet's blur hides what that loses. */
    private static final float SHRINK = 4f;

    private final Kept kept;

    /** One application's picture, the shape it was taken at and the theme it was in. */
    private record Kept(CgKeptLayer layer, float width, float height, @Nullable String theme) {
    }

    private LastLook(Kept kept) {
        this.kept = kept;
        addClass(LOOK_CLASS);
        setHitTest(false);
    }

    @Override
    public List<UIElement> describedChildren() {
        return List.of();
    }

    /** Nothing at another shape than it was taken at: stretched, it would not be how the application looks. */
    @Override
    public void paintContent(CgUiPaintContext ctx, Box box) {
        float pw = kept.layer.pictureWidth(), ph = kept.layer.pictureHeight();
        if (pw <= 1f || ph <= 1f || box.width() <= 0f || box.height() <= 0f) return;
        float asTaken = kept.width / kept.height, now = box.width() / box.height();
        if (Math.abs(asTaken / now - 1f) > 0.1f) return;
        // Half a texel in: spread this far, an edge would sample what lies outside the picture
        CgCanvas canvas = ctx.canvas();
        canvas.picture(kept.layer, 0.5f, 0.5f, pw - 1f, ph - 1f, 0f, 0f, box.width(), box.height());
    }

    /** Every application's, by its kind's id: a desktop's. */
    public static final class Looks {
        private final Map<String, Kept> kept = new HashMap<>();
        private long taken;

        /** Keeps {@code picture}, shown {@code width} by {@code height} in the units now, as {@code id}'s. */
        public void take(CgUiPaintContext ctx, String id, @Nullable String theme, Surface picture, float width, float height) {
            if (!picture.hasPicture() || width < SHRINK * 4f || height < SHRINK * 4f) return;
            Kept was = kept.get(id);
            CgKeptLayer layer = was != null ? was.layer : new CgKeptLayer().keep(true);
            kept.put(id, new Kept(layer, width, height, theme));
            float w = width / SHRINK, h = height / SHRINK;
            try (CgKeptLayer.Walk walk = ctx.canvas().kept(layer, 0f, 0f, w, h, ++taken)) {
                walk.opacity(0f);   // kept, not shown
                if (walk.draws()) picture.drawThumbnail(ctx, 0f, 0f, w, h);
            }
        }

        /** How {@code id} looked in {@code theme}, or null when nothing of it is kept. */
        @Nullable
        public LastLook of(String id, @Nullable String theme) {
            Kept at = kept.get(id);
            return at == null || !at.layer.hasPicture() || !Objects.equals(at.theme, theme) ? null : new LastLook(at);
        }
    }
}
