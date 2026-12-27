package com.crystalgui.style.property.visual;

import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.color.ColorValue;
import com.crystalgui.style.CssLength;
import com.crystalgui.style.sheet.StyleRule;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * CSS {@code background}: image layers and/or a colour, with each image's place, size, repeat and boxes; every
 * omitted part reset.
 *
 * <pre>
 *   background: #2E3540;                              colour, no image
 *   background: asset("crystalgui:ore", "button");    image, transparent colour
 *   background: linear-gradient(#000, #fff) #222;     both, in either order
 *   background: radial-gradient(...), linear-gradient(...) #222;   layers, first on top; the colour in the last
 *   background: url(map.png) center / cover no-repeat #222;
 *   background: url(icon.png) no-repeat right top content-box;   
 *   background: none;                                 neither
 * </pre>
 *
 * <p>What a layer leaves out is reset, as is {@code background-tint}, which is ours, so a rule writing
 * {@code background} states the whole background. A colour paints under the image, as in CSS; to recolour the image
 * itself, write {@code background-tint}.</p>
 */
public final class BackgroundShorthand implements Shorthand {

    @Override
    public String name() {
        return "background";
    }

    @Override
    public List<StyleProperty<?>> longhands() {
        return List.of(StylePropertyRegistry.BACKGROUND_IMAGE, StylePropertyRegistry.BACKGROUND_COLOR,
                StylePropertyRegistry.BACKGROUND_TINT, StylePropertyRegistry.BACKGROUND_SIZE,
                StylePropertyRegistry.BACKGROUND_POSITION_X, StylePropertyRegistry.BACKGROUND_POSITION_Y,
                StylePropertyRegistry.BACKGROUND_REPEAT, StylePropertyRegistry.BACKGROUND_ORIGIN,
                StylePropertyRegistry.BACKGROUND_CLIP, StylePropertyRegistry.BACKGROUND_ATTACHMENT);
    }

    @Override
    public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
        List<String> layers = CssParsingUtil.splitTopLevelCommas(value);
        List<String> images = new ArrayList<>();
        String color = null;
        List<Layer> placed = new ArrayList<>();
        for (int i = 0; i < layers.size(); i++) {
            Layer layer = Layer.read(layers.get(i));
            // Only the last layer may carry the colour, as CSS's grammar has it
            if (layer == null || layer.color != null && i < layers.size() - 1) return false;
            if (layer.color != null) color = layer.color;
            if (layer.image != null) images.add(layer.image);
            else if (layers.size() > 1 && i < layers.size() - 1) return false;
            // A colour alone in the last layer is no image layer, unless it says where it is cut
            if (layer.image == null && layer.color != null && layers.size() > 1) {
                if (!layer.places()) continue;
                images.add("none");
            }
            placed.add(layer);
        }
        if (placed.isEmpty()) return false;
        List<String> sizes = new ArrayList<>(), across = new ArrayList<>(), down = new ArrayList<>(),
                repeats = new ArrayList<>(), origins = new ArrayList<>(), clips = new ArrayList<>(),
                attachments = new ArrayList<>();
        for (Layer layer : placed) {
            String x = null, y = null;
            if (layer.position != null) {
                DrawableAlign at = DrawableAlign.Value.background(layer.position);
                if (at == null) return false;
                x = DrawableAlign.Axis.write(new DrawableAlign.Axis(at.xFactor(), at.xOffset()), true);
                y = DrawableAlign.Axis.write(new DrawableAlign.Axis(at.yFactor(), at.yOffset()), false);
            }
            sizes.add(layer.size);
            across.add(x);
            down.add(y);
            repeats.add(layer.repeat);
            // One box is both; two are the origin then the clip
            origins.add(layer.origin == null && layer.area ? "border-box" : layer.origin);
            clips.add(layer.intoText ? "text" : layer.area ? "border-area" : layer.clip == null ? layer.origin : layer.clip);
            attachments.add(layer.attachment);
        }

        List<StyleRule.Declaration> made = new ArrayList<>();
        made.add(declared(StylePropertyRegistry.BACKGROUND_IMAGE, images.isEmpty() ? null : String.join(", ", images), important));
        made.add(declared(StylePropertyRegistry.BACKGROUND_COLOR, color, important));
        made.add(Shorthand.initial(StylePropertyRegistry.BACKGROUND_TINT, important));
        made.add(LayerList.declared(StylePropertyRegistry.BACKGROUND_SIZE, sizes, important));
        made.add(LayerList.declared(StylePropertyRegistry.BACKGROUND_POSITION_X, across, important));
        made.add(LayerList.declared(StylePropertyRegistry.BACKGROUND_POSITION_Y, down, important));
        made.add(LayerList.declared(StylePropertyRegistry.BACKGROUND_REPEAT, repeats, important));
        made.add(LayerList.declared(StylePropertyRegistry.BACKGROUND_ORIGIN, origins, important));
        made.add(LayerList.declared(StylePropertyRegistry.BACKGROUND_CLIP, clips, important));
        made.add(LayerList.declared(StylePropertyRegistry.BACKGROUND_ATTACHMENT, attachments, important));
        for (StyleRule.Declaration each : made) {
            if (each.value().compute() == null) return false;
        }
        out.addAll(made);
        return true;
    }

    private static <T> StyleRule.Declaration declared(StyleProperty<T> property, @Nullable String value, boolean important) {
        return value == null ? Shorthand.initial(property, important) : Shorthand.declaration(property, value, important);
    }

    /** One comma-separated layer's parts, each as written, or null where it is left out. */
    private static final class Layer {
        @Nullable String image, color, position, size, repeat, origin, clip, attachment;

        boolean intoText;
        boolean area;

        boolean places() {
            return position != null || size != null || repeat != null || origin != null || attachment != null || intoText || area;
        }

        @Nullable
        static Layer read(String text) {
            List<String> words = words(text);
            if (words.isEmpty()) return null;
            Layer layer = new Layer();
            boolean sizing = false;
            // The position is one run of words, and a size follows it straight away
            boolean placing = false;
            for (String word : words) {
                String lower = word.toLowerCase(Locale.ROOT);
                boolean place = !sizing && (PLACES.contains(lower) || isLength(word));
                if (place && layer.position != null && !placing) return null;
                if (word.equals("/")) {
                    if (sizing || !placing) return null;
                    sizing = true;
                } else if (sizing && (lower.equals("auto") || lower.equals("cover") || lower.equals("contain")
                        || isLength(word))) {
                    layer.size = layer.size == null ? word : layer.size + " " + word;
                } else if (PLACES.contains(lower) || isLength(word)) {
                    layer.position = layer.position == null ? word : layer.position + " " + word;
                } else if (ATTACHMENTS.contains(lower) && layer.attachment == null) {
                    layer.attachment = word;
                } else if (REPEATS.contains(lower)) {
                    layer.repeat = layer.repeat == null ? word : layer.repeat + " " + word;
                } else if (BOXES.contains(lower)) {
                    if (layer.origin == null) layer.origin = word;
                    else if (layer.clip == null) layer.clip = word;
                    else return null;
                } else if (lower.equals("border-area") && !layer.area) {
                    layer.area = true;
                } else if (lower.equals("text") && !layer.intoText) {
                    layer.intoText = true;
                } else if (layer.color == null && isColor(word)) {
                    layer.color = word;
                } else if (layer.image == null) {
                    layer.image = word;
                } else {
                    return null;
                }
                placing = place;
            }
            return sizing && layer.size == null ? null : layer;
        }

        /** A written colour, or one that names {@code currentcolor}. */
        private static boolean isColor(String word) {
            return ColorValue.parseCssColor(word.replaceAll("(?i)currentcolor", "black")) != null;
        }

        private static boolean isLength(String word) {
            return CssLength.parse(word) != null;
        }
    }

    private static final Set<String> PLACES = Set.of("left", "right", "top", "bottom", "center");
    private static final Set<String> ATTACHMENTS = Set.of("scroll", "fixed", "local");
    private static final Set<String> REPEATS = Set.of("repeat", "no-repeat", "repeat-x", "repeat-y", "space", "round");
    private static final Set<String> BOXES = Set.of("border-box", "padding-box", "content-box");

    /** {@code text} split at spaces and at {@code /}, which is its own word, outside brackets and quotes. */
    private static List<String> words(String text) {
        List<String> out = new ArrayList<>();
        int depth = 0, from = 0;
        char quote = 0;
        for (int i = 0; i <= text.length(); i++) {
            char c = i == text.length() ? ' ' : text.charAt(i);
            if (quote != 0 && i < text.length()) {
                if (c == quote) quote = 0;
            } else if (c == '"' || c == '\'') {
                quote = c;
            } else if (c == '(') {
                depth++;
            } else if (c == ')') {
                depth--;
            } else if (depth == 0 && (Character.isWhitespace(c) || c == '/') || i == text.length()) {
                if (i > from) out.add(text.substring(from, i));
                if (c == '/') out.add("/");
                from = i + 1;
            }
        }
        return out;
    }
}
