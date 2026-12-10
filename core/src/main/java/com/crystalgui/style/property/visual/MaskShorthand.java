package com.crystalgui.style.property.visual;

import com.crystalgui.style.CssLength;
import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.Shorthand;
import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.image.MaskComposite;
import com.crystalgui.style.sheet.StyleRule;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * CSS {@code mask}: image layers, each {@code <image> <position> / <size> <repeat> <origin> <composite>} in any order,
 * every omitted part reset.
 *
 * <pre>
 *   mask: url(mymod:fade.png);                                        tiled at its own size from the top left
 *   mask: url(mymod:heart.png) center / contain no-repeat;            one heart, as large as fits
 *   mask: url(mymod:hole.png) exclude, linear-gradient(#fff, #fff);   the hole cut out of the whole
 *   mask: none;                                                       no mask
 * </pre>
 *
 * <p>Position, size, repeat and origin take one value for the whole mask, so layers that ask for different ones are
 * refused. {@code mask-offset}, ours, is not part of it.</p>
 */
public final class MaskShorthand implements Shorthand {

    @Override
    public String name() {
        return "mask";
    }

    @Override
    public List<StyleProperty<?>> longhands() {
        return List.of(StylePropertyRegistry.MASK_IMAGE, StylePropertyRegistry.MASK_COMPOSITE,
                StylePropertyRegistry.MASK_POSITION, StylePropertyRegistry.MASK_SIZE,
                StylePropertyRegistry.MASK_REPEAT, StylePropertyRegistry.MASK_ORIGIN);
    }

    /** What one layer says about where its image goes; null where it says nothing. */
    private record Geometry(@Nullable String position, @Nullable String size, @Nullable String repeat,
                            @Nullable String origin) {
    }

    @Override
    public boolean expand(List<StyleRule.Declaration> out, String value, boolean important) {
        List<String> images = new ArrayList<>();
        List<String> operators = new ArrayList<>();
        Geometry geometry = null;
        for (String layer : CssParsingUtil.splitTopLevelCommas(value)) {
            String image = null, repeat = null, origin = null;
            MaskComposite.Operator operator = null;
            List<String> position = new ArrayList<>(2), size = new ArrayList<>(2);
            boolean sizing = false, positionEnded = false, said = false;
            for (String token : tokens(layer)) {
                String lower = token.toLowerCase(Locale.ROOT);
                if (token.equals("/")) {
                    if (sizing || position.isEmpty()) return false;
                    sizing = true;
                    continue;
                }
                if (sizing && size.size() < 2 && isSize(lower)) {
                    size.add(lower);
                    continue;
                }
                if (!positionEnded && !sizing && position.size() < 2 && isPosition(lower)) {
                    position.add(lower);
                    continue;
                }
                positionEnded |= !position.isEmpty();
                MaskComposite.Operator o = MaskComposite.operator(token);
                if (o != null && operator == null) operator = o;
                else if (repeat == null && keyword(BackgroundRepeat.class, lower)) repeat = lower;
                else if (origin == null && keyword(BoxOrigin.class, lower)) origin = lower;
                else if (o == null && image == null) image = token;
                else return false;
                said = true;
            }
            if (!said && position.isEmpty() || sizing && size.isEmpty()) return false;
            images.add(image == null ? "none" : image);
            operators.add((operator == null ? MaskComposite.Operator.ADD : operator).css());
            Geometry here = new Geometry(position.isEmpty() ? null : String.join(" ", position),
                    size.isEmpty() ? null : String.join(" ", size), repeat, origin);
            if (geometry != null && !Objects.equals(geometry, here)) return false;
            geometry = here;
        }
        if (geometry == null) return false;

        List<StyleRule.Declaration> made = new ArrayList<>(6);
        made.add(Shorthand.declaration(StylePropertyRegistry.MASK_IMAGE, String.join(", ", images), important));
        made.add(Shorthand.declaration(StylePropertyRegistry.MASK_COMPOSITE, String.join(", ", operators), important));
        add(made, StylePropertyRegistry.MASK_POSITION, geometry.position(), important);
        add(made, StylePropertyRegistry.MASK_SIZE, geometry.size(), important);
        add(made, StylePropertyRegistry.MASK_REPEAT, geometry.repeat(), important);
        add(made, StylePropertyRegistry.MASK_ORIGIN, geometry.origin(), important);
        for (StyleRule.Declaration declaration : made) {
            if (declaration.value().compute() == null) return false;
        }
        out.addAll(made);
        return true;
    }

    private static <T> void add(List<StyleRule.Declaration> made, StyleProperty<T> property, @Nullable String raw,
                                boolean important) {
        made.add(raw == null ? Shorthand.initial(property, important)
                : Shorthand.declaration(property, raw, important));
    }

    /** A layer's parts, with each {@code /} outside brackets a part of its own. */
    private static List<String> tokens(String layer) {
        List<String> out = new ArrayList<>();
        for (String token : CssParsingUtil.splitTopLevelSpaces(layer.trim())) {
            if (token.indexOf('(') >= 0 || token.indexOf('"') >= 0 || token.indexOf('/') < 0) {
                out.add(token);
                continue;
            }
            String[] halves = token.split("/", -1);
            for (int i = 0; i < halves.length; i++) {
                if (i > 0) out.add("/");
                if (!halves[i].isEmpty()) out.add(halves[i]);
            }
        }
        return out;
    }

    private static boolean isPosition(String token) {
        return switch (token) {
            case "left", "right", "top", "bottom", "center", "0" -> true;
            default -> token.endsWith("%") || CssLength.parse(token) != null;
        };
    }

    private static boolean isSize(String token) {
        return token.equals("auto") || token.equals("contain") || token.equals("cover") || token.endsWith("%")
                || CssLength.parse(token) != null;
    }

    private static boolean keyword(Class<? extends Enum<?>> type, String token) {
        for (Enum<?> each : type.getEnumConstants()) {
            if (each.name().toLowerCase(Locale.ROOT).replace('_', '-').equals(token)) return true;
        }
        return false;
    }
}
