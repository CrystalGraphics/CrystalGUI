package com.crystalgui.app.effectgallery;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import com.crystalgraphics.api.canvas.CgPicture;
import com.crystalgraphics.api.canvas.CgPictureFields;
import com.crystalgraphics.api.vector.svg.CgSvg;
import com.crystalgraphics.mc.entity.CgEntityRef;
import com.crystalgraphics.mc.item.CgItemStack;
import com.crystalgraphics.mc.render.entity.CgEntityPicture;
import com.crystalgraphics.mc.render.entity.CgEntityPose;
import com.crystalgraphics.mc.render.item.CgItemIcons;
import com.crystalgraphics.platform.CgPlatform;
import com.crystalgraphics.render.ui.effect.CgPictureFieldKernels;
import com.crystalgui.app.gallery.GalleryChecks;
import com.crystalgui.app.gallery.GalleryChecks.Result;
import com.crystalgui.app.gallery.GalleryKit;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.game.ItemView;
import com.crystalgui.widget.game.PictureView;

/**
 * Every kind of picture CSS outlines and lights: a file, an icon, an item and an entity Minecraft draws (the player,
 * walking), each with the same stroke and glow. A picture's silhouette is a distance field built on the GPU from what
 * is drawn, again each frame the walk moves it.
 */
final class PicturesPage extends UIElement {

    static final String STAR = "crystalgui:textures/gallery/star.png";
    static final String ICON = "crystalgui:ui/icons/general/warningDialog.svg";
    static final CgItemStack ITEM = CgItemStack.of("minecraft:diamond_sword", 1);
    private static final String LOOK = "stroke-color: #1A0A40; stroke-width: 2px;"
            + " picture-shadow: 0 0 6px 2px #FFB020 plus-lighter;";
    PicturesPage() {
        addClass("gg-page");
        Samples s = new Samples("pictures", this);
        append(GalleryKit.header(EffectPage.PICTURES));

        UIElement files = GalleryKit.card("Files and icons", "An overlay picture: image(), asset(), icon()");
        files.append(GalleryKit.row("gg-tiles",
                s.picture("A file", "overlay: image(\"" + STAR + "\"); image-rendering: smooth; " + LOOK),
                s.picture("An icon", "overlay: icon(\"crystalgui:general/warningDialog\"); " + LOOK)));

        UIElement game = GalleryKit.card("What Minecraft draws",
                "An item and the player walking: strokes inherit into an itemview's icon; a shadow is set on the part");
        // Each beside itself with every effect at once; the looks are ua/gallery.css's, so they reload as it is edited
        game.append(pair(
                GalleryKit.tile(item().addClass("eg-look"), "An item", ".eg-item.eg-look::part(icon), ua/gallery.css"),
                GalleryKit.tile(item().addClass("eg-all"), "An item, every effect",
                        ".eg-item.eg-all::part(icon), ua/gallery.css")));
        game.append(pair(
                GalleryKit.tile(entity().addClass("eg-look"), "The player, walking", ".eg-entity.eg-look, ua/gallery.css"),
                GalleryKit.tile(entity().addClass("eg-all"), "The player, every effect", ".eg-entity.eg-all, ua/gallery.css")));
        append(files, game);
    }

    /** Two tiles side by side, narrow enough that a zoomed gallery keeps them on one line. */
    private static UIElement pair(UIElement left, UIElement right) {
        UIElement row = GalleryKit.row("gg-tiles", left, right);
        row.addClass("eg-pair");
        return row;
    }

    private static ItemView item() {
        ItemView item = new ItemView(ITEM);
        item.overlay().set(false);
        item.addClass("eg-item");
        return item;
    }

    private static PictureView entity() {
        PictureView entity = new PictureView(player());
        entity.addClass("eg-entity");
        return entity;
    }

    /** The player, turned from the viewer and walking: arms and legs swing, so its silhouette changes every frame. */
    private static CgEntityPicture player() {
        return CgEntityPicture.of(CgEntityRef.player()).pose(CgEntityPose.facing(-30, 0).walking(0.4f));
    }

    /** The item's and the entity's pictures, as their views ask for them: what their fields are built from. */
    private static CgPicture.Image image(CgPicture picture) {
        return picture.image(64, 64, 1f);
    }

    static void checks() {
        String page = EffectPage.PICTURES.id();
        CgPicture item = CgItemIcons.of(ITEM);
        CgEntityPicture entity = player();
        GalleryChecks.add("effects.pictures.fields", page,
                "A file's, an icon's, an item's and an entity's silhouettes are built", frame -> {
                    List<String> waiting = new ArrayList<>();
                    if (CgPictureFields.of(STAR, 72, 0) == null) waiting.add("the file");
                    CgSvg svg = CgSvg.of(ICON);
                    if (svg == null || CgPictureFields.of(svg, 72, 0) == null) waiting.add("the icon");
                    String absent = CgPlatform.get(CgItemIcons.HOST).absent();
                    if (absent == null) {
                        CgPicture.Image i = image(item), e = image(entity);
                        if (i == null || CgPictureFields.of(i, item.version(), 0) == null) waiting.add("the item");
                        // The harness has no player: its entity is checked in the game
                        boolean player = entity.entity() != null;
                        if (player && (e == null || CgPictureFields.of(e, entity.version(), 0) == null)) {
                            waiting.add("the player");
                        }
                    }
                    String what = absent != null ? "file and icon (" + absent + ")"
                            : entity.entity() != null ? "file, icon, item and player" : "file, icon and item (no player)";
                    if (waiting.isEmpty()) return Result.pass(what + " built");
                    return frame < 900 ? null : Result.fail("not built: " + waiting);
                });
        // Answered on the render thread
        AtomicReference<Float> worst = new AtomicReference<>();
        GalleryChecks.add("effects.pictures.gpu-field", page,
                "A field built on the GPU is the exact one within a texel", frame -> {
                    if (frame == 0) {
                        worst.set(null);
                        CgPictureFieldKernels.check(worst::set);
                    }
                    Float w = worst.get();
                    if (w == null) return frame < 900 ? null : Result.fail("no answer");
                    if (Float.isNaN(w)) return Result.fail("the readback failed");
                    String v = "within " + w + " texels";
                    return w <= 1f ? Result.pass(v) : Result.fail(v);
                });
    }
}
