package com.crystalgui.style;

import com.crystalgui.style.property.visual.LayerList;
import com.crystalgui.style.property.visual.border.BorderStyle;
import com.crystalgui.style.property.visual.OutlineStyle;
import com.crystalgui.style.property.visual.paint.Satin;
import com.crystalgui.style.property.visual.paint.Bevel;
import com.crystalgui.style.property.visual.paint.PaintBlend;
import com.crystalgraphics.api.text.CgFontVariantEmoji;
import com.crystalgraphics.api.paint.effect.CgBackdropFilter;
import com.crystalgraphics.text.style.CgTextStyle;
import com.crystalgui.style.property.visual.image.MaskComposite;
import com.crystalgui.style.property.visual.image.ImageRendering;
import com.crystalgui.style.property.visual.ClipPath;
import com.crystalgui.style.property.visual.stacking.Isolation;
import com.crystalgui.style.property.visual.stacking.ZIndex;
import com.crystalgui.style.property.visual.text.StrokeAlign;
import com.crystalgui.style.property.visual.paint.PaintBlendList;
import com.crystalgui.style.property.visual.paint.PaintBreak;
import com.crystalgui.style.property.visual.paint.StrokeColorList;
import com.crystalgui.style.property.visual.paint.StrokeLinejoin;
import com.crystalgui.style.property.visual.paint.StrokeWidthList;
import com.crystalgui.style.property.visual.text.PaintOrder;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.color.StyleColor;
import com.crystalgui.render.image.CgUiImage;
import com.crystalgui.style.property.visual.BoxOrigin;
import com.crystalgui.style.property.visual.DrawableAlign;
import com.crystalgui.style.property.visual.DrawableFit;
import com.crystalgui.core.cursor.Cursor;
import com.crystalgui.style.property.visual.cursor.CursorImages;
import com.crystalgui.style.property.visual.text.FontStyle;
import com.crystalgui.style.property.visual.text.FontWeight;
import com.crystalgui.style.property.visual.text.TextAlign;
import com.crystalgui.style.property.visual.text.TextOverflow;
import com.crystalgui.style.property.visual.text.WhiteSpace;
import com.crystalgui.style.property.visual.Overflow;
import com.crystalgui.style.property.visual.Resize;
import com.crystalgui.style.property.visual.ScrollBehavior;
import com.crystalgui.style.property.visual.border.LengthPercent;
import com.crystalgui.style.property.visual.filter.FilterList;
import com.crystalgui.style.property.visual.shadow.ShadowList;
import com.crystalgui.style.transition.TransitionSpec;
import com.crystalgui.style.property.visual.transform.Transform;

import java.util.List;

public class GeneralGroup extends StyleGroup<GeneralGroup> {

    public GeneralGroup(ElementStyle elementStyle) {
        super(elementStyle);
    }

    /** {@code background-image}. */
    public CgUiImage background() {
        return getValueSave(StylePropertyRegistry.BACKGROUND_IMAGE);
    }

    /** Sets {@code background-image}. */
    public GeneralGroup background(CgUiImage image) {
        set(StylePropertyRegistry.BACKGROUND_IMAGE, image);
        return this;
    }

    public CgUiImage overlay() {
        return getValueSave(StylePropertyRegistry.OVERLAY);
    }

    public GeneralGroup overlay(CgUiImage image) {
        set(StylePropertyRegistry.OVERLAY, image);
        return this;
    }

    /** What an overlay picture's own colours are multiplied by; white draws it as authored. */
    public int overlayTint() {
        return getValueSave(StylePropertyRegistry.OVERLAY_TINT);
    }

    public GeneralGroup overlayTint(int argb) {
        set(StylePropertyRegistry.OVERLAY_TINT, argb);
        return this;
    }

    /** How an {@code image()} picture is scaled: smooth, or each pixel sharp. Inherited. */
    public ImageRendering imageRendering() {
        return getValueSave(StylePropertyRegistry.IMAGE_RENDERING);
    }

    public GeneralGroup imageRendering(ImageRendering rendering) {
        set(StylePropertyRegistry.IMAGE_RENDERING, rendering);
        return this;
    }

    // ── overlay geometry longhands (CSS background-origin / object-fit / object-position) ────────

    public BoxOrigin overlayOrigin() {
        return getValueSave(StylePropertyRegistry.OVERLAY_ORIGIN);
    }

    public GeneralGroup overlayOrigin(BoxOrigin origin) {
        set(StylePropertyRegistry.OVERLAY_ORIGIN, origin);
        return this;
    }

    public DrawableFit overlaySize() {
        return getValueSave(StylePropertyRegistry.OVERLAY_SIZE);
    }

    public GeneralGroup overlaySize(DrawableFit fit) {
        set(StylePropertyRegistry.OVERLAY_SIZE, fit);
        return this;
    }

    public DrawableAlign overlayPosition() {
        return getValueSave(StylePropertyRegistry.OVERLAY_POSITION);
    }

    public GeneralGroup overlayPosition(DrawableAlign position) {
        set(StylePropertyRegistry.OVERLAY_POSITION, position);
        return this;
    }

    // ── outline: layout-free focus/decoration ring, drawn above overlay ──────────────────────────

    /** {@code outline-image-source}, drawn in place of the stroke. */
    public CgUiImage outlineImage() {
        return getValueSave(StylePropertyRegistry.OUTLINE_IMAGE_SOURCE);
    }

    public GeneralGroup outlineImage(CgUiImage image) {
        set(StylePropertyRegistry.OUTLINE_IMAGE_SOURCE, image);
        return this;
    }

    public LengthPercent outlineOffsetTop() {
        return getValueSave(StylePropertyRegistry.OUTLINE_OFFSET_TOP);
    }

    public LengthPercent outlineOffsetRight() {
        return getValueSave(StylePropertyRegistry.OUTLINE_OFFSET_RIGHT);
    }

    public LengthPercent outlineOffsetBottom() {
        return getValueSave(StylePropertyRegistry.OUTLINE_OFFSET_BOTTOM);
    }

    public LengthPercent outlineOffsetLeft() {
        return getValueSave(StylePropertyRegistry.OUTLINE_OFFSET_LEFT);
    }

    /** Sets all four edges — the Java equivalent of the one-value {@code outline-offset} shorthand. */
    public GeneralGroup outlineOffset(LengthPercent offset) {
        set(StylePropertyRegistry.OUTLINE_OFFSET_TOP, offset);
        set(StylePropertyRegistry.OUTLINE_OFFSET_RIGHT, offset);
        set(StylePropertyRegistry.OUTLINE_OFFSET_BOTTOM, offset);
        set(StylePropertyRegistry.OUTLINE_OFFSET_LEFT, offset);
        return this;
    }

    public GeneralGroup outlineOffset(LengthPercent top, LengthPercent right,
                                      LengthPercent bottom, LengthPercent left) {
        set(StylePropertyRegistry.OUTLINE_OFFSET_TOP, top);
        set(StylePropertyRegistry.OUTLINE_OFFSET_RIGHT, right);
        set(StylePropertyRegistry.OUTLINE_OFFSET_BOTTOM, bottom);
        set(StylePropertyRegistry.OUTLINE_OFFSET_LEFT, left);
        return this;
    }

    public LengthPercent outlineWidth() {
        return getValueSave(StylePropertyRegistry.OUTLINE_WIDTH);
    }

    public GeneralGroup outlineWidth(LengthPercent width) {
        set(StylePropertyRegistry.OUTLINE_WIDTH, width);
        return this;
    }

    public OutlineStyle outlineStyle() {
        return getValueSave(StylePropertyRegistry.OUTLINE_STYLE);
    }

    /** The ring draws only with one: {@code outlineWidth} alone shows nothing. */
    public GeneralGroup outlineStyle(OutlineStyle style) {
        set(StylePropertyRegistry.OUTLINE_STYLE, style);
        return this;
    }

    /** The stroke ring's width as drawn: {@code outlineWidth}, or none while the style draws nothing. */
    public float drawnOutlineWidth() {
        return outlineStyle().draws() ? outlineWidth().resolve(0f) : 0f;
    }

    /** As painted: {@code currentcolor} resolved against {@link #color()}. */
    public int outlineColor() {
        return this.<StyleColor>getValueSave(StylePropertyRegistry.OUTLINE_COLOR).resolve(color());
    }

    public GeneralGroup outlineColor(int argb) {
        set(StylePropertyRegistry.OUTLINE_COLOR, StyleColor.of(argb));
        return this;
    }

    public int backgroundColor() {
        return getValueSave(StylePropertyRegistry.BACKGROUND_COLOR);
    }

    public GeneralGroup backgroundColor(int colorArgb) {
        set(StylePropertyRegistry.BACKGROUND_COLOR, colorArgb);
        return this;
    }

    public float opacity() {
        return getValueSave(StylePropertyRegistry.OPACITY);
    }

    public GeneralGroup opacity(float opacity) {
        set(StylePropertyRegistry.OPACITY, opacity);
        return this;
    }

    public int color() {
        return getValueSave(StylePropertyRegistry.COLOR);
    }

    /**
     * The first stroke layer's colour as drawn, {@code currentcolor} resolved against {@link #color()}: what an element
     * that draws one line (a scene marker) strokes it with.
     */
    public int stroke() {
        return strokeColor().colors().get(0).resolve(color());
    }

    /** One stroke layer of {@code argb}. */
    public GeneralGroup stroke(int argb) {
        return strokeColor(StrokeColorList.of(StyleColor.of(argb)));
    }

    public StrokeColorList strokeColor() {
        return getValueSave(StylePropertyRegistry.STROKE_COLOR);
    }

    public GeneralGroup strokeColor(StrokeColorList colors) {
        set(StylePropertyRegistry.STROKE_COLOR, colors);
        return this;
    }

    /** {@code stroke-image}'s layers, the first on top: a {@link CgUiImage.Layers} for more than one. */
    public CgUiImage strokeImage() {
        return getValueSave(StylePropertyRegistry.STROKE_IMAGE);
    }

    public GeneralGroup strokeImage(CgUiImage image) {
        set(StylePropertyRegistry.STROKE_IMAGE, image);
        return this;
    }

    /** The first stroke layer's width: an element that draws one line (a scene marker) takes it. */
    public LengthPercent strokeWidth() {
        return strokeWidths().at(0);
    }

    /** One stroke layer's width. */
    public GeneralGroup strokeWidth(LengthPercent width) {
        return strokeWidths(StrokeWidthList.of(width));
    }

    public StrokeWidthList strokeWidths() {
        return getValueSave(StylePropertyRegistry.STROKE_WIDTH);
    }

    public GeneralGroup strokeWidths(StrokeWidthList widths) {
        set(StylePropertyRegistry.STROKE_WIDTH, widths);
        return this;
    }

    public StrokeLinejoin strokeLinejoin() {
        return getValueSave(StylePropertyRegistry.STROKE_LINEJOIN);
    }

    public GeneralGroup strokeLinejoin(StrokeLinejoin join) {
        set(StylePropertyRegistry.STROKE_LINEJOIN, join);
        return this;
    }

    public PaintBreak strokeBreak() {
        return getValueSave(StylePropertyRegistry.STROKE_BREAK);
    }

    public GeneralGroup strokeBreak(PaintBreak span) {
        set(StylePropertyRegistry.STROKE_BREAK, span);
        return this;
    }

    public float strokeOpacity() {
        return getValueSave(StylePropertyRegistry.STROKE_OPACITY);
    }

    public GeneralGroup strokeOpacity(float opacity) {
        set(StylePropertyRegistry.STROKE_OPACITY, opacity);
        return this;
    }

    public PaintBlendList strokeBlendMode() {
        return getValueSave(StylePropertyRegistry.STROKE_BLEND_MODE);
    }

    public GeneralGroup strokeBlendMode(PaintBlendList blends) {
        set(StylePropertyRegistry.STROKE_BLEND_MODE, blends);
        return this;
    }

    public PaintOrder paintOrder() {
        return getValueSave(StylePropertyRegistry.PAINT_ORDER);
    }

    public GeneralGroup paintOrder(PaintOrder order) {
        set(StylePropertyRegistry.PAINT_ORDER, order);
        return this;
    }

    public StrokeAlign strokeAlign() {
        return getValueSave(StylePropertyRegistry.STROKE_ALIGN);
    }

    public GeneralGroup strokeAlign(StrokeAlign align) {
        set(StylePropertyRegistry.STROKE_ALIGN, align);
        return this;
    }

    public CgTextStyle.Raster textRaster() {
        return getValueSave(StylePropertyRegistry.TEXT_RASTER);
    }

    public GeneralGroup textRaster(CgTextStyle.Raster raster) {
        set(StylePropertyRegistry.TEXT_RASTER, raster);
        return this;
    }

    public StyleColor fillColor() {
        return getValueSave(StylePropertyRegistry.FILL_COLOR);
    }

    public GeneralGroup fillColor(StyleColor color) {
        set(StylePropertyRegistry.FILL_COLOR, color);
        return this;
    }

    /** {@code fill-image}'s layers, the first on top: a {@link CgUiImage.Layers} for more than one. */
    public CgUiImage fillImage() {
        return getValueSave(StylePropertyRegistry.FILL_IMAGE);
    }

    public GeneralGroup fillImage(CgUiImage image) {
        set(StylePropertyRegistry.FILL_IMAGE, image);
        return this;
    }

    public PaintBreak fillBreak() {
        return getValueSave(StylePropertyRegistry.FILL_BREAK);
    }

    public GeneralGroup fillBreak(PaintBreak span) {
        set(StylePropertyRegistry.FILL_BREAK, span);
        return this;
    }

    public float fillOpacity() {
        return getValueSave(StylePropertyRegistry.FILL_OPACITY);
    }

    public GeneralGroup fillOpacity(float opacity) {
        set(StylePropertyRegistry.FILL_OPACITY, opacity);
        return this;
    }

    public PaintBlend mixBlendMode() {
        return getValueSave(StylePropertyRegistry.MIX_BLEND_MODE);
    }

    public GeneralGroup mixBlendMode(PaintBlend blend) {
        set(StylePropertyRegistry.MIX_BLEND_MODE, blend);
        return this;
    }

    public PaintBlendList backgroundBlendMode() {
        return getValueSave(StylePropertyRegistry.BACKGROUND_BLEND_MODE);
    }

    public GeneralGroup backgroundBlendMode(PaintBlendList blends) {
        set(StylePropertyRegistry.BACKGROUND_BLEND_MODE, blends);
        return this;
    }

    public PaintBlendList fillBlendMode() {
        return getValueSave(StylePropertyRegistry.FILL_BLEND_MODE);
    }

    public GeneralGroup fillBlendMode(PaintBlendList blends) {
        set(StylePropertyRegistry.FILL_BLEND_MODE, blends);
        return this;
    }

    public GeneralGroup color(int color) {
        set(StylePropertyRegistry.COLOR, color);
        return this;
    }

    public float fontSize() {
        return getValueSave(StylePropertyRegistry.FONT_SIZE);
    }

    public GeneralGroup fontSize(float fontSize) {
        set(StylePropertyRegistry.FONT_SIZE, fontSize);
        return this;
    }

    /** CSS {@code font-weight} — inherited. Drawn by {@code UIText} only; see the registry entry. */
    public FontWeight fontWeight() {
        return getValueSave(StylePropertyRegistry.FONT_WEIGHT);
    }

    public GeneralGroup fontWeight(FontWeight weight) {
        set(StylePropertyRegistry.FONT_WEIGHT, weight);
        return this;
    }

    /** CSS {@code font-style} — inherited. Drawn by {@code UIText} only; see the registry entry. */
    public FontStyle fontStyle() {
        return getValueSave(StylePropertyRegistry.FONT_STYLE);
    }

    public GeneralGroup fontStyle(FontStyle style) {
        set(StylePropertyRegistry.FONT_STYLE, style);
        return this;
    }

    /** The computed {@code line-height}: turn it into pixels with {@code LineHeightValue.pixels}. */
    public float lineHeight() {
        return getValueSave(StylePropertyRegistry.LINE_HEIGHT);
    }

    /** A multiple of the font size, as CSS's unitless {@code line-height} is. */
    public GeneralGroup lineHeight(float lineHeight) {
        set(StylePropertyRegistry.LINE_HEIGHT, lineHeight);
        return this;
    }

    /** Text-insertion caret thickness, in logical px. */
    public float caretWidth() {
        return getValueSave(StylePropertyRegistry.CARET_WIDTH);
    }

    public GeneralGroup caretWidth(float caretWidth) {
        set(StylePropertyRegistry.CARET_WIDTH, caretWidth);
        return this;
    }

    /** As painted: {@code currentcolor} resolved against {@link #color()}. */
    public int caretColor() {
        return this.<StyleColor>getValueSave(StylePropertyRegistry.CARET_COLOR).resolve(color());
    }

    public GeneralGroup caretColor(int caretColor) {
        set(StylePropertyRegistry.CARET_COLOR, StyleColor.of(caretColor));
        return this;
    }

    /** Fill behind selected text — CSS's {@code ::selection { background-color }}. */
    public int selectionColor() {
        return getValueSave(StylePropertyRegistry.SELECTION_COLOR);
    }

    public GeneralGroup selectionColor(int selectionColor) {
        set(StylePropertyRegistry.SELECTION_COLOR, selectionColor);
        return this;
    }

    /** Paint-time nudge of the glyphs within their already-computed box. Never affects layout. */
    public LengthPercent textOffsetX() {
        return getValueSave(StylePropertyRegistry.TEXT_OFFSET_X);
    }

    public GeneralGroup textOffsetX(LengthPercent offset) {
        set(StylePropertyRegistry.TEXT_OFFSET_X, offset);
        return this;
    }

    /** @see #textOffsetX() */
    public LengthPercent textOffsetY() {
        return getValueSave(StylePropertyRegistry.TEXT_OFFSET_Y);
    }

    public GeneralGroup textOffsetY(LengthPercent offset) {
        set(StylePropertyRegistry.TEXT_OFFSET_Y, offset);
        return this;
    }

    /**
     * CSS's {@code transform} — a paint-time affine over this element and its subtree, applied on top
     * of layout without disturbing it. Hit-testing follows it automatically.
     *
     * @see com.crystalgui.ui.UIElement#setTransform(Transform)
     */
    public Transform transform() {
        return getValueSave(StylePropertyRegistry.TRANSFORM);
    }

    public GeneralGroup transform(Transform transform) {
        set(StylePropertyRegistry.TRANSFORM, transform == null ? Transform.IDENTITY : transform);
        return this;
    }

    /** The point {@link #transform()} scales and rotates about. Defaults to 50% — the element's centre. */
    public LengthPercent transformOriginX() {
        return getValueSave(StylePropertyRegistry.TRANSFORM_ORIGIN_X);
    }

    public GeneralGroup transformOriginX(LengthPercent origin) {
        set(StylePropertyRegistry.TRANSFORM_ORIGIN_X, origin);
        return this;
    }

    /** @see #transformOriginX() */
    public LengthPercent transformOriginY() {
        return getValueSave(StylePropertyRegistry.TRANSFORM_ORIGIN_Y);
    }

    public GeneralGroup transformOriginY(LengthPercent origin) {
        set(StylePropertyRegistry.TRANSFORM_ORIGIN_Y, origin);
        return this;
    }

    /** Both axes at once — the {@code transform-origin} shorthand's Java equivalent. */
    public GeneralGroup transformOrigin(LengthPercent x, LengthPercent y) {
        return transformOriginX(x).transformOriginY(y);
    }

    /** Fallback stack of font asset paths, primary first. */
    public List<String> fontFamily() {
        return getValueSave(StylePropertyRegistry.FONT_FAMILY);
    }

    public GeneralGroup fontFamily(List<String> paths) {
        set(StylePropertyRegistry.FONT_FAMILY, paths);
        return this;
    }

    /** CSS {@code font-palette}. */
    public String fontPalette() {
        return getValueSave(StylePropertyRegistry.FONT_PALETTE);
    }

    public GeneralGroup fontPalette(String palette) {
        set(StylePropertyRegistry.FONT_PALETTE, palette);
        return this;
    }

    /** CSS {@code font-variant-emoji}. */
    public CgFontVariantEmoji fontVariantEmoji() {
        return getValueSave(StylePropertyRegistry.FONT_VARIANT_EMOJI);
    }

    public GeneralGroup fontVariantEmoji(CgFontVariantEmoji variant) {
        set(StylePropertyRegistry.FONT_VARIANT_EMOJI, variant);
        return this;
    }

    public ZIndex zIndex() {
        return getValueSave(StylePropertyRegistry.Z_INDEX);
    }

    public Isolation isolation() {
        return getValueSave(StylePropertyRegistry.ISOLATION);
    }

    /** {@link Isolation#ISOLATE} makes the box a stacking context and does nothing else. */
    public GeneralGroup isolation(Isolation isolation) {
        set(StylePropertyRegistry.ISOLATION, isolation);
        return this;
    }

    /** A numbered {@code z-index}, which makes the box a stacking context. */
    public GeneralGroup zIndex(int zIndex) {
        set(StylePropertyRegistry.Z_INDEX, ZIndex.of(zIndex));
        return this;
    }

    /** Raw {@code overflow:} value — whether clipping happens at all. This is NOT the clip
     * mechanism to render/hit-test with; use {@code UIElement#resolveOverflowClip()} for that
     * (it auto-detects scissor vs mask from the element's actual resolved shape). */
    /** CSS `resize` — whether the user may drag this element's corner. @see Resize */
    public Resize resize() {
        return getValueSave(StylePropertyRegistry.RESIZE);
    }

    public GeneralGroup resize(Resize resize) {
        set(StylePropertyRegistry.RESIZE, resize);
        return this;
    }

    /** CSS {@code text-shadow}, a shadow list. Inherited. @see ShadowList */
    public ShadowList textShadow() {
        return getValueSave(StylePropertyRegistry.TEXT_SHADOW);
    }

    public GeneralGroup textShadow(ShadowList textShadow) {
        set(StylePropertyRegistry.TEXT_SHADOW, textShadow);
        return this;
    }

    /** CSS {@code box-shadow}, a shadow list. @see ShadowList */
    public ShadowList boxShadow() {
        return getValueSave(StylePropertyRegistry.BOX_SHADOW);
    }

    public GeneralGroup boxShadow(ShadowList shadows) {
        set(StylePropertyRegistry.BOX_SHADOW, shadows);
        return this;
    }

    /** Photoshop's Satin on this element's text and pictures: {@code satin}. */
    public Satin satin() {
        return getValueSave(StylePropertyRegistry.SATIN);
    }

    public GeneralGroup satin(Satin satin) {
        set(StylePropertyRegistry.SATIN, satin);
        return this;
    }

    /** Photoshop's Bevel &amp; Emboss on this element's text and pictures: {@code bevel}. */
    public Bevel bevel() {
        return getValueSave(StylePropertyRegistry.BEVEL);
    }

    public GeneralGroup bevel(Bevel bevel) {
        set(StylePropertyRegistry.BEVEL, bevel);
        return this;
    }

    /** Where the light is that {@code light()} shadows are cast from, in degrees: {@code light-angle}. */
    public float lightAngle() {
        return getValueSave(StylePropertyRegistry.LIGHT_ANGLE);
    }

    public GeneralGroup lightAngle(float degrees) {
        set(StylePropertyRegistry.LIGHT_ANGLE, degrees);
        return this;
    }

    /** The shadows of the picture this element shows: {@code picture-shadow}. */
    public ShadowList pictureShadow() {
        return getValueSave(StylePropertyRegistry.PICTURE_SHADOW);
    }

    public GeneralGroup pictureShadow(ShadowList shadows) {
        set(StylePropertyRegistry.PICTURE_SHADOW, shadows);
        return this;
    }

    /** CSS `text-align` -- inherited. @see TextAlign */
    public TextAlign textAlign() {
        return getValueSave(StylePropertyRegistry.TEXT_ALIGN);
    }

    public GeneralGroup textAlign(TextAlign align) {
        set(StylePropertyRegistry.TEXT_ALIGN, align);
        return this;
    }

    /** CSS `white-space`, wrapping half only -- inherited. @see WhiteSpace */
    public WhiteSpace whiteSpace() {
        return getValueSave(StylePropertyRegistry.WHITE_SPACE);
    }

    public GeneralGroup whiteSpace(WhiteSpace whiteSpace) {
        set(StylePropertyRegistry.WHITE_SPACE, whiteSpace);
        return this;
    }

    /** CSS `text-overflow` -- NOT inherited. @see TextOverflow */
    public TextOverflow textOverflow() {
        return getValueSave(StylePropertyRegistry.TEXT_OVERFLOW);
    }

    public GeneralGroup textOverflow(TextOverflow overflow) {
        set(StylePropertyRegistry.TEXT_OVERFLOW, overflow);
        return this;
    }

    /** CSS `cursor` -- inherited, initial `auto`. @see Cursor */
    public Cursor cursor() {
        return getValueSave(StylePropertyRegistry.CURSOR);
    }

    /** Shows {@code cursor} alone, taking away any picture a stylesheet gave it. */
    public GeneralGroup cursor(Cursor cursor) {
        set(StylePropertyRegistry.CURSOR, cursor);
        set(StylePropertyRegistry.CURSOR_IMAGE, CursorImages.NONE);
        return this;
    }

    public Overflow overflowX() {
        return getValueSave(StylePropertyRegistry.OVERFLOW_X);
    }

    public Overflow overflowY() {
        return getValueSave(StylePropertyRegistry.OVERFLOW_Y);
    }

    /** {@code overflow}: both axes. */
    public GeneralGroup overflow(Overflow overflow) {
        set(StylePropertyRegistry.OVERFLOW_X, overflow);
        set(StylePropertyRegistry.OVERFLOW_Y, overflow);
        return this;
    }

    public ScrollBehavior scrollBehavior() {
        return getValueSave(StylePropertyRegistry.SCROLL_BEHAVIOR);
    }

    public GeneralGroup scrollBehavior(ScrollBehavior behavior) {
        set(StylePropertyRegistry.SCROLL_BEHAVIOR, behavior);
        return this;
    }

    public float scrollDuration() {
        return getValueSave(StylePropertyRegistry.SCROLL_DURATION);
    }

    public GeneralGroup scrollDuration(float seconds) {
        set(StylePropertyRegistry.SCROLL_DURATION, seconds);
        return this;
    }

    public float tooltipDelay() {
        return getValueSave(StylePropertyRegistry.TOOLTIP_DELAY);
    }

    public GeneralGroup tooltipDelay(float seconds) {
        set(StylePropertyRegistry.TOOLTIP_DELAY, seconds);
        return this;
    }

    /** What is done to the element itself, everything in it as one picture. */
    public FilterList filter() {
        return getValueSave(StylePropertyRegistry.FILTER);
    }

    /**
     * <pre>{@code
     * g.filter(FilterList.of(FilterFunction.grayscale(1f), FilterFunction.brightness(0.6f)));
     * g.filter(FilterList.NONE);
     * }</pre>
     */
    public GeneralGroup filter(FilterList filter) {
        set(StylePropertyRegistry.FILTER, filter);
        return this;
    }

    /** What is done to whatever shows through, drawn UNDER this element's own background. */
    public CgBackdropFilter backdropFilter() {
        return getValueSave(StylePropertyRegistry.BACKDROP_FILTER);
    }

    public GeneralGroup backdropFilter(CgBackdropFilter filter) {
        set(StylePropertyRegistry.BACKDROP_FILTER, filter);
        return this;
    }

    public ClipPath clipPath() {
        return getValueSave(StylePropertyRegistry.CLIP_PATH);
    }

    public GeneralGroup clipPath(ClipPath clip) {
        set(StylePropertyRegistry.CLIP_PATH, clip);
        return this;
    }

    public CgUiImage maskImage() {
        return getValueSave(StylePropertyRegistry.MASK_IMAGE);
    }

    public GeneralGroup maskImage(CgUiImage image) {
        set(StylePropertyRegistry.MASK_IMAGE, image);
        return this;
    }

    public MaskComposite maskComposite() {
        return getValueSave(StylePropertyRegistry.MASK_COMPOSITE);
    }

    public GeneralGroup maskComposite(MaskComposite composite) {
        set(StylePropertyRegistry.MASK_COMPOSITE, composite);
        return this;
    }

    // ── mask geometry longhands — same trio as overlay above, same semantics ─────────────────────

    public LayerList<BoxOrigin> maskOrigin() {
        return getValueSave(StylePropertyRegistry.MASK_ORIGIN);
    }

    /** One value for each mask layer, the list repeated: a single value is every layer's. */
    public GeneralGroup maskOrigin(BoxOrigin... layers) {
        set(StylePropertyRegistry.MASK_ORIGIN, LayerList.of(layers));
        return this;
    }

    public LayerList<DrawableFit> maskSize() {
        return getValueSave(StylePropertyRegistry.MASK_SIZE);
    }

    /** One value for each mask layer, the list repeated: a single value is every layer's. */
    public GeneralGroup maskSize(DrawableFit... layers) {
        set(StylePropertyRegistry.MASK_SIZE, LayerList.of(layers));
        return this;
    }

    public LayerList<DrawableAlign> maskPosition() {
        return getValueSave(StylePropertyRegistry.MASK_POSITION);
    }

    /** One value for each mask layer, the list repeated: a single value is every layer's. */
    public GeneralGroup maskPosition(DrawableAlign... layers) {
        set(StylePropertyRegistry.MASK_POSITION, LayerList.of(layers));
        return this;
    }

    public LengthPercent maskOffset() {
        return getValueSave(StylePropertyRegistry.MASK_OFFSET);
    }

    public GeneralGroup maskOffset(LengthPercent offset) {
        set(StylePropertyRegistry.MASK_OFFSET, offset);
        return this;
    }

    /** Uniform circular radius on all 4 corners (px) — the common case. For per-corner/elliptical
     * control, set the 8 {@link com.crystalgui.style.property.visual.border.BorderRadiusProperties}
     * longhands directly, or use the {@code border-radius:} stylesheet shorthand. */
    public GeneralGroup borderRadius(float radiusPx) {
        var px = com.crystalgui.style.property.visual.border.LengthPercent.px(radiusPx);
        set(com.crystalgui.style.property.visual.border.BorderRadiusProperties.TOP_LEFT_X, px);
        set(com.crystalgui.style.property.visual.border.BorderRadiusProperties.TOP_LEFT_Y, px);
        set(com.crystalgui.style.property.visual.border.BorderRadiusProperties.TOP_RIGHT_X, px);
        set(com.crystalgui.style.property.visual.border.BorderRadiusProperties.TOP_RIGHT_Y, px);
        set(com.crystalgui.style.property.visual.border.BorderRadiusProperties.BOTTOM_RIGHT_X, px);
        set(com.crystalgui.style.property.visual.border.BorderRadiusProperties.BOTTOM_RIGHT_Y, px);
        set(com.crystalgui.style.property.visual.border.BorderRadiusProperties.BOTTOM_LEFT_X, px);
        set(com.crystalgui.style.property.visual.border.BorderRadiusProperties.BOTTOM_LEFT_Y, px);
        return this;
    }

    /** {@code border-style}: every side. A side draws only with one, and is 3px wide where no width is set. */
    public GeneralGroup borderStyle(BorderStyle style) {
        set(StylePropertyRegistry.BORDER_TOP_STYLE, style);
        set(StylePropertyRegistry.BORDER_RIGHT_STYLE, style);
        set(StylePropertyRegistry.BORDER_BOTTOM_STYLE, style);
        set(StylePropertyRegistry.BORDER_LEFT_STYLE, style);
        return this;
    }

    /** {@code border-color}: every side. */
    public GeneralGroup borderColor(int colorArgb) {
        StyleColor c = StyleColor.of(colorArgb);
        set(StylePropertyRegistry.BORDER_TOP_COLOR, c);
        set(StylePropertyRegistry.BORDER_RIGHT_COLOR, c);
        set(StylePropertyRegistry.BORDER_BOTTOM_COLOR, c);
        set(StylePropertyRegistry.BORDER_LEFT_COLOR, c);
        return this;
    }

    /** As painted: {@code currentcolor} resolved against {@link #color()}. */
    public int borderTopColor() {
        return this.<StyleColor>getValueSave(StylePropertyRegistry.BORDER_TOP_COLOR).resolve(color());
    }

    public GeneralGroup borderTopColor(int colorArgb) {
        set(StylePropertyRegistry.BORDER_TOP_COLOR, StyleColor.of(colorArgb));
        return this;
    }

    /** As painted: {@code currentcolor} resolved against {@link #color()}. */
    public int borderBottomColor() {
        return this.<StyleColor>getValueSave(StylePropertyRegistry.BORDER_BOTTOM_COLOR).resolve(color());
    }

    public GeneralGroup borderBottomColor(int colorArgb) {
        set(StylePropertyRegistry.BORDER_BOTTOM_COLOR, StyleColor.of(colorArgb));
        return this;
    }

    /** As painted: {@code currentcolor} resolved against {@link #color()}. */
    public int borderLeftColor() {
        return this.<StyleColor>getValueSave(StylePropertyRegistry.BORDER_LEFT_COLOR).resolve(color());
    }

    public GeneralGroup borderLeftColor(int colorArgb) {
        set(StylePropertyRegistry.BORDER_LEFT_COLOR, StyleColor.of(colorArgb));
        return this;
    }

    /** As painted: {@code currentcolor} resolved against {@link #color()}. */
    public int borderRightColor() {
        return this.<StyleColor>getValueSave(StylePropertyRegistry.BORDER_RIGHT_COLOR).resolve(color());
    }

    public GeneralGroup borderRightColor(int colorArgb) {
        set(StylePropertyRegistry.BORDER_RIGHT_COLOR, StyleColor.of(colorArgb));
        return this;
    }

    public List<TransitionSpec> transition() {
        return getValueSave(StylePropertyRegistry.TRANSITION);
    }

    /** Parses a CSS-{@code transition}-shorthand string — see {@link TransitionSpec} for the grammar. */
    public GeneralGroup transition(String raw) {
        set(StylePropertyRegistry.TRANSITION, TransitionSpec.parse(raw));
        return this;
    }

    public GeneralGroup transition(List<TransitionSpec> specs) {
        set(StylePropertyRegistry.TRANSITION, specs);
        return this;
    }

}
