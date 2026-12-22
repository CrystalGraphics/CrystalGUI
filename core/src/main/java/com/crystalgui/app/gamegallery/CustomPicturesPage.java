package com.crystalgui.app.gamegallery;

import com.crystalgui.app.gallery.GalleryChecks;
import com.crystalgui.app.gallery.GalleryKit;
import java.util.List;

import javax.annotation.Nullable;

import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgraphics.mc.render.CgHostPicture;
import com.crystalgraphics.mc.render.CgHostPictures;
import com.crystalgraphics.mc.render.CgPictureRefresh;
import com.crystalgraphics.mc.render.custom.CgCustomPicture;
import com.crystalgraphics.mc.render.custom.CgPictureRenderer;
import com.crystalgraphics.probe.CgPicturesProbe;
import com.crystalgraphics.probe.CgPicturesProbe.Cell;
import com.crystalgraphics.probe.CgPicturesProbe.Kind;
import com.crystalgui.app.gallery.GalleryChecks.Result;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.game.PictureView;

/**
 * NR1's page: pictures a mod's own Minecraft code draws, in CrystalGUI. Items, decorations and the player drawn every
 * frame; the same drawn once; a renderer that throws. Until NR2's icons, the drawing is the pictures probe's per-era
 * host code; in the harness, the stand-in host's canvas draws a coloured square per cell.
 */
final class CustomPicturesPage extends UIElement {

    private static final List<Cell> STRIP = List.of(
            new Cell(Kind.ITEM, "minecraft:diamond_sword", 4, 4, 1, 0, false),
            new Cell(Kind.ITEM, "minecraft:clock", 22, 4, 1, 0, false),
            new Cell(Kind.ITEM, "minecraft:compass", 40, 4, 1, 0, false),
            new Cell(Kind.ITEM, "minecraft:chest", 58, 4, 1, 0, false),
            new Cell(Kind.ITEM, "minecraft:diamond_sword", 76, 4, 1, 0, true),
            new Cell(Kind.DECORATED, "minecraft:cobblestone", 94, 4, 37, 0, false),
            new Cell(Kind.DECORATED, "minecraft:diamond_pickaxe", 112, 4, 1, 900, false),
            new Cell(Kind.ITEM, "minecraft:shield", 130, 4, 1, 0, false),
            new Cell(Kind.ITEM, "minecraft:oak_sapling", 148, 4, 1, 0, false),
            new Cell(Kind.ITEM, "minecraft:carved_pumpkin", 166, 4, 1, 0, false));
    private static final List<Cell> PLAYER = List.of(new Cell(Kind.PLAYER, "", 120, 188, 92, 0, false));

    /** Drawn every frame: the clock and compass move, the glint runs. */
    static final CgCustomPicture LIVE = CgCustomPicture.of("crystalgui:gallery.live")
            .refresh(CgPictureRefresh.REALTIME).renderer(drawing(STRIP));
    /** The player, every frame. */
    static final CgCustomPicture PLAYER_LIVE = CgCustomPicture.of("crystalgui:gallery.player")
            .refresh(CgPictureRefresh.REALTIME).renderer(drawing(PLAYER));
    /** The same strip, drawn once at each size. */
    static final CgCustomPicture STILL = CgCustomPicture.of("crystalgui:gallery.still").renderer(drawing(STRIP));
    /** A renderer that throws: the missing texture, logged once. */
    static final CgCustomPicture FAILING = CgCustomPicture.of("crystalgui:gallery.throws").renderer(ctx -> {
        throw new IllegalStateException("thrown on purpose by the Game Gallery");
    });

    private static final int SETTLE = 300;

    @Nullable
    private static volatile CustomPicturesPage shown;

    private final PictureView live = new PictureView(LIVE), still = new PictureView(STILL),
            player = new PictureView(PLAYER_LIVE), failing = new PictureView(FAILING);

    CustomPicturesPage() {
        addClass("gallery-page");
        // The strip's cells span 186 by 24 units: twice that fills its stage
        live.addClass("gallery-strip");
        still.addClass("gallery-strip");
        live.zoom(2f);
        still.zoom(2f);
        player.addClass("gallery-player");
        failing.addClass("gallery-square");
        UIElement strips = GalleryKit.card("Your renderer, your refresh",
                "The same strip of Minecraft code, drawn into a picture every frame or only once");
        strips.append(GalleryKit.row("gallery-tiles",
                GalleryKit.tile(live, "Every frame", "CgPictureRefresh.REALTIME: the clock and compass move"),
                GalleryKit.tile(still, "Once", "Drawn on its first show, then only sampled")));
        UIElement squares = GalleryKit.card("Anything Minecraft can draw", "Including what goes wrong");
        squares.append(GalleryKit.row("gallery-tiles",
                GalleryKit.fullTile(player, "The player", "Drawn live, as the inventory draws you"),
                GalleryKit.tile(failing, "A renderer that throws", "Minecraft's missing texture, logged once; the rest draw")));
        append(GalleryKit.header(GalleryPage.CUSTOM), strips, squares);
        onConnected(() -> shown = this);
    }

    /** The pictures probe's host code in a game; a coloured square a cell on the stand-in host's canvas. */
    static CgPictureRenderer drawing(List<Cell> cells) {
        CgPictureRenderer minecraft = CgPicturesProbe.renderer(cells);
        return ctx -> {
            if (ctx.gui() instanceof CgCanvas canvas) {
                for (Cell c : cells) {
                    int argb = 0xFF000000 | (c.item() + c.kind()).hashCode() & 0xFFFFFF;
                    // Half transparent: the card shows through it, whatever the host's alpha
                    if (c.kind() == Kind.PLAYER) canvas.fill(c.x() - 12, c.y() - 60, 24, 60, argb & 0x80FFFFFF);
                    else canvas.fill(c.x(), c.y(), 16, 16, argb);
                }
            } else {
                minecraft.draw(ctx);
            }
        };
    }

    /** NR1's claims. */
    static void checks() {
        String page = GalleryPage.CUSTOM.id();
        int[] readyAt = {-1};
        GalleryChecks.add("custom.drawn", page, "A picture Minecraft draws shows within frames of its first show",
                frame -> LIVE.state() == CgHostPicture.State.READY ? Result.pass("drawn by frame " + frame)
                        : frame < SETTLE ? null : Result.fail("still " + LIVE.state() + " after " + frame + " frames"));
        long[] versions = new long[2];
        GalleryChecks.add("custom.realtime", page, "A REALTIME picture is drawn again every frame it shows",
                frame -> {
                    if (frame == 0) versions[0] = LIVE.version();
                    if (frame < 10) return null;
                    long drawn = LIVE.version() - versions[0];
                    return drawn >= 8 ? Result.pass(drawn + " draws in 10 frames") : Result.fail(drawn + " draws in 10 frames");
                });
        GalleryChecks.add("custom.once", page, "A ONCE picture is drawn once and then never again",
                frame -> {
                    if (STILL.state() != CgHostPicture.State.READY) {
                        return frame < SETTLE ? null : Result.fail("still " + STILL.state());
                    }
                    if (readyAt[0] < 0) {
                        readyAt[0] = frame;
                        versions[1] = STILL.version();
                    }
                    if (frame < readyAt[0] + 30) return null;
                    long again = STILL.version() - versions[1];
                    return again == 0 ? Result.pass("version " + versions[1] + ", unchanged over 30 frames")
                            : Result.fail("drawn " + again + " more times");
                });
        GalleryChecks.add("custom.failure", page, "A renderer that throws shows the missing texture, and the rest draw",
                frame -> FAILING.state() == CgHostPicture.State.FAILED
                        ? Result.pass("failed, missing texture shown; the live picture " + LIVE.state())
                        : frame < SETTLE ? null : Result.fail("still " + FAILING.state()));
        GalleryChecks.add("custom.painted", page, "The canvas composites the picture Minecraft drew",
                frame -> {
                    CustomPicturesPage p = shown;
                    long painted = p == null ? Long.MIN_VALUE : p.live.paintedVersion();
                    if (painted > 0) return Result.pass("painted version " + painted);
                    return frame < SETTLE ? null : Result.fail(p == null ? "the page never showed" : "never painted a drawn picture");
                });
        GalleryChecks.add("draw-point.held", page, "The draw point holds every picture shown",
                frame -> {
                    CgHostPictures.Stats s = CgHostPictures.stats();
                    if (s.held() >= 4) return Result.pass(s.held() + " held, " + s.drawn() + " drawn in the last batch, "
                            + String.format("%.3f ms", s.nanos() / 1e6));
                    return frame < SETTLE ? null : Result.fail(s.held() + " held");
                });
    }
}
