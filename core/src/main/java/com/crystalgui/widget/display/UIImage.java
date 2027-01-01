package com.crystalgui.widget.display;

import com.crystalgui.core.data.DataKey;
import com.crystalgui.core.data.DataProvider;
import com.crystalgui.ui.data.UiDataKeys;
import com.crystalgui.ui.dom.GeneratedBox;
import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgraphics.api.canvas.CgPictureField;
import com.crystalgraphics.api.paint.effect.CgEffect;
import com.crystalgraphics.api.vector.CgCornerRadii;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.core.property.Property;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.render.InkOverflow;
import com.crystalgui.render.effect.CssEffects;
import com.crystalgui.render.image.CgUiImage;
import com.crystalgui.render.image.CgUiImagePainter;
import com.crystalgui.style.ComputedStyle;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.property.visual.DrawableFit;
import com.crystalgui.style.property.visual.ObjectFit;
import com.crystalgui.style.property.visual.image.ImageRendering;
import com.crystalgui.style.property.visual.image.ImageValue;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.box.BoxPainter;
import com.crystalgui.ui.box.Measurable;
import com.crystalgui.ui.contract.State;
import com.crystalgui.ui.contract.StateTypes;
import com.crystalgui.ui.contract.WidgetContract;
import com.crystalgui.ui.contract.WidgetContracts;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import dev.vfyjxf.taffy.geometry.FloatRect;
import dev.vfyjxf.taffy.style.TaffyDimension;

import javax.annotation.Nullable;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * A picture as an element's content, CSS's {@code <img>}: it is sized by the picture, and {@code stroke-*} and
 * {@code picture-shadow} follow the picture's own shape. Its type in CSS is {@code image}.
 *
 * <pre>{@code
 * panel.append(new UIImage("mymod:textures/gui/mario.png"));   // as big as the file
 * panel.append(new UIImage("mymod:textures/gui/lantern.svg"));
 * }</pre>
 * <pre>{@code
 * UIImage portrait = new UIImage("mymod:textures/gui/mario.png").addClass("portrait");
 * // .portrait { width: 64px; object-fit: cover; border-radius: 32px; }   height follows the picture's shape
 * // .portrait { stroke: white; stroke-width: 2px; picture-shadow: 0 0 8px gold; }
 * }</pre>
 * <pre>{@code
 * new UIImage("icon(\"crystalgui:status/warning\")");           // any CSS image that has one shape
 * portrait.src().set("sprite(\"mymod:textures/gui/frame.png\", \"0 0 16 16\")");
 * portrait.source(CgUiImage.icon("crystalgui:save"));
 * }</pre>
 *
 * <ul>
 *   <li>{@link #src} takes a picture's path, as {@code url()} does, or one CSS image written whole.</li>
 *   <li>One side given and the other {@code auto} keeps the picture's shape. A picture with no size of its own (a
 *       gradient) measures zero, so give it a width and a height.</li>
 *   <li>{@code object-fit} says how it fills a box of another shape and {@code object-position} where it sits,
 *       centred at first; {@code fill}, the initial, stretches.
 *       What overflows, and the corners {@code border-radius} cuts, are clipped.</li>
 *   <li>Effects follow the picture's shape, and a picture that is cut (by its fit or by {@code border-radius}) has its
 *       effects cut with it: ring a rounded picture with {@code border} or {@code outline}. A nine-sliced or tiled
 *       picture has no single shape and takes none.</li>
 *   <li>{@code max-width} and {@code max-height} shrink it in proportion.</li>
 *   <li>A picture still loading measures zero and is laid out again when it lands.</li>
 *   <li>A new {@code src} over a picture that is showing keeps the old one until the new one draws, as a browser's
 *       image does: no blank frame between them. An empty {@code src} clears at once, and one that fails to
 *       load replaces the old picture with nothing.</li>
 * </ul>
 */
public class UIImage extends UIElement implements Measurable, GeneratedBox, DataProvider {

    public static final Name NAME = Name.of("image");

    /** A picture from a file is offered to Copy Image; a CSS image, such as a gradient, is no file. */
    @Override
    public Object getData(DataKey<?> key) {
        String address = src.get();
        return key == UiDataKeys.PICTURE_ADDRESS && !address.isBlank() && address.indexOf('(') < 0 ? address : null;
    }

    /** {@code .cgui}'s {@code src}. */
    public static final State<UIImage, String> SRC = State.<UIImage, String>of("src", StateTypes.STRING,
                    v -> v.src().get(), (v, s) -> v.src().set(s), "").omittedWhen("")
            .describedAs("The picture: a path such as mymod:textures/gui/mario.png, or a CSS image such as icon(...).");

    public static final WidgetContract<UIImage> CONTRACT = WidgetContracts.register(
            WidgetContract.of(UIImage.class, "image").state(SRC).build());

    private static final int WHITE = 0xFFFFFFFF;
    private static final Pattern FUNCTION = Pattern.compile("(?s)\\s*[a-zA-Z-]+\\(.*");

    private final Property<String> src = Property.of("");
    private CgUiImage image = CgUiImage.NONE;
    /** The last picture drawn whole, which stands in while {@link #image} is still on its way. */
    private CgUiImage shown = CgUiImage.NONE;
    private final CgUiImagePainter images = new CgUiImagePainter();
    private final float[] laid = new float[4];
    /** The natural size layout last saw: when the picture's moves, it is laid out again. */
    private float knownWidth, knownHeight;
    @Nullable
    private CssEffects effects;
    @Nullable
    private CgCornerRadii corners;

    public UIImage() {
        this(NAME);
    }

    /**
     * For a subclass that stylesheets know by another element name.
     *
     * <pre>{@code
     * class Portrait extends UIImage {
     *     Portrait() { super(Name.of("portrait")); }     // portrait { object-fit: cover; }
     * }
     * }</pre>
     */
    protected UIImage(Name name) {
        super(name);
        src.changed.connect((was, now) -> {
            image = parse(now);
            repaint();
        });
        onConnected(() -> {
            UIDocument document = document();
            if (document != null) document.scheduler().every(this, this::follow);
        });
    }

    /** @param src as {@link #src}: a path, or one CSS image */
    public UIImage(String src) {
        this();
        this.src.set(Objects.requireNonNull(src, "src"));
    }

    public UIImage(CgUiImage image) {
        this();
        source(image);
    }

    /** As a container's {@code ::before} or {@code ::after} with {@code content: url()}. */
    @Override
    public void generate(String address) {
        src.set(address);
    }

    /** The picture, as text: a path or a CSS image; empty shows nothing. */
    public Property<String> src() {
        return src;
    }

    /** The picture shown. */
    public CgUiImage source() {
        return image;
    }

    /**
     * Shows {@code image}. One built in Java with no CSS spelling (a painter) shows, but leaves {@link #src} empty, so
     * it does not travel with a saved or sent tree.
     */
    public UIImage source(CgUiImage image) {
        Objects.requireNonNull(image, "image");
        String css;
        try {
            css = image == CgUiImage.NONE ? "" : image.css();
        } catch (UnsupportedOperationException unwritable) {
            css = "";
        }
        src.set(css);
        this.image = image;   // after set: the listener's parse of the text gives way to the value itself
        repaint();
        return this;
    }

    private static CgUiImage parse(String src) {
        if (src.isBlank()) return CgUiImage.NONE;
        if (!FUNCTION.matcher(src).matches()) return ImageValue.ofAddress(src.trim());
        try {
            CgUiImage parsed = ImageValue.parse(src);
            if (parsed != null) return parsed;
        } catch (IllegalArgumentException refused) {
            CrystalGuiCore.LOGGER.warn("[cgui] image src is not an image: " + src + ": " + refused.getMessage());
        }
        return CgUiImage.NONE;
    }

    @Override
    public boolean compressible() {
        return true;
    }

    @Override
    public Size measure(Constraints constraints) {
        readNaturalSize();
        float w = knownWidth, h = knownHeight;
        if (w <= 0f || h <= 0f) return Size.ZERO;
        if (constraints.hasKnownWidth() && !constraints.hasKnownHeight()) {
            return new Size(constraints.knownWidth(), constraints.knownWidth() * h / w);
        }
        if (constraints.hasKnownHeight() && !constraints.hasKnownWidth()) {
            return new Size(constraints.knownHeight() * w / h, constraints.knownHeight());
        }
        // The layout clamps to a max size after measuring, so both sides shrink here, as an <img> keeps its shape
        ComputedStyle style = computedStyle();
        Box box = box();
        float across = box == null ? 0f : box.width() - box.contentBoxWidth();
        float down = box == null ? 0f : box.height() - box.contentBoxHeight();
        float scale = shrink(1f, style.get(LayoutProperties.MAX_WIDTH), constraints.availableWidth(), across, w);
        scale = shrink(scale, style.get(LayoutProperties.MAX_HEIGHT), constraints.availableHeight(), down, h);
        return new Size(w * scale, h * scale);
    }

    /** {@code scale}, or less where {@code max} (a border-box size) holds a side of {@code natural} to less. */
    private static float shrink(float scale, TaffyDimension max, float available, float around, float natural) {
        float limit = max.isLength() ? max.getValue()
                : max.isPercent() && !Float.isNaN(available) ? max.getValue() * available : Float.NaN;
        return Float.isNaN(limit) ? scale : Math.min(scale, Math.max(0f, limit - around) / natural);
    }

    /**
     * The picture's own size, which layout sizes it from; {@link Size#ZERO} while it has none. A subclass drawing
     * something it sizes itself answers that here.
     *
     * <pre>{@code
     * UIImage canvas = new UIImage() {
     *     protected Size naturalSize() { return new Size(300f, 150f); }
     * };
     * }</pre>
     */
    protected Size naturalSize() {
        images.in(getStyle().environment().theme());
        CgUiImage sized = holding() && images.intrinsicWidth(image) <= 0f ? shown : image;
        return new Size(Math.max(0f, images.intrinsicWidth(sized)), Math.max(0f, images.intrinsicHeight(sized)));
    }

    /** Whether its file is missing or isn't a picture. */
    protected final boolean hasFailed() {
        return image != CgUiImage.NONE && images.failed(image);
    }

    /* The picture replaced is still on show: a broken or an absent new one holds nothing back */
    private boolean holding() {
        return image != shown && shown != CgUiImage.NONE && image != CgUiImage.NONE && !images.failed(image);
    }

    /** Reads the picture's natural size; whether it moved. */
    private boolean readNaturalSize() {
        Size natural = naturalSize();
        float w = natural.width(), h = natural.height();
        if (w == knownWidth && h == knownHeight) return false;
        knownWidth = w;
        knownHeight = h;
        return true;
    }

    // Each frame it is laid out: a picture that landed or changed size is measured and painted again
    private void follow(float deltaSeconds) {
        Box box = box();
        if (box != null && readNaturalSize()) {
            box.markLayoutDirty();
            repaint();
        }
    }

    @Override
    public void paintContent(CgUiPaintContext ctx, Box box) {
        long before = ctx.canvas().incompleteDraws();
        paintImage(ctx, box, image);
        if (ctx.canvas().incompleteDraws() == before) {
            // Drawn whole: what it replaced is let go
            shown = image;
            return;
        }
        // Over what little the new one drew
        if (holding()) paintImage(ctx, box, shown);
    }

    private void paintImage(CgUiPaintContext ctx, Box box, CgUiImage image) {
        float width = box.contentBoxWidth(), height = box.contentBoxHeight();
        if (image == CgUiImage.NONE || width <= 0f || height <= 0f) return;
        FloatRect border = box.border(), padding = box.padding();
        float x = border.left + padding.left, y = border.top + padding.top;
        CgCanvas canvas = ctx.canvas();
        ComputedStyle style = computedStyle();
        images.in(getStyle().environment().theme());
        images.at(canvas.deviceScale());
        ObjectFit sized = style.get(StylePropertyRegistry.OBJECT_FIT);
        images.fit(image, x, y, width, height, sized.size(), style.get(StylePropertyRegistry.OBJECT_POSITION), laid);
        if (sized == ObjectFit.SCALE_DOWN && (laid[2] > width || laid[3] > height)) {
            images.fit(image, x, y, width, height, DrawableFit.CONTAIN, style.get(StylePropertyRegistry.OBJECT_POSITION), laid);
        }
        ImageRendering rendering = style.get(StylePropertyRegistry.IMAGE_RENDERING);
        long loading = canvas.incompleteDraws();
        CgEffect effect = effect();
        corners = BoxPainter.contentCorners(box, style, corners);
        // A picture that is cut is cut with its effects: they follow the whole file, which would show past the cut
        boolean clipped = corners != null || laid[0] < x || laid[1] < y || laid[0] + laid[2] > x + width
                || laid[1] + laid[3] > y + height;
        if (clipped) {
            canvas.save();
            if (corners != null) canvas.clip(x, y, width, height, corners);
            else canvas.clip(x, y, width, height);
        }
        CgPictureField field = images.pictureEffectsUnder(ctx, image, laid[0], laid[1], laid[2], laid[3], effect,
                rendering);
        images.image(ctx, image, laid[0], laid[1], laid[2], laid[3]).color(colour(image, style)).rendering(rendering).draw();
        if (field != null) canvas.pictureEffects(field, laid[0], laid[1], laid[2], laid[3], effect, WHITE, true);
        if (clipped) canvas.restore();
        if (canvas.incompleteDraws() != loading) repaint();
    }

    /** An icon and a mark take the element's {@code color}; a picture keeps its own. */
    private static int colour(CgUiImage image, ComputedStyle style) {
        return image.followsColor() ? style.get(StylePropertyRegistry.COLOR) : WHITE;
    }

    /** The picture's strokes and {@code picture-shadow}, or null for none. */
    @Nullable
    private CgEffect effect() {
        if (effects == null) effects = new CssEffects();
        return effects.pictureEffectOrNull(getStyle().getGeneralGroup(), computedStyle(), colour(image, computedStyle()));
    }

    @Override
    public InkOverflow inkOverflow() {
        CgEffect effect = effect();
        return effect == null ? InkOverflow.NONE : InkOverflow.uniform(effect.reach());
    }

    /** Every change to what it paints calls {@link #repaint}. */
    @Override
    public boolean paintsDynamically() {
        return false;
    }
}
