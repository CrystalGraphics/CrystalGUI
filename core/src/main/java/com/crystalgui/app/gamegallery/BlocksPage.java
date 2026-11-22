package com.crystalgui.app.gamegallery;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.crystalgraphics.mc.block.CgBlockState;
import com.crystalgraphics.mc.render.block.CgBlockPicture;
import com.crystalgraphics.mc.render.block.CgBlockPictures;
import com.crystalgraphics.platform.CgPlatform;
import com.crystalgui.app.gamegallery.GalleryChecks.Result;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.game.PictureView;
import com.crystalgui.widget.text.UIText;

/** NR4's blocks: a plain block, a block entity (a chest), and a state with properties (a lit furnace). */
final class BlocksPage extends UIElement {

    private static final int SETTLE = 300;

    @Nullable
    private static volatile BlocksPage shown;

    final List<PictureView> views = new ArrayList<>();

    BlocksPage() {
        addClass("gg-section");
        UIElement row = new UIElement();
        row.addClass("gg-row");
        append(row);
        for (String state : new String[] {"minecraft:stone", "minecraft:chest[facing=south]",
                "minecraft:furnace[facing=south,lit=true]"}) {
            PictureView v = new PictureView(CgBlockPicture.of(CgBlockState.parse(state)));
            v.addClass("gg-block");
            views.add(v);
            row.append(v);
        }
        append(new UIText("Blocks as an inventory shows them (CgBlockPicture): the block's model, and its block entity's "
                + "renderer with the state's data. From 1.21.6 Minecraft's GUI draws a block by its item, without that data."));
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
