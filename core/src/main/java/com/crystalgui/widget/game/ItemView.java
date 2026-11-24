package com.crystalgui.widget.game;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.LongSupplier;

import javax.annotation.Nullable;

import com.crystalgraphics.mc.item.CgIngredient;
import com.crystalgraphics.mc.item.CgItemStack;
import com.crystalgraphics.mc.render.item.CgItemIcon;
import com.crystalgraphics.mc.render.item.CgItemIcons;
import com.crystalgraphics.serialization.CgCodecs;
import com.crystalgui.ui.contract.State;
import com.crystalgui.ui.contract.StateType;
import com.crystalgui.ui.contract.StateTypes;
import com.crystalgui.ui.contract.WidgetContract;
import com.crystalgui.ui.contract.WidgetContracts;
import com.crystalgui.core.property.Property;
import com.crystalgui.ui.box.Box;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.ShadowRoot;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.config.PropertyWatch;
import com.crystalgui.widget.text.UIText;

/**
 * An item, drawn by Minecraft: a stack, several, or a tag, the alternatives cycling. For recipes, lists and rewards;
 * {@link ItemSlot} is the same in a slot.
 *
 * <pre>{@code
 * ItemView sword = new ItemView(CgItemStack.parse("minecraft:diamond_sword[enchantments={levels:{sharpness:3}}]"));
 * ItemView planks = new ItemView(CgIngredient.tag("#minecraft:planks"));   // every plank, in turn
 * planks.overlay().set(false);                     // no count, bar or cooldown
 * sword.bind(reward.item);                         // Property<CgItemStack>: shows what it holds, nothing to refresh
 * }</pre>
 *
 * <ul>
 *   <li>Several alternatives cycle every {@code cycle-period} seconds (the sheet's, 1 by default), every view in step.</li>
 *   <li>{@link #amount} past 64 shows {@code 12.5k} where the count goes, the exact number in the tooltip.</li>
 *   <li>{@link #tooltip} is Minecraft's own by default: every mod's lines and look.</li>
 *   <li>{@code :blank} while it shows nothing. Parts: {@code icon}, and over it {@code overlay}, {@code chance},
 *       {@code amount}.</li>
 *   <li>Shown for the first time, an item appears a frame later: Minecraft draws it at the next draw point.</li>
 * </ul>
 */
public class ItemView extends UIElement {

    public static final Name NAME = Name.of("itemview");

    public static final String ICON_PART = "icon", OVERLAY_PART = "overlay", CHANCE_PART = "chance",
            AMOUNT_PART = "amount";

    /** An ingredient as its text: {@code #minecraft:planks}, or stacks' {@code /give} text joined by {@code |}. */
    private static final StateType<CgIngredient> INGREDIENT = StateType.of(CgCodecs.xmap(CgCodecs.STRING,
            text -> text.isBlank() ? CgIngredient.EMPTY : CgIngredient.parse(text), CgIngredient::toString),
            CgIngredient.class);

    /** {@code .cgui}'s {@code items}: an ingredient's text, {@code #minecraft:planks} or stacks joined by {@code |}. */
    public static final State<ItemView, CgIngredient> ITEMS = itemsState();
    public static final State<ItemView, Boolean> OVERLAY = overlayState();
    public static final State<ItemView, Float> CHANCE = chanceState();
    public static final State<ItemView, Double> AMOUNT = amountState();
    public static final State<ItemView, TooltipStyle> TOOLTIP = tooltipState();

    public static final WidgetContract<ItemView> CONTRACT = WidgetContracts.register(
            WidgetContract.of(ItemView.class, "itemview")
                    .state(ITEMS).state(OVERLAY).state(CHANCE).state(AMOUNT).state(TOOLTIP)
                    .build());

    // A kind's contract holds states typed to it: these make ItemView's for a subclass
    static <W extends ItemView> State<W, CgIngredient> itemsState() {
        return State.<W, CgIngredient>of("items", INGREDIENT, v -> v.items().get(), (v, items) -> v.items().set(items),
                CgIngredient.EMPTY).omittedWhen(CgIngredient.EMPTY).describedAs("The items shown in turn: #minecraft:planks, or stacks joined by |.");
    }

    static <W extends ItemView> State<W, Boolean> overlayState() {
        return State.<W, Boolean>of("overlay", StateTypes.BOOL, v -> v.overlay().get(), (v, on) -> v.overlay().set(on),
                true).omittedWhen(true).describedAs("Whether Minecraft's count and durability bar show.");
    }

    static <W extends ItemView> State<W, Float> chanceState() {
        return State.<W, Float>of("chance", StateTypes.FLOAT, v -> v.chance().get(), (v, c) -> v.chance().set(c),
                Float.NaN).omittedWhen(Float.NaN).describedAs("A chance from 0 to 1, shown in the corner; none unset.");
    }

    static <W extends ItemView> State<W, Double> amountState() {
        return State.<W, Double>of("amount", StateTypes.DOUBLE, v -> (double) v.amount().get(),
                (v, n) -> v.amount().set(n.longValue()), 0d).omittedWhen(0d)
                .describedAs("An amount past a stack, abbreviated where the count goes; 0 for none.");
    }

    static <W extends ItemView> State<W, TooltipStyle> tooltipState() {
        return State.<W, TooltipStyle>of("tooltip", StateTypes.keyword(TooltipStyle.class), v -> v.tooltip().get(),
                (v, style) -> v.tooltip().set(style), TooltipStyle.MINECRAFT).omittedWhen(TooltipStyle.MINECRAFT)
                .describedAs("How its tooltip is drawn: minecraft, themed or none.");
    }

    /** How its tooltip is drawn. */
    public enum TooltipStyle {
        /** Minecraft draws it: its lines, every mod's, its look. */
        MINECRAFT,
        /** The same lines in the theme's tooltip. */
        THEMED,
        /** None. */
        NONE
    }

    /** The shared clock every view cycles by, in nanoseconds; a test steps it. */
    static LongSupplier clock = System::nanoTime;

    private final PictureView icon = new PictureView();
    private final PictureView decorations = new PictureView();
    private final UIText chanceLabel = new UIText("");
    private final UIText amountLabel = new UIText("");

    private Property<CgIngredient> items = Property.of(CgIngredient.EMPTY);
    private final Property<Boolean> overlay = Property.of(true);
    private final Property<Float> chance = Property.of(Float.NaN);
    private final Property<Long> amount = Property.of(0L);
    private final Property<TooltipStyle> tooltip = Property.of(TooltipStyle.MINECRAFT);
    /** Drawn where the count goes; a passing preview, not contracted state. */
    private final Property<String> countText = Property.of(null);
    private final PropertyWatch itemsWatch;

    /** The ingredient's alternatives as last listed, and the one shown. */
    private List<CgItemStack> alternatives = List.of();
    private CgItemStack shown = CgItemStack.EMPTY;
    /** Whether what it lists changed since it last prewarmed them, and the device size it last prewarmed at. */
    private boolean prewarmPending;
    private int prewarmedPx;
    @Nullable
    private Consumer<List<String>> extraLines;
    @Nullable
    private ItemTooltip tip;

    public ItemView() {
        this(NAME);
    }

    public ItemView(CgItemStack stack) {
        this();
        items.set(CgIngredient.of(stack));
    }

    public ItemView(CgIngredient ingredient) {
        this();
        items.set(Objects.requireNonNull(ingredient, "ingredient"));
    }

    /** For a subclass of another kind ({@link ItemSlot}). */
    protected ItemView(Name name) {
        super(name);
        refusePublicChildren();
        ShadowRoot shadow = attachShadow();
        icon.set(Attribute.PART, ICON_PART);
        decorations.set(Attribute.PART, OVERLAY_PART);
        chanceLabel.set(Attribute.PART, CHANCE_PART);
        amountLabel.set(Attribute.PART, AMOUNT_PART);
        for (UIElement part : new UIElement[] {icon, decorations, chanceLabel, amountLabel}) part.setHitTest(false);
        icon.append(decorations, chanceLabel, amountLabel);
        shadow.append(icon);

        // Contracted state: a peer sees a change only once it is announced, connected or not
        for (Property<?> p : new Property<?>[] {items, overlay, chance, amount, tooltip}) {
            p.changed.connect((was, now) -> notifyStateChanged());
        }
        itemsWatch = new PropertyWatch(this, items, (was, now) -> relist());
        whileConnected(itemsWatch::start);
        for (Property<?> p : new Property<?>[] {overlay, chance, amount, tooltip, countText}) {
            PropertyWatch watch = new PropertyWatch(this, p, (was, now) -> show(shown, true));
            whileConnected(watch::start);
        }
        onConnected(() -> {
            UIDocument document = document();
            if (document != null) {
                document.animation().every(this, this::cycle);
                document.animation().afterLayout(this, this::prewarm);
            }
            relist();
        });
    }

    /**
     * After a layout: what it lists, and their counts, drawn at its size at the next draw point, whatever the budget, so
     * a screen opening shows every slot full on its first frame rather than filling in over the next few.
     */
    private boolean prewarm(float deltaSeconds) {
        if (alternatives.isEmpty()) return true;
        Box box = icon.box();
        if (box == null || box.width() <= 0f) return true;
        // Its size in device pixels, as it paints; a transform's scale is left out. A new zoom is a new size
        int px = Math.max(1, Math.round(box.width() * box.zoom()));
        if (!prewarmPending && px == prewarmedPx) return true;
        prewarmPending = false;
        prewarmedPx = px;
        CgItemIcons.prewarm(alternatives, px);
        if (Boolean.TRUE.equals(overlay.get())) {
            for (CgItemStack s : alternatives) CgItemIcons.of(s).overlay(countText.get()).prewarm(px);
        }
        return true;
    }

    // ── What it shows ───────────────────────────────────────────────────────────────────────────────

    /** What it shows: a stack, several or a tag. Its own until {@link #bindItems}. */
    public Property<CgIngredient> items() {
        return items;
    }

    /** Shows what {@code stack} holds, following it. */
    public ItemView bind(Property<CgItemStack> stack) {
        return bindItems(stack.map(CgIngredient::of));
    }

    /** Shows what {@code ingredient} holds, following it: a recipe's display. */
    public ItemView bindItems(Property<CgIngredient> ingredient) {
        items = Objects.requireNonNull(ingredient, "ingredient");
        itemsWatch.retarget(ingredient);
        relist();
        return this;
    }

    /**
     * Text drawn in the count's place, in Minecraft's font and formatting codes; null for the stack's own count. What a
     * drag's preview shows over a slot and the stack left on the pointer, as vanilla's.
     *
     * <pre>{@code
     * slot.countText().set("§e64");   // capped at the stack's limit: yellow
     * slot.countText().set(null);     // the stack's own count again
     * }</pre>
     */
    public Property<String> countText() {
        return countText;
    }

    /** Whether its count, bar and cooldown draw over it; on, as vanilla's. */
    public Property<Boolean> overlay() {
        return overlay;
    }

    /** A chance in [0, 1], shown as {@code 25%} over it and in its tooltip; NaN, the default, for none. */
    public Property<Float> chance() {
        return chance;
    }

    /** An amount shown in the count's place where it passes a stack ({@code 12.5k}); 0, the default, for the count. */
    public Property<Long> amount() {
        return amount;
    }

    /** How its tooltip is drawn; Minecraft's own by default. */
    public Property<TooltipStyle> tooltip() {
        return tooltip;
    }

    /** Lines added after the tooltip's own, in whichever style it is drawn. */
    public ItemView tooltipLines(@Nullable Consumer<List<String>> lines) {
        this.extraLines = lines;
        return this;
    }

    /** The icon's version its last paint showed; {@code Long.MIN_VALUE} before one. */
    public long paintedVersion() {
        return icon.paintedVersion();
    }

    /** The stack shown now: one of the alternatives, or empty. */
    public CgItemStack shown() {
        return shown;
    }

    @Override
    public boolean isBlank() {
        return shown.isEmpty();
    }

    // ── Showing ─────────────────────────────────────────────────────────────────────────────────────

    private void relist() {
        CgIngredient ingredient = items.get();
        alternatives = ingredient == null ? List.of() : ingredient.items();
        prewarmPending = true;
        show(current(), true);
    }

    // Each frame: the alternative the shared clock says, and a tag listed again while the game has not filled it yet
    private boolean cycle(float deltaSeconds) {
        if (alternatives.isEmpty()) {
            CgIngredient ingredient = items.get();
            if (ingredient != null && ingredient.isTag()) relist();
            return true;
        }
        show(current(), false);
        return true;
    }

    private CgItemStack current() {
        int n = alternatives.size();
        if (n == 0) return CgItemStack.EMPTY;
        if (n == 1) return alternatives.get(0);
        float period = Math.max(0.05f, computedStyle().get(StylePropertyRegistry.CYCLE_PERIOD));
        long step = (long) (clock.getAsLong() / 1e9 / period);
        return alternatives.get((int) (step % n));
    }

    private void show(CgItemStack stack, boolean always) {
        if (!always && stack.equals(shown)) return;
        boolean blankBefore = shown.isEmpty();
        shown = stack;
        long many = amount.get() == null ? 0L : amount.get();
        // Past a stack, the count is ours and Minecraft draws the bar alone
        CgItemStack drawn = many > 0L ? stack.withCount(1) : stack;
        CgItemIcon picture = stack.isEmpty() ? null : CgItemIcons.of(drawn);
        icon.picture(picture);
        decorations.picture(picture != null && Boolean.TRUE.equals(overlay.get()) ? picture.overlay(countText.get()) : null);
        amountLabel.setText(many > 0L && !stack.isEmpty() ? abbreviate(many) : "");
        Float c = chance.get();
        chanceLabel.setText(c != null && !c.isNaN() && !stack.isEmpty() ? percent(c) : "");
        if (tip == null && !stack.isEmpty() && tooltip.get() != TooltipStyle.NONE) {
            tip = new ItemTooltip(this::shown, tooltip::get, this::tooltipExtras).attachTo(this);
        }
        if (blankBefore != shown.isEmpty()) notifyStateChanged();
    }

    // What the tooltip adds to the stack's own lines: the exact amount, the chance, then the caller's
    private void tooltipExtras(List<String> lines) {
        long many = amount.get() == null ? 0L : amount.get();
        if (many > 0L) lines.add(String.format("%,d", many));
        Float c = chance.get();
        if (c != null && !c.isNaN()) lines.add(percent(c) + " chance");
        if (extraLines != null) extraLines.accept(lines);
    }

    /** {@code 12500} as {@code 12.5k}, {@code 3000000} as {@code 3M}: what fits where a count goes. */
    static String abbreviate(long n) {
        if (n < 1000L) return Long.toString(n);
        String[] units = {"k", "M", "G", "T"};
        double v = n;
        int u = -1;
        while (v >= 1000d && u < units.length - 1) {
            v /= 1000d;
            u++;
        }
        String digits = v >= 100d ? String.format("%.0f", v) : String.format("%.1f", v);
        if (digits.endsWith(".0")) digits = digits.substring(0, digits.length() - 2);
        return digits + units[u];
    }

    static String percent(float chance) {
        float p = chance * 100f;
        return (p >= 10f || p == Math.rint(p) ? String.format("%.0f", p) : String.format("%.1f", p)) + "%";
    }
}
