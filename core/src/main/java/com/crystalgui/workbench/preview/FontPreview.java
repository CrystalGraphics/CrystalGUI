package com.crystalgui.workbench.preview;

import com.crystalgraphics.api.font.CgFont;
import com.crystalgraphics.api.font.CgFontAxisInfo;
import com.crystalgraphics.api.font.CgFontFamily;
import com.crystalgraphics.api.font.CgFontStyle;
import com.crystalgraphics.api.font.CgFontVariation;
import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgraphics.job.CgJobKey;
import com.crystalgraphics.job.CgJobLane;
import com.crystalgui.core.async.JobScheduler;
import com.crystalgui.document.BytesDocumentModel;
import com.crystalgui.document.Document;
import com.crystalgui.document.DocumentEditor;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.render.text.FontFamilyCache;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.service.UiClipboard;
import com.crystalgui.widget.control.Slider;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.scroll.ScrollerView;
import com.crystalgui.widget.text.UIText;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A font file beside nothing, since it has no text: its sample at several sizes, its variable axes as sliders, and every
 * character it draws.
 *
 * <pre>{@code
 * workbench.previews().contribute(owner, FilePreview.of("crystalgui:font", "Font")
 *         .files(DocumentKind.FilePatterns.extension("ttf")).view(FontPreview::new));
 * }</pre>
 *
 * <ul>
 *   <li>A collection shows its first face.</li>
 *   <li>The sample field is kept with the tab.</li>
 * </ul>
 */
public final class FontPreview implements DocumentEditor {

    private static final String PANGRAM = "The quick brown fox jumps over the lazy dog";

    private final Document document;
    private final UIElement root = new UIElement().addClass("font-preview");
    private final UIText title = new UIText("");
    private final UIText details = new UIText("");
    private final TextField sample = new TextField();
    private final UIElement axes = new UIElement().addClass("font-axes");
    private final ScrollerView scroller = new ScrollerView();
    private final Specimen specimen = new Specimen();

    private final Map<String, Float> axisValues = new HashMap<>();
    private byte[] bytes;
    private CgFont font;
    private int loads;
    private boolean stale = true;

    public FontPreview(Document document) {
        this.document = document;
        title.addClass("font-title");
        details.addClass("font-details");
        sample.addClass("font-sample");
        sample.setPlaceholder(PANGRAM);
        sample.attachListener(text -> specimen.changed());

        UIElement header = new UIElement().addClass("font-header");
        header.append(title, details, sample, axes);
        scroller.addClass("font-scroller");
        scroller.append(specimen);
        root.append(header, scroller);

        root.whileConnected(() -> document.model().onChanged().connect(() -> stale = true));
        root.onConnected(() -> root.document().scheduler().every(root, seconds -> tick()));
    }

    @Override
    public UIElement view() {
        return root;
    }

    /** The font as the axes have it, or null when the file is not a font. */
    public CgFont font() {
        return font;
    }

    /** How many characters the font draws; 0 until they have been counted. */
    public int characterCount() {
        return specimen.characters.length;
    }

    @Override
    public void disposeView() {
        if (font != null) font.dispose();
        font = null;
    }

    private void tick() {
        if (root.box() == null) return;
        if (stale) {
            stale = false;
            read();
        }
        specimen.fit();
    }

    private void read() {
        bytes = document.model() instanceof BytesDocumentModel file ? file.bytes() : null;
        axisValues.clear();
        load();
        title.setText(font == null ? document.resource().name() : "");
        details.setText(font == null ? "This file is not a font" : "");
        sample.setDisplayed(font != null);
        axes.removeAll();
        specimen.characters = new int[0];
        if (font == null) return;

        title.setText(font.getFamilyName());
        details.setText(font.getStyleName() + "  ·  " + font.getGlyphCount() + " glyphs  ·  "
                + (bytes.length + 1023) / 1024 + " KB");
        for (CgFontAxisInfo axis : font.getVariationAxes()) axisRow(axis);
        specimen.changed();

        CgFont counted = font;
        JobScheduler.shared().job(CgJobKey.of(this, "characters"), CgJobLane.LATENCY, ctx -> covered(counted))
                .onDone(found -> {
                    if (found == null || counted != font) return;
                    specimen.characters = found;
                    specimen.changed();
                }).submit();
    }

    /** One face open at a time: a dragged axis would otherwise leave a face for every value it passed. */
    private void load() {
        if (font != null) font.dispose();
        font = null;
        if (bytes == null || bytes.length == 0) return;
        List<CgFontVariation> variations = new ArrayList<>();
        axisValues.forEach((tag, value) -> variations.add(new CgFontVariation(tag, value)));
        try {
            font = CgFont.load(bytes, "preview:" + System.identityHashCode(this) + ":" + loads++, CgFontStyle.REGULAR,
                    variations);
        } catch (RuntimeException broken) {
            font = null;
        }
        specimen.families.clear();
    }

    private void axisRow(CgFontAxisInfo axis) {
        UIElement row = new UIElement().addClass("font-axis");
        UIText name = new UIText(axisName(axis));
        name.addClass("font-axis-name");
        float whole = axis.getMaxValue() - axis.getMinValue() >= 20 ? 1f : 0.1f;
        Slider slider = new Slider().setRange(axis.getMinValue(), axis.getMaxValue()).setStep(whole)
                .setValue(axis.getDefaultValue());
        UIText value = new UIText(number(axis.getDefaultValue()));
        value.addClass("font-axis-value");
        slider.attachListener(chosen -> {
            value.setText(number(chosen));
            axisValues.put(axis.getTag(), chosen);
            load();
            specimen.changed();
        });
        row.append(name, slider, value);
        axes.append(row);
    }

    // A file often names a registered axis by its tag alone
    private static String axisName(CgFontAxisInfo axis) {
        String name = axis.getName();
        if (name != null && !name.equals(axis.getTag())) return name;
        return switch (axis.getTag()) {
            case "wght" -> "Weight";
            case "wdth" -> "Width";
            case "slnt" -> "Slant";
            case "ital" -> "Italic";
            case "opsz" -> "Optical size";
            default -> axis.getTag();
        };
    }

    private static String number(float value) {
        return value == Math.rint(value) ? Integer.toString((int) value) : String.format("%.1f", value);
    }

    /** Every code point {@code font} has a glyph for, controls left out. */
    private static int[] covered(CgFont font) {
        int[] found = new int[256];
        int count = 0;
        // Past plane 2 there are only tags and private use
        for (int code = 0x21; code < 0x30000; code++) {
            if (font.isDisposed()) return null;
            if (Character.isISOControl(code) || Character.isWhitespace(code) || !font.canDisplayCodePoint(code)) continue;
            if (count == found.length) found = Arrays.copyOf(found, count * 2);
            found[count++] = code;
        }
        return Arrays.copyOf(found, count);
    }

    /** The sizes and the grid, drawn by hand so a font of forty thousand characters costs only the rows on screen. */
    private final class Specimen extends UIElement {

        private static final float PAD = 20f, LABEL = 44f, CELL = 44f, GLYPH = 24f, GAP = 10f;
        private final int[] sizes = {12, 16, 20, 28, 40, 56, 72};

        private final Map<Integer, CgFontFamily> families = new HashMap<>();
        private int[] characters = new int[0];
        private float fittedWidth = -1, fittedHeight = -1;
        /** The character under the pointer, or -1. */
        private int hovered = -1;
        private int copied = -1;

        private Specimen() {
            addClass("font-specimen");
            onMouseMove.attachListener((element, event) -> {
                int under = characterAt(event.getPosition().x(), event.getPosition().y());
                if (under == hovered) return;
                hovered = under;
                copied = -1;
                repaint();
            }, true, false);
            onMouseLeave.connect(event -> {
                hovered = -1;
                repaint();
            });
            // A click on a character copies it
            onMouseDown.connect(event -> {
                int under = characterAt(event.getPosition().x(), event.getPosition().y());
                if (under < 0 || event.getButtonId() != CgMouseCodes.LEFT_BUTTON) return;
                UiClipboard.process().setText(new String(Character.toChars(characters[under])));
                copied = under;
                repaint();
            });
        }

        private int characterAt(float pointerX, float pointerY) {
            Box box = box();
            if (box == null) return -1;
            var local = toLocal(pointerX, pointerY);
            float x = local.x - PAD, y = local.y - waterfallHeight();
            int columns = columns(box.width());
            if (x < 0 || y < 0 || x >= columns * CELL) return -1;
            int index = (int) (y / CELL) * columns + (int) (x / CELL);
            return index < characters.length ? index : -1;
        }

        void changed() {
            fittedHeight = -1;
            repaint();
        }

        /** The UI's own font: an icon font has no digits to label itself with. */
        private CgFontFamily labels() {
            return FontFamilyCache.resolve(getStyle().getGeneralGroup().fontFamily(), 11f);
        }

        private CgFontFamily at(int size) {
            return families.computeIfAbsent(size, px -> CgFontFamily.of(font.atSize(px)));
        }

        private int columns(float width) {
            return Math.max(1, (int) ((width - PAD * 2) / CELL));
        }

        private float waterfallHeight() {
            float height = PAD;
            for (int size : sizes) height += size * 1.35f + GAP;
            return height + PAD;
        }

        /** As tall as what is in it, so the scroller has something to scroll. */
        void fit() {
            Box box = box();
            if (box == null || font == null || box.width() == fittedWidth && fittedHeight >= 0) return;
            fittedWidth = box.width();
            int rows = (characters.length + columns(fittedWidth) - 1) / columns(fittedWidth);
            fittedHeight = waterfallHeight() + rows * CELL + PAD;
            layout(l -> l.height(fittedHeight));
        }

        @Override
        public void paintContent(CgUiPaintContext ctx, Box box) {
            if (font == null) return;
            int ink = getStyle().getGeneralGroup().color();
            int quiet = ink & 0x00FFFFFF | 0x80000000;
            int rule = ink & 0x00FFFFFF | 0x18000000;
            String text = sample.value.get().isEmpty() ? PANGRAM : sample.value.get();
            float top = scroller.scrollTop(), bottom = top + (scroller.box() == null ? box.height() : scroller.box().height());

            float y = PAD;
            for (int size : sizes) {
                float line = size * 1.35f;
                if (y + line >= top && y <= bottom) {
                    draw(ctx, labels(), Integer.toString(size), PAD, y + (line - 16f) * 0.5f, quiet);
                    draw(ctx, at(size), text, PAD + LABEL, y, ink);
                }
                y += line + GAP;
            }

            float grid = waterfallHeight();
            if (characters.length == 0) return;
            ctx.canvas().box(PAD, grid - PAD * 0.5f, box.width() - PAD * 2, 1f).fill(rule).draw();
            int columns = columns(box.width());
            int first = Math.max(0, (int) ((top - grid) / CELL));
            int last = Math.min((characters.length - 1) / columns, (int) ((bottom - grid) / CELL));
            CgFontFamily family = at((int) GLYPH);
            var metrics = family.getLayoutMetrics();
            float inset = (CELL - metrics.getAscender() - metrics.getDescender()) * 0.5f;
            for (int row = first; row <= last; row++) {
                for (int column = 0; column < columns; column++) {
                    int index = row * columns + column;
                    if (index >= characters.length) break;
                    if (index == hovered) {
                        ctx.canvas().box(PAD + column * CELL, grid + row * CELL, CELL, CELL).fill(rule).draw();
                    }
                    draw(ctx, family, new String(Character.toChars(characters[index])),
                            PAD + column * CELL + CELL * 0.25f, grid + row * CELL + inset, ink);
                }
            }
            drawHovered(ctx, box, grid, columns, ink);
        }

        /** The hovered character's code point, under its cell. */
        private void drawHovered(CgUiPaintContext ctx, Box box, float grid, int columns, int ink) {
            if (hovered < 0 || hovered >= characters.length) return;
            String code = String.format("U+%04X", characters[hovered]) + (copied == hovered ? "  copied" : "");
            float width = copied == hovered ? 118f : 62f;
            float x = Math.min(PAD + hovered % columns * CELL, box.width() - width - 4f);
            float y = grid + (hovered / columns + 1) * CELL - 2f;
            ctx.canvas().box(x, y, width, 20f).fill(0xF0101012).draw();
            draw(ctx, labels(), code, x + 6f, y + 3f, ink);
        }

        private void draw(CgUiPaintContext ctx, CgFontFamily family, String text, float x, float y, int argb) {
            ctx.canvas().textDraw().text(text).family(family).at(x, y).color(argb).submit();
        }
    }
}
