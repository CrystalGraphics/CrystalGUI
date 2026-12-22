package com.crystalgui.app.gamegallery;

import com.crystalgui.app.gallery.GalleryChecks;
import com.crystalgui.app.gallery.GalleryKit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

import com.crystalgraphics.mc.item.CgItemStack;
import com.crystalgraphics.mc.render.CgHostPictures;
import com.crystalgraphics.mc.render.item.CgItemIcon;
import com.crystalgraphics.mc.render.item.CgItemIcons;
import com.crystalgraphics.platform.CgPlatform;
import com.crystalgui.app.gallery.GalleryChecks.Result;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Switch;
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

    private final UIElement grid = GalleryKit.element("gallery-grid");
    /** The live numbers, one tile each, in {@link #NUMBERS}' order. */
    private final List<UIText> values = new ArrayList<>();
    private boolean glinted;
    /** The grid's looks, one handle each. */
    private final List<CgItemIcon> looks = new ArrayList<>();

    /** Each tile's label: the draw point's numbers, then the atlas's. */
    private static final String[] NUMBERS = {"Draw point, ms", "Drawn", "First draws", "Deferred", "Pictures held",
            "Icons", "Atlas cells", "Atlas pages", "Icon first draws", "Icon redraws"};

    PerformancePage() {
        addClass("gallery-page");
        UIElement stats = GalleryKit.element("gallery-stats");
        for (String label : NUMBERS) {
            UIText value = GalleryKit.text("-", "gallery-stat-value");
            values.add(value);
            stats.append(GalleryKit.row("gallery-stat", value, GalleryKit.text(label, "gallery-stat-label")));
        }
        UIElement live = GalleryKit.card("Live, this frame", "The last draw point's numbers and the icon atlas's: a still "
                + "page draws nothing after its first frame");
        live.append(stats);

        Switch toggle = new Switch();
        toggle.attachListener(this::glinted);
        UIElement slots = GalleryKit.card("A hundred slots", "Glinted, each look is drawn again at the animation pace, 20 a "
                + "second; still, never again");
        slots.append(GalleryKit.row("gallery-labelled", toggle, GalleryKit.text("Glint every slot", "gallery-label")), grid);
        append(GalleryKit.header(GalleryPage.PERFORMANCE), live, slots);
        glinted(false);
        onConnected(() -> {
            shown = this;
            UIDocument d = document();
            if (d != null) d.scheduler().every(this, dt -> {
                show(numbers());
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
            v.addClass("gallery-icon-16");
            UIElement cell = GalleryKit.element("gallery-cell");
            cell.append(v);
            grid.append(cell);
        }
    }

    private void show(String[] now) {
        for (int i = 0; i < now.length; i++) values.get(i).setText(now[i]);
    }

    private static String[] numbers() {
        CgHostPictures.Stats p = CgHostPictures.stats();
        CgItemIcons.Stats i = CgItemIcons.stats();
        return new String[] {String.format(Locale.ROOT, "%.3f", p.nanos() / 1e6), String.valueOf(p.drawn()),
                String.valueOf(p.firstDraws()), String.valueOf(p.deferred()), String.valueOf(p.held()),
                String.valueOf(i.icons()), String.valueOf(i.cells()), String.valueOf(i.pages()),
                String.valueOf(i.firstDraws()), String.valueOf(i.redraws())};
    }

    /** NR2's numbers as claims: the still grid draws nothing once drawn; the glinted one draws at the pace. */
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
                    return still[0] == 0 && (animating > 0 || still[2] == 0) ? Result.pass(v) : Result.fail(v);
                });
        // {first frame, first nanos, most redraws a frame, first render frame}; each look's version then
        long[] glint = new long[4];
        long[] from = new long[ITEMS.length];
        String[] missing = {""};
        GalleryChecks.add("items.glint-grid-redraws", page,
                "A glinted 100-slot grid draws each look again at the animation pace, one draw a look", frame -> {
                    String absent = CgPlatform.get(CgItemIcons.HOST).absent();
                    if (absent != null) return Result.skip(absent);
                    PerformancePage p = shown;
                    if (p == null) return frame < SETTLE ? null : Result.fail("the page never showed");
                    if (frame == 0) p.glinted(true);
                    if (frame < 20) return null;
                    glint[2] = Math.max(glint[2], CgItemIcons.stats().redraws());
                    if (glint[1] == 0) {
                        // A look this version lacks never draws (1.7.10 has no oak planks): measured over those that do
                        StringBuilder undrawn = new StringBuilder();
                        for (CgItemIcon icon : p.looks) if (icon.version() == 0) undrawn.append(icon.stack().item()).append(' ');
                        if (undrawn.length() > 0 && frame < SETTLE) return null;
                        if (undrawn.length() > 0) missing[0] = "; never drawn: " + undrawn.toString().trim();
                        for (int i = 0; i < from.length; i++) from[i] = p.looks.get(i).version();
                        glint[0] = frame;
                        glint[1] = System.nanoTime();
                        glint[3] = CgItemIcons.stats().frame();
                        return null;
                    }
                    long nanos = System.nanoTime() - glint[1];
                    if (frame < glint[0] + WATCH || nanos < ItemsPage.WINDOW_NANOS) return null;
                    long frames = CgItemIcons.stats().frame() - glint[3];
                    float hz = CgItemIcons.ANIMATED_HZ.get();
                    double paced = hz <= 0f ? frames : hz * nanos / 1e9;
                    long least = Long.MAX_VALUE, most = 0;
                    int drawn = 0;
                    for (int i = 0; i < from.length; i++) {
                        if (from[i] == 0) continue;
                        drawn++;
                        long d = p.looks.get(i).version() - from[i];
                        least = Math.min(least, d);
                        most = Math.max(most, d);
                    }
                    p.glinted(false);
                    String v = String.format(Locale.ROOT, "%d looks drawn again %d to %d times in %d frames over %.2f s, %.1f "
                                    + "expected; at most %d a frame; draw point %.3f ms%s", drawn, least, most, frames,
                            nanos / 1e9, Math.min(frames, paced), glint[2], CgHostPictures.stats().nanos() / 1e6, missing[0]);
                    boolean onPace = drawn > 0 && least >= (long) (Math.min(frames, paced) * 0.6) && most <= Math.ceil(paced) + 1;
                    return onPace && glint[2] <= ITEMS.length ? Result.pass(v) : Result.fail(v);
                });
    }
}
