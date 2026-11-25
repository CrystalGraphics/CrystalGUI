package com.crystalgui.widget.game;

import java.util.Objects;

import javax.annotation.Nullable;

import com.crystalgraphics.mc.container.Action;
import com.crystalgraphics.mc.container.CgContainers;
import com.crystalgraphics.platform.service.CgScreens;
import com.crystalgui.container.ContainerType;
import com.crystalgui.screen.CgUiScreen;
import com.crystalgui.screen.ContainerView;
import com.crystalgui.screen.ScreenContext;
import com.crystalgui.screen.ScreenKind;
import com.crystalgui.style.property.visual.transform.Transform;
import com.crystalgui.template.UiTemplate;
import com.crystalgui.template.UiTemplates;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;

/**
 * A container screen whose layout is a {@code .cgui} document, built in the UI Builder: each {@code itemslot} that names
 * a slot ({@code "slot": 0}) shows that slot of the open menu and plays it as vanilla's does, through one
 * {@link ContainerSlots}. Its sheet is the document's own, in vanilla's units.
 *
 * <pre>{@code
 * ContainerScreenKind furnace = ContainerScreenKind.of("mymod:furnace", "minecraft:furnace", "mymod:screens/furnace")
 *         .replaceGameScreen();                          // every furnace the server opens shows this instead
 *
 * UIElement card = furnace.preview();                    // the same document over sample stacks, acting on nothing
 * }</pre>
 *
 * <ul>
 *   <li>A slot index is the menu's: a furnace's 0, 1 and 2, then the player's 27 and 9.</li>
 *   <li>The document's root is the panel: a press inside it between slots is nothing, one outside drops what the
 *       pointer carries.</li>
 * </ul>
 */
public final class ContainerScreenKind {

    /** Its screen's root: the panel centred, as {@code AbstractContainerScreen} centres its image. */
    public static final String CONTAINER_SCREEN_CLASS = "__container-screen__";
    /** Its panel: a kept layer, composited and not walked on a frame nothing in it changed. */
    public static final String CONTAINER_PANEL_CLASS = "__container-panel__";
    /** Its networked window's place where the document names none: beside the panel, out of its flow. */
    public static final String CONTAINER_WINDOW_CLASS = "__container-window__";

    /**
     * A document's element ids the screen wires: {@code menu-button-N} sends the menu's button N
     * ({@code clickMenuButton}) when pressed; a label {@code menu-data-NAME} shows the menu's data slot NAME;
     * {@code menu-window} holds the container's networked window ({@code ServerContainer.window}), beside the panel
     * where the document has none.
     */
    public static final String MENU_BUTTON = "menu-button-", MENU_DATA = "menu-data-", MENU_WINDOW = "menu-window";

    private final ScreenKind kind;
    private final String menuType;
    private final String document;

    private ContainerScreenKind(String id, String menuType, String document) {
        this.menuType = Objects.requireNonNull(menuType, "menuType");
        this.document = Objects.requireNonNull(document, "document");
        this.kind = ScreenKind.of(id, this::build).gameScale();
    }

    /** The screen {@code id} for menus of {@code menuType}, laid out by the document {@code documentAsset}. */
    public static ContainerScreenKind of(String id, String menuType, String documentAsset) {
        return new ContainerScreenKind(id, menuType, documentAsset);
    }

    /** The screen of a mod's container type, laid out by its {@link ContainerType#screen} document. */
    public static ContainerScreenKind of(ContainerType type) {
        String document = type.screen();
        if (document == null) throw new IllegalArgumentException(type.id() + " names no screen document");
        return new ContainerScreenKind(type.id(), type.id(), document);
    }

    /**
     * Shows this screen instead of the game's whenever the server opens a menu of {@link #menuType}: the host opens its
     * own container screen over the menu, its slots where ours are, and this document draws it. Once, at startup.
     */
    public ContainerScreenKind replaceGameScreen() {
        CgScreens.replaceMenu(menuType, type -> CgUiScreen.ownerFor(kind));
        return this;
    }

    /** The game's own screen again for {@link #menuType}, undoing {@link #replaceGameScreen}. */
    public ContainerScreenKind restoreGameScreen() {
        CgScreens.replaceMenu(menuType, null);
        return this;
    }

    /** What shows it: {@code CgUiScreen.show(kind())}. */
    public ScreenKind kind() {
        return kind;
    }

    /** The menu type it is for, {@code minecraft:furnace}. */
    public String menuType() {
        return menuType;
    }

    /** Its document's asset id. */
    public String document() {
        return document;
    }

    /** The document over {@code menuType}'s sample stacks ({@link ContainerView#preview}): a Library card's. On the document. */
    public UIElement preview() {
        UiTemplate template = UiTemplates.load(document);
        UIElement holder = new UIElement();
        UIElement panel = template.inflateInto(holder);
        ContainerSlots.of(ContainerView.preview(menuType)).panel(panel).bind(panel);
        holder.onConnected(() -> {
            UIDocument shown = holder.document();
            if (shown != null) template.installSheets(shown);
        });
        return holder;
    }

    // On the screen's document: the document as the screen, its slots the open menu's
    private void build(ScreenContext screen) {
        screen.root().addClass(CONTAINER_SCREEN_CLASS);
        UiTemplate template = UiTemplates.load(document);
        template.installSheets(screen.document());
        UIElement panel = template.inflateInto(screen.root());
        panel.addClass(CONTAINER_PANEL_CLASS);
        // Where vanilla puts its image: whole GUI units ((width - imageWidth) / 2, truncated), where centring leaves a
        // half unit on an odd width, one device pixel off at scale 2
        screen.document().animation().afterLayout(panel, delta -> {
            snapToUnits(panel.box());
            return true;
        });
        ContainerView view = ContainerView.of(screen);
        ContainerSlots slots = ContainerSlots.of(view).panel(panel).bind(panel);
        screen.document().append(slots.carried());
        screen.containerPanel(slots);
        wire(panel, view);
        UIElement part = panel.querySelector("#" + MENU_WINDOW);
        if (part == null) {
            part = new UIElement();
            part.addClass(CONTAINER_WINDOW_CLASS);
            panel.append(part);
        }
        view.windowIn(part);
    }

    private static void snapToUnits(@Nullable Box box) {
        if (box == null) return;
        float dx = box.x() - (float) Math.floor(box.x()), dy = box.y() - (float) Math.floor(box.y());
        box.setTransform(dx == 0f && dy == 0f ? null : Transform.translate(-dx, -dy));
    }

    // A document's menu buttons and data by id: menu-button-N sends the menu's button N, menu-data-NAME shows its value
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
