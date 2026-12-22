package com.crystalgui.app.gamegallery;

import com.crystalgui.app.gallery.GalleryChecks;
import com.crystalgui.app.gallery.GalleryKit;
import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.crystalgraphics.mc.block.CgBlockState;
import com.crystalgraphics.mc.render.block.CgBlockPicture;
import com.crystalgraphics.mc.render.block.CgBlockPictures;
import com.crystalgraphics.platform.CgPlatform;
import com.crystalgui.app.gallery.GalleryChecks.Result;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.game.PictureView;

/** NR4's blocks: a plain block, a block entity (a chest), and a state with properties (a lit furnace). */
final class BlocksPage extends UIElement {

    private static final int SETTLE = 300;

    @Nullable
    private static volatile BlocksPage shown;

    final List<PictureView> views = new ArrayList<>();

    BlocksPage() {
        addClass("gallery-page");
        UIElement card = GalleryKit.card("Block states", "Each drawn from its state alone; from 1.21.6 Minecraft's GUI draws "
                + "a block by its item, without its block entity's data");
        UIElement row = GalleryKit.element("gallery-tiles");
        for (String[] block : new String[][] {{"minecraft:stone", "A plain block"},
                {"minecraft:chest[facing=north]", "A block entity"},
                {"minecraft:furnace[facing=north,lit=true]", "A state with properties"}}) {
            PictureView v = new PictureView(CgBlockPicture.of(CgBlockState.parse(block[0])));
            v.addClass("gallery-block");
            views.add(v);
            row.append(GalleryKit.fullTile(v, block[1], block[0]));
        }
        card.append(row);
        append(GalleryKit.header(GalleryPage.BLOCKS), card);
        onConnected(() -> shown = this);
    }

    /** NR4's claims on this page. */
    static void checks() {
        GalleryChecks.add("blocks.drawn", GalleryPage.BLOCKS.id(), "Every block draws by Minecraft's renderers", frame -> {
            String absent = CgPlatform.get(CgBlockPictures.HOST).absent();
            if (absent != null) return Result.skip(absent);
            BlocksPage p = shown;
            if (p == null) return frame < SETTLE ? null : Result.fail("the page never showed");
            int drawn = 0;
            for (PictureView v : p.views) {
                if (v.paintedVersion() > 0) drawn++;
            }
            if (drawn == p.views.size()) return Result.pass(drawn + " drawn by frame " + frame);
            return frame < SETTLE ? null : Result.fail(drawn + " of " + p.views.size() + " drawn");
        });
    }
}
