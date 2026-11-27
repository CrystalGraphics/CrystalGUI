package com.crystalgui.example.furnace;

import java.util.UUID;

import com.crystalgraphics.mc.container.CgItemStorage;
import com.crystalgui.application.AppContext;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.session.AppSession;
import com.crystalgui.container.ContainerType;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.game.ItemSlot;

/**
 * The furnace with real item slots: the game's menu, where recipe viewers and sorting mods look, bound by name on any
 * page. Listed by a mod's plug-in like any application: the listing loads this class at start, on both sides, before
 * the game's registries close, which is when a menu type must exist.
 *
 * <pre>{@code
 * add.application(FurnaceSlots.KIND);                              // the mod's CrystalGuiPlugin
 * FurnaceSlots.open(player, furnace, fuel, input, output);         // server
 * }</pre>
 */
public final class FurnaceSlots {

    // docs:begin slots
    public static final ContainerType TYPE = ContainerType.define("cguiexample:furnace")
            .group("fuel", 1).group("input", 1)
            .group("output", 1).accepts(ContainerType.NOTHING)            // the furnace fills it; a player only takes
            .playerInventory()
            .build();
    public static final ApplicationKind KIND = ApplicationKind.define("cguiexample:furnace_slots").title("Furnace")
            .state(FurnaceApp.STATE).container(TYPE).content(FurnaceSlots::page).build();

    private static UIElement page(AppContext app) {
        UIElement page = new UIElement();
        page.append(new ItemSlot().bind("fuel:0"), new ItemSlot().bind("input:0"), new ItemSlot().bind("output:0"));
        return page;
    }

    /** Server: the menu opens with the application, over the furnace's own storages. */
    public static AppSession open(UUID player, Furnace furnace, CgItemStorage fuel, CgItemStorage input, CgItemStorage output) {
        return KIND.open(player).on(FurnaceApp.STATE, furnace)
                .container(c -> c.storage("fuel", fuel).storage("input", input).storage("output", output)).show();
    }
    // docs:end slots

    private FurnaceSlots() {
    }
}
