package com.crystalgui.render.image;

import com.crystalgraphics.api.material.CgMaterialArchetypes;
import com.crystalgraphics.api.material.CgMaterialDefinition;
import com.crystalgraphics.api.material.CgMaterialDefinitions;
import com.crystalgraphics.api.material.CgMaterialRegistry;
import com.crystalgraphics.material.CgMaterialProperty;
import com.crystalgraphics.material.shader.CgShaderSpec;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.style.CssParsingUtil;
import com.crystalgui.style.property.visual.color.ColorValue;
import com.crystalgui.style.property.visual.image.ImageValue;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * What {@code material()}'s arguments make of a loaded material: a child of it, as a material file with {@code parent:}
 * and those {@code values}, {@code textures} and {@code keywords} would be.
 *
 * <pre>{@code
 * CgUiImage.Material neon = new CgUiImage.Material("mymod:neon", "_Speed 2, _First #ff4aa8, GLOW on");
 * CgMaterialDefinition drawn = MaterialArguments.child(loaded, neon);   // equal arguments answer the same child
 * }</pre>
 *
 * <ul>
 *   <li>An argument the material does not take is left out and logged once; the rest apply.</li>
 *   <li>A texture is a resource's id alone, never a file or an address: a stylesheet may be a server's.</li>
 *   <li>Draw the child as a definition (a brush, a text paint) and ask again after a reload.</li>
 * </ul>
 */
public final class MaterialArguments {

    /** {@code namespace:path}; two letters at least, so no drive letter is a namespace. */
    private static final Pattern RESOURCE = Pattern.compile("[a-z0-9_.-]{2,}:[A-Za-z0-9_.-]+(/[A-Za-z0-9_.-]+)*");
    private static final Set<String> REPORTED = ConcurrentHashMap.newKeySet();

    private MaterialArguments() {
    }

    /**
     * The arguments of {@code written}, name to value as written, in order; null where it is not a list of
     * {@code <name> <value>} pairs or names one twice.
     */
    @Nullable
    public static Map<String, String> pairs(String written) {
        Map<String, String> out = new LinkedHashMap<>();
        if (written.isEmpty()) return out;
        for (String part : CssParsingUtil.splitTopLevelCommas(written)) {
            String pair = part.trim();
            int space = 0;
            while (space < pair.length() && !Character.isWhitespace(pair.charAt(space))) space++;
            String name = pair.substring(0, space), value = pair.substring(space).trim();
            if (name.isEmpty() || value.isEmpty() || out.put(name, value) != null) return null;
        }
        return out;
    }

    /** {@code material} with {@code image}'s arguments: itself where there are none or it takes none of them. */
    public static CgMaterialDefinition child(CgMaterialDefinition material, CgUiImage.Material image) {
        Map<String, String> pairs = pairs(image.arguments());
        if (pairs == null || pairs.isEmpty()) return material;
        CgShaderSpec shader = CgMaterialArchetypes.FILES.parse(material.permutation().shader());
        Map<String, Object> values = new LinkedHashMap<>();
        Map<String, Object> textures = new LinkedHashMap<>();
        Set<String> keywords = null;
        for (Map.Entry<String, String> arg : pairs.entrySet()) {
            String name = arg.getKey(), value = arg.getValue();
            CgMaterialProperty property = property(shader, name);
            String refusal;
            if (property == null) {
                if (keywords == null) keywords = new LinkedHashSet<>(material.permutation().keywords());
                refusal = keyword(shader, keywords, name, value);
            } else if (property.getType().isSampler()) {
                refusal = texture(property, value, textures);
            } else {
                refusal = value(property, value, values);
            }
            if (refusal != null && REPORTED.add(material.id() + ' ' + name + ' ' + refusal)) {
                CrystalGuiCore.LOGGER.warn("[cgui] material({}) leaves out `{} {}`: {}", image.id(), name, value, refusal);
            }
        }
        Map<String, Object> overrides = new LinkedHashMap<>();
        if (!values.isEmpty()) overrides.put("values", values);
        if (!textures.isEmpty()) overrides.put("textures", textures);
        if (keywords != null && !keywords.equals(new LinkedHashSet<>(material.permutation().keywords()))) {
            overrides.put("keywords", new ArrayList<>(keywords));
        }
        return overrides.isEmpty() ? material : CgMaterialDefinitions.deriveForUse(material, overrides);
    }

    @Nullable
    private static CgMaterialProperty property(CgShaderSpec shader, String name) {
        for (CgMaterialProperty p : shader.properties()) {
            if (!p.isHidden() && p.getName().equals(name)) return p;
        }
        return null;
    }

    /** A {@code switched} keyword's {@code on} or {@code off}, or a one-of's choice. Returns why not. */
    @Nullable
    private static String keyword(CgShaderSpec shader, Set<String> keywords, String name, String value) {
        String choice = name + '_' + value.toUpperCase(Locale.ROOT);
        for (List<String> dimension : shader.permutations().dimensions()) {
            if (dimension.size() == 1 && dimension.get(0).equals(name)) {
                if (value.equalsIgnoreCase("on")) keywords.add(name);
                else if (value.equalsIgnoreCase("off")) keywords.remove(name);
                else return "a switched keyword is on or off";
                return null;
            }
            if (dimension.size() > 1 && dimension.stream().allMatch(k -> k.startsWith(name + '_'))) {
                if (!dimension.contains(choice)) return "it chooses among " + dimension;
                keywords.removeAll(dimension);
                keywords.add(choice);
                return null;
            }
        }
        return shader.features().contains(name)
                ? "a keyword that is neither switched nor a one-of is a material file's choice (a child with parent:)"
                : "the material has no such property or keyword";
    }

    @Nullable
    private static String texture(CgMaterialProperty property, String value, Map<String, Object> textures) {
        if (property.getType() != CgMaterialProperty.Type.SAMPLER2D) return "only a sampler2D takes a picture";
        CgUiImage picture = ImageValue.parse(value);
        if (!(picture instanceof CgUiImage.Picture p) || !RESOURCE.matcher(p.path()).matches()
                || p.path().contains("..")) {
            return "a picture here is url() of a resource";
        }
        try {
            CgMaterialRegistry.texture(p.path());
        } catch (RuntimeException e) {
            return e.getMessage();
        }
        textures.put(property.getName(), Map.of("texture", p.path()));
        return null;
    }

    @Nullable
    private static String value(CgMaterialProperty property, String value, Map<String, Object> values) {
        int components = property.getType().getComponents();
        if (property.getCount() != 1) return "an array is a material file's";
        if (components == 4) {
            Integer argb = ColorValue.parseCssColor(value);
            if (argb != null) {
                values.put(property.getName(), List.of(channel(argb, 16), channel(argb, 8), channel(argb, 0),
                        channel(argb, 24)));
                return null;
            }
            if (property.getType() == CgMaterialProperty.Type.COLOR) return "it takes a colour";
        }
        String[] numbers = value.split("\\s+");
        int want = Math.max(1, components);
        if (numbers.length != want) return "it takes " + want + (want == 1 ? " number" : " numbers");
        List<Object> out = new ArrayList<>(want);
        for (String n : numbers) {
            Float parsed = number(n);
            if (parsed == null) return n + " is not a number";
            out.add((double) parsed);
        }
        values.put(property.getName(), want == 1 ? out.get(0) : out);
        return null;
    }

    private static double channel(int argb, int shift) {
        return (argb >>> shift & 0xFF) / 255d;
    }

    /** {@code 2}, {@code 2px} or {@code 50%} (a hundredth each). */
    @Nullable
    private static Float number(String written) {
        float scale = 1f;
        String n = written;
        if (n.endsWith("%")) {
            n = n.substring(0, n.length() - 1);
            scale = 0.01f;
        } else if (n.length() > 2 && n.regionMatches(true, n.length() - 2, "px", 0, 2)) {
            n = n.substring(0, n.length() - 2);
        }
        try {
            float parsed = Float.parseFloat(n);
            // parseFloat takes "NaN", "Infinity", "1f" and "0x1p1"; CSS takes none of them
            char last = n.charAt(n.length() - 1);
            return Float.isFinite(parsed) && (Character.isDigit(last) || last == '.') && n.indexOf('x') < 0
                    ? parsed * scale : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
