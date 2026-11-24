package com.crystalgui.widget.game;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import com.crystalgraphics.api.canvas.CgPicture;
import com.crystalgraphics.api.text.CgStyleSpan;
import com.crystalgraphics.api.text.CgStyledText;
import com.crystalgraphics.mc.item.CgItemStack;
import com.crystalgraphics.mc.render.tooltip.CgItemTooltip;
import com.crystalgraphics.mc.render.tooltip.CgTooltipPicture;
import com.crystalgui.text.TextRange;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.overlay.Tooltip;
import com.crystalgui.widget.text.UIText;

/**
 * An item's tooltip on an element: Minecraft's own drawing of it, or its lines in the theme's tooltip. What
 * {@link ItemView} shows, and what {@link ItemTooltips#attach} puts on anything.
 *
 * <pre>{@code
 * new ItemTooltip(card::reward, () -> ItemView.TooltipStyle.MINECRAFT, null).attachTo(card);
 * }</pre>
 *
 * <ul>
 *   <li>Follows its stack while shown: a cycling view's tooltip shows the alternative on screen.</li>
 *   <li>Placed by the top layer as any {@link Tooltip}. Class {@code __item__}, with {@code __minecraft__} or
 *       {@code __themed__} for how it is drawn; parts {@code picture} (Minecraft's drawing) and {@code lines} (the themed lines, and lines added
 *       after either).</li>
 *   <li>Themed lines keep Minecraft's 16 text colours as highlights {@code mc-<colour>} ({@code mc-gold},
 *       {@code mc-dark_purple}), which the sheet colours; any other colour draws in the theme's.</li>
 * </ul>
 */
public final class ItemTooltip extends Tooltip {

    public static final String CLASS = "__item__", MINECRAFT_CLASS = "__minecraft__", THEMED_CLASS = "__themed__";
    public static final String PICTURE_PART = "picture", LINES_PART = "lines";

    /** Minecraft's legacy text colours, RGB to their names. */
    private static final Map<Integer, String> LEGACY = Map.ofEntries(
            Map.entry(0x000000, "black"), Map.entry(0x0000AA, "dark_blue"), Map.entry(0x00AA00, "dark_green"),
            Map.entry(0x00AAAA, "dark_aqua"), Map.entry(0xAA0000, "dark_red"), Map.entry(0xAA00AA, "dark_purple"),
            Map.entry(0xFFAA00, "gold"), Map.entry(0xAAAAAA, "gray"), Map.entry(0x555555, "dark_gray"),
            Map.entry(0x5555FF, "blue"), Map.entry(0x55FF55, "green"), Map.entry(0x55FFFF, "aqua"),
            Map.entry(0xFF5555, "red"), Map.entry(0xFF55FF, "light_purple"), Map.entry(0xFFFF55, "yellow"),
            Map.entry(0xFFFFFF, "white"));

    private final Supplier<CgItemStack> stack;
    private final Supplier<ItemView.TooltipStyle> style;
    @Nullable
    private final Consumer<List<String>> extras;
    private final PictureView picture = new PictureView();
    private final UIElement lines = new UIElement();

    /** What it last built: its stack, style, the data's version and the added lines. */
    private CgItemStack builtStack = CgItemStack.EMPTY;
    @Nullable
    private ItemView.TooltipStyle builtStyle;
    private long builtVersion = Long.MIN_VALUE;
    private List<String> builtExtras = List.of();

    /**
     * A tooltip of whatever {@code stack} answers, drawn as {@code style} answers, {@code extras} adding lines after
     * the item's own; both are asked each frame it shows.
     */
    public ItemTooltip(Supplier<CgItemStack> stack, Supplier<ItemView.TooltipStyle> style,
                       @Nullable Consumer<List<String>> extras) {
        super("");
        this.stack = Objects.requireNonNull(stack, "stack");
        this.style = Objects.requireNonNull(style, "style");
        this.extras = extras;
        addClass(CLASS);
        picture.set(Attribute.PART, PICTURE_PART);
        lines.set(Attribute.PART, LINES_PART);
        picture.setHitTest(false);
        lines.setHitTest(false);
        shadowRoot().append(picture, lines);
        onConnected(() -> {
            UIDocument document = document();
            if (document != null) document.animation().every(this, this::follow);
        });
    }

    /** Shows it while the pointer rests on {@code anchor}. Answers this. */
    public ItemTooltip attachTo(UIElement anchor) {
        return anchorTo(anchor);
    }

    // Each frame it shows: rebuilt when its stack, its style, the item's lines or the added lines moved
    private boolean follow(float deltaSeconds) {
        if (!isShown()) return true;
        CgItemStack now = stack.get();
        ItemView.TooltipStyle drawn = style.get();
        if (now == null || now.isEmpty() || drawn == ItemView.TooltipStyle.NONE) {
            hide();
            return true;
        }
        List<String> added = new ArrayList<>();
        if (extras != null) extras.accept(added);
        CgItemTooltip data = drawn == ItemView.TooltipStyle.THEMED ? CgItemTooltip.of(now) : null;
        long version = data == null ? 0L : data.version();
        if (now.equals(builtStack) && drawn == builtStyle && version == builtVersion && added.equals(builtExtras)) {
            return true;
        }
        builtStack = now;
        builtStyle = drawn;
        builtVersion = version;
        builtExtras = added;
        toggleClass(THEMED_CLASS, drawn == ItemView.TooltipStyle.THEMED);
        toggleClass(MINECRAFT_CLASS, drawn == ItemView.TooltipStyle.MINECRAFT);
        picture.picture(drawn == ItemView.TooltipStyle.MINECRAFT ? CgTooltipPicture.of(now) : null);
        lines.removeAll();
        if (data != null) {
            for (CgStyledText line : data.lines()) lines.append(styled(line));
            for (CgPicture image : data.images()) lines.append(new PictureView(image));
        }
        for (String line : added) lines.append(new UIText(line));
        return true;
    }

    /** A line as text, its legacy colours as {@code mc-} highlights. */
    private static UIText styled(CgStyledText line) {
        UIText text = new UIText(line.plainText());
        for (CgStyleSpan span : line.spans()) {
            String colour = LEGACY.get(span.argbColor() & 0xFFFFFF);
            if (colour != null) text.highlights().add("mc-" + colour, new TextRange(span.start(), span.end()));
        }
        return text;
    }
}
