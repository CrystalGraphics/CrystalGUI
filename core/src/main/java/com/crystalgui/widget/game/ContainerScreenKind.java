package com.crystalgui.widget.game;

import java.util.Objects;

import com.crystalgraphics.platform.service.CgScreens;
import com.crystalgui.screen.CgUiScreen;
import com.crystalgui.screen.ContainerView;
import com.crystalgui.screen.ScreenContext;
import com.crystalgui.screen.ScreenKind;
import com.crystalgui.template.UiTemplate;
import com.crystalgui.template.UiTemplates;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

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
        ContainerSlots slots = ContainerSlots.of(ContainerView.of(screen)).panel(panel).bind(panel);
        screen.document().append(slots.carried());
        screen.containerPanel(panel, slots::hovered);
    }
}
