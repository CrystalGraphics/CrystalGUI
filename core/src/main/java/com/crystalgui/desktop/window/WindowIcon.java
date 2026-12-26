package com.crystalgui.desktop.window;

import com.crystalgui.desktop.DesktopKinds;

import com.crystalgraphics.svg.SvgPicture;
import com.crystalgraphics.mc.item.CgItemStack;
import com.crystalgraphics.mc.render.item.CgItemIcons;
import com.crystalgraphics.platform.CgPlatform;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.render.image.CgUiImage;
import com.crystalgui.render.texture.asset.FileIconTheme;
import com.crystalgui.style.StyleGroup;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.ShadowRoot;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.game.PictureView;
import com.crystalgui.widget.text.UIText;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * <b>A window's icon as a TILE</b> — the one drawing of it the taskbar entry, the hover preview and the
 * switcher tile all share.
 *
 * <h3>Why a tile and not the glyph</h3>
 *
 * <p>Every OS taskbar is carried by its icons, and every one of them can be because each application
 * ships a filled, branded, coloured mark drawn for exactly that size. What this engine has is a handful
 * of <em>chrome marks</em> — stroked outlines in {@code currentColor}, drawn for a button face.
 * Put those in a strip as they are and three windows read as three copies of {@code <>}: an outline is
 * a mark <em>on</em> something, never a thing in its own right. So the slot gives it the something —
 * a filled rounded square with the glyph knocked out in the on-accent colour — which is how VS Code's,
 * IntelliJ's and every Fluent app icon reads at taskbar size, and it is the shape a real per-app icon
 * drops into later without the layout moving.</p>
 *
 * <h3>A branded icon IS the tile</h3>
 *
 * <p>That later is now: {@code crystalgui:apps/crystal-editor} ships as the filled, coloured rounded square itself. Put
 * a palette tile under it and there is a square behind a square; knock it out in the glyph colour and a
 * palette it was drawn with is tinted away. So artwork wears {@link #BRANDED_STATE} instead of a tile
 * class and paints into the slot's whole box. <b>Which of the two an icon is comes off the FILE</b>
 * ({@link SvgPicture#usesCurrentColor}): a chrome mark is {@code currentColor} so the cascade can colour
 * it, a brand mark names every colour it uses. Nothing has to declare it beside the name, and a pack that
 * drops in its own artwork gets the right treatment without knowing this class exists.</p>
 *
 * <h3>Same icon, same colour</h3>
 *
 * <p>The tile's hue is chosen from the icon <em>name</em>, so every window declaring {@code code} shares
 * one tile and every {@code package} another. That is Windows' "these are the same application"
 * semantics without its grouping — and it is deliberately not keyed on the title, which for a torn-out
 * editor window changes with every tab. The palette lives in the sheet as {@code tile-N} classes;
 * Java picks an index and names no colour, per the no-colours-in-widgets rule.</p>
 *
 * <h3>An item is drawn by Minecraft</h3>
 *
 * <p>A kind's item ({@link ApplicationKind#itemIcon}) fills the slot with no tile, in a {@link PictureView}: it repaints
 * once Minecraft has drawn it, where an overlay would not.</p>
 *
 * <h3>No icon → a monogram</h3>
 *
 * <p>A window that declares nothing gets its title's first letter on a palette tile keyed on the title, so
 * two such applications differ by colour as well as letter, which is what every
 * modern shell does for a missing icon (Android, Teams, GNOME's app grid). A blank slot reads as a
 * window somebody forgot to finish; a letter reads as a window.</p>
 *
 * <p><b>Built entirely in the constructor</b> — the monogram exists from the start and is shown or
 * hidden — because adding a child later inserts a Taffy node into a parent that may be mid-registration,
 * the crash {@code UIElement.taffyChildIndex} is named after.</p>
 */
public class WindowIcon extends UIElement {

    public static final Name NAME = DesktopKinds.WINDOW_ICON;

    /**
     * On the element. Sizes come from the context class beside it ({@code window-title-icon},
     * {@code window-preview-icon}).
     *
     * <p>A CLASS, not the tag and not a part: the sizing rules are written against the CONTEXT the icon
     * sits in rather than against the icon, so a caller styling a slot needs a name it can put on the
     * slot's own child. That is also why it stays after the port — the tag would work for the widget
     * and not for the plain box a caller borrows the vocabulary with.</p>
     */
    public static final String ICON_CLASS = "window-icon";
    /** The letter drawn when there is no icon. {@code .window-icon::part(monogram)} in a sheet. */
    public static final String MONOGRAM_PART = "monogram";
    /** The tile a monogram sits on when there is no title to key a hue on. */
    public static final String MONO_TILE_CLASS = "tile-mono";
    /** {@code tile-1} … {@code tile-N}: the palette, one class per hue. */
    public static final String TILE_CLASS_PREFIX = "tile-";
    /** The item, where the icon is one. {@code .window-icon::part(item)} in a sheet. */
    public static final String ITEM_PART = "item";
    /** On the icon while it shows a letter rather than a glyph, so a sheet can dress a letter's tile alone. */
    public static final String MONOGRAM_STATE = "monogram";
    /** Worn INSTEAD of a tile class by artwork that carries its own palette and is therefore its own tile. */
    public static final String BRANDED_STATE = "branded";
    /** How many hues the sheet defines. Kept small so two windows rarely share one by accident of hashing. */
    public static final int PALETTE_SIZE = 6;

    private final ShadowRoot shadow;
    private final UIText monogram = new UIText("");
    private final PictureView item = new PictureView();
    private boolean showingMonogram;
    @Nullable
    private String tileClass;

    @Override
    public Name webDefaultsFor() {
        return NAME;
    }

    public WindowIcon() {
        super(NAME);
        addClass(ICON_CLASS);
        // UNHITTABLE, like every composite part: a hittable icon would swallow the press meant for the
        // entry, the preview or the tile it sits in.
        setHitTest(false);
        this.shadow = attachShadow();
        monogram.set(Attribute.PART, MONOGRAM_PART);
        monogram.setHitTest(false);
        monogram.setDisplayed(false);
        shadow.append(monogram);
        item.set(Attribute.PART, ITEM_PART);
        item.setHitTest(false);
        item.setDisplayed(false);
        shadow.append(item);
        setTile(MONO_TILE_CLASS);
    }

    /**
     * Shows {@code iconName}'s glyph on its tile, or {@code title}'s initial on the neutral one.
     *
     * <p>Through {@link CgUiImage#findIcon}, never {@code of(path)} — that is what binds the light/dark
     * variant at draw time, and the one time a caller reached past it every {@code icon()} in every
     * stylesheet drew the light file forever.</p>
     */
    public WindowIcon show(@Nullable String iconName, @Nullable String title) {
        CgItemStack stack = drawnItem(iconName);
        item.picture(stack == null ? null : CgItemIcons.of(stack));
        item.setDisplayed(stack != null);
        if (stack != null) {
            StyleGroup.defaultPipeline(getStyle().getGeneralGroup(), g -> g.overlay(CgUiImage.NONE));
            if (showingMonogram) monogram.setDisplayed(false);
            showingMonogram = false;
            setState(MONOGRAM_STATE, false);
            setState(BRANDED_STATE, false);
            setTile(null);
            return this;
        }
        CgUiImage.Icon glyph = findGlyph(iconName);
        if (glyph != null) {
            StyleGroup.defaultPipeline(getStyle().getGeneralGroup(), g -> g.overlay(glyph));
            if (showingMonogram) monogram.setDisplayed(false);
            showingMonogram = false;
            setState(MONOGRAM_STATE, false);
            SvgPicture document = SvgPicture.of(glyph.path(FileIconTheme.Variant.in(getStyle().environment().theme())));
            if (document != null && !document.usesCurrentColor()) {
                // ARTWORK IS ITS OWN TILE -- see the class comment. No palette class, so nothing paints
                // behind it, and the branded class lets the sheet drop the inset a knocked-out glyph needs.
                setTile(null);
                setState(BRANDED_STATE, true);
            } else {
                setState(BRANDED_STATE, false);
                setTile(TILE_CLASS_PREFIX + paletteIndexOf(iconName));
            }
        } else {
            // THE OLD GLYPH MUST GO. An overlay is a cascade candidate at DEFAULT origin and outlives the
            // icon it was set for, so a window that loses its icon would keep drawing it under the letter.
            StyleGroup.defaultPipeline(getStyle().getGeneralGroup(), g -> g.overlay(CgUiImage.NONE));
            monogram.setText(initialOf(title));
            if (!showingMonogram) monogram.setDisplayed(true);
            showingMonogram = true;
            setState(BRANDED_STATE, false);
            setState(MONOGRAM_STATE, true);
            // A hue per title, so two applications without icons are told apart by colour, not only by letter
            setTile(title == null || title.isBlank() ? MONO_TILE_CLASS
                    : TILE_CLASS_PREFIX + paletteIndexOf(title));
        }
        return this;
    }

    /** Whether {@code iconName} is an icon this can draw: an SVG that loads, or an item where Minecraft draws them. */
    public static boolean draws(@Nullable String iconName) {
        return drawnItem(iconName) != null || findGlyph(iconName) != null;
    }

    @Nullable
    private static CgItemStack drawnItem(@Nullable String iconName) {
        CgItemStack stack = ApplicationKind.itemIcon(iconName);
        return stack == null || stack.isEmpty() || CgPlatform.get(CgItemIcons.HOST).absent() != null ? null : stack;
    }

    // An item's name is no file's
    @Nullable
    private static CgUiImage.Icon findGlyph(@Nullable String iconName) {
        return ApplicationKind.itemIcon(iconName) != null ? null : CgUiImage.findIcon(iconName);
    }

    /** {@code 1..PALETTE_SIZE}, stable across runs — {@code String.hashCode} is specified, not incidental. */
    public static int paletteIndexOf(String iconName) {
        return Math.floorMod(iconName.hashCode(), PALETTE_SIZE) + 1;
    }

    /** The first letter that is not whitespace, upper-cased; empty for an empty title. */
    static String initialOf(@Nullable String title) {
        if (title == null) return "";
        String trimmed = title.trim();
        if (trimmed.isEmpty()) return "";
        int first = trimmed.codePointAt(0);
        return new String(Character.toChars(Character.toUpperCase(first)));
    }

    /**
     * SWAPS the palette class rather than adding it — a recycled element must never wear two hues.
     * {@code null} takes the tile away, which is what branded artwork wants.
     */
    private void setTile(@Nullable String cls) {
        if (Objects.equals(cls, tileClass)) return;
        if (tileClass != null) removeClass(tileClass);
        tileClass = cls;
        if (cls != null) addClass(cls);
    }

    /** The palette class currently worn, or null for branded artwork — for tests, which have no other way to read the hue. */
    @Nullable
    public String tileClass() {
        return tileClass;
    }

    /** What the tile is showing as a letter, or empty while it shows a glyph. */
    public String monogram() {
        return showingMonogram ? monogram.text() : "";
    }
}
