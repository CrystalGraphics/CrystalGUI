package com.crystalgui.app.gamegallery;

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
import com.crystalgui.app.gamegallery.GalleryChecks.Result;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.game.PictureView;
import com.crystalgui.widget.text.UIText;

/**
 * NR2's page: every item's icon, as Minecraft draws it into the icon atlas, at 16, 32 or 64 units; glinted, a clock and
 * a compass animating; "vs vanilla" puts the item drawn by Minecraft into a picture of its own beside each icon.
 * Without a game, a fixed list of vanilla ids on the stand-in host.
 */
final class ItemsPage extends UIElement {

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
    private final UIElement grid = new UIElement(), animated = new UIElement();
    private final TextField search = new TextField();
    private final Map<String, CgCustomPicture> vanilla = new HashMap<>();
    /** The glinted sword's view and a still one's: what {@link #checks} watches. */
    final PictureView glinted, still;
    final List<PictureView> views = new ArrayList<>();
    private final List<PictureView> gridViews = new ArrayList<>();
    private int size = 32;
    private boolean versus;

    ItemsPage() {
        addClass("gg-section");
        UIElement bar = new UIElement();
        bar.addClass("gg-row");
        search.addClass("gg-search");
        search.onTextChanged.connect(text -> fill());
        bar.append(search);
        for (int s : SIZES) {
            Button b = new Button(s + "");
            b.attachListener(() -> {
                size = s;
                fill();
            });
            bar.append(b);
        }
        Button versusButton = new Button("vs vanilla");
        versusButton.attachListener(() -> {
            versus = !versus;
            fill();
        });
        bar.append(versusButton);

        animated.addClass("gg-row");
        glinted = icon(CgItemStack.of("minecraft:diamond_sword", 1).withEnchantment(sharpness(), 1));
        still = icon(CgItemStack.of("minecraft:diamond_sword", 1));
        animated.append(card(glinted, "Glint"), card(icon(CgItemStack.of("minecraft:book", 1).withEnchantment(sharpness(), 1)),
                "Glint"), card(icon(CgItemStack.of("minecraft:clock", 1)), "Clock"),
                card(icon(CgItemStack.of("minecraft:compass", 1)), "Compass"), card(still, "Still"));
        grid.addClass("gg-grid");
        append(new UIText("Every item's icon, drawn by Minecraft into the icon atlas once, again only while it "
                + "animates (CgItemIcons)."), bar, animated, grid);
        fill();
        onConnected(() -> shown = this);
    }

    /** Fills the grid with the items matching the search, at the chosen size, vanilla's beside the first ones. */
    private void fill() {
        grid.removeAll();
        views.removeAll(gridViews);
        gridViews.clear();
        String q = search.getText() == null ? "" : search.getText().trim().toLowerCase(Locale.ROOT);
        int n = 0;
        for (CgItemStack s : items) {
            if (!q.isEmpty() && !s.item().contains(q)) continue;
            if (n++ == MAX_SHOWN) break;
            PictureView v = icon(s);
            gridViews.add(v);
            if (versus && n <= MAX_VERSUS) {
                PictureView ref = new PictureView(vanilla.computeIfAbsent(s.item(), ItemsPage::vanilla));
                ref.addClass("gg-icon-" + size);
                UIElement pair = new UIElement();
                pair.addClass("gg-pair");
                pair.append(v, ref);
                grid.append(pair);
            } else {
                grid.append(v);
            }
        }
    }

    private PictureView icon(CgItemStack s) {
        PictureView v = new PictureView(CgItemIcons.of(s));
        v.addClass("gg-icon-" + size);
        views.add(v);
        return v;
    }

    private static UIElement card(PictureView view, String caption) {
        UIElement card = new UIElement();
        card.addClass("gg-card");
        UIText text = new UIText(caption);
        text.addClass("gg-caption");
        card.append(view, text);
        return card;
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
        // {glint version, still version, first frame, atlas cells, atlas pages}
        long[] seen = new long[5];
        int[] moved = new int[1];
        GalleryChecks.add("items.animated", page, "A glinted icon is drawn again every frame; a still one never again",
                frame -> {
                    String absent = CgPlatform.get(CgItemIcons.HOST).absent();
                    if (absent != null) return Result.skip(absent);
                    ItemsPage p = shown;
                    if (p == null) return frame < SETTLE ? null : Result.fail("the page never showed");
                    CgItemIcon glint = (CgItemIcon) p.glinted.picture(), calm = (CgItemIcon) p.still.picture();
                    if (glint.version() == 0 || calm.version() == 0) return frame < SETTLE ? null : Result.fail("not drawn");
                    if (calm.animated()) return Result.skip("this node cannot tell a still look; it counts as " + calm.why());
                    // A page that grows lays every cell again, as Mojang's does: measured while the atlas holds steady
                    CgItemIcons.Stats atlas = CgItemIcons.stats();
                    boolean grew = seen[2] != 0 && (atlas.cells() != seen[3] || atlas.pages() != seen[4]);
                    if (seen[2] == 0 || grew && frame < SETTLE) {
                        seen[0] = glint.version();
                        seen[1] = calm.version();
                        seen[2] = frame;
                        seen[3] = atlas.cells();
                        seen[4] = atlas.pages();
                        moved[0] = 0;
                        return null;
                    }
                    if (glint.version() != seen[0]) moved[0]++;
                    seen[0] = glint.version();
                    if (frame < seen[2] + 30) return null;
                    boolean calmStill = calm.version() == seen[1];
                    String v = "glint moved in " + moved[0] + " of 30 frames; still one " + (calmStill ? "unchanged" : "drawn again")
                            + "; atlas " + seen[3] + " cells on " + seen[4] + " pages, now " + atlas.cells() + " on " + atlas.pages();
                    return moved[0] >= 27 && calmStill ? Result.pass(v) : Result.fail(v);
                });
    }
}
