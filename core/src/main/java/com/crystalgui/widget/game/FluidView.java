package com.crystalgui.widget.game;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.annotation.Nullable;

import com.crystalgraphics.render.CgFrameClock;
import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgraphics.api.paint.brush.CgBrush;
import com.crystalgraphics.api.paint.brush.CgTiling;
import com.crystalgraphics.api.texture.CgSampler;
import com.crystalgraphics.mc.fluid.CgFluidStack;
import com.crystalgraphics.mc.CgAssetReloader;
import com.crystalgraphics.mc.fluid.CgFluids;
import com.crystalgraphics.util.io.CgIO;
import com.crystalgui.core.property.Property;
import com.crystalgraphics.serialization.CgCodecs;
import com.crystalgui.ui.contract.State;
import com.crystalgui.ui.contract.StateType;
import com.crystalgui.ui.contract.StateTypes;
import com.crystalgui.ui.contract.WidgetContract;
import com.crystalgui.ui.contract.WidgetContracts;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.overlay.Tooltip;

/**
 * A tank: a fluid stack filling its box as far as its amount reaches the capacity, drawn as Minecraft draws a fluid in
 * a GUI (JEI's {@code FluidTankRenderer}): its still sprite tiled sixteen units a tile, tinted, animated at its
 * {@code .mcmeta}'s frame time.
 *
 * <pre>{@code
 * FluidView tank = new FluidView(CgFluidStack.of("minecraft:lava", 4000), 8000);   // half full, from the bottom
 * tank.fillFrom().set(FluidView.FillFrom.LEFT);                                     // a gauge filling rightward
 * tank.fluid().set(CgFluidStack.of("mymod:oil", 1000));                             // another fluid, the same tank
 * }</pre>
 *
 * <ul>
 *   <li>Sized by its sheet. Its tooltip is the fluid's name and {@code amount / capacity mB}, as recipe viewers show
 *       a tank's.</li>
 *   <li>The sprite is read from the resource packs as a texture ({@code ns:block/x} is {@code ns:textures/block/x.png}),
 *       so a pack's fluid shows; a fluid with no sprite (a server, an unknown fluid) draws nothing.</li>
 * </ul>
 */
public class FluidView extends UIElement {

    public static final Name NAME = Name.of("fluidview");

    private static final StateType<CgFluidStack> STACK = StateType.of(CgCodecs.xmap(CgCodecs.STRING,
            text -> text.isBlank() || text.trim().equals("empty") ? CgFluidStack.EMPTY : CgFluidStack.parse(text),
            CgFluidStack::toString), CgFluidStack.class);

    /** {@code .cgui}'s {@code fluid}: a stack's text, {@code minecraft:lava 4000}. */
    public static final State<FluidView, CgFluidStack> FLUID = State.<FluidView, CgFluidStack>of("fluid", STACK, v -> v.fluid().get(),
            (v, f) -> v.fluid().set(f), CgFluidStack.EMPTY).omittedWhen(CgFluidStack.EMPTY)
            .describedAs("The fluid and its amount in millibuckets: minecraft:lava 4000.");
    public static final State<FluidView, Integer> CAPACITY = State.<FluidView, Integer>of("capacity", StateTypes.INT,
            v -> v.capacity().get(), (v, c) -> v.capacity().set(c), 1000).omittedWhen(1000)
            .describedAs("The tank's capacity in millibuckets.");
    public static final State<FluidView, FillFrom> FILL_FROM = State.<FluidView, FillFrom>of("fill-from", StateTypes.keyword(FillFrom.class),
            v -> v.fillFrom().get(), (v, side) -> v.fillFrom().set(side), FillFrom.BOTTOM).omittedWhen(FillFrom.BOTTOM)
            .describedAs("The side it fills from: bottom, top, left or right.");

    public static final WidgetContract<FluidView> CONTRACT = WidgetContracts.register(
            WidgetContract.of(FluidView.class, "fluidview").state(FLUID).state(CAPACITY).state(FILL_FROM).build());

    /** Where the fluid starts filling from. */
    public enum FillFrom { BOTTOM, TOP, LEFT, RIGHT }

    /** One game tick, in nanoseconds: an {@code .mcmeta}'s frame time counts them. */
    private static final long TICK_NANOS = 50_000_000L;
    private static final Pattern FRAMETIME = Pattern.compile("\"frametime\"\\s*:\\s*(\\d+)");
    private static final Map<String, Sprite> SPRITES = new ConcurrentHashMap<>();
    /** The frame's time, in nanoseconds, as {@code ItemView}'s; a test steps it. */
    static LongSupplier clock = () -> (long) (CgFrameClock.seconds() * 1e9);

    static {
        // A pack change may change a sprite's frames
        CgAssetReloader.addListener(SPRITES::clear);
    }

    private final Property<CgFluidStack> fluid = Property.of(CgFluidStack.EMPTY);
    private final Property<Integer> capacity = Property.of(1000);
    private final Property<FillFrom> fillFrom = Property.of(FillFrom.BOTTOM);

    @Nullable
    private Sprite sprite;
    private int tint = 0xFFFFFFFF;
    /** One brush a frame, made once a sprite and tint are known. */
    private CgBrush[] frames = {};
    private int frame;
    private boolean drawn;
    @Nullable
    private Tooltip tip;

    public FluidView() {
        super(NAME);
        fluid.changed.connect((was, now) -> changed());
        capacity.changed.connect((was, now) -> changed());
        fillFrom.changed.connect((was, now) -> changed());
        onConnected(() -> {
            UIDocument document = document();
            if (document != null) document.scheduler().every(this, (dt, self) -> { if (!animate()) self.disconnect(); });
            resolve();
        });
    }

    public FluidView(CgFluidStack stack, int capacity) {
        this();
        this.capacity.set(capacity);
        fluid.set(Objects.requireNonNull(stack, "stack"));
    }

    /** The fluid shown. */
    public Property<CgFluidStack> fluid() {
        return fluid;
    }

    /** The tank's capacity in millibuckets; the fluid fills the box by its share of it. */
    public Property<Integer> capacity() {
        return capacity;
    }

    /** The side it fills from. */
    public Property<FillFrom> fillFrom() {
        return fillFrom;
    }

    /** Whether it has painted its fluid at least once: false while the fluid has no sprite, or is empty. */
    public boolean drawn() {
        return drawn;
    }

    private void changed() {
        resolve();
        notifyStateChanged();
        repaint();
    }

    // The sprite, tint and tooltip of the fluid now; on the document thread
    private void resolve() {
        CgFluidStack f = fluid.get();
        String name = f == null || f.isEmpty() ? null : CgFluids.stillSprite(f);
        sprite = name == null ? null : SPRITES.computeIfAbsent(name, FluidView::read);
        tint = f == null || f.isEmpty() ? 0xFFFFFFFF : CgFluids.tint(f);
        frames = sprite == null ? new CgBrush[0] : sprite.brushes(tint);
        String text = f == null || f.isEmpty() ? "Empty" : CgFluids.name(f) + "\n"
                + String.format(Locale.ROOT, "%,d / %,d mB", f.millibuckets(), capacity.get());
        if (tip == null) tip = Tooltip.attach(this, text);
        else tip.setText(text);
    }

    // Each frame: the sprite's frame by its frame time, repainted only when it moves
    private boolean animate() {
        int n = frames.length;
        if (n > 1) {
            int now = (int) (clock.getAsLong() / (TICK_NANOS * sprite.frameTime) % n);
            if (now != frame) {
                frame = now;
                repaint();
            }
        }
        return true;
    }

    @Override
    public void paintContent(CgUiPaintContext ctx, Box box) {
        CgFluidStack f = fluid.get();
        Integer cap = capacity.get();
        if (frames.length == 0 || f == null || f.isEmpty() || cap == null || cap <= 0) return;
        float share = Math.min(1f, f.millibuckets() / (float) cap);
        if (share <= 0f) return;
        float w = box.width(), h = box.height();
        CgCanvas canvas = ctx.canvas();
        CgBrush b = frames[Math.min(frame, frames.length - 1)];
        drawn = true;
        switch (fillFrom.get() == null ? FillFrom.BOTTOM : fillFrom.get()) {
            case BOTTOM -> canvas.image(b, 0f, h * (1f - share), w, h * share);
            case TOP -> canvas.image(b, 0f, 0f, w, h * share);
            case LEFT -> canvas.image(b, 0f, 0f, w * share, h);
            case RIGHT -> canvas.image(b, w * (1f - share), 0f, w * share, h);
        }
    }

    /** A fluid's still sprite as a texture: its frames, square and stacked downward, and ticks a frame. */
    private record Sprite(String texture, int size, int count, int frameTime) {

        CgBrush[] brushes(int tint) {
            CgBrush base = CgBrush.texture(texture).sampler(CgSampler.NEAREST_WRAP).tiling(CgTiling.REPEAT)
                    .size(16f, 16f).tint(tint);
            CgBrush[] out = new CgBrush[count];
            for (int i = 0; i < count; i++) out[i] = base.region(0, i * size, size, size);
            return out;
        }
    }

    // ns:block/x is the texture ns:textures/block/x.png: its width from the PNG header, its frame time from its .mcmeta
    private static Sprite read(String sprite) {
        int colon = sprite.indexOf(':');
        String ns = colon < 0 ? "minecraft" : sprite.substring(0, colon);
        String texture = ns + ":textures/" + sprite.substring(colon + 1) + ".png";
        int w = 16, h = 16, frameTime = 1;
        try (InputStream in = CgIO.openStream(texture)) {
            if (in == null) return new Sprite(texture, 16, 1, 1);
            byte[] head = in.readNBytes(24);
            if (head.length == 24) {
                w = readInt(head, 16);
                h = readInt(head, 20);
            }
        } catch (IOException | RuntimeException e) {
            return new Sprite(texture, 16, 1, 1);
        }
        try (InputStream in = CgIO.openStream(texture + ".mcmeta")) {
            if (in == null) return new Sprite(texture, Math.max(1, w), Math.max(1, h / Math.max(1, w)), 1);
            Matcher m = FRAMETIME.matcher(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            if (m.find()) frameTime = Math.max(1, Integer.parseInt(m.group(1)));
        } catch (IOException | RuntimeException e) {
            // no .mcmeta: a still sprite
        }
        int size = Math.max(1, w);
        return new Sprite(texture, size, Math.max(1, h / size), frameTime);
    }

    private static int readInt(byte[] b, int at) {
        return (b[at] & 0xFF) << 24 | (b[at + 1] & 0xFF) << 16 | (b[at + 2] & 0xFF) << 8 | b[at + 3] & 0xFF;
    }
}
