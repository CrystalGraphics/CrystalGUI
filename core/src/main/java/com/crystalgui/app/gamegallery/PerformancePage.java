package com.crystalgui.app.gamegallery;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

import com.crystalgraphics.mc.item.CgItemStack;
import com.crystalgraphics.mc.render.CgHostPictures;
import com.crystalgraphics.mc.render.item.CgItemIcon;
import com.crystalgraphics.mc.render.item.CgItemIcons;
import com.crystalgraphics.platform.CgPlatform;
import com.crystalgui.app.gamegallery.GalleryChecks.Result;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.game.PictureView;
import com.crystalgui.widget.text.UIText;

/**
 * NR2's numbers: the draw point's and the icon atlas's counters, live, over a 100-slot grid of icons, still or every one
 * glinted.
 */
final class PerformancePage extends UIElement {

    private static final String[] ITEMS = {"minecraft:diamond_sword", "minecraft:iron_sword", "minecraft:bow",
            "minecraft:apple", "minecraft:bread", "minecraft:diamond", "minecraft:emerald", "minecraft:redstone",
            "minecraft:stone", "minecraft:oak_planks"};
    private static final int SLOTS = 100, SETTLE = 300, WATCH = 30;

    @Nullable
    private static volatile PerformancePage shown;

    private final UIElement grid = new UIElement();
    private final UIText numbers = new UIText("");
    private boolean glinted;
    /** The grid's looks, one handle each. */
    private final List<CgItemIcon> looks = new ArrayList<>();

    PerformancePage() {
        addClass("gg-section");
        Button toggle = new Button("Glint every slot");
        toggle.attachListener(() -> glinted(!glinted));
        grid.addClass("gg-grid");
        numbers.addClass("gg-numbers");
        append(new UIText("The draw point and the icon atlas, live: a still page of icons draws nothing after its first "
                + "frame; a glinted one draws its looks again each frame, as vanilla does."), toggle, numbers, grid);
        glinted(false);
        onConnected(() -> {
            shown = this;
            UIDocument d = document();
            if (d != null) d.animation().every(this, dt -> {
                numbers.setText(numbers());
                return true;
            });
        });
    }

    void glinted(boolean on) {
        glinted = on;
        grid.removeAll();
        looks.clear();
        for (int i = 0; i < SLOTS; i++) {
            CgItemStack s = CgItemStack.of(ITEMS[i % ITEMS.length], 1);
            if (on) s = s.withEnchantment(ItemsPage.sharpness(), 1);
            CgItemIcon icon = CgItemIcons.of(s);
            if (i < ITEMS.length) looks.add(icon);
            PictureView v = new PictureView(icon);
            v.addClass("gg-icon-16");
            grid.append(v);
        }
    }

    private static String numbers() {
        CgHostPictures.Stats p = CgHostPictures.stats();
        CgItemIcons.Stats i = CgItemIcons.stats();
        return String.format(Locale.ROOT, "draw point %.3f ms: %d drawn, %d first, %d deferred, %d pictures held   "
                        + "icons: %d held, %d cells on %d pages, %d first draws, %d redraws", p.nanos() / 1e6, p.drawn(),
                p.firstDraws(), p.deferred(), p.held(), i.icons(), i.cells(), i.pages(), i.firstDraws(), i.redraws());
    }

    /** NR2's numbers as claims: the still grid draws nothing once drawn; the glinted one draws every frame. */
    static void checks() {
        String page = GalleryPage.PERFORMANCE.id();
        int[] still = new int[4];
        String[] stillExample = new String[1];
        GalleryChecks.add("items.static-grid-draws-nothing", page,
                "A still 100-slot grid of icons draws nothing after its first frames but what animates", frame -> {
                    String absent = CgPlatform.get(CgItemIcons.HOST).absent();
                    if (absent != null) return Result.skip(absent);
                    PerformancePage p = shown;
                    if (p == null) return frame < SETTLE ? null : Result.fail("the page never showed");
                    if (frame == 0) p.glinted(false);
                    if (frame < 20) return null;
                    CgItemIcons.Stats s = CgItemIcons.stats();
                    still[0] += s.firstDraws();
                    still[2] += s.redraws();
                    if (s.redrawn() != null) stillExample[0] = s.redrawn();
                    if (++still[1] < WATCH) return null;
                    // A look the node cannot classify counts as animated (1.21.4, 1.21.5): drawn each frame, by design
                    int animating = 0;
                    for (CgItemIcon icon : p.looks) if (icon.animated()) animating++;
                    String v = still[0] + " first draws and " + still[2] + " redraws over " + WATCH + " frames; " + animating
                            + " of " + p.looks.size() + " looks animate; " + s.cells() + " cells on " + s.pages()
                            + " pages for " + SLOTS + " slots" + (stillExample[0] == null ? "" : "; redrawn: " + stillExample[0]);
                    return still[0] == 0 && still[2] == WATCH * animating ? Result.pass(v) : Result.fail(v);
                });
        int[] glint = new int[3];
        GalleryChecks.add("items.glint-grid-redraws", page,
                "A glinted 100-slot grid draws its looks again every frame, one draw a look", frame -> {
                    String absent = CgPlatform.get(CgItemIcons.HOST).absent();
                    if (absent != null) return Result.skip(absent);
                    PerformancePage p = shown;
                    if (p == null) return frame < SETTLE ? null : Result.fail("the page never showed");
                    if (frame == 0) p.glinted(true);
                    if (frame < 20) return null;
                    CgItemIcons.Stats s = CgItemIcons.stats();
                    if (s.redraws() > 0) glint[0]++;
                    glint[2] = Math.max(glint[2], s.redraws());
                    if (++glint[1] < WATCH) return null;
                    p.glinted(false);
                    String v = "redrawn in " + glint[0] + " of " + WATCH + " frames, at most " + glint[2] + " a frame, for "
                            + ITEMS.length + " looks; draw point " + String.format(Locale.ROOT, "%.3f ms",
                            CgHostPictures.stats().nanos() / 1e6);
                    return glint[0] >= WATCH - 2 && glint[2] <= ITEMS.length ? Result.pass(v) : Result.fail(v);
                });
    }
}
