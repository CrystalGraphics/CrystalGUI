package com.crystalgui.render.image;

import com.crystalgraphics.render.precache.CgPipelinePrecache;
import com.crystalgraphics.storage.web.CgWebUrl;
import com.crystalgraphics.storage.web.CgWeb;
import com.crystalgraphics.media.image.gpu.CgImageTexture;
import com.crystalgraphics.media.image.CgImages;
import com.crystalgraphics.media.image.CgImage;
import java.util.WeakHashMap;
import java.util.TreeSet;
import java.util.HashMap;
import com.crystalgraphics.render.CgFrameClock;
import com.crystalgraphics.api.material.CgMaterialValues;
import com.crystalgraphics.api.material.CgMaterial;
import com.crystalgraphics.api.material.CgMaterialArchetypes;
import com.crystalgraphics.api.material.CgMaterialDefinition;
import com.crystalgraphics.api.material.CgMaterialDefinitions;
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
import java.util.function.Predicate;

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
 *   <li>A texture is any {@code url()} a picture takes. A PNG, HDR or EXR resource or file keeps its texture settings
 *       file; any other loads as a picture does, first frame alone. A server's stylesheet is held to what its own
 *       {@code url()} pictures are.</li>
 *   <li>Draw the child as a definition (a brush, a text paint) and ask again after a reload.</li>
 * </ul>
 */
public final class MaterialArguments {

    private static final String LOADING = "loading";
    /** The picture behind each texture argument, held until {@link #forget}. Under {@code READS}'s monitor. */
    // Threads: guarded by READS
    private static final Map<String, CgImage> PICTURES = new HashMap<>();
    private static final Set<String> REPORTED = ConcurrentHashMap.newKeySet();
    /** Frames within which another new value counts towards {@link #changesOften}. */
    private static final int RECENT = 30;
    // Threads: each under its own monitor. Weak keys: a value or definition nothing holds is forgotten
    private static final Map<CgMaterialDefinition, Map<CgUiImage.Material, Read>> READS = new WeakHashMap<>();
    // Threads: guarded by itself
    private static final Map<CgUiImage.Material, Boolean> SEEN = new WeakHashMap<>();
    // Threads: guarded by SEEN
    private static final Map<String, long[]> CHANGED = new HashMap<>();

    /** Whether a canvas can draw a material without compiling; a test has no render thread to build one. */
    static Predicate<CgMaterial> built = CgPipelinePrecache::canvasReady;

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

    /**
     * {@code material} with {@code image}'s arguments: itself where there are none or it takes none of them, null while
     * a picture one names is still loading.
     */
    @Nullable
    public static CgMaterialDefinition child(CgMaterialDefinition material, CgUiImage.Material image) {
        Read read = read(material, image);
        if (read.pending) return null;
        Map<String, Object> overrides = read.structure(material);
        if (!read.numbers.isEmpty()) {
            Map<String, Object> values = new LinkedHashMap<>();
            read.numbers.forEach((name, v) -> values.put(name, list(v)));
            overrides.put("values", values);
        }
        return overrides.isEmpty() ? material : CgMaterialDefinitions.deriveForUse(material, overrides);
    }

    /**
     * {@code image}'s values to write onto one instance, for values that move: a {@code material()}, or the
     * {@code cross-fade()} of two of one id that a transition makes, mixed by its progress. A name one side leaves out
     * mixes with the material's own value.
     *
     * <pre>{@code
     * MaterialArguments.Moving now = MaterialArguments.moving(loaded, crossFade);
     * CgMaterialInstance instance = CgMaterial.of(now.child()).instance();   // keep it while that material is the same
     * now.write(instance);                                                   // each draw
     * }</pre>
     *
     * <ul>
     *   <li>Null where the two sides pick other keywords or textures, which cannot mix.</li>
     *   <li>{@link Moving#child} is no other image's child, so nothing else draws through what is written.</li>
     * </ul>
     */
    @Nullable
    public static Moving moving(CgMaterialDefinition material, CgUiImage image) {
        Read first = read(material, nearer(image, 0f));
        if (first.pending) return null;
        Map<String, Object> overrides = first.structure(material);
        overrides.put("values", Map.of());   // nothing static draws a child with this, so its instances are ours
        CgMaterialDefinition child = CgMaterialDefinitions.deriveForUse(material, overrides);
        List<CgMaterialProperty> properties = new ArrayList<>();
        List<float[]> own = new ArrayList<>();
        for (CgMaterialProperty p : CgMaterial.of(child).properties()) {
            if (p.isHidden() || p.getType().isSampler() || p.getCount() != 1) continue;
            properties.add(p);
            own.add(p.getFloatValue());
        }
        float[][] values = mix(material, image, first.structure(material), properties, own);
        return values == null ? null : new Moving(child, properties, values);
    }

    /** A material's values mid-move. */
    public static final class Moving {
        private final CgMaterialDefinition child;
        private final List<CgMaterialProperty> properties;
        private final float[][] values;

        private Moving(CgMaterialDefinition child, List<CgMaterialProperty> properties, float[][] values) {
            this.child = child;
            this.properties = properties;
            this.values = values;
        }

        public CgMaterialDefinition child() {
            return child;
        }

        /** Writes every value, so nothing an earlier draw wrote stays. */
        public void write(CgMaterialValues onto) {
            for (int i = 0; i < values.length; i++) {
                String name = properties.get(i).getName();
                float[] v = values[i];
                if (v.length == 1) onto.set1f(name, v[0]);
                else if (v.length == 2) onto.vec2(name, v[0], v[1]);
                else if (v.length == 4) onto.vec4(name, v[0], v[1], v[2], v[3]);
            }
        }
    }

    /** The id every material in {@code image} has, a material or a transition's mix of them; null for anything else. */
    @Nullable
    public static String id(CgUiImage image) {
        if (image instanceof CgUiImage.Material m) return m.id();
        if (!(image instanceof CgUiImage.CrossFade f)) return null;
        String from = id(f.from());
        return from != null && from.equals(id(f.to())) ? from : null;
    }

    /** Of a mix, the material {@code bias} past halfway, or the other where that end is {@code none}; a material is itself. */
    public static CgUiImage.Material nearer(CgUiImage image, float bias) {
        while (image instanceof CgUiImage.CrossFade f) {
            boolean first = f.t() + bias < 0.5f;
            image = (first ? f.from() : f.to()) == CgUiImage.NONE ? (first ? f.to() : f.from()) : first ? f.from() : f.to();
        }
        return (CgUiImage.Material) image;
    }

    /**
     * Whether {@code image}'s id has had new arguments again and again lately, as a bar driven from Java has: draw it
     * {@link #moving} rather than make a child a value. Ask at each draw of a value not already held.
     */
    public static boolean changesOften(CgUiImage.Material image) {
        if (image.arguments().isEmpty()) return false;
        synchronized (SEEN) {
            long now = CgFrameClock.frameIndex();
            long[] last = CHANGED.computeIfAbsent(image.id(), k -> new long[] {Long.MIN_VALUE / 2, 0});
            if (SEEN.put(image, Boolean.TRUE) == null && now != last[0]) {
                last[1] = now - last[0] <= RECENT ? last[1] + 1 : 1;
                last[0] = now;
            }
            return last[1] >= 3 && now - last[0] <= RECENT;
        }
    }

    @Nullable
    private static float[][] mix(CgMaterialDefinition material, CgUiImage image, Map<String, Object> structure,
                                 List<CgMaterialProperty> properties, List<float[]> own) {
        if (image instanceof CgUiImage.Material m) {
            Read read = read(material, m);
            if (read.pending || !read.structure(material).equals(structure)) return null;
            float[][] out = new float[properties.size()][];
            for (int i = 0; i < out.length; i++) {
                float[] named = read.numbers.get(properties.get(i).getName());
                out[i] = named != null ? named : own.get(i);
            }
            return out;
        }
        CgUiImage.CrossFade f = (CgUiImage.CrossFade) image;
        float[][] from = mix(material, f.from(), structure, properties, own);
        float[][] to = from == null ? null : mix(material, f.to(), structure, properties, own);
        if (to == null) return null;
        float[][] out = new float[from.length][];
        for (int i = 0; i < out.length; i++) {
            boolean colour = properties.get(i).getType() == CgMaterialProperty.Type.COLOR;
            out[i] = lerp(from[i], to[i], f.t(), colour && from[i].length == 4);
        }
        return out;
    }

    /** Component by component; a colour's premultiplied, as CSS mixes colours. */
    private static float[] lerp(float[] a, float[] b, float t, boolean colour) {
        float[] out = new float[a.length];
        if (!colour) {
            for (int i = 0; i < out.length; i++) out[i] = a[i] + (b[i] - a[i]) * t;
            return out;
        }
        out[3] = a[3] + (b[3] - a[3]) * t;
        for (int i = 0; i < 3; i++) {
            float premultiplied = a[i] * a[3] + (b[i] * b[3] - a[i] * a[3]) * t;
            out[i] = out[3] > 0f ? premultiplied / out[3] : 0f;
        }
        return out;
    }

    private static Object list(float[] v) {
        if (v.length == 1) return (double) v[0];
        List<Object> out = new ArrayList<>(v.length);
        for (float f : v) out.add((double) f);
        return out;
    }

    /** One image's arguments as one material takes them. */
    private record Read(Map<String, Object> textures, Set<String> keywords, Map<String, float[]> numbers,
                        boolean pending) {

        /** The overrides that cannot move: textures and keywords, a fresh map. */
        Map<String, Object> structure(CgMaterialDefinition material) {
            Map<String, Object> overrides = new LinkedHashMap<>();
            if (!textures.isEmpty()) overrides.put("textures", textures);
            if (!keywords.equals(new LinkedHashSet<>(material.permutation().keywords()))) {
                overrides.put("keywords", new ArrayList<>(new TreeSet<>(keywords)));
            }
            return overrides;
        }
    }

    private static Read read(CgMaterialDefinition material, CgUiImage.Material image) {
        synchronized (READS) {
            Map<CgUiImage.Material, Read> reads = READS.computeIfAbsent(material, k -> new WeakHashMap<>());
            Read read = reads.get(image);
            if (read == null) {
                read = parse(material, image);
                if (!read.pending) reads.put(image, read);
            }
            return read;
        }
    }

    private static Read parse(CgMaterialDefinition material, CgUiImage.Material image) {
        Map<String, Object> textures = new LinkedHashMap<>();
        Set<String> keywords = new LinkedHashSet<>(material.permutation().keywords());
        Map<String, float[]> numbers = new LinkedHashMap<>();
        Map<String, String> pairs = pairs(image.arguments());
        if (pairs == null || pairs.isEmpty()) return new Read(textures, keywords, numbers, false);
        boolean pending = false;
        CgShaderSpec shader = CgMaterialArchetypes.FILES.parse(material.permutation().shader());
        for (Map.Entry<String, String> arg : pairs.entrySet()) {
            String name = arg.getKey(), value = arg.getValue();
            CgMaterialProperty property = property(shader, name);
            String refusal;
            if (property == null) {
                refusal = keyword(shader, keywords, name, value);
            } else if (property.getType().isSampler()) {
                refusal = texture(property, value, textures);
            } else {
                refusal = value(property, value, numbers);
            }
            if (refusal == LOADING) {
                pending = true;
            } else if (refusal != null && REPORTED.add(material.id() + ' ' + name + ' ' + refusal)) {
                CrystalGuiCore.LOGGER.warn("[cgui] material({}) leaves out `{} {}`: {}", image.id(), name, value, refusal);
            }
        }
        Read read = new Read(textures, keywords, numbers, pending);
        // A keyword set nothing precached is waited for, as a picture is: its draw would compile it
        if (!pending && !keywords.equals(new LinkedHashSet<>(material.permutation().keywords()))
                && !built.test(CgMaterial.of(CgMaterialDefinitions.deriveForUse(material, read.structure(material))))) {
            return new Read(textures, keywords, numbers, true);
        }
        return read;
    }

    /** Releases the pictures its textures came from, and forgets what was made of them. */
    static void forget() {
        synchronized (READS) {
            READS.clear();
            PICTURES.values().forEach(CgImage::release);
            PICTURES.clear();
        }
    }

    @Nullable
    private static CgMaterialProperty property(CgShaderSpec shader, String name) {
        for (CgMaterialProperty p : shader.properties()) {
            if (!p.isHidden() && p.getName().equals(name)) return p;
        }
        return null;
    }

    /** A keyword's {@code on} or {@code off}, or a one-of's choice. Returns why not. */
    @Nullable
    private static String keyword(CgShaderSpec shader, Set<String> keywords, String name, String value) {
        String choice = name + '_' + value.toUpperCase(Locale.ROOT);
        for (List<String> dimension : shader.permutations().dimensions()) {
            if (dimension.size() == 1) continue;
            if (dimension.contains(name)) return "name its one-of, with one of its values";
            if (dimension.stream().allMatch(k -> k.startsWith(name + '_'))) {
                if (!dimension.contains(choice)) return "it chooses among " + dimension;
                keywords.removeAll(dimension);
                keywords.add(choice);
                return null;
            }
        }
        if (!shader.features().contains(name)) return "the material has no such property or keyword";
        if (value.equalsIgnoreCase("on")) keywords.add(name);
        else if (value.equalsIgnoreCase("off")) keywords.remove(name);
        else return "a keyword is on or off";
        return null;
    }

    /** {@link #LOADING} while the picture is on its way, else why not; null once {@code textures} has it. */
    @Nullable
    private static String texture(CgMaterialProperty property, String value, Map<String, Object> textures) {
        if (property.getType() != CgMaterialProperty.Type.SAMPLER2D) return "only a sampler2D takes a picture";
        if (!(ImageValue.parse(value) instanceof CgUiImage.Picture p) || p.w() != 0) {
            return "it takes url() of a whole picture";
        }
        String path = p.path(), lower = path.toLowerCase(Locale.ROOT);
        // The texture loader takes a resource or a file and its settings; an address has neither
        boolean file = !CgWebUrl.is(path) && !CgWeb.isOfServer(path) && !lower.startsWith("data:");
        Object texture = path;
        if (!file || !lower.endsWith(".hdr") && !lower.endsWith(".exr")) {   // CgImages reads no float image
            CgImage picture = PICTURES.computeIfAbsent(path, CgImages::of).loadNow(1 << 20);
            if (picture.error() != null) return picture.error();
            if (!picture.ready()) return LOADING;
            if (!file || !lower.endsWith(".png")) texture = CgImageTexture.of(picture).flat();
            if (texture == null) return LOADING;
        }
        textures.put(property.getName(), Map.of("texture", texture));
        return null;
    }

    @Nullable
    private static String value(CgMaterialProperty property, String value, Map<String, float[]> numbers) {
        int components = property.getType().getComponents();
        if (property.getCount() != 1) return "an array is a material file's";
        if (components == 4) {
            Integer argb = ColorValue.parseCssColor(value);
            if (argb != null) {
                numbers.put(property.getName(), new float[] {channel(argb, 16), channel(argb, 8), channel(argb, 0),
                        channel(argb, 24)});
                return null;
            }
            if (property.getType() == CgMaterialProperty.Type.COLOR) return "it takes a colour";
        }
        String[] written = value.split("\\s+");
        int want = Math.max(1, components);
        if (written.length != want) return "it takes " + want + (want == 1 ? " number" : " numbers");
        float[] out = new float[want];
        for (int i = 0; i < want; i++) {
            Float parsed = number(written[i]);
            if (parsed == null) return written[i] + " is not a number";
            out[i] = parsed;
        }
        numbers.put(property.getName(), out);
        return null;
    }

    private static float channel(int argb, int shift) {
        return (argb >>> shift & 0xFF) / 255f;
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
