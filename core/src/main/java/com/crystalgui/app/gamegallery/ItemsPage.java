package com.crystalgui.app.gamegallery;

import com.crystalgui.app.gallery.GalleryChecks;
import com.crystalgui.app.gallery.GalleryKit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.annotation.Nullable;

import com.crystalgraphics.mc.item.CgItemStack;
import com.crystalgraphics.mc.item.CgItems;
import com.crystalgraphics.mc.render.CgPictureRefresh;
import com.crystalgraphics.mc.render.custom.CgCustomPicture;
import com.crystalgraphics.mc.render.item.CgItemIcon;
import com.crystalgraphics.mc.render.item.CgItemIcons;
import com.crystalgraphics.platform.CgPlatform;
import com.crystalgraphics.probe.CgPicturesProbe.Cell;
import com.crystalgraphics.probe.CgPicturesProbe.Kind;
import com.crystalgui.app.gallery.GalleryChecks.Result;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.Switch;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.game.PictureView;
import com.crystalgui.widget.text.UIText;

/**
 * NR2's page: every item's icon, as Minecraft draws it into the icon atlas, at 16, 32 or 64 units; glinted, a clock and
 * a compass animating; "vs vanilla" puts the item drawn by Minecraft into a picture of its own beside each icon.
 * Without a game, a fixed list of vanilla ids on the stand-in host.
 */
final class ItemsPage extends UIElement {

    /** How long a pace is measured: ten draws at 20 a second. */
    static final long WINDOW_NANOS = 500_000_000L;

    /** Icons shown at once: the first matches of the search. */
    private static final int MAX_SHOWN = 256;
    /** Icons with their vanilla drawing beside them, "vs vanilla" on. */
    private static final int MAX_VERSUS = 32;
    private static final int[] SIZES = {16, 32, 64};
    private static final String[] STAND_IN = {"minecraft:stone", "minecraft:grass_block", "minecraft:dirt",
            "minecraft:cobblestone", "minecraft:oak_planks", "minecraft:oak_log", "minecraft:glass", "minecraft:chest",
            "minecraft:furnace", "minecraft:crafting_table", "minecraft:torch", "minecraft:diamond_sword",
            "minecraft:diamond_pickaxe", "minecraft:iron_sword", "minecraft:bow", "minecraft:arrow", "minecraft:apple",
            "minecraft:bread", "minecraft:book", "minecraft:shield", "minecraft:carved_pumpkin", "minecraft:oak_sapling",
            "minecraft:redstone", "minecraft:diamond", "minecraft:emerald", "minecraft:gold_ingot", "minecraft:iron_ingot",
            "minecraft:water_bucket", "minecraft:lava_bucket", "minecraft:map", "minecraft:clock", "minecraft:compass"};
    private static final int SETTLE = 300;

    @Nullable
    private static volatile ItemsPage shown;

    private final List<CgItemStack> items = items();
    private final UIElement grid = GalleryKit.element("gallery-grid");
    private final TextField search = new TextField();
    private final UIText count = GalleryKit.text("", "gallery-card-sub");
    private final Map<Integer, Button> sizeButtons = new HashMap<>();
    private final Map<String, CgCustomPicture> vanilla = new HashMap<>();
    /** The glinted sword's view and a still one's: what {@link #checks} watches. */
    final PictureView glinted, still;
    final List<PictureView> views = new ArrayList<>();
    private final List<PictureView> gridViews = new ArrayList<>();
    private int size = 32;
    private boolean versus;

    ItemsPage() {
        addClass("gallery-page");
        search.addClass("gallery-search");
        search.setPlaceholder("Search " + items.size() + " items").setPlaceholderShownUnfocused(true);
        search.onTextChanged.connect(text -> fill());
        UIElement sizes = GalleryKit.element("gallery-segmented");
        for (int s : SIZES) {
            Button b = new Button(s + " px");
            b.addClass("gallery-segment");
            b.attachListener(() -> {
                size = s;
                fill();
            });
            sizeButtons.put(s, b);
            sizes.append(b);
        }
        Switch versusSwitch = new Switch();
        versusSwitch.attachListener(on -> {
            versus = on;
            fill();
        });
        UIElement compare = GalleryKit.row("gallery-labelled", versusSwitch, GalleryKit.text("Beside vanilla's own drawing", "gallery-label"));
        UIElement toolbar = GalleryKit.row("gallery-toolbar", search, sizes, GalleryKit.element("gallery-spacer"), compare);

        glinted = showcase(CgItemStack.of("minecraft:diamond_sword", 1).withEnchantment(sharpness(), 1));
        still = showcase(CgItemStack.of("minecraft:diamond_sword", 1));
        UIElement animated = GalleryKit.card("Alive where Minecraft animates them",
                "Drawn again at the game's animation pace only while they move; a still icon is drawn once");
        animated.append(GalleryKit.row("gallery-tiles",
                GalleryKit.tile(glinted, "Glint"),
                GalleryKit.tile(showcase(CgItemStack.of("minecraft:book", 1).withEnchantment(sharpness(), 1)), "Enchanted book"),
                GalleryKit.tile(showcase(CgItemStack.of("minecraft:clock", 1)), "Clock"),
                GalleryKit.tile(showcase(CgItemStack.of("minecraft:compass", 1)), "Compass"),
                GalleryKit.tile(still, "Still")));

        UIElement all = GalleryKit.card("Every item", null);
        all.append(count, grid);
        append(GalleryKit.header(GalleryPage.ITEMS), toolbar, animated, all);
        fill();
        onConnected(() -> shown = this);
    }

    /** Fills the grid with the items matching the search, at the chosen size, vanilla's beside the first ones. */
    private void fill() {
        grid.removeAll();
        views.removeAll(gridViews);
        gridViews.clear();
        for (Map.Entry<Integer, Button> e : sizeButtons.entrySet()) e.getValue().setState("on", e.getKey() == size);
        String q = search.getText() == null ? "" : search.getText().trim().toLowerCase(Locale.ROOT);
        int n = 0, matched = 0;
        for (CgItemStack s : items) {
            if (!q.isEmpty() && !s.item().contains(q)) continue;
            matched++;
            if (n == MAX_SHOWN) continue;
            n++;
            PictureView v = icon(s);
            gridViews.add(v);
            UIElement cell = GalleryKit.element("gallery-cell");
            cell.append(v);
            if (versus && n <= MAX_VERSUS) {
                PictureView ref = new PictureView(vanilla.computeIfAbsent(s.item(), ItemsPage::vanilla));
                ref.addClass("gallery-icon-" + size);
                cell.addClass("gallery-cell-pair");
                cell.append(ref);
            }
            grid.append(cell);
        }
        count.setText(matched == items.size() ? "Showing " + n + " of " + items.size() + " items"
                : matched + " of " + items.size() + " items match" + (matched > n ? ", the first " + n + " shown" : ""));
    }

    // An icon on a stage of its own, at the stage's size whatever the grid's
    private PictureView showcase(CgItemStack s) {
        PictureView v = new PictureView(CgItemIcons.of(s));
        v.addClass("gallery-icon-showcase");
        views.add(v);
        return v;
    }

    private PictureView icon(CgItemStack s) {
        PictureView v = new PictureView(CgItemIcons.of(s));
        v.addClass("gallery-icon-" + size);
        views.add(v);
        return v;
    }

    /** The item drawn by Minecraft into a picture of its own, with the same code a slot uses. */
    private static CgCustomPicture vanilla(String item) {
        return CgCustomPicture.of("crystalgui:gallery.vanilla." + item).refresh(CgPictureRefresh.REALTIME)
                .renderer(CustomPicturesPage.drawing(List.of(new Cell(Kind.ITEM, item, 0, 0, 1, 0, false))));
    }

    /** Sharpness by the era's own name: a number before 1.13. */
    static String sharpness() {
        return CgItems.shape() == CgItems.Shape.LEGACY ? "16" : "minecraft:sharpness";
    }

    /** Every registered item by the game's own numbering; a fixed vanilla list where no game runs. */
    private static List<CgItemStack> items() {
        List<CgItemStack> out = new ArrayList<>();
        for (int id = 0, misses = 0; id < 32768 && misses < 4096; id++) {
            String name = CgItems.name(id);
            if (name == null) {
                misses++;
                continue;
            }
            misses = 0;
            if (!name.equals("minecraft:air")) out.add(CgItemStack.of(name, 1));
        }
        if (out.isEmpty()) for (String name : STAND_IN) out.add(CgItemStack.of(name, 1));
        return out;
    }

    /** NR2's claims on this page. */
    static void checks() {
        String page = GalleryPage.ITEMS.id();
        GalleryChecks.add("items.drawn", page, "Every icon on the page draws within frames of its first show",
                frame -> {
                    String absent = CgPlatform.get(CgItemIcons.HOST).absent();
                    if (absent != null) return Result.skip(absent);
                    ItemsPage p = shown;
                    if (p == null) return frame < SETTLE ? null : Result.fail("the page never showed");
                    // Painted at version 0 and never again: shown but never drawn. Never painted: off screen
                    int pending = 0, offscreen = 0;
                    StringBuilder which = new StringBuilder();
                    for (PictureView v : p.views) {
                        if (v.paintedVersion() == Long.MIN_VALUE) {
                            offscreen++;
                        } else if (v.paintedVersion() <= 0) {
                            if (pending++ < 6) which.append(((CgItemIcon) v.picture()).stack().item()).append(' ');
                        }
                    }
                    int seen = p.views.size() - offscreen;
                    if (pending == 0 && seen > 0) {
                        return Result.pass(seen + " icons drawn by frame " + frame + (offscreen > 0 ? ", " + offscreen
                                + " off screen" : ""));
                    }
                    return frame < SETTLE ? null : Result.fail(pending + " of " + seen + " shown never drawn: " + which);
                });
        // {glint version, still version, first frame, atlas cells, atlas pages, first nanos, cells laid, render frame}
        long[] seen = new long[8];
        GalleryChecks.add("items.animated", page,
                "A glinted icon is drawn again at the animation pace (20 a second); a still one never again",
                frame -> {
                    String absent = CgPlatform.get(CgItemIcons.HOST).absent();
                    if (absent != null) return Result.skip(absent);
                    ItemsPage p = shown;
                    if (p == null) return frame < SETTLE ? null : Result.fail("the page never showed");
                    CgItemIcon glint = (CgItemIcon) p.glinted.picture(), calm = (CgItemIcon) p.still.picture();
                    if (glint.version() == 0 || calm.version() == 0) return frame < SETTLE ? null : Result.fail("not drawn");
                    if (calm.animated()) return Result.skip("this node cannot tell a still look; it counts as " + calm.why());
                    // A page draws again whole where the host clears it whole, for a cell laid in a new slot: measured
                    // while the atlas holds steady
                    CgItemIcons.Stats atlas = CgItemIcons.stats();
                    boolean changed = seen[2] != 0 && (atlas.cells() != seen[3] || atlas.pages() != seen[4]
                            || atlas.laidTotal() != seen[6]);
                    if (changed && frame >= 4 * SETTLE) return Result.fail("the atlas never held steady: " + atlas.cells()
                            + " cells on " + atlas.pages() + " pages");
                    if (seen[2] == 0 || changed) {
                        seen[0] = glint.version();
                        seen[1] = calm.version();
                        seen[2] = frame;
                        seen[3] = atlas.cells();
                        seen[4] = atlas.pages();
                        seen[5] = System.nanoTime();
                        seen[6] = atlas.laidTotal();
                        seen[7] = atlas.frame();
                        return null;
                    }
                    long nanos = System.nanoTime() - seen[5];
                    if (frame < seen[2] + 30 || nanos < WINDOW_NANOS) return null;
                    // The draws, by the icon's version; the render thread's frames, which bound them, not this document's
                    long moved = glint.version() - seen[0];
                    long frames = atlas.frame() - seen[7];
                    float hz = CgItemIcons.ANIMATED_HZ.get();
                    double paced = hz <= 0f ? frames : hz * nanos / 1e9;
                    double expected = Math.min(frames, paced);
                    boolean calmStill = calm.version() == seen[1];
                    String v = String.format(Locale.ROOT, "glint drawn %d times in %d frames over %.2f s, %.1f expected at %s; "
                                    + "still one %s; atlas %d cells on %d pages, now %d on %d", moved, frames, nanos / 1e9,
                            expected, hz <= 0f ? "every frame" : hz + " Hz", calmStill ? "unchanged" : "drawn again", seen[3],
                            seen[4], atlas.cells(), atlas.pages());
                    boolean onPace = moved >= (long) (expected * 0.6) && moved <= Math.ceil(paced) + 1;
                    return onPace && calmStill ? Result.pass(v) : Result.fail(v);
                });
    }
}
