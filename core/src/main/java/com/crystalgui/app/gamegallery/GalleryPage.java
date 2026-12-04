package com.crystalgui.app.gamegallery;

import java.util.List;
import java.util.Locale;

import com.crystalgui.app.gallery.GalleryRoute;

/**
 * The Gallery's pages, in the order the sidebar lists them within each {@link Group}, each with the step that builds
 * it. A page whose step has not landed is listed greyed, marked as coming: the Gallery is also the progress view.
 */
public enum GalleryPage implements GalleryRoute {
    CUSTOM("Custom pictures", "NR1", true, Group.PICTURES, "minecraft:painting",
            "Pictures a mod's own Minecraft code draws, shown in CrystalGUI: every frame, once, or failing gracefully.",
            "CgCustomPicture", "CgPictureRefresh"),
    ITEMS("Items", "NR2", true, Group.PICTURES, "minecraft:diamond",
            "Every item's icon, drawn by Minecraft into a shared atlas once, and again only while it animates.",
            "CgItemIcons", "CgItemIcon"),
    TOOLTIPS("Tooltips", "NR3", true, Group.PICTURES, "minecraft:name_tag",
            "Tooltips exactly as Minecraft and every tooltip mod draw them, or their lines as data in your own style.",
            "CgTooltipPicture", "CgItemTooltip"),
    CONTAINERS("Containers", "GS3", true, Group.PICTURES, "minecraft:hopper",
            "Items, slots and your own inventory as widgets: Minecraft draws each item, the server moves them.",
            "ItemView", "ContainerSlots"),
    FLUIDS("Fluids", "GS4", false, Group.PICTURES, "minecraft:water_bucket", "", ""),
    ENTITIES("Entities", "NR4", true, Group.WORLD, "minecraft:saddle",
            "Entities drawn by Minecraft's own renderers: you, following the pointer, and mobs made from their data.",
            "CgEntityPicture", "CgEntityPose", "CgEntityHook"),
    BLOCKS("Blocks", "NR4", true, Group.WORLD, "minecraft:crafting_table",
            "Blocks as an inventory shows them: the model, and a block entity's renderer with the state's data.",
            "CgBlockPicture", "CgBlockState"),
    WORLD("In the world", "NR5", false, Group.WORLD, "minecraft:map", "", ""),
    SCENES("Scenes", "NR8", true, Group.WORLD, "minecraft:item_frame",
            "Pocket levels in a widget: a guidebook's tower from a document, and a structure editor with real tools.",
            "SceneView", "CgPocketLevel"),
    PERFORMANCE("Performance", "NR2", true, Group.LAB, "minecraft:redstone",
            "The draw point and the icon atlas, live: what a page of pictures costs, frame by frame.",
            "CgHostPictures", "CgItemIcons.stats"),
    CHECKS("Checks", "NR1", true, Group.LAB, "minecraft:writable_book",
            "Every claim the Gallery makes, measured on this client. Run all checks proves them one after another.",
            "GalleryChecks");

    /** The sidebar's sections, in order. */
    public enum Group {
        PICTURES("Pictures"),
        WORLD("World"),
        LAB("Under the hood");

        private final String title;

        Group(String title) {
            this.title = title;
        }

        public String title() {
            return title;
        }
    }

    private final String title, step, icon, lead;
    private final boolean built;
    private final Group group;
    private final List<String> apis;

    GalleryPage(String title, String step, boolean built, Group group, String icon, String lead, String... apis) {
        this.title = title;
        this.step = step;
        this.built = built;
        this.group = group;
        this.icon = icon;
        this.lead = lead;
        this.apis = apis.length == 1 && apis[0].isEmpty() ? List.of() : List.of(apis);
    }

    @Override
    public String title() {
        return title;
    }

    /** The plan step that builds it. */
    public String step() {
        return step;
    }

    /** Whether its step has landed: a page not built is listed greyed and shows nothing. */
    @Override
    public boolean built() {
        return built;
    }

    public Group group() {
        return group;
    }

    @Override
    public String section() {
        return group.title();
    }

    /** The item Minecraft draws as its icon in the sidebar; a name every era knows. */
    @Override
    public String icon() {
        return icon;
    }

    /** One sentence on what the page shows, under its title. */
    @Override
    public String lead() {
        return lead;
    }

    /** The API the page demonstrates, named on its header. */
    @Override
    public List<String> apis() {
        return apis;
    }

    /** Its checks' page id, as {@code GalleryChecks} files them. */
    @Override
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
