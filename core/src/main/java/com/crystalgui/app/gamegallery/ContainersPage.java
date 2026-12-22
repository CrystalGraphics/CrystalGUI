package com.crystalgui.app.gamegallery;

import com.crystalgui.app.gallery.GalleryChecks;
import com.crystalgui.app.gallery.GalleryKit;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import com.crystalgraphics.job.CgHostThread;
import com.crystalgraphics.mc.container.CgContainers;
import com.crystalgraphics.mc.container.SlotKind;
import com.crystalgraphics.mc.block.CgBlockState;
import com.crystalgraphics.mc.entity.CgEntityRef;
import com.crystalgraphics.mc.fluid.CgFluidStack;
import com.crystalgraphics.mc.item.CgCreativeTabs;
import com.crystalgraphics.mc.item.CgIngredient;
import com.crystalgraphics.mc.item.CgItemStack;
import com.crystalgraphics.mc.render.item.CgItemIcon;
import com.crystalgraphics.mc.render.item.CgItemIcons;
import com.crystalgraphics.platform.CgPlatform;
import com.crystalgraphics.platform.world.CgWorldStimulus;
import com.crystalgui.app.gallery.GalleryChecks.Result;
import com.crystalgui.app.screens.InventoryScreen;
import com.crystalgui.screen.ContainerView;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.game.BlockView;
import com.crystalgui.widget.game.ContainerSlots;
import com.crystalgui.widget.game.EntityView;
import com.crystalgui.widget.game.FluidView;
import com.crystalgui.widget.game.ItemSlot;
import com.crystalgui.widget.game.ItemView;
import com.crystalgui.widget.game.PictureView;
import java.util.Locale;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.Attribute;

/**
 * The containers page: an ingredient cycling its alternatives, slots by role, and the player's own inventory through
 * {@link ContainerSlots}, live, every press going to the server as vanilla's would.
 */
final class ContainersPage extends UIElement {

    private static final int SETTLE = 300;
    /** Frames an icon stays undrawn before it counts as still. */
    private static final int STILL = 30;
    private static final String DEFAULT_TAB = "minecraft:tools_and_utilities", GLINT_TAB = "minecraft:ingredients";

    @Nullable
    private static volatile ContainersPage shown;

    final ItemView cycling = new ItemView(CgIngredient.of(CgItemStack.of("minecraft:oak_planks", 1),
            CgItemStack.of("minecraft:spruce_planks", 1), CgItemStack.of("minecraft:birch_planks", 1)));
    final ContainerSlots slots;
    /** What the cycling view has shown so far. */
    final Set<CgItemStack> cycled = new LinkedHashSet<>();
    /** The open menu as the game answered it, for the checks; null until asked and answered. */
    @Nullable
    CgContainers.Menu truth;
    boolean asked;
    /** The fluid, entity and block views: two tanks, a mob from data, a player by profile, a chest and a lit furnace. */
    final FluidView lava = new FluidView(CgFluidStack.of("minecraft:lava", 4000), 8000);
    final FluidView water = new FluidView(CgFluidStack.of("minecraft:water", 1000), 1000);
    final EntityView sheep = new EntityView(CgEntityRef.parse("sheep{Color:2b}"));
    final EntityView friend = new EntityView(CgEntityRef.profile("jeb_"));
    {
        friend.showName().set(true);
    }
    final BlockView chest = new BlockView(CgBlockState.parse("minecraft:chest[facing=south]"));
    final BlockView furnace = new BlockView(CgBlockState.parse("minecraft:furnace[facing=south,lit=true]"));
    /** A creative tab's every item: the grid, the tab shown and how many items the game listed for it (-1 until answered). */
    final UIElement tabGrid = GalleryKit.element("gallery-grid");
    private final UIElement tabBar = GalleryKit.element("gallery-toolbar");
    @Nullable
    String tabShown;
    int tabListed = -1;
    /**
     * The animation check: the icon's version while still and since when, the frame its watch began, whether the time
     * was asked for and set, and whether the clock turned.
     */
    private long watchedVersion = -1, stillSince, watchFrom;
    private boolean timeAsked, noonAsked, clockTurned;
    private long askedAt;
    @Nullable
    private CgItemIcon watched;
    @Nullable
    private volatile Boolean timeSet;

    ContainersPage() {
        addClass("gallery-page");
        slots = ContainerSlots.of(ContainerView.of(this));

        UIElement views = GalleryKit.card("Items",
                "An ingredient's alternatives in turn, every view in step; a chance and an amount past a stack");
        ItemView chance = new ItemView(CgItemStack.of("minecraft:diamond", 1));
        chance.chance().set(0.25f);
        ItemView amount = new ItemView(CgItemStack.of("minecraft:redstone", 1));
        amount.amount().set(12_500L);
        UIElement tiles = GalleryKit.element("gallery-tiles");
        tiles.append(GalleryKit.tile(mc(cycling), "Cycling", "#planks, one a second"),
                GalleryKit.tile(mc(chance), "Chance", "25%"), GalleryKit.tile(mc(amount), "Amount", "12.5k"));
        views.append(tiles);

        UIElement roles = GalleryKit.card("Slots", "Vanilla's bevel, in Minecraft's units; what a slot is for is the mod's class to style");
        UIElement roleTiles = GalleryKit.element("gallery-tiles");
        ItemSlot fuel = new ItemSlot(CgItemStack.of("minecraft:coal", 3));
        fuel.addClass("fuel");
        roleTiles.append(GalleryKit.tile(mc(new ItemSlot()), "Empty"),
                GalleryKit.tile(mc(new ItemSlot(CgItemStack.of("minecraft:iron_ingot", 3))), "Holding"),
                GalleryKit.tile(mc(fuel), ".fuel", "a mod's own class"));
        roles.append(roleTiles);

        UIElement inventory = GalleryKit.card("Your inventory",
                "Live, through ContainerSlots: what the game holds, and every press sent as vanilla's click");
        Button open = new Button("Open the inventory screen");
        open.addClass("gallery-segment");
        open.attachListener(() -> InventoryScreen.show());
        UIElement panel = mc(slots.playerInventory());
        slots.panel(panel);
        inventory.append(GalleryKit.row("gallery-toolbar", open), panel);

        UIElement things = GalleryKit.card("Fluids, entities and blocks",
                "Tanks animated as the game's, a mob from /summon data, a player by profile, blocks from /setblock text");
        UIElement thingTiles = GalleryKit.element("gallery-tiles");
        thingTiles.append(GalleryKit.tile(mc(lava), "Lava", "4,000 / 8,000 mB"),
                GalleryKit.tile(mc(water), "Water", "full, from the left"),
                GalleryKit.tile(mc(sheep), "Sheep", "sheep{Color:2b}"),
                GalleryKit.tile(mc(friend), "A profile", "profile jeb_"),
                GalleryKit.tile(mc(chest), "Chest", "chest[facing=south]"),
                GalleryKit.tile(mc(furnace), "Furnace", "furnace[lit=true]"));
        things.append(thingTiles);

        UIElement tab = GalleryKit.card("A creative tab",
                "Every item a tab of the game's creative screen lists, as ItemViews: glints and clocks animate");
        tab.append(tabBar, mc(tabGrid));

        append(GalleryKit.header(GalleryPage.CONTAINERS), views, roles, inventory, things, tab, slots.carried());
        onConnected(() -> {
            shown = this;
            if (tabShown == null) CgHostThread.CLIENT.call(CgCreativeTabs::tabs).then(this::listTabs);
            if (document() != null) document().scheduler().every(this, dt -> {
                CgItemStack now = cycling.shown();
                if (!now.isEmpty()) cycled.add(now);
            });
        });
    }

    // One button a tab; tools first, where the clocks and compasses are
    private void listTabs(List<String> tabs) {
        tabBar.removeAll();
        for (String id : tabs) {
            Button b = new Button(id.substring(id.indexOf(':') + 1).replace('_', ' '));
            b.addClass("gallery-segment");
            b.attachListener(() -> showTab(id));
            b.setId(tabButtonId(id));
            tabBar.append(b);
        }
        if (!tabs.isEmpty()) showTab(tabs.contains(DEFAULT_TAB) ? DEFAULT_TAB : tabs.get(0));
    }

    private void showTab(String id) {
        tabShown = id;
        tabListed = -1;
        CgHostThread.CLIENT.call(() -> CgCreativeTabs.items(id)).then(items -> {
            if (!id.equals(tabShown)) return;
            tabGrid.removeAll();
            for (CgItemStack stack : items) tabGrid.append(new ItemView(stack));
            tabListed = items.size();
            for (UIElement b : tabBar.children()) b.setState("on", tabButtonId(id).equals(b.getId()));
        });
    }

    /**
     * The tools tab's clock follows the world's time, and the ingredients tab's enchanted book's glint moves, as vanilla's
     * do: the clock's icon still, the time set to midnight (noon if that does not move it), the icon drawn again; then the book's icon drawn again frame
     * after frame. Null while watching.
     */
    @Nullable
    private Result animates(long frame) {
        boolean glint = GLINT_TAB.equals(tabShown);
        String item = glint ? "minecraft:enchanted_book" : "minecraft:clock";
        ItemView view = null;
        for (UIElement e : tabGrid.children()) {
            if (e instanceof ItemView v && item.equals(v.shown().item())) view = v;
        }
        if (view == null) {
            if (frame - watchFrom < SETTLE) return null;
            return clockTurned ? Result.pass("the clock turned; this version lists no " + item + " in " + tabShown)
                    : Result.skip("no " + item + " in " + tabShown);
        }
        // On screen, as a player scrolls to it: an icon off the page is asked for no frame, and let go
        if (watched == null || !watched.stack().equals(view.shown())) {
            if (view.box() != null) view.box().scrollIntoView();
            watched = CgItemIcons.of(view.shown());
        }
        long version = watched.version();
        if (glint) {
            // A glint is drawn again every frame: two redraws after the book is first seen, and the view painted again at
            // one, which only the page's window walking its kept layer again does
            if (watchedVersion < 0) watchedVersion = version;
            else if (version >= watchedVersion + 2 && view.paintedVersion() > watchedVersion) {
                return Result.pass("the clock turned with the time, the book's glint moved and its window painted it again");
            }
            return frame - watchFrom < SETTLE ? null : Result.fail("the book's glint was not drawn again in " + SETTLE + " frames");
        }
        if (version != watchedVersion && !timeAsked) {
            // Not still yet: a first draw settling is not a clock turning
            watchedVersion = version;
            stillSince = frame;
            return frame - watchFrom < SETTLE ? null : Result.fail("the clock never stopped drawing again");
        }
        if (!timeAsked) {
            if (frame - stillSince < STILL) return null;
            timeAsked = true;
            askedAt = frame;
            CgHostThread.CLIENT.call(() -> CgPlatform.get(CgWorldStimulus.SERVICE).time(18000L))
                    .then(set -> timeSet = set);
            return null;
        }
        if (version > watchedVersion) {
            clockTurned = true;
            timeAsked = false;
            watchedVersion = -1;
            watched = null;
            watchFrom = frame;
            showTab(GLINT_TAB);
            return null;
        }
        if (Boolean.FALSE.equals(timeSet)) return Result.skip("no single-player server to set the time on");
        // A world saved at midnight shows the same face at midnight: noon is half a turn from it
        if (!noonAsked && frame - askedAt >= SETTLE) {
            noonAsked = true;
            CgHostThread.CLIENT.call(() -> CgPlatform.get(CgWorldStimulus.SERVICE).time(6000L)).then(set -> timeSet = set);
        }
        if (frame - askedAt < 2 * SETTLE) return null;
        // Tells a time never set, an icon let go (another handle now) and a look that ignored the time apart
        return Result.fail("the clock did not turn when the time was set to midnight and noon (set " + timeSet + ", version "
                + version + " since " + watchedVersion + ", the view's icon still the one watched "
                + (CgItemIcons.of(view.shown()) == watched) + ")");
    }

    private static String tabButtonId(String tab) {
        return "tab-" + tab.replace(':', '-');
    }

    // Shown at Minecraft's size, three screen pixels a unit
    private static UIElement mc(UIElement content) {
        UIElement scaled = GalleryKit.element("gallery-minecraft-size");
        scaled.append(content);
        return scaled;
    }

    /** What the containers page claims. */
    static void checks() {
        String page = GalleryPage.CONTAINERS.id();
        GalleryChecks.add("containers.cycle", page, "An ingredient shows its alternatives in turn", frame -> {
            String absent = CgPlatform.get(CgItemIcons.HOST).absent();
            if (absent != null) return Result.skip(absent);
            ContainersPage p = shown;
            if (p == null) return frame < SETTLE ? null : Result.fail("the page never showed");
            if (p.cycled.size() >= 2) return Result.pass(p.cycled.size() + " alternatives shown by frame " + frame);
            return frame < SETTLE ? null : Result.fail("only " + p.cycled + " shown");
        });
        GalleryChecks.add("containers.views", page, "Tanks, entities and blocks draw as the game's", frame -> {
            ContainersPage p = shown;
            if (p == null) return frame < SETTLE ? null : Result.fail("the page never showed");
            StringBuilder missing = new StringBuilder();
            UIElement first = null;
            for (PictureView v : new PictureView[] {p.sheep, p.friend, p.chest, p.furnace}) {
                if (v.paintedVersion() != Long.MIN_VALUE) continue;
                missing.append(v.tagName()).append(' ');
                if (first == null) first = v;
            }
            for (FluidView t : new FluidView[] {p.lava, p.water}) {
                if (t.drawn()) continue;
                missing.append("fluidview ");
                if (first == null) first = t;
            }
            // Below the page's fold nothing paints: on screen, as a player scrolls to it
            if (first != null && first.box() != null) first.box().scrollIntoView();
            // The profile's nametag, as the game names it
            String tag = p.friend.nameTag();
            if (missing.length() == 0 && "jeb_".equals(tag)) return Result.pass("6 drawn and jeb_'s nametag by frame " + frame);
            if (missing.length() == 0) missing.append("nametag (").append(tag).append(')');
            return frame < SETTLE ? null : Result.fail("not drawn: " + missing.toString().trim());
        });
        GalleryChecks.add("containers.nametag", page, "A nametag sits over the head, inside its view, as the game's", frame -> {
            ContainersPage p = shown;
            if (p == null) return frame < SETTLE ? null : Result.fail("the page never showed");
            Box view = p.friend.box();
            UIElement part = null;
            if (p.friend.shadowRoot() != null) {
                for (UIElement c : p.friend.shadowRoot().children()) {
                    if (EntityView.NAME_PART.equals(c.get(Attribute.PART))) part = c;
                }
            }
            Box tag = part == null ? null : part.box();
            float[] at = new float[2];
            if (view == null || tag == null || p.friend.nameTag() == null || !p.friend.entityPicture().nameTag(view.height(), at)) {
                return frame < SETTLE ? null : Result.fail("the nametag never showed");
            }
            // The head's top: the tag's text is half a block over it, its glyphs a fifth of a block
            float head = at[0] + 2.5f * at[1], top = tag.y(), bottom = tag.y() + tag.height();
            if (top >= -0.5f && bottom <= head + 0.5f) {
                return Result.pass(String.format(Locale.ROOT, "%.0f to %.0f over a head at %.0f, in a %.0f view",
                        top, bottom, head, view.height()));
            }
            return frame < SETTLE ? null : Result.fail(String.format(Locale.ROOT,
                    "the tag runs %.0f to %.0f, the head starts at %.0f", top, bottom, head));
        });
        GalleryChecks.add("containers.creative-tab", page, "A creative tab's every item shows in a grid", frame -> {
            ContainersPage p = shown;
            if (p == null) return frame < SETTLE ? null : Result.fail("the page never showed");
            if (p.tabShown == null) return frame < SETTLE ? null : Result.skip("the game lists no creative tabs here");
            if (p.tabListed < 0) return frame < SETTLE ? null : Result.fail("the tab's items never came");
            int views = 0, blank = 0;
            for (UIElement e : p.tabGrid.children()) {
                if (!(e instanceof ItemView v)) continue;
                views++;
                if (v.shown().isEmpty()) blank++;
            }
            if (p.tabListed > 0 && views == p.tabListed && blank == 0) {
                return Result.pass(views + " items of " + p.tabShown + " by frame " + frame);
            }
            return frame < SETTLE ? null : Result.fail(views + " views of " + p.tabListed + " listed, " + blank + " blank");
        });
        GalleryChecks.add("containers.tab-animates", page, "A tab's clock turns and its glint moves", frame -> {
            ContainersPage p = shown;
            // A tab loading counts from when it was asked for: the glint's tab follows the clock's turn
            if (p == null || p.tabListed < 0) return frame - (p == null ? 0 : p.watchFrom) < SETTLE ? null : Result.fail("no tab shown");
            return p.animates(frame);
        });
        GalleryChecks.add("containers.slots", page, "Every inventory slot shows what the game holds there", frame -> {
            ContainersPage p = shown;
            if (p == null) return frame < SETTLE ? null : Result.fail("the page never showed");
            if (!p.asked) {
                p.asked = true;
                CgHostThread.CLIENT.call(CgContainers::menu).then(menu -> p.truth = menu);
            }
            CgContainers.Menu menu = p.truth;
            if (menu == null) return frame < SETTLE ? null : Result.skip("no player, so no menu");
            int compared = 0, held = 0;
            StringBuilder wrong = new StringBuilder();
            for (CgContainers.Slot s : menu.slots()) {
                if (s.kind() != SlotKind.INVENTORY && s.kind() != SlotKind.HOTBAR) continue;
                compared++;
                if (!s.stack().isEmpty()) held++;
                CgItemStack showing = p.slots.slot(s.index()).shown();
                if (!showing.equals(s.stack())) wrong.append(s.index()).append(": ").append(showing).append(" for ")
                        .append(s.stack()).append("; ");
            }
            if (compared > 0 && wrong.length() == 0) {
                return Result.pass(compared + " slots match the game, " + held + " holding items");
            }
            if (frame < SETTLE) {
                // The inventory may have moved between the answer and the view: ask again, now and then
                if (frame % 30 == 0) p.asked = false;
                return null;
            }
            return Result.fail(compared == 0 ? "the menu has no inventory slots" : wrong.toString());
        });
    }
}
