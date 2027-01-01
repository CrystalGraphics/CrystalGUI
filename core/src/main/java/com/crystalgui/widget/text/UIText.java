package com.crystalgui.widget.text;

import com.crystalgui.widget.overlay.OverflowTips;
import com.crystalgui.render.image.CgUiImagePainter;
import com.crystalgui.style.property.visual.shadow.ShadowList;
import com.crystalgui.ui.box.InlineText;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.event.MouseEvent;
import com.crystalgui.style.property.visual.UserSelect;
import com.crystalgui.ui.data.UiDataKeys;
import com.crystalgui.core.data.DataKey;
import com.crystalgui.core.data.DataProvider;
import com.crystalgui.ui.service.SelectableText;
import com.crystalgui.ui.box.TextHit;
import com.crystalgui.ui.box.SelectionPaint;
import com.crystalgui.ui.box.TextLine;
import com.crystalgraphics.text.unicode.CgGraphemes;
import com.crystalgraphics.api.vector.CgCornerRadii;
import com.crystalgraphics.text.layout.CgWebLineBreaks;
import com.crystalgraphics.api.text.CgCjkRules;
import com.crystalgraphics.api.text.CgDecorationLook;
import com.crystalgraphics.api.text.CgDecorationRules;
import com.crystalgui.style.property.visual.text.TextCombineUpright;
import com.crystalgui.style.property.visual.text.CjkValues;
import com.crystalgui.style.property.visual.text.TextEmphasis;
import com.crystalgui.style.property.visual.text.DecorationInset;
import com.crystalgraphics.api.text.CgHyphens;
import com.crystalgui.style.property.visual.text.Hyphenate;
import com.crystalgraphics.api.text.CgTextDirection;
import com.crystalgraphics.api.text.CgTextFlow;
import com.crystalgui.style.property.visual.text.LineClamp;
import com.crystalgui.style.property.visual.text.TextAlignLast;
import com.crystalgui.style.property.visual.text.TextIndent;
import com.crystalgui.style.property.visual.text.TabSize;
import com.crystalgui.style.property.visual.text.TextWrapStyle;
import com.crystalgui.ui.dom.GeneratedBox;
import com.crystalgraphics.api.text.CgDecorationStyle;
import com.crystalgraphics.api.text.CgWordBreak;
import com.crystalgui.style.property.visual.text.OverflowWrap;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.style.property.visual.text.GeneratedContent;
import com.crystalgui.style.property.visual.text.TextTransform;
import com.crystalgraphics.api.text.CgFontPalette;
import com.crystalgui.style.property.visual.text.TextAlign;
import com.crystalgui.style.property.visual.text.LineHeightValue;
import com.crystalgui.style.sheet.FontPalettes;
import com.crystalgui.ui.service.FrameScheduler;
import com.crystalgui.render.effect.CssEffects;
import com.crystalgui.ui.dom.UINode;
import com.crystalgui.style.property.visual.text.FontStyle;
import com.crystalgui.style.property.visual.text.FontWeight;
import com.crystalgui.style.property.visual.text.WhiteSpace;
import com.crystalgraphics.api.font.CgFont;
import com.crystalgraphics.api.font.CgFontFamily;
import com.crystalgraphics.api.font.CgFontFamilyGroup;
import com.crystalgraphics.api.font.CgFontMetrics;
import com.crystalgraphics.api.emoji.CgEmojiPacks;
import com.crystalgraphics.api.emoji.CgEmojiTokens;
import com.crystalgraphics.api.text.CgShapedParagraph;
import com.crystalgraphics.api.text.CgTextAlign;
import com.crystalgraphics.api.text.CgShapedRun;
import com.crystalgraphics.api.text.CgStyleSpan;
import com.crystalgraphics.api.text.CgStyledText;
import com.crystalgraphics.api.text.CgFontVariantEmoji;
import com.crystalgraphics.api.text.CgTextDecoration;
import com.crystalgraphics.api.text.CgTextLayout;
import com.crystalgraphics.text.layout.CgTextHits;
import java.util.function.Consumer;
import com.crystalgraphics.text.cache.CgFontRegistry;
import com.crystalgraphics.text.render.CgTextDraw;
import com.crystalgui.core.property.Property;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.render.text.CssTextStyle;
import com.crystalgui.render.text.ElementFont;
import com.crystalgui.style.property.visual.table.TableDisplay;
import com.crystalgui.style.property.visual.text.VerticalAlign;
import com.crystalgui.render.text.FontFamilyCache;
import com.crystalgui.style.ComputedStyle;
import com.crystalgui.style.GeneralGroup;
import com.crystalgui.style.HighlightStyle;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.property.visual.color.StyleColor;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.compat.WebCompat;
import com.crystalgui.style.property.visual.text.TextSecurity;
import com.crystalgui.style.property.visual.text.TextDecorationLine;
import com.crystalgui.style.property.visual.text.TextOverflow;
import com.crystalgraphics.api.text.CgTextOrientation;
import com.crystalgui.style.property.layout.WritingMode;
import com.crystalgui.ui.box.Box;
import dev.vfyjxf.taffy.geometry.FloatRect;
import org.joml.Vector2f;
import com.crystalgui.render.InkOverflow;
import com.crystalgui.style.property.visual.inline.InlineDisplay;
import com.crystalgui.ui.box.Measurable;
import com.crystalgui.ui.contract.State;
import com.crystalgui.ui.contract.StateTypes;
import com.crystalgui.ui.contract.WidgetContract;
import com.crystalgui.ui.contract.WidgetContracts;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.text.HighlightRegistry;
import com.crystalgui.text.TextRange;
import dev.vfyjxf.taffy.style.BoxSizing;
import dev.vfyjxf.taffy.style.LengthPercentageAuto;
import dev.vfyjxf.taffy.style.TaffyDimension;
import dev.vfyjxf.taffy.style.TaffyPosition;
import dev.vfyjxf.taffy.style.TaffyDirection;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.EnumSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import javax.annotation.Nullable;

/**
 * A run of text — the engine's one text leaf, and the widget layer's label.
 *
 * <p>{@code <text>}. Wrapping, ellipsis, {@code ::highlight()} bands, {@code text-decoration},
 * synthetic bold/italic and a text shadow, over a retained {@link CgShapedParagraph} that is rebuilt
 * only when something it was shaped for has actually changed.</p>
 *
 * <h3>It ANSWERS the layout engine; it does not argue with it</h3>
 *
 * <p>This is the merge of the old {@code UIText} with M5's {@code UIText} (D15), and the whole of
 * the difference is one interface. The old one could not be measured — the layout engine's flex-wrap
 * path passed {@code NaN} for a leaf's own width — so it laid out, re-measured against the box that
 * had settled, and pushed a width and a height back into the cascade at {@code IMPORTANT} origin,
 * hoping to converge. About four hundred lines of that file existed to make the loop terminate, and
 * three separate escape hatches existed for when it did not.</p>
 *
 * <p>The fork fixed the measure path ({@code taffy/MODIFICATIONS.md} #1), so this implements
 * {@link Measurable} and is asked the question directly: <em>given this width, how tall are you?</em>
 * One pass, nothing written back. What that deletes is worth naming, because each was a real defect
 * with a real invariant behind it:</p>
 *
 * <ul>
 *   <li><b>{@code selfSizesWidth}</b>, decided once from whether the box measured zero on the first
 *       post-attachment pass — a race against an ancestor's not-yet-converged layout, latched for the
 *       element's life. A graph node's title latched {@code false} against a placeholder width and
 *       truncated for good; an activity badge latched {@code true} against an unmeasured box, pushed
 *       {@code width: 0} at IMPORTANT, and had never once been visible.</li>
 *   <li><b>{@code forceSelfSizeWidth()} and {@code neverSelfSizeWidth()}</b>, the two hatches for
 *       callers who knew the answer and could not state it. Min-content and max-content are questions
 *       the engine asks per layout now, so there is no latch to pre-empt.</li>
 *   <li><b>{@code invalidateMeasurement()}</b> and the deadlock it was named for: withdrawing the
 *       pushed size made the box resolve to zero, and zero-in-zero-out is not a geometry change, so
 *       nothing ever asked again.</li>
 * </ul>
 *
 * <h3>Ordinary labels stay on the unspanned path, and that is load-bearing</h3>
 *
 * <p>A span boundary is a shaping-run boundary, so styled text loses the kerning across it and sits a
 * fraction of a pixel differently. {@link #shape} therefore takes {@code CgTextLayout.of(text,
 * family)} verbatim whenever nothing needs a span — no highlight resolves to anything, no decoration,
 * no synthetic face — which is every label in the engine that is not code or a search result.</p>
 */
public final class UIText extends UIElement implements Measurable, GeneratedBox, SelectableText, InlineText, TextLine.Lines {

    public static final Name NAME = Name.of("text");

    public static final State<UIText, String> TEXT =
            State.<UIText, String>of("text", StateTypes.STRING, UIText::getText, UIText::setText, "")
                    .backedBy(text -> text.text)
                    .omittedWhen("")
                    .described(State.Hint.MULTILINE)
                    .describedAs("The text shown.");

    /** Registered by {@link com.crystalgui.widget.Widgets}. @see com.crystalgui.ui.dom.NodeKinds */
    public static final WidgetContract<UIText> CONTRACT = WidgetContracts.register(
            WidgetContract.of(UIText.class, "text")
                    .state(TEXT)
                    .primary(TEXT)
                    .build());

    /**
     * Marks a run as <b>coloured by a syntax scheme</b> — what every {@code ::highlight(<capture>)}
     * rule in a scheme is scoped to.
     *
     * <p>Here rather than on the editor, which is no longer the only thing that draws code: a
     * documentation popup's declaration line carries it, and so does a sample inside a rendered doc
     * comment. The class marks a TEXT element, so this is the type that should name it — and a
     * general-purpose widget must not import the editor to say that its text is code.</p>
     */
    public static final String SYNTAX_CLASS = "syntax-text";

    /** {@link #minContentWidth}, NaN until asked for. */
    private float minContent = Float.NaN;

    private static final int ELLIPSIS_CODE_POINT = 0x2026;
    private static final String ELLIPSIS = String.valueOf((char) ELLIPSIS_CODE_POINT);
    private static final String ELLIPSIS_FALLBACK = "...";

    /** Text content — bindable, reusing the data binding the rest of the engine uses. */
    public final Property<String> text = new Property<>("");

    /**
     * Named ranges, styled from CSS via {@code ::highlight(name)}.
     *
     * <p>Empty for ordinary labels, which is the common case and the one that must stay on the
     * unspanned shaping path.</p>
     */
    private final HighlightRegistry highlights =
            new HighlightRegistry(registry -> invalidateShaping());

    /** As when a scheme's colours are edited: the ranges stay, and what they are drawn with does not. */
    @Override
    public void highlightStylesChanged() {
        super.highlightStylesChanged();
        if (!highlights.entries().isEmpty()) invalidateShaping();
    }

    // ── The retained paragraph, and everything it was shaped for ─────────────
    //
    // The memo key is every input to shaping, and each entry earned its place. Text and family are
    // obvious. DECORATIONS became a span the day `text-decoration-line` started painting, so an
    // underline appearing on :hover would otherwise never re-shape and simply never draw. HIGHLIGHTS
    // are their RESOLVED styles rather than their names, because a highlight's colour comes from the
    // cascade -- a theme switch or a `:hover` on this element changes it with nothing here touched.

    @Nullable
    private CgShapedParagraph paragraph;
    @Nullable
    private String shapedText;

    /** Whether {@code <namespace:name>} tokens draw as their pictures. @see #setEmojiPictures */
    private boolean emojiPictures = true;
    /** The packs {@link #paragraph} was shaped against: 0 where its text can hold no token. */
    private int shapedPacks;
    private final FrameScheduler.StoppingHook packWatch = (delta, self) -> { if (!watchPacks()) self.disconnect(); };
    @Nullable
    private CgFontFamily shapedFamily;
    private Map<String, HighlightStyle> shapedHighlights = Collections.emptyMap();
    private Set<TextDecorationLine> shapedDecorations = Collections.emptySet();

    /** The decoration colour the retained paragraph's spans were built with. */
    private int shapedDecorationColor;
    private FontWeight shapedWeight;
    private FontStyle shapedFontStyle;
    private TextAlign shapedAlign;
    private float shapedLineHeight;
    private float shapedPixels;
    private float shapedLetterSpacing, shapedWordSpacing;
    private CgWordBreak shapedWordBreak;
    private OverflowWrap shapedOverflowWrap;
    private LineClamp shapedClamp;
    private CgTextFlow shapedFlow;
    private int shapedMaxLines;
    private TabSize shapedTab;
    private float shapedThickness, shapedUnderlineOffset, shapedInsets;
    private CgDecorationStyle shapedDecorationStyle;
    private CgFontPalette shapedPalette;

    /**
     * The highlight that won each character, or null.
     *
     * <p>Built by {@link #toCgSpans} rather than recomputed, so a band and the glyph colour under it
     * cannot disagree about which range won where two overlap.</p>
     */
    @Nullable
    private HighlightStyle[] highlightPerChar;

    // ── The ellipsis memo ────────────────────────────────────────────────────
    //
    // Every input the answer depends on, because the binary search below is genuinely expensive and
    // runs EVERY FRAME a label is truncating: unlike the wrapping path there is no retained paragraph
    // to memoise it, so it is a full set of shaping passes per label per frame.

    @Nullable
    private String truncated;
    @Nullable
    private String truncatedForText;
    @Nullable
    private CgFontFamily truncatedForFamily;
    private float truncatedForWidth = Float.NaN;

    /**
     * The last few widths this node was asked to measure at, oldest first — a diagnostic.
     *
     * <p><b>Bounded</b>, and that is not tidiness: a measure runs per layout pass and a layout pass
     * runs per frame, so an unbounded list is a {@code Float} per frame per label retained for the
     * life of the tree. A window is all any reader wants — the questions asked of it are "was it
     * measured at all" and "what was it last asked", and the several entries in between are the
     * min-content/max-content pair the engine asks for on one pass.</p>
     */
    private final Deque<Float> measuredAt = new ArrayDeque<>();

    /** How many widths {@link #measuredAt} keeps. One layout pass contributes at most two. */
    private static final int MEASURE_HISTORY = 8;

    public UIText() {
        this("");
    }

    public UIText(@Nullable String initialText) {
        super(NAME);
        text.set(initialText == null ? "" : initialText);
        setHasText(!text.get().isEmpty());
        text.changed.connect((from, to) -> {
            setHasText(to != null && !to.isEmpty());
            invalidateShaping();
            // The text IS state, and notifyStateChanged walks out of every enclosing shadow tree -- so
            // a composite's label dirties the COMPOSITE, whose contract carries the text, rather than a
            // node no peer has heard of.
            notifyStateChanged();
            UIDocument shownIn = document();
            if (shownIn != null) shownIn.textChanged();
        });
    }

    // ── Content ──────────────────────────────────────────────────────────────

    /**
     * Words of a page, as a browser's text node is: no rule chooses it, {@code :nth-child()} does not count it, and it
     * looks as the element it is in says.
     *
     * <pre>{@code
     * paragraph.append(UIText.node("Some words, "));
     * paragraph.append(emphasis);
     * }</pre>
     */
    public static UIText node(String text) {
        UIText made = new UIText(text);
        made.becomeTextNode();
        return made;
    }

    public String getText() {
        return text.get();
    }

    /** {@link #getText()}, spelled the way a node reads. Both, because both are used. */
    public String text() {
        return text.get();
    }

    public UIText setText(@Nullable String value) {
        text.set(value == null ? "" : value);
        return this;
    }

    /** Named ranges to style through {@code ::highlight(name)}. */
    public HighlightRegistry highlights() {
        return highlights;
    }

    // ── Measuring ────────────────────────────────────────────────────────────

    /**
     * Given a width, how big is this text.
     *
     * <p>{@code max-width} is folded in because the layout engine clamps the RESULT of a measure
     * against it and does not pass it in — for an ordinary box those are the same thing, and for a
     * text leaf they are not: measured unbounded the paragraph is one line however long, the clamp
     * makes the BOX narrow, and the glyphs run out of it. A tooltip laid its whole sentence on one
     * line with {@code max-width: 170px} and {@code white-space: normal} both perfectly correct.</p>
     *
     * <p>A PERCENT max-width is ignored: it resolves against a containing block a measure does not
     * have, and guessing is worse than the long line.</p>
     */
    @Override
    public Size measure(Constraints constraints) {
        // Upright in its vertical line: an em across it and a line along it, however wide the text. Said in the
        // line's own space, as every turned box is measured
        if (combined()) {
            if (content().isEmpty()) return Size.ZERO;
            float line = ensureShaped().layout(0f, 0f).totalHeight();
            return new Size(line, getStyle().getGeneralGroup().fontSize());
        }
        float width = constraints.wrapWidth();
        boolean wraps = wraps();
        if (Float.isNaN(width)) width = wraps && constraints.wantsMinContentWidth() ? minContentWidth() : 0f;
        // No room at all still wraps at its words; the layout reads 0 as no limit
        else if (width == 0f && constraints.hasKnownWidth()) width = minContentWidth();
        if (!wraps) width = 0f;   // one line however long; the ellipsis happens at paint

        // ONLY WHILE WRAPPING. `max-width` caps the BOX; it is not a wrap width, and applying it to
        // a `nowrap` run undoes the line above -- zero means "one line", and the clamp read zero as
        // "unconstrained, so use the max" and wrapped at it. The text is then supposed to overflow a
        // box the cap still holds at 80px, which is what the covering test asserts on both counts.
        //
        // AND IT IS A BORDER-BOX NUMBER, while a wrap width is content space. Under this engine's
        // default `box-sizing` the cap holds the padding too, so a padded element wrapped at more room
        // than it has: a 240px javadoc table cell with 6px either side measured two lines at 240 and
        // was laid out in 228, where the text needs three -- the third drawn below the cell, over
        // whatever follows the table. A known or available width needs no such correction: the engine
        // passes those in content space already.
        TaffyDimension max = computedStyle().get(LayoutProperties.MAX_WIDTH);
        if (wraps && max != null && max.isLength() && max.getValue() > 0f) {
            float cap = max.getValue()
                    - (computedStyle().get(LayoutProperties.BOX_SIZING) == BoxSizing.BORDER_BOX
                            ? horizontalEdges() : 0f);
            if (cap > 0f && (width <= 0f || width > cap)) width = cap;
        }

        measuredAt.addLast(width);
        while (measuredAt.size() > MEASURE_HISTORY) measuredAt.removeFirst();

        if (content().isEmpty()) return Size.ZERO;
        // The room offered can be its own width back, a hair less for the sums done on the way
        CgTextLayout laid = ensureShaped().layout(width > 0f ? unrounded(width) : 0f, 0f);
        // a space hanging past the wrap width takes no room
        float inked = width > 0f ? Math.min(laid.totalWidth(), width) : laid.totalWidth();
        CgFontMetrics metrics = laid.metrics();
        ListSymbol symbol = ListSymbol.of(this);
        if (symbol != null) {
            inked = symbol.width(metrics.getAscender(), getStyle().getGeneralGroup().fontSize(), ListSymbol.inside(this));
        }
        return new Size(inked, Math.max(0f, laid.totalHeight() - trimStart(metrics) - trimEnd(metrics)));
    }

    @Override
    public String readText() {
        return unsized() ? "" : ownContent(true);
    }

    @Override
    public int inlineOffset(boolean afterSpace) {
        content();
        String piece = lead + ownContent(true) + trail;
        return lead.length() - (inlineContent(afterSpace).length() < piece.length() ? 1 : 0);
    }

    @Override
    public String inlineContent(boolean afterSpace) {
        content();      // brings `lead` and `trail` up to date
        if (unsized()) return "";
        String piece = lead + ownContent(true) + trail;
        String mode = computedStyle().get(WebCompat.WHITE_SPACE_COLLAPSE);
        boolean kept = mode.equals("preserve") || mode.equals("break-spaces");
        return afterSpace && !kept && piece.startsWith(" ") ? piece.substring(1) : piece;
    }

    @Override
    public List<CgStyleSpan> inlineSpans(int at, String content) {
        int length = content.length();
        CgFontFamilyGroup fonts = resolveGroup();
        int color = getStyle().getGeneralGroup().color();
        // A paragraph has one palette, its first text's, so each text's spans name their own
        CgFontPalette palette = FontPalettes.resolve(getStyle().getGeneralGroup().fontPalette(),
                getStyle().getGeneralGroup().fontFamily());
        // Highlights count from the text with its ends trimmed
        int shift = content.startsWith(" ") ? 1 : 0;
        List<CgStyleSpan> spans = toCgSpans(resolveHighlightStyles(), content().length());
        if (spans.isEmpty()) shift = 0;
        List<CgStyleSpan> out = new ArrayList<>(spans.size() + 2);
        int covered = 0;
        for (CgStyleSpan span : spans) {
            int start = Math.min(length, span.start() + shift), end = Math.min(length, span.end() + shift);
            if (start >= end) continue;
            if (start > covered) out.add(plain(at + covered, at + start, fonts, color, palette));
            out.add(span.toBuilder().start(at + start).end(at + end).argbColor(span.argbColor() == 0 ? color : span.argbColor())
                    .family(fonts).palette(palette).decorationLook(decorationLook()).build());
            covered = end;
        }
        if (covered < length) out.add(plain(at + covered, at + length, fonts, color, palette));
        return out;
    }

    /** A span in this element's own style: what no highlight covers, its end spaces among them. */
    private CgStyleSpan plain(int start, int end, CgFontFamilyGroup fonts, int color, CgFontPalette palette) {
        FontStyle style = getStyle().getGeneralGroup().fontStyle();
        return CgStyleSpan.builder().start(start).end(end).weight(drawnWeight().value()).italic(style.italic()).oblique(style.angle())
                .decorations(toCgDecorations(ownDecorations())).argbColor(color).decorationArgb(ownDecorationColor())
                .family(fonts).palette(palette).decorationLook(decorationLook()).build();
    }

    /** How this text's lines are drawn, which the others in its paragraph can draw another way. */
    private CgDecorationLook decorationLook() {
        return new CgDecorationLook(decorationStyle(), ownDecorationThickness(), underlineAt(), decorationRules());
    }

    @Override
    public void inlineDraw(CgUiPaintContext ctx, CgTextLayout paragraph, float x, float y, List<Shadowed> shadows) {
        if (font.hidesText(this)) return;
        long degradedBefore = ctx.canvas().degradedDraws();
        var general = getStyle().getGeneralGroup();
        CgFontFamily family = resolveFamily();
        CgTextDraw draw = ctx.canvas().textDraw().layout(paragraph).family(family).at(x, onPixel(ctx, y));
        if (shadows.isEmpty()) {
            textStyle.applyTo(draw, family, general, computedStyle(), general.color(), List.of(), null,
                    ctx.textBehind());
        } else {
            List<HighlightStyle> styles = new ArrayList<>(shadows.size());
            for (Shadowed each : shadows) styles.add(HighlightStyle.shadowOnly(each.shadow()));
            int[] scopes = new int[paragraph.baked().glyphCount()];
            Arrays.fill(scopes, -1);
            int glyph = 0;
            for (List<CgShapedRun> line : paragraph.lines()) {
                for (CgShapedRun run : line) {
                    int count = run.bakedGlyphCount();
                    for (int i = 0; i < shadows.size(); i++) {
                        if (run.sourceStart() >= shadows.get(i).start() && run.sourceStart() < shadows.get(i).end()) {
                            Arrays.fill(scopes, glyph, Math.min(scopes.length, glyph + count), i);
                        }
                    }
                    glyph += count;
                }
            }
            textStyle.applyTo(draw, family, general, computedStyle(), general.color(), styles, scopes, ctx.textBehind());
        }
        ctx.spanBehind(draw);
        draw.submit();
        if (ctx.canvas().degradedDraws() != degradedBefore) repaint();
    }

    @Override
    public ShadowList inlineShadow() {
        return getStyle().getGeneralGroup().textShadow();
    }

    @Override
    public CgTextLayout.Request inlineRequest(CgStyledText paragraph) {
        return styled(CgTextLayout.of(paragraph, resolveGroup()));
    }

    @Override
    public float baseline(float width) {
        if (content().isEmpty()) return Float.NaN;
        CgTextLayout laid = ensureShaped().layout(wraps() ? width : 0f, 0f);
        CgFontMetrics metrics = laid.metrics();
        // A line is as tall as every font in it: a fallback one's letters can start higher than the element's own
        float[] ascents = laid.baked().lineAscent();
        // the half-leading paintContent hangs the text by
        return halfLeading(metrics) + (ascents.length == 0 ? metrics.getAscender() : ascents[0]) - trimStart(metrics);
    }

    @Override
    public float lastBaseline(float width) {
        float first = baseline(width);
        if (Float.isNaN(first)) return first;
        CgTextLayout laid = ensureShaped().layout(wraps() ? width : 0f, 0f);
        return first + Math.max(0, laid.lines().size() - 1) * lineBox(laid.metrics());
    }

    private float halfLeading(CgFontMetrics metrics) {
        return metrics.halfLeading(lineBox(metrics), wholePixels());
    }

    /**
     * Device pixels per CSS pixel where line metrics are whole pixels, as Blink's are; 0 where
     * {@code pixel-snap} is {@code none}.
     */
    private float wholePixels() {
        if (!getStyle().wholePixels()) return 0f;
        Box box = box();
        return box == null ? 1f : box.zoom();
    }

    /** What {@code text-box-trim} cuts from above the first line: down to the edge {@code text-box-edge} names. */
    private float trimStart(CgFontMetrics metrics) {
        if (!trimmed(true)) return 0f;
        return computedStyle().get(StylePropertyRegistry.TEXT_BOX_EDGE)
                .above(halfLeading(metrics), metrics.getAscender(), metrics.getCapHeight(), metrics.getXHeight());
    }

    /** What it cuts from below the last. */
    private float trimEnd(CgFontMetrics metrics) {
        if (!trimmed(false)) return 0f;
        return computedStyle().get(StylePropertyRegistry.TEXT_BOX_EDGE)
                .below(lineBox(metrics), halfLeading(metrics), metrics.getAscender(), metrics.getDescender());
    }

    /** By its own {@code text-box-trim}, or a block's that it starts or ends. */
    private boolean trimmed(boolean start) {
        Box box = box();
        return box != null && box.trimsText(start);
    }

    @Override
    protected void blockTrimChanged() {
        invalidateShaping();
    }

    /**
     * How far down the lines are drawn from the content box's top: up by what is trimmed, and by
     * {@code vertical-align}, which places the lines in a table cell and elsewhere moves them off the baseline.
     */
    private float lineShift(Box box, CgTextLayout layout) {
        CgFontMetrics metrics = layout.metrics();
        float shift = -trimStart(metrics);
        VerticalAlign align = computedStyle().get(StylePropertyRegistry.VERTICAL_ALIGN);
        if (align.equals(VerticalAlign.BASELINE)) return shift;
        if (computedStyle().get(StylePropertyRegistry.TABLE_DISPLAY) != TableDisplay.CELL) {
            return shift + align.shift(getStyle().getGeneralGroup().fontSize(), lineBox(metrics));
        }
        float room = box.height() - box.border().top - box.padding().top - box.border().bottom - box.padding().bottom
                - (layout.totalHeight() - trimStart(metrics) - trimEnd(metrics));
        String keyword = align.keyword() == null ? "" : align.keyword();
        return shift + (keyword.equals("middle") ? room / 2f : keyword.equals("bottom") ? room : 0f);
    }

    private float lineBox(CgFontMetrics metrics) {
        float set = lineHeightPx();
        return set > 0f ? set : metrics.getLineHeight();
    }

    /**
     * The padding and border this element's own style puts either side of its content.
     *
     * <p>Lengths only: a percentage resolves against the containing block, which a measure has never
     * seen, so one contributes nothing rather than a guess. {@code auto} is zero, as it is for padding
     * everywhere.</p>
     */
    private float horizontalEdges() {
        return edge(LayoutProperties.PADDING_LEFT) + edge(LayoutProperties.PADDING_RIGHT)
                + edge(LayoutProperties.BORDER_LEFT) + edge(LayoutProperties.BORDER_RIGHT);
    }

    private float edge(StyleProperty<LengthPercentageAuto> property) {
        LengthPercentageAuto value = computedStyle().get(property);
        return value != null && value.isLength() ? Math.max(0f, value.getValue()) : 0f;
    }

    /** The last {@value #MEASURE_HISTORY} widths this node was measured at, oldest first. */
    public List<Float> measuredAt() {
        return List.copyOf(measuredAt);
    }

    /**
     * A font change has to re-measure, and nothing else would ask.
     *
     * <p>{@code font-size}, {@code font-family}, {@code font-weight} and {@code font-style} are visual
     * properties — {@code BoxStyle} never writes them, so a change to one marks no layout dirty and
     * the box keeps whatever the previous face measured. The old engine carried four static property
     * listeners and a deadlock workaround for this; here it is one hook and a dirty mark, because the
     * engine asks for the measurement itself on the next pass.</p>
     *
     * <p>All four, not just size. A runtime theme switch changes the FAMILY (one sheet's
     * {@code font-family} stops applying and another's wider glyphs take over) and left a label's box
     * sized for the previous face, truncating text that now fits. Weight and style are carried on the
     * SPANS rather than on the resolved family — synthesis is per span, and a bold label resolves the
     * same family instance as a regular one — so the paragraph's own "has the family changed" check
     * answers no, and synthetic bold is <em>wider</em> than regular.</p>
     */
    private String transformedFrom = "", transformed = "";
    private TextTransform transformedBy = TextTransform.NONE;
    private String transformedIn = "";

    /** What {@code ::before} and {@code ::after} generate, and the whole drawn string, made when a part changes. */
    private String lead = "", trail = "", joinedOwn = "", joined = "";

    /**
     * The string as it is drawn: what {@code ::before} generates, the text through {@code text-transform}, then what
     * {@code ::after} does. What is shaped and measured; an offset into it is {@code lead} on from one into the text.
     */
    private String content() {
        if (unsized()) return "";
        String own = ownContent();
        String before = generatedText(GeneratedContent.BEFORE), after = generatedText(GeneratedContent.AFTER);
        if (before.isEmpty() && after.isEmpty()) {
            lead = trail = "";
            return own;
        }
        if (!before.equals(lead) || !after.equals(trail) || own != joinedOwn) {
            lead = before;
            trail = after;
            joinedOwn = own;
            joined = before + own + after;
        }
        return joined;
    }

    /** At {@code font-size: 0} there is nothing to shape, and no font has that size: the text counts as empty. */
    private boolean unsized() {
        return getStyle().getGeneralGroup().fontSize() <= 0f;
    }

    private String generatedText(String pseudo) {
        if (styleEngine() == null) return "";
        HighlightStyle style = styleEngine().highlightStyle(this, pseudo);
        if (style.isEmpty()) return "";
        GeneratedContent content = style.get(StylePropertyRegistry.CONTENT, GeneratedContent.NONE);
        readsAttributes |= content.readsAttributes();
        String generated = generatedString(pseudo, content);
        if (generated == null) return "";
        TextTransform by = computedStyle().get(StylePropertyRegistry.TEXT_TRANSFORM);
        return by.equals(TextTransform.NONE) ? generated : by.apply(generated, contentLanguage());
    }

    @Override
    public void generatedContentChanged() {
        invalidateShaping();
    }

    private final float[] affine = new float[6];

    /**
     * {@code y} moved so that it is on a whole device pixel, the nearest, where the style asks for whole ones: a
     * browser rounds a line's place, and a glyph's own goes down to the pixel it is on.
     */
    private float onPixel(CgUiPaintContext ctx, float y) {
        if (!getStyle().wholePixels()) return y;
        float[] t = ctx.canvas().transform(affine);
        if (t[1] != 0f || t[2] != 0f || t[3] <= 0f) return y;
        return (Math.round(y * t[3] + t[5]) - t[5]) / t[3];
    }

    /** Whether it is a bullet of a list: a shape, and no words of a line it is in. */
    public boolean isListSymbol() {
        return ListSymbol.of(this) != null;
    }

    /** As the {@code ::before} or {@code ::after} box of a container, which it also is. */
    @Override
    public void generate(String content) {
        setText(content);
    }

    /** Whether any {@code content} here has used {@code attr()}, so an attribute change lays the text out again. */
    private boolean readsAttributes;

    @Override
    protected void attributeSet(Attribute<?> key) {
        super.attributeSet(key);
        if (readsAttributes) invalidateShaping();
    }

    /** Whether {@code text-transform} draws a string of another length, as capitals do {@code ß}. */
    private boolean transformLengthens() {
        return transformed.length() != transformedFrom.length()
                && !computedStyle().get(StylePropertyRegistry.TEXT_TRANSFORM).equals(TextTransform.NONE);
    }

    /** Where {@code written}, an offset into the text, falls in what is drawn. */
    private int drawnOffset(int written) {
        if (!transformLengthens()) return written;
        int past = written - transformedFrom.length();
        if (past >= 0) return transformed.length() + past;
        return transformedBy.apply(transformedFrom.substring(0, written), transformedIn).length();
    }

    /** {@link #drawnOffset}'s inverse: inside what one character became, that character's offset. */
    private int writtenOffset(int drawn) {
        if (drawn < 0 || !transformLengthens()) return drawn;
        int low = 0, high = transformedFrom.length();
        while (low < high) {
            int mid = (low + high + 1) >>> 1;
            if (drawnOffset(mid) <= drawn) low = mid;
            else high = mid - 1;
        }
        return low;
    }

    private String ownContent() {
        return ownContent(false);
    }

    private String ownContent(boolean keepEnds) {
        String raw = text.get();
        TextSecurity security = computedStyle().get(TextSecurity.PROPERTY);
        if (security != TextSecurity.NONE) raw = security.mask(raw);
        TextTransform by = computedStyle().get(StylePropertyRegistry.TEXT_TRANSFORM);
        if (!by.equals(TextTransform.NONE)) {
            String language = contentLanguage();
            if (!by.equals(transformedBy) || !raw.equals(transformedFrom) || !language.equals(transformedIn)) {
                transformedBy = by;
                transformedFrom = raw;
                transformedIn = language;
                transformed = by.apply(raw, language);
            }
            raw = transformed;
        }
        String mode = computedStyle().get(WebCompat.WHITE_SPACE_COLLAPSE);
        if (keepEnds && mode.equals("collapse")) return raw.replaceAll("[ \\t\\r\\n\\f]+", " ");
        // Its ends are the line's to settle here too; only the spaces round its own breaks go
        if (keepEnds && mode.equals("preserve-breaks")) {
            return raw.replaceAll("[ \\t\\f]+", " ").replaceAll(" ?(\\r\\n|\\r|\\n) ?", "\n");
        }
        return collapsed(raw, mode);
    }

    /**
     * {@code raw} with its spaces and line breaks as {@code white-space-collapse} keeps them: {@code collapse} makes each
     * run of white space one space and takes it off both ends; {@code preserve-breaks} does that within each line and
     * keeps the breaks; {@code preserve} and {@code break-spaces} keep all of it.
     */
    static String collapsed(String raw, String mode) {
        if (mode.equals("preserve") || mode.equals("break-spaces") || raw.isEmpty()) return raw;
        if (mode.equals("collapse")) return raw.replaceAll("[ \\t\\r\\n\\f]+", " ").strip();
        StringBuilder out = new StringBuilder(raw.length());
        String[] lines = raw.split("\\r\\n|\\r|\\n", -1);
        for (int i = 0; i < lines.length; i++) {
            if (i > 0) out.append('\n');
            out.append(lines[i].replaceAll("[ \\t\\f]+", " ").strip());
        }
        return out.toString();
    }

    @Override
    public void computedChanged(StyleProperty<?> property, @Nullable Object oldValue,
                                @Nullable Object newValue) {
        super.computedChanged(property, oldValue, newValue);
        if (ElementFont.shapes(property)
                || property == StylePropertyRegistry.TEXT_BOX_TRIM
                || property == StylePropertyRegistry.TEXT_BOX_EDGE
                || property == StylePropertyRegistry.TEXT_TRANSFORM
                || property == TextSecurity.PROPERTY
                || property == WebCompat.WHITE_SPACE_COLLAPSE
                || property == WebCompat.UNICODE_BIDI
                || property == LayoutProperties.DIRECTION
                || property == StylePropertyRegistry.LETTER_SPACING
                || property == StylePropertyRegistry.WORD_SPACING
                || property == StylePropertyRegistry.WORD_BREAK
                || property == LayoutProperties.WRITING_MODE
                || property == LayoutProperties.TEXT_ORIENTATION
                || property == StylePropertyRegistry.TEXT_COMBINE_UPRIGHT
                || property == StylePropertyRegistry.OVERFLOW_WRAP
                || property == StylePropertyRegistry.LINE_CLAMP
                || property == StylePropertyRegistry.MAX_LINES
                || property == StylePropertyRegistry.TEXT_ALIGN_LAST
                || property == StylePropertyRegistry.TEXT_JUSTIFY
                || property == StylePropertyRegistry.RUBY_ALIGN
                || property == StylePropertyRegistry.TEXT_INDENT
                || property == StylePropertyRegistry.TAB_SIZE
                || property == StylePropertyRegistry.HYPHENS
                || property == StylePropertyRegistry.LINE_BREAK
                || property == StylePropertyRegistry.TEXT_AUTOSPACE
                || property == StylePropertyRegistry.TEXT_SPACING_TRIM
                || property == StylePropertyRegistry.HANGING_PUNCTUATION
                || property == StylePropertyRegistry.TEXT_DECORATION_SKIP_INK
                || property == StylePropertyRegistry.TEXT_DECORATION_INSET
                || property == StylePropertyRegistry.TEXT_UNDERLINE_POSITION
                || property == StylePropertyRegistry.TEXT_EMPHASIS_STYLE
                || property == StylePropertyRegistry.HYPHENATE_CHARACTER
                || property == StylePropertyRegistry.HYPHENATE_LIMIT_CHARS
                || property == StylePropertyRegistry.TEXT_DECORATION_THICKNESS
                || property == StylePropertyRegistry.TEXT_DECORATION_STYLE
                || property == StylePropertyRegistry.TEXT_UNDERLINE_OFFSET
                || property == StylePropertyRegistry.FONT_PALETTE
                || property == StylePropertyRegistry.FONT_VARIANT_EMOJI) {
            invalidateShaping();
            return;
        }
        // ANYTHING ELSE IS READ AT PAINT TIME, so the picture changed and the box did not. Colour,
        // the whole stroke family, paint-order, the shadow, the decorations and the
        // offsets all land here -- and a kept layer would otherwise hold the old paint until some
        // unrelated event forced a frame. A repaint rather than an allowlist: this reports false from
        // paintsDynamically, so anything missed is invisible until someone recolours a label inside a
        // retained subtree, which is how the stroke colours were found not to update at all.
        repaint();
    }

    /** Drops the retained paragraph and asks for a fresh layout. */
    private void invalidateShaping() {
        paragraph = null;
        truncated = null;
        minContent = Float.NaN;
        markTreeDirty();
        // AND SAY SO, because a relayout is not evidence of a repaint: "abc" becoming "abd" measures
        // the same, so the box tree sees nothing move and a layer holding this label would keep the
        // old word. @see #paintsDynamically
        repaint();
    }

    /**
     * <b>A label's picture is a function of its text and its style</b>, and every route into either
     * asks for a repaint — {@link #invalidateShaping} for the four properties that change the shaped
     * run, {@link #computedChanged} for every other property, which a label reads while painting.
     *
     * <p>Worth stating rather than inheriting the safe default, because a label is in almost every
     * subtree in this UI: left dynamic, it would be the one node that stops any enclosing panel from
     * ever being kept between frames.</p>
     *
     * <p>Which makes the repaint in {@code computedChanged} load-bearing rather than defensive. It
     * used to cover the shaping four alone, and a {@code color} change inside a kept layer then did
     * nothing at all until an unrelated click forced a frame.</p>
     */
    @Override
    public boolean paintsDynamically() {
        return false;
    }

    /**
     * Whether a pack emoji written {@code <namespace:name>} draws as its picture, the default; off, it stays as written.
     *
     * <pre>{@code
     * new UIText(line).setEmojiPictures(false);
     * }</pre>
     */
    public UIText setEmojiPictures(boolean on) {
        if (emojiPictures == on) return this;
        emojiPictures = on;
        invalidateShaping();
        return this;
    }

    /** The packs changed under shaped text: shape it again. Runs while the text can hold a token. */
    private boolean watchPacks() {
        if (shapedPacks == 0) return false;
        if (paragraph != null && CgEmojiPacks.generation() != shapedPacks) invalidateShaping();
        return true;
    }

    // ── Shaping ──────────────────────────────────────────────────────────────

    private CgFontFamily resolveFamily() {
        return font.family(this);
    }

    private CgFontFamilyGroup resolveGroup() {
        return font.group(this);
    }

    private final ElementFont font = new ElementFont();

    /** The cascade's colour, stroke and shadows as a text style, rebuilt when they change. */
    private final CssTextStyle textStyle = new CssTextStyle();

    /** Whether this is {@code text-combine-upright}'s square: an item of its line, its text drawn horizontally. */
    public boolean combined() {
        ComputedStyle style = computedStyle();
        if (style.get(StylePropertyRegistry.TEXT_COMBINE_UPRIGHT) != TextCombineUpright.ALL) return false;
        WritingMode mode = style.get(LayoutProperties.WRITING_MODE);
        return mode == WritingMode.VERTICAL_RL || mode == WritingMode.VERTICAL_LR;
    }

    private boolean wraps() {
        if (combined()) return false;
        // THE COMPUTED STYLE, not the authored group. `white-space` INHERITS -- a container sets it
        // for a whole subtree -- and the group answers only for what was written on this node, so an
        // inherited `nowrap` never arrived and the text went on wrapping with the rule plainly there.
        WhiteSpace whiteSpace = computedStyle().get(StylePropertyRegistry.WHITE_SPACE);
        return whiteSpace == null || whiteSpace.wraps();
    }

    /**
     * The retained paragraph, rebuilt only when an input to shaping has changed.
     *
     * <p>Reference equality on the family is intentional and correct: {@link FontFamilyCache#resolve}
     * caches by {@code (paths, targetPx)}, so an unchanged font always returns the same instance.</p>
     */
    private CgShapedParagraph ensureShaped() {
        String currentText = content();
        CgFontFamily family = resolveFamily();
        Map<String, HighlightStyle> styles = resolveHighlightStyles();
        Set<TextDecorationLine> decorations = ownDecorations();
        // THE LINE COLOR IS BAKED INTO THE SPANS too, so a new color needs a new paragraph: a repaint alone drew
        // the old one.
        int decorationColor = ownDecorationColor();
        var general = getStyle().getGeneralGroup();
        FontWeight weight = drawnWeight();
        FontStyle fontStyle = general.fontStyle();

        // Asked each time: a sheet parsed again can change what a name means with the property unchanged
        CgFontPalette palette = FontPalettes.resolve(general.fontPalette(), general.fontFamily());

        boolean changed = !currentText.equals(shapedText);
        // Packs are asked about only for text that can hold a token, which nearly none can
        int packs = !emojiPictures || (!changed && shapedPacks == 0) || !CgEmojiTokens.mayHold(currentText)
                ? 0 : CgEmojiPacks.generation();
        if (packs != 0 && document() != null) document().scheduler().everyIfAbsent(this, packWatch);

        if (paragraph == null
                || changed
                || packs != shapedPacks
                || family != shapedFamily
                || !styles.equals(shapedHighlights)
                || !decorations.equals(shapedDecorations)
                || decorationColor != shapedDecorationColor
                || !weight.equals(shapedWeight)
                || !fontStyle.equals(shapedFontStyle)
                || alignment() != shapedAlign
                || lineHeightPx() != shapedLineHeight
                || wholePixels() != shapedPixels
                || computedStyle().get(StylePropertyRegistry.LETTER_SPACING) != shapedLetterSpacing
                || computedStyle().get(StylePropertyRegistry.WORD_SPACING) != shapedWordSpacing
                || computedStyle().get(StylePropertyRegistry.WORD_BREAK) != shapedWordBreak
                || computedStyle().get(StylePropertyRegistry.OVERFLOW_WRAP) != shapedOverflowWrap
                || !computedStyle().get(StylePropertyRegistry.LINE_CLAMP).equals(shapedClamp)
                || computedStyle().get(StylePropertyRegistry.MAX_LINES) != shapedMaxLines
                || !flow().equals(shapedFlow)
                || !computedStyle().get(StylePropertyRegistry.TAB_SIZE).equals(shapedTab)
                || Float.compare(ownDecorationThickness(), shapedThickness) != 0
                || decorationStyle() != shapedDecorationStyle
                || Float.compare(ownDecoration(StylePropertyRegistry.TEXT_UNDERLINE_OFFSET), shapedUnderlineOffset) != 0
                || Float.compare(insets(), shapedInsets) != 0
                || !palette.equals(shapedPalette)) {
            paragraph = shape(currentText, family, styles);
            emphasisMark = null;
            minContent = Float.NaN;
            shapedPalette = palette;
            shapedText = currentText;
            shapedPacks = packs;
            shapedFamily = family;
            shapedHighlights = styles;
            shapedDecorations = decorations;
            shapedDecorationColor = decorationColor;
            shapedWeight = weight;
            shapedFontStyle = fontStyle;
            shapedAlign = alignment();
            shapedLineHeight = lineHeightPx();
            shapedPixels = wholePixels();
            shapedLetterSpacing = computedStyle().get(StylePropertyRegistry.LETTER_SPACING);
            shapedWordSpacing = computedStyle().get(StylePropertyRegistry.WORD_SPACING);
            shapedWordBreak = computedStyle().get(StylePropertyRegistry.WORD_BREAK);
            shapedOverflowWrap = computedStyle().get(StylePropertyRegistry.OVERFLOW_WRAP);
            shapedClamp = computedStyle().get(StylePropertyRegistry.LINE_CLAMP);
            shapedMaxLines = computedStyle().get(StylePropertyRegistry.MAX_LINES);
            shapedFlow = flow();
            shapedTab = computedStyle().get(StylePropertyRegistry.TAB_SIZE);
            shapedThickness = ownDecorationThickness();
            shapedDecorationStyle = decorationStyle();
            shapedUnderlineOffset = ownDecoration(StylePropertyRegistry.TEXT_UNDERLINE_OFFSET);
            shapedInsets = insets();
        }
        return paragraph;
    }

    /** {@code text-align}, with {@code start} and {@code end} read against {@code direction: rtl}. */
    private TextAlign alignment() {
        TextAlign align = getStyle().getGeneralGroup().textAlign();
        if (computedStyle().get(LayoutProperties.DIRECTION) != TaffyDirection.RTL) return align;
        return switch (align) {
            case START -> TextAlign.RIGHT;
            case END -> TextAlign.LEFT;
            default -> align;
        };
    }

    /** How much of the room an unwrapped line leaves goes before it. */
    private float leadingFraction() {
        TextAlign align = alignment();
        // a justified paragraph that fits is all last line, which starts where the paragraph does
        return align == TextAlign.JUSTIFY && computedStyle().get(LayoutProperties.DIRECTION) == TaffyDirection.RTL
                ? 1f : align.leadingFraction();
    }

    /** The paragraph's base direction: {@code direction} where it is set, else the text's first strong character. */
    private CgTextDirection baseDirection() {
        TaffyDirection direction = computedStyle().get(LayoutProperties.DIRECTION);
        return direction == TaffyDirection.RTL ? CgTextDirection.RTL
                : direction == TaffyDirection.LTR ? CgTextDirection.LTR : CgTextDirection.AUTO;
    }

    /** A layout request with this text's emoji, palette and presentation. */
    /** Which way characters face: only in {@code vertical-rl} and {@code vertical-lr}, the modes that set any upright. */
    private CgTextOrientation orientation() {
        ComputedStyle style = computedStyle();
        WritingMode mode = style.get(LayoutProperties.WRITING_MODE);
        if (combined() || mode != WritingMode.VERTICAL_RL && mode != WritingMode.VERTICAL_LR) return CgTextOrientation.HORIZONTAL;
        return switch (style.get(LayoutProperties.TEXT_ORIENTATION)) {
            case MIXED -> CgTextOrientation.MIXED;
            case UPRIGHT -> CgTextOrientation.UPRIGHT;
            case SIDEWAYS, SIDEWAYS_RIGHT -> CgTextOrientation.HORIZONTAL;
        };
    }

    private CgTextLayout.Request styled(CgTextLayout.Request request) {
        var general = getStyle().getGeneralGroup();
        return request.emoji(emojiPictures)
                .palette(FontPalettes.resolve(general.fontPalette(), general.fontFamily()))
                .variantEmoji(variantEmoji(general))
                // a wrapped paragraph aligns line by line; an unwrapped one is placed by what its box leaves over
                .direction(baseDirection())
                .align(switch (alignment()) {
                    case LEFT, START -> CgTextAlign.LEFT;
                    case CENTER -> CgTextAlign.CENTER;
                    case RIGHT, END -> CgTextAlign.RIGHT;
                    case JUSTIFY, JUSTIFY_ALL -> CgTextAlign.JUSTIFY;
                })
                .flow(flow())
                .orientation(orientation())
                .wholePixelLines(wholePixels())
                .tabStopWidth(tabStop())
                .lineHeightOverride(lineHeightPx())
                .letterSpacing(combined() ? 0f : computedStyle().get(StylePropertyRegistry.LETTER_SPACING))
                .wordSpacing(combined() ? 0f : computedStyle().get(StylePropertyRegistry.WORD_SPACING))
                .wordBreak(computedStyle().get(StylePropertyRegistry.WORD_BREAK))
                .breakLongWords(computedStyle().get(StylePropertyRegistry.OVERFLOW_WRAP) != OverflowWrap.NORMAL)
                .underlineThickness(ownDecorationThickness())
                .decorationStyle(decorationStyle())
                .underlineOffset(underlineAt())
                .maxLines(maxLines())
                .ellipsis(clampMarker());
    }

    /** {@code line-clamp}'s lines, or {@code max-lines}' where there is no clamp; 0 for all of them. */
    private int maxLines() {
        int clamped = computedStyle().get(StylePropertyRegistry.LINE_CLAMP).lines();
        return clamped > 0 ? clamped : computedStyle().get(StylePropertyRegistry.MAX_LINES);
    }

    @Nullable
    private String clampMarker() {
        LineClamp clamp = computedStyle().get(StylePropertyRegistry.LINE_CLAMP);
        if (clamp.lines() <= 0 || clamp.marker() != null && clamp.marker().isEmpty()) return null;
        return clamp.marker() != null ? clamp.marker() : ellipsisFor(resolveFamily());
    }

    /** How this text fills a ruby column wider than it: it is a base or an annotation, or in one. */
    private CgTextFlow.Spread rubySpread(ComputedStyle style) {
        Box box = box();
        Box up = box == null ? null : box.host();
        for (int i = 0; i < 2 && up != null; i++, up = up.host()) {
            if (up.node().computedStyle().get(StylePropertyRegistry.INLINE_DISPLAY) != InlineDisplay.RUBY) continue;
            return switch (style.get(StylePropertyRegistry.RUBY_ALIGN)) {
                case SPACE_AROUND -> CgTextFlow.Spread.AROUND;
                case SPACE_BETWEEN -> CgTextFlow.Spread.BETWEEN;
                default -> CgTextFlow.Spread.NONE;
            };
        }
        return CgTextFlow.Spread.NONE;
    }

    /** The indent, last line and justification the sheet asks for. */
    private CgTextFlow flow() {
        ComputedStyle style = computedStyle();
        TextIndent indent = style.get(StylePropertyRegistry.TEXT_INDENT);
        float fixed = indent.amount().resolve(0f);
        TextAlignLast last = style.get(StylePropertyRegistry.TEXT_ALIGN_LAST);
        boolean rtl = style.get(LayoutProperties.DIRECTION) == TaffyDirection.RTL;
        CgTextAlign lastAlign = switch (last) {
            case AUTO -> switch (getStyle().getGeneralGroup().textAlign()) {
                case JUSTIFY_ALL -> CgTextAlign.JUSTIFY;
                case JUSTIFY -> rtl ? CgTextAlign.RIGHT : null;
                default -> null;
            };
            case LEFT -> CgTextAlign.LEFT;
            case RIGHT -> CgTextAlign.RIGHT;
            case START -> rtl ? CgTextAlign.RIGHT : CgTextAlign.LEFT;
            case END -> rtl ? CgTextAlign.LEFT : CgTextAlign.RIGHT;
            case CENTER -> CgTextAlign.CENTER;
            case JUSTIFY -> CgTextAlign.JUSTIFY;
        };
        return CgTextFlow.builder()
                .indent(fixed).indentFraction(indent.amount().resolve(1f) - fixed)
                .indentHanging(indent.hanging()).indentEachLine(indent.eachLine())
                .breakSpaces(style.get(WebCompat.WHITE_SPACE_COLLAPSE).equals("break-spaces"))
                .alignLast(lastAlign)
                .spread(rubySpread(style))
                .justify(style.get(StylePropertyRegistry.TEXT_JUSTIFY))
                .hyphens(hyphens(style))
                .cjk(cjk(style))
                .decorations(decorationRules())
                .build();
    }

    private static CgCjkRules cjk(ComputedStyle style) {
        CjkValues.Autospace space = style.get(StylePropertyRegistry.TEXT_AUTOSPACE);
        CjkValues.SpacingTrim trim = style.get(StylePropertyRegistry.TEXT_SPACING_TRIM);
        CjkValues.Hanging hanging = style.get(StylePropertyRegistry.HANGING_PUNCTUATION);
        return new CgCjkRules(style.get(StylePropertyRegistry.LINE_BREAK), space.alpha(), space.numeric(),
                trim != CjkValues.SpacingTrim.SPACE_ALL, trim == CjkValues.SpacingTrim.TRIM_START,
                trim == CjkValues.SpacingTrim.SPACE_FIRST, hanging.first(), hanging.last(), hanging.forceEnd(),
                hanging.allowEnd());
    }

    private CgDecorationRules decorationRules() {
        if (ownDecorations().isEmpty()) {
            // The first text of a line stands for it, and a link further along has its gaps all the same
            return new CgDecorationRules(computedStyle().get(StylePropertyRegistry.TEXT_DECORATION_SKIP_INK), 0f, 0f);
        }
        DecorationInset inset = ownDecoration(StylePropertyRegistry.TEXT_DECORATION_INSET);
        float basis = decoratingWidth();
        return new CgDecorationRules(computedStyle().get(StylePropertyRegistry.TEXT_DECORATION_SKIP_INK),
                inset.start().resolve(basis), inset.end().resolve(basis));
    }

    /** The width an inset's percentage is of: the decorating box's, as last laid out. */
    private float decoratingWidth() {
        for (UIElement at = this; at != null; at = decoratedBy(at)) {
            if (at.computedStyle().get(StylePropertyRegistry.TEXT_DECORATION_LINE).isEmpty()) continue;
            Box box = at.box();
            if (box != null) return box.contentBoxWidth();
            break;
        }
        return box() == null ? 0f : box().contentBoxWidth();
    }

    /** Both insets in pixels, which a percentage moves when the box's width does. */
    private float insets() {
        if (ownDecorations().isEmpty()) return 0f;
        DecorationInset inset = ownDecoration(StylePropertyRegistry.TEXT_DECORATION_INSET);
        float basis = decoratingWidth();
        return inset.start().resolve(basis) * 31f + inset.end().resolve(basis);
    }

    /** Whether any line here is a spelling or grammar mark, which is wavy and in its own colour. */
    private boolean marksAnError() {
        Set<TextDecorationLine> lines = ownDecorations();
        return lines.contains(TextDecorationLine.SPELLING_ERROR) || lines.contains(TextDecorationLine.GRAMMAR_ERROR);
    }

    private CgDecorationStyle decorationStyle() {
        return marksAnError() ? CgDecorationStyle.WAVY : ownDecoration(StylePropertyRegistry.TEXT_DECORATION_STYLE);
    }

    /**
     * Where an underline's top goes, below the baseline: the decorating box's {@code text-underline-offset}, counted
     * from the descenders or the font's own underline where {@code text-underline-position} says so. {@code NaN} is
     * the layout's own place.
     */
    private float underlineAt() {
        float offset = ownDecoration(StylePropertyRegistry.TEXT_UNDERLINE_OFFSET);
        String position = computedStyle().get(StylePropertyRegistry.TEXT_UNDERLINE_POSITION);
        boolean under = position.contains("under");
        if (!under && !position.contains("from-font")) return offset;
        CgFontMetrics metrics = resolveFamily().getLayoutMetrics();
        if (!under && !metrics.hasUnderline()) return offset;
        float from = under ? metrics.getDescender()
                : metrics.getUnderlineOffset() - metrics.getUnderlineThickness() / 2f;
        return from + (Float.isNaN(offset) ? 0f : offset);
    }

    /** The {@code text-emphasis} mark laid out: one for the element, whatever fonts its text falls back to. */
    private record EmphasisMark(CgTextLayout layout, CgFontFamily family, float ascent, float descent) {
    }

    @Nullable
    private EmphasisMark emphasisMark;
    private String emphasisMarked = "";
    private int emphasisSize;
    private final CssTextStyle emphasisStyle = new CssTextStyle();

    /** The mark beside text in {@code own}, made once for the element until its mark, size or font changes. */
    private EmphasisMark emphasisMark(CgFontFamily family, @Nullable CgFont text) {
        if (emphasisMark != null) return emphasisMark;
        // The mark of the font the text starts in, which suits its script, as a browser's default font for a
        // language does: a Japanese face's circle fills its em
        CgFontFamily drawn = text != null && text.canDisplayCodePoint(emphasisMarked.codePointAt(0))
                ? CgFontFamily.of(text.atSize(emphasisSize)) : family.atSize(emphasisSize);
        CgTextLayout layout = CgTextLayout.of(emphasisMarked, drawn).build();
        return emphasisMark = new EmphasisMark(layout, drawn, layout.metrics().getAscender(),
                layout.metrics().getDescender());
    }

    /** The marks of {@code text-emphasis}, over or under every character but spaces and punctuation, as in Blink. */
    private void paintEmphasis(CgUiPaintContext ctx, CgTextLayout layout, CgFontFamily family, float x, float y) {
        TextEmphasis.Style marks = computedStyle().get(StylePropertyRegistry.TEXT_EMPHASIS_STYLE);
        if (marks.mark().isEmpty()) return;
        boolean under = computedStyle().get(StylePropertyRegistry.TEXT_EMPHASIS_POSITION).under();
        int size = Math.max(1, Math.round(getStyle().getGeneralGroup().fontSize() / 2f));
        if (size != emphasisSize || !marks.mark().equals(emphasisMarked)) {
            emphasisSize = size;
            emphasisMarked = marks.mark();
            emphasisMark = null;
        }
        int color = computedStyle().argb(StylePropertyRegistry.TEXT_EMPHASIS_COLOR);
        String content = content();
        var baked = layout.baked();
        int[] starts = baked.lineStart();
        for (int i = 0; i < layout.lines().size(); i++) {
            List<CgShapedRun> line = layout.lines().get(i);
            if (line.isEmpty() || starts[i] == starts[i + 1]) continue;
            int paragraph = baked.lineTextStart()[i];
            float pen = baked.penX()[starts[i]] - line.get(0).offsetsX()[0];
            float baseline = baked.penY()[starts[i]] - line.get(0).offsetsY()[0];
            for (CgShapedRun run : line) {
                float[] advances = run.advancesX();
                if (advances.length == 0) {
                    pen += run.totalAdvance();
                    continue;
                }
                int from = paragraph + run.sourceStart(), to = paragraph + run.sourceEnd();
                int[] chars = from < to && to <= content.length()
                        ? charsByByte(content.substring(from, to)) : null;
                EmphasisMark made = emphasisMark(family, line.get(0).resolvedFont());
                CgTextLayout mark = made.layout();
                float ascent = made.ascent(), descent = made.descent();
                // Blink places the mark's own em box against the text's ascent or descent
                float top = under
                        ? baseline + layout.metrics().getDescender() + size * ascent / (ascent + descent) - ascent
                        : baseline - layout.metrics().getAscender() - size * descent / (ascent + descent) - ascent;
                for (int g = 0; g < advances.length; g++) {
                    if (chars != null && run.clusterIds()[g] < chars.length) {
                        int c = content.codePointAt(from + chars[run.clusterIds()[g]]);
                        if (takesEmphasis(c)) {
                            CgTextDraw draw = ctx.canvas().textDraw().layout(mark).family(made.family()).color(color)
                                    .at(x + pen + (advances[g] - mark.totalWidth()) / 2f, y + top);
                            // Over a clipped background a mark draws it too, as the letters under it do
                            if (ctx.textBehind() != null) {
                                emphasisStyle.applyTo(draw, made.family(), getStyle().getGeneralGroup(), computedStyle(),
                                        color, List.of(), null, ctx.textBehind());
                            }
                            ctx.spanBehind(draw);
                            draw.submit();
                        }
                    }
                    pen += advances[g];
                }
            }
        }
    }

    /** Blink's {@code CanReceiveTextEmphasis}: no separator, control or punctuation, save the signs CSS lists. */
    private static boolean takesEmphasis(int c) {
        // Word dividers, and # % & @ § ¶ with their relatives
        if (c == 0x1361 || c == 0x10100 || c == 0x10101 || c == 0x1039F || c == 0x0F0B || c == 0x0F0C) return false;
        if ("#%&@\u00a7\u00b6\u0609\u060a\u066a\u2030\u2031\u204a\u204b\u2053\u303d\ufe5f\ufe60\ufe6a\ufe6b\uff03\uff05\uff06\uff20"
                .indexOf(c) >= 0) return true;
        return switch (Character.getType(c)) {
            case Character.SPACE_SEPARATOR, Character.LINE_SEPARATOR, Character.PARAGRAPH_SEPARATOR,
                 Character.UNASSIGNED, Character.CONTROL, Character.FORMAT, Character.DASH_PUNCTUATION,
                 Character.START_PUNCTUATION, Character.END_PUNCTUATION, Character.CONNECTOR_PUNCTUATION,
                 Character.OTHER_PUNCTUATION, Character.INITIAL_QUOTE_PUNCTUATION,
                 Character.FINAL_QUOTE_PUNCTUATION -> false;
            default -> true;
        };
    }

    private CgHyphens hyphens(ComputedStyle style) {
        CgHyphens.Mode mode = style.get(StylePropertyRegistry.HYPHENS);
        Hyphenate.Limits limits = style.get(StylePropertyRegistry.HYPHENATE_LIMIT_CHARS);
        return new CgHyphens(mode, mode == CgHyphens.Mode.AUTO ? contentLanguage() : null,
                style.get(StylePropertyRegistry.HYPHENATE_CHARACTER).text(), limits.word(), limits.before(),
                limits.after());
    }

    @Override
    protected void languageChanged() {
        invalidateShaping();
    }

    /** {@code tab-size} in pixels: so many spaces as this text spaces them, or a length. */
    private float tabStop() {
        ComputedStyle style = computedStyle();
        TabSize tab = style.get(StylePropertyRegistry.TAB_SIZE);
        if (!tab.spaces() || content().indexOf('\t') < 0) return tab.spaces() ? 0f : tab.value();
        float space = CgTextLayout.of(" ", resolveFamily()).build().totalWidth()
                + style.get(StylePropertyRegistry.LETTER_SPACING) + style.get(StylePropertyRegistry.WORD_SPACING);
        return tab.value() * space;
    }

    /** {@code line-height} as the height of every line box; 0 for {@code normal}, which is the font's own. */
    private float lineHeightPx() {
        var general = getStyle().getGeneralGroup();
        float times = general.lineHeight();
        if (!LineHeightValue.isNormal(times)) return LineHeightValue.pixels(times, general.fontSize());
        // Emphasis marks are half the text's size, and a normal line makes room for them
        if (computedStyle().get(StylePropertyRegistry.TEXT_EMPHASIS_STYLE).mark().isEmpty()) {
            if (!getStyle().wholePixels()) return 0f;
            // A browser's normal line: ascent, descent and gap each in whole pixels, as Chromium's SimpleFontData
            CgFontMetrics metrics = resolveFamily().getLayoutMetrics();
            return Math.round(metrics.getAscender()) + Math.round(metrics.getDescender()) + Math.round(metrics.getLineGap());
        }
        return resolveFamily().getLayoutMetrics().getLineHeight() + general.fontSize() / 2f;
    }

    /** The char each UTF-8 byte of {@code text} belongs to, which a glyph's cluster is an offset into. */
    private static int[] charsByByte(String text) {
        int[] out = new int[text.length() * 3 + 1];
        int bytes = 0;
        for (int i = 0; i < text.length(); ) {
            int c = text.codePointAt(i);
            int length = c < 0x80 ? 1 : c < 0x800 ? 2 : c < 0x10000 ? 3 : 4;
            for (int b = 0; b < length; b++) out[bytes++] = i;
            i += Character.charCount(c);
        }
        return Arrays.copyOf(out, bytes + 1);
    }

    /** How far one line of a layout starts from the content box's left, for what is placed beside the glyphs. */
    private float lineStart(CgTextLayout layout, int line, float contentWidth) {
        float fraction = leadingFraction();
        if (fraction == 0f) return 0f;
        // where the layout put the line's first glyph, and what an unwrapped block is moved by besides
        int[] starts = layout.baked().lineStart();
        float within = starts[line] < starts[line + 1] ? layout.baked().penX()[starts[line]] : 0f;
        return wraps() ? within : within + Math.max(0f, contentWidth - layout.totalWidth()) * fraction;
    }

    /** The one place plain and highlighted shaping diverge. */
    /**
     * CSS's min-content width: the widest run between two places a line may break. Not a wrap at a hair's width, which
     * the breaker answers by splitting every word.
     */
    private float minContentWidth() {
        ensureShaped(); // drops a stale value with the stale paragraph
        if (!Float.isNaN(minContent)) return minContent;
        String content = content();
        CgFontFamily family = resolveFamily();
        // anywhere breaks between any two characters, and unlike break-word that counts here
        int[] breaks = computedStyle().get(StylePropertyRegistry.OVERFLOW_WRAP) == OverflowWrap.ANYWHERE
                ? CgGraphemes.boundaries(content) : CgWebLineBreaks.opportunities(content);
        float widest = 0f;
        for (int i = 0, from = 0; i <= breaks.length; from = i < breaks.length ? breaks[i] : from, i++) {
            int to = i < breaks.length ? breaks[i] : content.length();
            String run = content.substring(from, to).stripTrailing();
            if (!run.isEmpty()) widest = Math.max(widest, shape(run, family, Map.of()).layout(0f, 0f).totalWidth());
        }
        // Half a pixel over, so rounding never splits the widest run
        return minContent = widest <= 0f ? 0f : widest + 0.5f;
    }

    private CgShapedParagraph shape(String content, CgFontFamily family, Map<String, HighlightStyle> styles) {
        List<CgStyleSpan> spans = toCgSpans(styles, content.length());
        if (spans.isEmpty()) return styled(CgTextLayout.of(content, family)).shape();
        return styled(CgTextLayout.of(new CgStyledText(content, spans), resolveGroup())).shape();
    }

    /**
     * The style of every highlight name registered here, as the cascade resolves it.
     *
     * <p>A name with no matching rule resolves to empty and is dropped, so a highlighter emitting
     * names the current theme ignores costs one lookup each and produces no spans at all — which is
     * what keeps such an element on the fast path.</p>
     */
    private Map<String, HighlightStyle> resolveHighlightStyles() {
        content();      // brings `lead` and `trail` up to date
        boolean generates = !lead.isEmpty() || !trail.isEmpty();
        if ((highlights.isEmpty() && !generates) || styleEngine() == null) return Collections.emptyMap();
        Map<String, HighlightStyle> resolved = new LinkedHashMap<>();
        if (!lead.isEmpty()) resolved.put(GeneratedContent.BEFORE, styleEngine().highlightStyle(this, GeneratedContent.BEFORE));
        if (!trail.isEmpty()) resolved.put(GeneratedContent.AFTER, styleEngine().highlightStyle(this, GeneratedContent.AFTER));
        for (String name : highlights.names()) {
            HighlightStyle style = styleEngine().highlightStyle(this, name);
            if (!style.isEmpty()) resolved.put(name, style);
        }
        return resolved;
    }

    /**
     * The lines drawn on this text: its own and every ancestor's, since a decoration isn't inherited but is drawn across
     * its element's text, which can't remove it (CSS Text Decoration 3). One out of flow takes none from outside it.
     */
    private Set<TextDecorationLine> ownDecorations() {
        Set<TextDecorationLine> lines = Collections.emptySet();
        for (UIElement at = this; at != null; at = decoratedBy(at)) {
            Set<TextDecorationLine> more = at.computedStyle().get(StylePropertyRegistry.TEXT_DECORATION_LINE);
            if (more.isEmpty() || lines.containsAll(more)) continue;
            if (lines.isEmpty()) {
                lines = more;
            } else {
                Set<TextDecorationLine> both = EnumSet.copyOf(lines);
                both.addAll(more);
                lines = both;
            }
        }
        return lines;
    }

    /** The colour of the nearest decorating box's lines, as {@code currentcolor} of that box. */
    private int ownDecorationColor() {
        Set<TextDecorationLine> drawn = ownDecorations();
        if (drawn.contains(TextDecorationLine.SPELLING_ERROR)) return 0xFFFF3030;
        if (drawn.contains(TextDecorationLine.GRAMMAR_ERROR)) return 0xFF2E9E3E;
        for (UIElement at = this; at != null; at = decoratedBy(at)) {
            ComputedStyle style = at.computedStyle();
            if (style.get(StylePropertyRegistry.TEXT_DECORATION_LINE).isEmpty()) continue;
            StyleColor color = style.get(StylePropertyRegistry.TEXT_DECORATION_COLOR);
            return at == this ? HighlightStyle.decorationArgb(color) : style.argb(StylePropertyRegistry.TEXT_DECORATION_COLOR);
        }
        return HighlightStyle.decorationArgb(computedStyle().get(StylePropertyRegistry.TEXT_DECORATION_COLOR));
    }

    /** The thickness of the nearest decorating box's lines; {@code NaN} for the font's. */
    private float ownDecorationThickness() {
        return ownDecoration(StylePropertyRegistry.TEXT_DECORATION_THICKNESS);
    }

    /** {@code property} from the nearest element, here or above, that draws a decoration on this text. */
    private <T> T ownDecoration(StyleProperty<T> property) {
        for (UIElement at = this; at != null; at = decoratedBy(at)) {
            ComputedStyle style = at.computedStyle();
            if (style.get(StylePropertyRegistry.TEXT_DECORATION_LINE).isEmpty()) continue;
            return style.get(property);
        }
        return computedStyle().get(property);
    }

    @Nullable
    private static UIElement decoratedBy(UIElement at) {
        if (at.computedStyle().get(LayoutProperties.POSITION) == TaffyPosition.ABSOLUTE) return null;
        return at.inheritsFrom() instanceof UIElement parent ? parent : null;
    }

    /**
     * Flattens registered ranges plus their resolved styles into backend spans, clipped to
     * {@code limit}.
     *
     * <p>The clip is what makes truncation safe: it leaves ranges pointing past the end of the string
     * that will actually be shaped, and {@code CgStyledText} rejects that outright — from inside a
     * paint, on a later frame, with no caller code on the stack.</p>
     *
     * <p><b>Overlapping highlights resolve by registration order</b>, last one winning; non-overlap
     * within one name is the registry's own rule. The web layers them by priority instead, and this
     * is the simpler rule that a single shaped run per character can actually express.</p>
     */
    private List<CgStyleSpan> toCgSpans(Map<String, HighlightStyle> styles, int limit) {
        Set<CgTextDecoration> base = toCgDecorations(ownDecorations());
        var general = getStyle().getGeneralGroup();
        FontWeight weight = drawnWeight();
        FontStyle fontStyle = general.fontStyle();

        // Whether an UNHIGHLIGHTED stretch still needs a span. A decoration belongs to the range it was
        // asked for; a weight belongs to the whole label -- so a bold title with a search match in it
        // must not go thin for the matched characters, which means the uncovered stretches need spans
        // of their own the moment any of the three is set.
        boolean baseSpanNeeded = !base.isEmpty() || !weight.equals(FontWeight.NORMAL) || fontStyle.isSlanted();

        // CLEARED FIRST, because the two early returns are the case where a label that USED to carry a
        // band no longer does -- and a leftover array is not a stale style, it is a band over the wrong
        // text entirely. paintHighlightBands reads perChar[run.sourceStart()] and an unhighlighted label
        // shapes as ONE run starting at 0, so a single stale entry at index 0 paints the whole string.
        // Pooled rows made that routine: every explorer row that had ever shown a match went on banding
        // whatever filename landed on it next, full width, while the count still said "1 of 1".
        this.highlightPerChar = null;

        if (styles.isEmpty() && !baseSpanNeeded) return Collections.emptyList();
        if (styles.isEmpty()) {
            return limit <= 0 ? Collections.emptyList()
                    : List.of(new CgStyleSpan(0, limit, weight.value(), fontStyle.italic(), fontStyle.angle(), base, 0, null, 0f,
                            ownDecorationColor()));
        }

        // Each laid over those before it, property by property (css-highlight-api 4.2), then run-length encoded.
        // One object per combination, since a run is what shares one.
        Map<HighlightStyle, Map<HighlightStyle, HighlightStyle>> laid = null;
        HighlightStyle[] perChar = new HighlightStyle[limit];
        this.highlightPerChar = perChar;
        // A range is into the element's own text, which starts `lead` along; `limit` is of the whole drawn string
        int own = Math.max(0, limit - lead.length() - trail.length());
        for (Map.Entry<String, HighlightStyle> entry : styles.entrySet()) {
            for (TextRange range : highlights.get(entry.getKey())) {
                TextRange clipped = TextRange.of(drawnOffset(range.start()), drawnOffset(range.end())).clippedTo(own);
                if (clipped == null) continue;
                HighlightStyle style = entry.getValue(), under = null, both = null;
                for (int i = clipped.start() + lead.length(); i < clipped.end() + lead.length(); i++) {
                    if (perChar[i] == null) {
                        perChar[i] = style;
                        continue;
                    }
                    if (perChar[i] != under) {
                        under = perChar[i];
                        if (laid == null) laid = new IdentityHashMap<>();
                        Map<HighlightStyle, HighlightStyle> over = laid.computeIfAbsent(under, key -> new IdentityHashMap<>());
                        both = over.get(style);
                        if (both == null) over.put(style, both = style.over(under));
                    }
                    perChar[i] = both;
                }
            }
        }
        HighlightStyle before = styles.get(GeneratedContent.BEFORE), after = styles.get(GeneratedContent.AFTER);
        if (before != null) Arrays.fill(perChar, 0, Math.min(limit, lead.length()), before);
        if (after != null) Arrays.fill(perChar, Math.max(0, limit - trail.length()), limit, after);

        List<CgStyleSpan> out = new ArrayList<>();
        int runStart = -1;
        int uncoveredFrom = 0;
        for (int i = 0; i <= limit; i++) {
            HighlightStyle here = i < limit ? perChar[i] : null;
            HighlightStyle previous = runStart < 0 ? null : perChar[runStart];
            if (here == previous) continue;
            if (previous != null) {
                if (baseSpanNeeded && runStart > uncoveredFrom) {
                    out.add(new CgStyleSpan(uncoveredFrom, runStart, weight.value(), fontStyle.italic(), fontStyle.angle(), base, 0, null, 0f,
                            ownDecorationColor()));
                }
                out.add(toCgSpan(previous, runStart, i, weight, fontStyle));
                uncoveredFrom = i;
            }
            runStart = here == null ? -1 : i;
        }
        if (baseSpanNeeded && uncoveredFrom < limit) {
            out.add(new CgStyleSpan(uncoveredFrom, limit, weight.value(), fontStyle.italic(), fontStyle.angle(), base, 0, null, 0f,
                    ownDecorationColor()));
        }
        return out;
    }

    private CgStyleSpan toCgSpan(HighlightStyle style, int start, int end, FontWeight weight, FontStyle fontStyle) {
        // 0 is the colour the text is drawn in, which can change with nothing shaped again
        int color = style.color(0);
        return new CgStyleSpan(start, end,
                style.weight(weight).value(), style.fontStyle(fontStyle).italic(), style.fontStyle(fontStyle).angle(),
                toCgDecorations(style.decorations()),
                color, null, 0f, style.decorationColor());
    }

    /**
     * The weight to shape with: this element's, rounded to steps of 25 while a transition moves it here or on an
     * element it inherits from. Each weight of a variable face is its own instance and glyphs, which a weight changing
     * every frame would otherwise make one of per frame; the exact weight is shaped once it settles.
     */
    private FontWeight drawnWeight() {
        FontWeight weight = getStyle().getGeneralGroup().fontWeight();
        for (UINode node = this; node instanceof UIElement element; node = element.parent()) {
            if (element.getStyle().isAnimated(StylePropertyRegistry.FONT_WEIGHT)) {
                return FontWeight.of(Math.max(1f, Math.min(1000f, Math.round(weight.value() / 25f) * 25f)));
            }
        }
        return weight;
    }

    private static Set<CgTextDecoration> toCgDecorations(Set<TextDecorationLine> lines) {
        if (lines == null || lines.isEmpty()) return Collections.emptySet();
        Set<CgTextDecoration> out = EnumSet.noneOf(CgTextDecoration.class);
        for (TextDecorationLine line : lines) {
            switch (line) {
                case UNDERLINE -> out.add(CgTextDecoration.UNDERLINE);
                case LINE_THROUGH -> out.add(CgTextDecoration.STRIKETHROUGH);
                case OVERLINE -> out.add(CgTextDecoration.OVERLINE);
                case SPELLING_ERROR, GRAMMAR_ERROR -> out.add(CgTextDecoration.UNDERLINE);
            }
        }
        return out;
    }

    // ── The three observables ────────────────────────────────────────────────
    //
    // Truncation changes no geometry, a decoration changes no computed style a test can distinguish,
    // and a band changes neither -- so all three are invisible to any assertion about the cascade, and
    // each shipped broken at least once with every observable around it correct.

    /**
     * What will actually be painted — the truncated string when an ellipsis fired, the text otherwise.
     *
     * <p>The ONLY way to observe that truncation happened, and the answer to "tooltip only when the
     * label is ellipsized".</p>
     */
    public String displayedText() {
        Box box = box();
        if (box == null || !isEllipsized()) return content();
        return truncatedStringFor(resolveFamily(), box.contentBoxWidth());
    }

    /** How many characters currently carry a highlight BAND — the only observable of the band pass. */
    public int highlightBandCount() {
        HighlightStyle[] perChar = highlightPerChar;
        if (perChar == null) return 0;
        int count = 0;
        for (HighlightStyle style : perChar) {
            if (style != null && (style.backgroundColor() >>> 24) != 0) count++;
        }
        return count;
    }

    /** How many style spans the last shaping used — zero meaning the plain, unspanned path. */
    public int styleSpanCount() {
        return toCgSpans(resolveHighlightStyles(), content().length()).size();
    }

    // ── Hit testing ──────────────────────────────────────────────────────────

    /**
     * The character offset under a point in this node's own space, or {@code -1}.
     *
     * <p>Walks the shaped runs the paint walks, deliberately: if the two disagreed about where a run
     * sits, a click would land on a different character than the one under the cursor — the same
     * reason hit-testing and the pose share one matrix.</p>
     */
    public int offsetAt(float localX, float localY) {
        Box box = box();
        if (box == null || content().isEmpty()) return -1;
        float room = lineRoom(box);
        float wrapAt = wraps() ? balanced(room) : 0f;
        CgTextLayout layout = ensureShaped().layout(wrapAt, 0f);
        List<List<CgShapedRun>> lines = layout.lines();
        if (lines.isEmpty()) return -1;

        Vector2f point = box.inLines(localX, localY);
        FloatRect border = box.alongLines(box.border()), padding = box.alongLines(box.padding());
        float contentX = border.left + padding.left + balancedShift(room, wrapAt);
        float contentY = border.top + padding.top + lineShift(box, layout);
        float y = point.y - contentY;
        if (y < 0f) return -1;
        int line = lineAt(layout, y);
        if (line >= lines.size()) return -1;
        int letter = CgTextHits.of(layout, line, content()).letterAt(point.x - contentX - lineStart(layout, line, room));
        // Into the element's own text: a point on generated content is on none of it
        int offset = letter - lead.length();
        return letter < 0 || offset < 0 || offset >= ownContent().length() ? -1 : writtenOffset(offset);
    }

    /** The line {@code y} below the first one's top falls in, or the count of them where it is below all. */
    private static int lineAt(CgTextLayout layout, float y) {
        float[] heights = layout.baked().lineHeight();
        int line = 0;
        for (float bottom = 0f; line < layout.lines().size(); line++) {
            bottom += heights[line];
            if (y < bottom) break;
        }
        return line;
    }

    // ── Selection: opt-in, `user-select: text` ───────────────────────────────

    private int selectedFrom, selectedTo;

    @Override
    public void showSelection(int from, int to) {
        if (from == selectedFrom && to == selectedTo) return;
        selectedFrom = from;
        selectedTo = to;
        repaint();
    }

    /** What is selected of {@link #readText()}; the end not past the start where nothing is. */
    public int selectionStart() {
        return selectedFrom;
    }

    public int selectionEnd() {
        return selectedTo;
    }

    /** A label's own lines; in a paragraph the container has them. */
    @Override
    public void textLines(Box box, Consumer<TextHit> out) {
        // In a line with its siblings, the container has the words
        if (box.isInline() || content().isEmpty() || ListSymbol.of(this) != null) return;
        float room = lineRoom(box);
        float wrapAt = wraps() ? balanced(room) : 0f;
        CgTextLayout layout = ensureShaped().layout(wrapAt, 0f);
        var general = getStyle().getGeneralGroup();
        boolean vertical = box.writing() != null;
        float width = vertical ? box.height() : box.width(), height = vertical ? box.width() : box.height();
        FloatRect border = box.alongLines(box.border()), padding = box.alongLines(box.padding());
        float x = border.left + padding.left + general.textOffsetX().resolve(width) + balancedShift(room, wrapAt);
        float y = border.top + padding.top + general.textOffsetY().resolve(height) + lineShift(box, layout);
        lines(box, layout, x, y, wraps() ? wrapAt : room, out::accept);
    }

    private void lines(Box box, CgTextLayout layout, float x, float y, float width, Consumer<TextLine> out) {
        String content = content(), read = readText();
        // The words before any of this text's own are generated; a space the box's content trimmed is before them
        int at = lead.length() - (read.startsWith(" ") && !content.startsWith(" ", lead.length()) ? 1 : 0);
        List<TextLine.Piece> pieces = List.of(new TextLine.Piece(this, at, read.length()));
        float[] heights = layout.baked().lineHeight();
        for (int line = 0; line < layout.lines().size(); line++) {
            out.accept(new TextLine(box, x + lineStart(layout, line, width), y, heights[line],
                    CgTextHits.of(layout, line, content), pieces));
            y += heights[line];
        }
    }

    /** The selected letters again, as {@code ::selection} has them look. */
    private void paintSelectedInk(CgUiPaintContext ctx, Box box, CgTextLayout layout, float linesX, float x, float linesY,
                                  float y, float width) {
        if (selectedTo <= selectedFrom) return;
        SelectionPaint.Look look = SelectionPaint.look(this);
        if (look == null) return;
        lines(box, layout, linesX, linesY, width, line -> line.spans(this, selectedFrom, selectedTo, (x0, x1) ->
                look.paint(ctx.canvas(), x0, line.y(), x1 - x0, line.height(), box.zoom(),
                        (dx, dy, argb) -> inlineDrawSolid(ctx, layout, x + dx, y + dy, argb))));
    }

    @Override
    public void inlineDrawSolid(CgUiPaintContext ctx, CgTextLayout paragraph, float x, float y, int argb) {
        ctx.canvas().textDraw().layout(paragraph).family(resolveFamily()).at(x, onPixel(ctx, y)).solid(argb).submit();
    }

    private void paintSelection(CgUiPaintContext ctx, Box box, CgTextLayout layout, float contentX, float contentY,
                                float contentWidth) {
        if (selectedTo <= selectedFrom) return;
        int color = SelectionPaint.background(this);
        lines(box, layout, contentX, contentY, contentWidth, line -> line.spans(this, selectedFrom, selectedTo,
                (x0, x1) -> ctx.canvas().fill(x0, line.y(), x1 - x0, line.height(), color)));
    }

    /** {@link #offsetAt} from a point in surface pixels. */
    public int offsetAtScreen(float surfaceX, float surfaceY) {
        var local = toLocal(surfaceX, surfaceY);
        return offsetAt(local.x(), local.y());
    }

    /** The most lines {@code text-wrap: balance} shares out, as Chromium's does. */
    private static final int MOST_BALANCED_LINES = 6;

    private CgShapedParagraph balancedOf;
    private float balancedFor, balancedWidth;

    /**
     * The width to wrap at inside {@code width}: with {@code text-wrap: balance}, the narrowest that takes no more
     * lines, so they come out about even. The box keeps its size.
     */
    private float balanced(float width) {
        // Not under a line limit, as Chromium: every width then takes no more lines, and the text is squeezed to nothing
        if (width <= 0f || maxLines() > 0
                || computedStyle().get(StylePropertyRegistry.TEXT_WRAP_STYLE) != TextWrapStyle.BALANCE) {
            return unrounded(width);
        }
        CgShapedParagraph shaped = ensureShaped();
        if (shaped == balancedOf && width == balancedFor) return balancedWidth;
        int lines = shaped.layout(width, 0f).lines().size();
        float found = width;
        if (lines > 1 && lines <= MOST_BALANCED_LINES) {
            // Never narrower than the longest word, which a narrower width would split
            float low = Math.min(width, Math.max(width / lines - 1f, minContentWidth() - 1f));
            while (found - low > 1f) {
                float middle = (low + found) / 2f;
                if (shaped.layout(middle, 0f).lines().size() > lines) low = middle;
                else found = middle;
            }
        }
        balancedOf = shaped;
        balancedFor = width;
        return balancedWidth = found;
    }

    /**
     * {@code width}, or the whole line's where that is under a pixel more. A box is laid out on whole device pixels, so
     * one made to fit its text can end up a little narrower than it, and its last letter would wrap.
     */
    private float unrounded(float width) {
        CgShapedParagraph shaped = ensureShaped();
        if (shaped.layout(width, 0f).lines().size() <= 1) return width;
        float whole = shaped.layout(0f, 0f).totalWidth();
        return whole > width && whole - width < 1f ? whole : width;
    }

    /**
     * The width of the widest line this text wraps to inside {@code width} (CSS pixels), a space hanging past the end
     * excluded: what {@code max-content-sizing: shrink-to-fit} gives a box around it.
     */
    public float widestLine(float width) {
        if (content().isEmpty()) return 0f;
        float wrapAt = wraps() ? balanced(width) : 0f;
        CgTextLayout laid = ensureShaped().layout(wrapAt, 0f);
        return wrapAt > 0f ? Math.min(laid.totalWidth(), wrapAt) : laid.totalWidth();
    }

    private float balancedShift(float width, float wrapAt) {
        return wrapAt <= 0f ? 0f : (width - wrapAt) * leadingFraction();
    }

    // ── Painting ─────────────────────────────────────────────────────────────

    @Override
    public void paintContent(CgUiPaintContext ctx, Box box) {
        ListSymbol symbol = ListSymbol.of(this);
        if (symbol != null) {
            CgFontMetrics metrics = ensureShaped().layout(0f, 0f).metrics();
            symbol.paint(ctx.canvas(), 0f, onPixel(ctx, halfLeading(metrics)), metrics.getAscender(),
                    getStyle().getGeneralGroup().fontSize(), ListSymbol.inside(this), getStyle().getGeneralGroup().color());
            return;
        }
        // In a line with its siblings, the run draws the words; an item of the line draws its own
        if (box.isInline() && !box.isAtomicInLine()) return;
        var general = getStyle().getGeneralGroup();
        // A vertical box's words are placed as its lines see it, and turned to it as they are drawn
        boolean vertical = box.writing() != null || combined();
        float width = vertical ? box.height() : box.width(), height = vertical ? box.width() : box.height();
        FloatRect border = box.alongLines(box.border()), padding = box.alongLines(box.padding());
        float contentWidth = lineRoom(box);
        float contentX = border.left + padding.left + general.textOffsetX().resolve(width);
        float contentY = border.top + padding.top + general.textOffsetY().resolve(height);

        CgFontFamily family = resolveFamily();
        boolean wraps = wraps();
        float wrapAt = wraps ? balanced(contentWidth) : 0f;
        CgTextLayout layout = wraps
                ? ensureShaped().layout(wrapAt, 0f)
                : truncatedIfNeeded(family, contentWidth);
        if (wraps && maxLines() > 0) OverflowTips.watch(this);
        if (wraps) {
            // The lines are aligned inside the narrower width, which then sits in the box as the text aligns
            contentX += balancedShift(contentWidth, wrapAt);
            contentWidth = wrapAt;
        }

        // text-align is a distribution of what is LEFT OVER, which is why it is applied here rather
        // than inside the layout: the paragraph does not know how wide its box is.
        float leftover = wraps ? 0f : Math.max(0f, contentWidth - layout.totalWidth());
        contentY = onPixel(ctx, contentY + lineShift(box, layout));
        if (!vertical) {
            paintWords(ctx, box, family, layout, contentX, contentY, contentWidth, leftover);
            return;
        }
        if (combined()) {
            paintCombined(ctx, box, family, layout);
            return;
        }
        float x = contentX, y = contentY, room = contentWidth;
        CgTextLayout turned = layout;
        box.drawTurned(ctx.canvas(), y, turned, () -> paintWords(ctx, box, family, turned, x, y, room, leftover));
    }

    /** The text centred in its square, narrowed where it is wider. Blink's {@code LayoutTextCombine}. */
    private void paintCombined(CgUiPaintContext ctx, Box box, CgFontFamily family, CgTextLayout layout) {
        float wide = layout.totalWidth(), room = box.contentBoxWidth();
        // Up to a tenth over an em is left alone
        float em = getStyle().getGeneralGroup().fontSize(), scale = wide > em * 1.1f ? em / wide : 1f;
        ctx.canvas().save().translate(box.border().left + box.padding().left + (room - wide * scale) / 2f,
                // Centred down it too: the line is taller than the square it stands in
                box.border().top + box.padding().top + (box.contentBoxHeight() - layout.totalHeight()) / 2f).scale(scale, 1f);
        try {
            paintWords(ctx, box, family, layout, 0f, 0f, wide, 0f);
        } finally {
            ctx.canvas().restore();
        }
    }

    /** How long a line of {@code box} may be. */
    private static float lineRoom(Box box) {
        if (box.writing() == null) return box.contentBoxWidth();
        FloatRect border = box.alongLines(box.border()), padding = box.alongLines(box.padding());
        return Math.max(0f, box.height() - border.left - border.right - padding.left - padding.right);
    }

    private void paintWords(CgUiPaintContext ctx, Box box, CgFontFamily family, CgTextLayout layout, float contentX,
                            float contentY, float contentWidth, float leftover) {
        var general = getStyle().getGeneralGroup();
        paintSelection(ctx, box, layout, contentX, contentY, contentWidth);
        paintHighlightBands(ctx, layout, contentX, contentY, contentWidth);
        float unshifted = contentX;
        contentX += leftover * leadingFraction();

        if (layout.lines().isEmpty() || content().isEmpty()) return;
        // font-display: block: the text keeps its room and is not drawn until its font lands or three seconds pass
        if (font.hidesText(this)) return;

        // WHAT THE GLYPHS ACTUALLY GOT decides whether this paint was final -- see
        // CgUiPaintContext#textDegradedDrawCount. A shadow cell a worker has not built yet counts too.
        long degradedBefore = ctx.canvas().degradedDraws();

        int color = general.color();
        ComputedStyle computed = computedStyle();
        // HALF-LEADING, CSS 2.1 §10.8.1: a line box's room beyond the font's ascent and descent goes half above the
        // text and half below. The layout hangs its baseline one ascent below the line's top, so a font with a line
        // gap (Minecraft's) drew high in its box. The highlight bands above keep the whole line box, as CSS's do.
        CgFontMetrics metrics = layout.metrics();
        float halfLeading = halfLeading(metrics);
        CgTextDraw draw = ctx.canvas().textDraw().layout(layout).family(family).at(contentX, contentY + halfLeading);
        applyTextStyle(draw, family, general, computed, layout, color, ctx.textBehind());
        // OVERFLOW CLIPS THE ELEMENT'S OWN TEXT, as CSS's does -- the painter's clip covers only its children, and a
        // squeezed tab's label ran on under the next tab. Only when the line is wider than the box.
        // A vertical box's own clip is physical, and these are line space
        boolean clip = box.writing() == null && box.clips() && layout.totalWidth() > contentWidth + 0.5f;
        if (clip) {
            var edge = box.border();
            ctx.canvas().save().clip(edge.left, edge.top, Math.max(0f, box.width() - edge.left - edge.right),
                    Math.max(0f, box.height() - edge.top - edge.bottom));
        }
        try {
            ctx.spanBehind(draw);
            draw.submit();
            paintSelectedInk(ctx, box, layout, unshifted, contentX, contentY, contentY + halfLeading, contentWidth);
            paintEmphasis(ctx, layout, family, contentX, contentY + halfLeading);
        } finally {
            if (clip) ctx.canvas().restore();
        }

        if (ctx.canvas().degradedDraws() != degradedBefore) repaint();
    }

    /**
     * The stroke's reach, every outer {@code text-shadow}, the element's and its highlights', and the decoration
     * lines, so neither a layer holding this label nor a clip test cuts them off. @see CssEffects#inkOverflow
     */
    @Override
    public InkOverflow inkOverflow() {
        var general = getStyle().getGeneralGroup();
        float stroke = CssEffects.outwardPx(general);
        InkOverflow ink = CssEffects.inkOverflow(general.textShadow(), stroke);
        for (HighlightStyle style : shapedHighlights.values()) {
            InkOverflow highlight = CssEffects.inkOverflow(style.textShadow(), stroke);
            ink = new InkOverflow(Math.max(ink.left(), highlight.left()), Math.max(ink.top(), highlight.top()),
                    Math.max(ink.right(), highlight.right()), Math.max(ink.bottom(), highlight.bottom()));
        }
        if (shapedDecorations.isEmpty()) return ink;
        // Generous: an overline grows up from the text's top, an underline hangs its offset below, a wave more
        float thick = shapedThickness > 0f ? shapedThickness : Math.max(1f, general.fontSize() / 5f);
        float offset = Float.isNaN(shapedUnderlineOffset) ? 0f : Math.max(0f, shapedUnderlineOffset);
        float above = shapedDecorations.contains(TextDecorationLine.OVERLINE) ? 3f * thick : 0f;
        float below = shapedDecorations.contains(TextDecorationLine.UNDERLINE) ? offset + 3f * thick : 0f;
        return new InkOverflow(ink.left(), Math.max(ink.top(), above), ink.right(), Math.max(ink.bottom(), below));
    }

    /**
     * The cascade's text style on {@code draw}. Each {@code ::highlight} that sets {@code text-shadow} casts it from its
     * own glyphs alone.
     *
     * <p>A glyph's highlight is its run's, read as {@link #paintHighlightBands} reads it: shaping breaks a run at every
     * span boundary, so one run never spans two highlights. Glyphs are counted in the order {@code CgBakedGlyphs} lays
     * them, line by line and run by run.</p>
     */
    private void applyTextStyle(CgTextDraw draw, CgFontFamily family, GeneralGroup general, ComputedStyle computed,
                                CgTextLayout layout, int color, @Nullable ComputedStyle behind) {
        HighlightStyle[] perChar = highlightPerChar;
        List<HighlightStyle> scoped = null;
        int[] scopes = null;
        if (perChar != null) {
            int glyph = 0;
            for (List<CgShapedRun> line : layout.lines()) {
                for (CgShapedRun run : line) {
                    int count = run.bakedGlyphCount();
                    int at = run.sourceStart();
                    HighlightStyle style = at >= 0 && at < perChar.length ? perChar[at] : null;
                    if (style != null && !style.textShadow().isEmpty()) {
                        if (scoped == null) {
                            scoped = new ArrayList<>();
                            scopes = new int[layout.baked().glyphCount()];
                            Arrays.fill(scopes, -1);
                        }
                        int scope = scoped.indexOf(style);
                        if (scope < 0) {
                            scope = scoped.size();
                            scoped.add(style);
                        }
                        Arrays.fill(scopes, glyph, Math.min(scopes.length, glyph + count), scope);
                    }
                    glyph += count;
                }
            }
        }
        textStyle.applyTo(draw, family, general, computed, color, scoped == null ? List.of() : scoped, scopes,
                behind);
    }

    /**
     * The widest stroke this label can actually draw, in em.
     *
     * <p>A wider declaration is clamped to this rather than refused, so read it to show a real cap
     * instead of letting an author drag a slider past the point where nothing changes:</p>
     *
     * <pre>{@code
     * float capPx = label.maxStrokeWidthEm() * fontSize;   // what the slider's max should be
     * }</pre>
     *
     * <p>It depends on the FACE: a face carrying a dense script is banded narrower, so two labels in
     * one window can answer differently. Ask the label, never a constant.</p>
     */
    public float maxStrokeWidthEm() {
        return CgFontRegistry.get().maxStrokeWidthEm(resolveFamily());
    }

    /**
     * The band behind a highlighted range.
     *
     * <p>Returns immediately for every ordinary label: {@link #highlightPerChar} is null unless
     * something resolved a highlight.</p>
     *
     * <p><b>Adjacent runs of one highlight are ONE band</b>, accumulated and flushed when the style
     * changes. Per-run was indistinguishable while a band was a plain rectangle — two abutting rects
     * of one colour look like one — and stops being so the moment a band has geometry: per-run padding
     * opens a gap inside a single highlighted phrase and per-run rounding rounds every interior
     * boundary, so one phrase draws as several pills. Shaping breaks a run for reasons of its own (a
     * font fallback, a script change), so "one highlight" and "one run" were never the same thing.</p>
     */
    private void paintHighlightBands(CgUiPaintContext ctx, CgTextLayout layout,
                                     float contentX, float contentY, float contentWidth) {
        HighlightStyle[] perChar = highlightPerChar;
        if (perChar == null || perChar.length == 0) return;
        List<List<CgShapedRun>> lines = layout.lines();
        if (lines.isEmpty()) return;

        float lineHeight = layout.totalHeight() / lines.size();
        float y = contentY;
        for (int index = 0; index < lines.size(); index++) {
            List<CgShapedRun> line = lines.get(index);
            float x = contentX + lineStart(layout, index, contentWidth);
            HighlightStyle pending = null;
            float pendingX = x;
            float pendingWidth = 0f;
            int paragraph = layout.baked().lineTextStart()[index];
            for (CgShapedRun run : line) {
                int at = paragraph + run.sourceStart();
                // The run's FIRST character decides, because a run cannot span two highlights: the
                // boundary that made them different styles is also a shaping boundary.
                HighlightStyle style = at >= 0 && at < perChar.length ? perChar[at] : null;
                if (style != pending) {
                    paintBand(ctx, pending, pendingX, y, pendingWidth, lineHeight);
                    pending = style;
                    pendingX = x;
                    pendingWidth = 0f;
                }
                pendingWidth += run.totalAdvance();
                x += run.totalAdvance();
            }
            paintBand(ctx, pending, pendingX, y, pendingWidth, lineHeight);
            y += lineHeight;
        }
    }

    private void paintBand(CgUiPaintContext ctx, @Nullable HighlightStyle style,
                           float x, float y, float width, float height) {
        if (style == null || width <= 0f) return;
        int background = style.backgroundColor();
        if ((background >>> 24) == 0) return;
        CgCornerRadii corners = style.cornerRadii(width, height);
        if (corners == null) {
            ctx.canvas().fill(x, y, width, height, background);
            return;
        }
        if (roundedBands == null) roundedBands = new CgUiImagePainter();
        roundedBands.fill(ctx, background, x, y, width, height).radii(corners).draw();
    }

    /** For a band with a border-radius; most text never has one. */
    @Nullable
    private CgUiImagePainter roundedBands;

    // ── Ellipsis ─────────────────────────────────────────────────────────────

    private boolean isEllipsized() {
        return getStyle().getGeneralGroup().textOverflow() != TextOverflow.CLIP;
    }

    /**
     * Whether some of it is cut off, by {@code text-overflow} or a line limit: what {@link OverflowTips} asks before
     * showing it whole.
     */
    public boolean isTruncated() {
        Box box = box();
        if (box == null) return false;
        if (!wraps()) return !truncatedStringFor(resolveFamily(), lineRoom(box)).equals(content());
        int limit = maxLines();
        if (limit <= 0) return false;
        // Shaped again without the limit, to see whether it would have gone on
        CgShapedParagraph whole = styled(CgTextLayout.of(content(), resolveFamily())).maxLines(0).shape();
        return whole.layout(balanced(lineRoom(box)), 0f).lines().size() > limit;
    }

    private CgTextLayout truncatedIfNeeded(CgFontFamily family, float contentWidth) {
        String display = truncatedStringFor(family, contentWidth);
        if (display.equals(content())) return ensureShaped().layout(0f, 0f);
        // A different, shorter string, so the retained paragraph cannot serve. Spans come along
        // clipped, which is what keeps a half-highlighted token from failing validation.
        //
        // Known and accepted: the search that chose this cut measured UNSPANNED, while what is painted
        // here is spanned, and separately-shaped runs lose the kerning across their boundary. The
        // painted width can differ by a fraction of a pixel per span. Making the probe span-aware means
        // shaping styled text on every step of the search -- the exact cost the memo exists to avoid --
        // for an error smaller than the ellipsis glyph.
        return shape(display, family, shapedHighlights).layout(0f, 0f);
    }

    /**
     * The string that fits, with an ellipsis, memoised on everything the answer depends on.
     *
     * <p>Truncates the STRING and re-shapes; it never drops glyphs from a shaped run, because shaping
     * is not a per-character mapping and cutting the glyph array splits clusters.</p>
     */
    private String truncatedStringFor(CgFontFamily family, float contentWidth) {
        String source = content();
        if (!isEllipsized()) return source;
        // Under a pixel over is the box rounded to whole device pixels, as in unrounded()
        if (contentWidth <= 0f || ensureShaped().layout(0f, 0f).totalWidth() - contentWidth < 1f) {
            return source;
        }
        if (truncated != null && source.equals(truncatedForText) && family == truncatedForFamily
                && contentWidth == truncatedForWidth) {
            OverflowTips.watch(this);
            return truncated;
        }

        TextOverflow overflow = getStyle().getGeneralGroup().textOverflow();
        String ellipsis = overflow == TextOverflow.ELLIPSIS ? ellipsisFor(family) : overflow.marker();
        int low = 0;
        int high = source.length();
        String best = ellipsis;
        while (low <= high) {
            int mid = (low + high) >>> 1;
            String candidate = source.substring(0, emojiPictures ? CgEmojiTokens.snap(source, mid) : mid) + ellipsis;
            if (probeWidth(candidate, family) <= contentWidth) {
                best = candidate;
                low = mid + 1;
            } else {
                high = mid - 1;
            }
        }
        truncated = best;
        truncatedForText = source;
        truncatedForFamily = family;
        truncatedForWidth = contentWidth;
        OverflowTips.watch(this);
        return best;
    }

    /**
     * The width of one probe, <b>measured at this element's own weight</b>.
     *
     * <p>The search is a binary search over widths, so it is only correct if what it probes is what
     * will be painted — and synthetic bold is wider than regular. Measured thin and painted bold,
     * every truncation cuts a character or two late and the ellipsis sits outside the box it was
     * computed to fit. Ordinary labels stay on the unspanned shaper, which is a fraction of a pixel
     * away from the styled one and a fraction of a pixel this method compares against a box.</p>
     */
    private float probeWidth(String candidate, CgFontFamily family) {
        var general = getStyle().getGeneralGroup();
        FontWeight weight = drawnWeight();
        FontStyle fontStyle = general.fontStyle();
        if (weight.equals(FontWeight.NORMAL) && !fontStyle.isSlanted()) {
            return styled(CgTextLayout.of(candidate, family)).build().totalWidth();
        }
        return styled(CgTextLayout.of(
                new CgStyledText(candidate, List.of(
                        new CgStyleSpan(0, candidate.length(), weight.value(), fontStyle.italic(), fontStyle.angle(), null, 0, null, 0f, 0))),
                resolveGroup())).build().totalWidth();
    }

    /**
     * {@code …} when the primary font can draw it, {@code ...} when it cannot — Blink's rule
     * ({@code LineTruncator::ComputeEllipsisText} asks {@code PrimaryFont()} alone). The bundled
     * {@code Minecraft.otf} has no U+2026, so its labels end in three of its own periods
     * rather than a glyph borrowed from another face.
     */
    private static String ellipsisFor(CgFontFamily family) {
        return family.getPrimarySource().canDisplayCodePoint(ELLIPSIS_CODE_POINT)
                ? ELLIPSIS
                : ELLIPSIS_FALLBACK;
    }

    @Override
    public String toString() {
        return "UIText(" + Objects.toString(text.get(), "") + ")";
    }

    /** What {@code font-variant-emoji} comes to: {@code normal} is Unicode's own list, as in Chrome, so an arrow is text. */
    private CgFontVariantEmoji variantEmoji(GeneralGroup general) {
        CgFontVariantEmoji written = general.fontVariantEmoji();
        return written == CgFontVariantEmoji.NORMAL ? CgFontVariantEmoji.UNICODE : written;
    }
}
