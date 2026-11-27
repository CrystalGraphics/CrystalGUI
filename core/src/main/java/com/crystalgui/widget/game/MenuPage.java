package com.crystalgui.widget.game;

import javax.annotation.Nullable;

import com.crystalgraphics.mc.container.CgContainers;
import com.crystalgraphics.mc.container.Action;
import com.crystalgui.screen.ContainerView;
import com.crystalgui.style.property.visual.transform.Transform;
import com.crystalgui.template.UiTemplate;
import com.crystalgui.template.UiTemplates;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;

/**
 * A container application's page laid out by a {@code .cgui} document, built in the UI Builder: each {@code itemslot}
 * that names a slot ({@code "slot": 0}, or {@code "bind": "input:0"}) shows that slot of the application's menu and plays
 * it as vanilla's does. The document's root is the panel, snapped to whole GUI units as vanilla places its image.
 *
 * <pre>{@code
 * ApplicationKind.define("mymod:furnace").menu("minecraft:furnace").presents(Presentation.SCREEN)
 *         .screen(s -> s.gameScale()).content(app -> MenuPage.of("mymod:screens/furnace")).build();
 *
 * UIElement card = MenuPage.preview("mymod:screens/furnace", "minecraft:furnace");   // over sample stacks, acting on nothing
 * }</pre>
 *
 * <ul>
 *   <li>A slot index is the menu's: a furnace's 0, 1 and 2, then the player's 27 and 9.</li>
 *   <li>For a vanilla menu, {@code menu-button-N} sends the menu's button N and a label {@code menu-data-NAME} shows its
 *       value: vanilla's int data stays inside the game's menu. A mod's container has neither: its page reads its
 *       application's state and sends its commands.</li>
 * </ul>
 */
public final class MenuPage {

    /** Its root: the panel centred, as {@code AbstractContainerScreen} centres its image. */
    public static final String CONTAINER_SCREEN_CLASS = "__container-screen__";
    /** Its panel: a kept layer, composited and not walked on a frame nothing in it changed. */
    public static final String CONTAINER_PANEL_CLASS = "__container-panel__";
    /** A vanilla menu's button and data ids. */
    public static final String MENU_BUTTON = "menu-button-", MENU_DATA = "menu-data-";

    private MenuPage() {
    }

    /** The page {@code documentAsset}, over its application's menu. */
    public static UIElement of(String documentAsset) {
        UIElement root = new UIElement();
        root.addClass(CONTAINER_SCREEN_CLASS);
        UiTemplate template = UiTemplates.load(documentAsset);
        UIElement panel = template.inflateInto(root);
        panel.addClass(CONTAINER_PANEL_CLASS);
        boolean[] wired = {false};
        root.onConnected(() -> {
            UIDocument document = root.document();
            if (document == null || wired[0]) return;
            ContainerSlots slots = ContainerSlots.scoped(panel);
            if (slots == null) return;
            wired[0] = true;
            template.installSheets(document);
            // Where vanilla puts its image: whole GUI units ((width - imageWidth) / 2, truncated), where centring leaves a
            // half unit on an odd width, one device pixel off at scale 2
            document.animation().afterLayout(panel, delta -> {
                snapToUnits(panel.box());
                return true;
            });
            slots.panel(panel).bind(panel);
            document.append(slots.carried());
            wire(panel, slots.view());
        });
        return root;
    }

    /** The page over {@code menuType}'s sample stacks ({@link ContainerView#preview}): a Library card's. On the document. */
    public static UIElement preview(String documentAsset, String menuType) {
        UiTemplate template = UiTemplates.load(documentAsset);
        UIElement holder = new UIElement();
        UIElement panel = template.inflateInto(holder);
        ContainerSlots.of(ContainerView.preview(menuType)).panel(panel).bind(panel);
        holder.onConnected(() -> {
            UIDocument shown = holder.document();
            if (shown != null) template.installSheets(shown);
        });
        return holder;
    }

    private static void snapToUnits(@Nullable Box box) {
        if (box == null) return;
        float dx = box.x() - (float) Math.floor(box.x()), dy = box.y() - (float) Math.floor(box.y());
        box.setTransform(dx == 0f && dy == 0f ? null : Transform.translate(-dx, -dy));
    }

    // A vanilla menu's buttons and data by id: menu-button-N sends the menu's button N, menu-data-NAME shows its value
    private static void wire(UIElement panel, ContainerView view) {
        for (UIElement e : panel.querySelectorAll("*")) {
            String id = e.getId();
            if (id == null) continue;
            if (id.startsWith(MENU_BUTTON)) {
                Action button = new Action.Button(Integer.parseInt(id.substring(MENU_BUTTON.length())));
                if (e instanceof Button b) b.attachListener(() -> view.act(button));
                else e.onMouseDown.subscribe((el, ev) -> view.act(button), false, true);
            } else if (id.startsWith(MENU_DATA) && e instanceof LabelView label) {
                String name = id.substring(MENU_DATA.length());
                view.onUpdate.connect(update -> {
                    CgContainers.Menu menu = update.menu();
                    if (menu != null && menu.state().has(name)) label.text().set(String.valueOf(menu.state().getInt(name)));
                });
            }
        }
    }
}
