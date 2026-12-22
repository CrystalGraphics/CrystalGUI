package com.crystalgui.app.gamegallery;

import com.crystalgui.app.gallery.GalleryChecks;
import com.crystalgui.app.gallery.GalleryKit;
import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.crystalgraphics.api.canvas.CgPicture;
import com.crystalgraphics.api.text.CgStyledText;
import com.crystalgraphics.mc.item.CgItemStack;
import com.crystalgraphics.mc.item.CgItems;
import com.crystalgraphics.mc.render.item.CgItemIcon;
import com.crystalgraphics.mc.render.item.CgItemIcons;
import com.crystalgraphics.mc.render.tooltip.CgItemTooltip;
import com.crystalgraphics.mc.render.tooltip.CgTooltipPicture;
import com.crystalgraphics.mc.render.tooltip.CgTooltips;
import com.crystalgraphics.platform.CgPlatform;
import com.crystalgraphics.serialization.nbt.CgNbtCompound;
import com.crystalgraphics.serialization.nbt.CgNbtList;
import com.crystalgui.app.gallery.GalleryChecks.Result;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.game.PictureView;
import com.crystalgui.widget.text.UIText;

/**
 * NR3's page: a few stacks, each as its slot (icon and overlay), its tooltip as Minecraft and every tooltip mod draw it,
 * and the same lines as data in the Gallery's own style.
 */
final class TooltipsPage extends UIElement {

    private static final int SETTLE = 300;

    @Nullable
    private static volatile TooltipsPage shown;

    /** Each sample's slot overlay and tooltip, what the checks watch. */
    final List<PictureView> overlays = new ArrayList<>(), tips = new ArrayList<>();
    final List<CgItemTooltip> data = new ArrayList<>();
    private final List<UIElement> themed = new ArrayList<>();
    private final List<Long> themedVersion = new ArrayList<>();

    TooltipsPage() {
        addClass("gallery-page");
        UIElement card = GalleryKit.card("One stack, three ways",
                "Its slot with the overlay Minecraft draws (count, durability, cooldown), its tooltip as Minecraft and every "
                        + "tooltip mod draw it, and the same lines as data, styled here");
        card.append(GalleryKit.row("gallery-tip-row", head("Slot", "gallery-tip-slot"), head("Drawn by Minecraft", "gallery-tip-cell"),
                head("As data, in your style", "gallery-tip-cell")));
        for (CgItemStack s : samples()) card.append(tip(s));
        append(GalleryKit.header(GalleryPage.TOOLTIPS), card);
        onConnected(() -> {
            shown = this;
            if (document() != null) document().scheduler().every(this, dt -> {
                restyle();
            });
        });
    }

    // A column's heading, as wide as the column it heads
    private static UIElement head(String text, String column) {
        UIElement head = GalleryKit.text(text, "gallery-column-head");
        head.addClass(column);
        return head;
    }

    private UIElement slot(CgItemStack stack) {
        UIElement slot = new UIElement();
        slot.addClass("gallery-slot");
        CgItemIcon icon = CgItemIcons.of(stack);
        PictureView item = new PictureView(icon), overlay = new PictureView(icon.overlay());
        item.addClass("gallery-icon-64");
        overlay.addClass("gallery-icon-64");
        overlay.addClass("gallery-overlay");
        slot.append(item, overlay);
        overlays.add(overlay);
        return slot;
    }

    private UIElement tip(CgItemStack stack) {
        UIElement row = GalleryKit.element("gallery-tip-row");
        UIElement slotStage = GalleryKit.element("gallery-stage");
        slotStage.addClass("gallery-tip-slot");
        slotStage.append(slot(stack));
        row.append(slotStage);
        PictureView tip = new PictureView(CgTooltipPicture.of(stack));
        tip.addClass("gallery-tip");
        tip.zoom(2f);
        tips.add(tip);
        UIElement lines = new UIElement();
        lines.addClass("gallery-themed-tip");
        themed.add(lines);
        themedVersion.add(Long.MIN_VALUE);
        data.add(CgItemTooltip.of(stack));
        UIElement drawn = GalleryKit.element("gallery-tip-cell");
        drawn.append(tip);
        UIElement styled = GalleryKit.element("gallery-tip-cell");
        styled.append(lines);
        row.append(drawn, styled);
        return row;
    }

    // The themed tooltips follow their data: rebuilt when its lines move
    private void restyle() {
        for (int i = 0; i < data.size(); i++) {
            CgItemTooltip t = data.get(i);
            List<CgStyledText> lines = t.lines();
            if (t.version() == themedVersion.get(i)) continue;
            themedVersion.set(i, t.version());
            UIElement box = themed.get(i);
            box.removeAll();
            for (CgStyledText line : lines) box.append(new UIText(line.plainText()));
            // Its images (a bundle's contents), each a picture at its own size
            for (CgPicture image : t.images()) {
                PictureView v = new PictureView(image);
                v.addClass("gallery-tip");
                box.append(v);
            }
        }
    }

    /** An enchanted book, a worn enchanted sword, a stack of 37, and a filled bundle where items carry components. */
    private static List<CgItemStack> samples() {
        List<CgItemStack> out = new ArrayList<>();
        out.add(CgItemStack.of("minecraft:book", 1).withEnchantment(ItemsPage.sharpness(), 1));
        out.add(CgItemStack.of("minecraft:diamond_sword", 1).withDamage(900).withEnchantment(ItemsPage.sharpness(), 3));
        out.add(CgItemStack.of("minecraft:cobblestone", 37));
        if (CgItems.shape() == CgItems.Shape.COMPONENTS) {
            out.add(CgItemStack.of("minecraft:bundle", 1).with("minecraft:bundle_contents", CgNbtList.of(
                    new CgNbtCompound().put("id", "minecraft:diamond").put("count", 3),
                    new CgNbtCompound().put("id", "minecraft:apple").put("count", 5))));
        }
        return out;
    }

    /** NR3's claims on this page. */
    static void checks() {
        String page = GalleryPage.TOOLTIPS.id();
        GalleryChecks.add("tooltips.drawn", page, "Every sample's tooltip is measured and drawn by Minecraft", frame -> {
            String absent = CgPlatform.get(CgTooltips.HOST).absent();
            if (absent != null) return Result.skip(absent);
            TooltipsPage p = shown;
            if (p == null) return frame < SETTLE ? null : Result.fail("the page never showed");
            // Measured, and drawn where the window shows it: a view never painted at all is off screen
            int pending = 0, shownTips = 0;
            StringBuilder sizes = new StringBuilder();
            for (PictureView v : p.tips) {
                float w = v.picture().naturalWidth(), h = v.picture().naturalHeight();
                if (w <= 0f) pending++;
                else if (v.paintedVersion() != Long.MIN_VALUE && v.paintedVersion() <= 0) pending++;
                else if (v.paintedVersion() > 0) shownTips++;
                sizes.append(Math.round(w)).append('x').append(Math.round(h)).append(' ');
            }
            if (pending == 0 && shownTips > 0) {
                return Result.pass(p.tips.size() + " measured, " + shownTips + " drawn on screen by frame " + frame + ": "
                        + sizes.toString().trim());
            }
            return frame < SETTLE ? null : Result.fail(pending + " of " + p.tips.size() + " not measured or drawn: " + sizes);
        });
        GalleryChecks.add("tooltips.lines", page, "Every sample's tooltip reads as lines, its name first", frame -> {
            String absent = CgPlatform.get(CgTooltips.HOST).absent();
            if (absent != null) return Result.skip(absent);
            TooltipsPage p = shown;
            if (p == null) return frame < SETTLE ? null : Result.fail("the page never showed");
            int empty = 0;
            StringBuilder firsts = new StringBuilder();
            for (CgItemTooltip t : p.data) {
                List<CgStyledText> lines = t.lines();
                if (lines.isEmpty() || lines.get(0).plainText().isBlank()) empty++;
                else firsts.append('"').append(lines.get(0).plainText()).append("\" (").append(lines.size()).append(") ");
            }
            if (empty == 0) return Result.pass(firsts.toString().trim());
            return frame < SETTLE ? null : Result.fail(empty + " of " + p.data.size() + " read no lines");
        });
        GalleryChecks.add("items.overlay", page, "A worn sword's bar and a stack's count draw as its overlay", frame -> {
            String absent = CgPlatform.get(CgItemIcons.HOST).absent();
            if (absent != null) return Result.skip(absent);
            TooltipsPage p = shown;
            if (p == null) return frame < SETTLE ? null : Result.fail("the page never showed");
            // The sword (bar) and the cobblestone (count): samples 1 and 2
            boolean drawn = p.overlays.get(1).paintedVersion() > 0 && p.overlays.get(2).paintedVersion() > 0;
            if (drawn) return Result.pass("drawn by frame " + frame);
            return frame < SETTLE ? null : Result.fail("never drawn");
        });
    }
}
