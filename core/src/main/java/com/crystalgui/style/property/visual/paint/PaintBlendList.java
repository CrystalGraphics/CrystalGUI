package com.crystalgui.style.property.visual.paint;

import com.crystalgui.style.property.StyleValue;

import java.util.ArrayList;
import java.util.List;

/**
 * {@code fill-blend-mode} and {@code stroke-blend-mode}: a blend for each layer of {@code fill-image} or the strokes,
 * as {@code background-blend-mode} gives each background layer its own. Ours: CSS has neither property.
 *
 * <pre>{@code
 * .hologram { fill-image: material(mymod:materials/scanlines); fill-blend-mode: plus-lighter; }
 * .two      { fill-image: linear-gradient(...), material(mymod:materials/sparkle); fill-blend-mode: normal, plus-lighter; }
 * }</pre>
 *
 * <ul>
 *   <li>A shorter list repeats, as CSS's layer lists do: one value blends every layer.</li>
 * </ul>
 */
public record PaintBlendList(List<PaintBlend> blends) {

    /** {@code normal}, the initial value. */
    public static final PaintBlendList NORMAL = new PaintBlendList(List.of(PaintBlend.NORMAL));

    public PaintBlendList {
        if (blends.isEmpty()) throw new IllegalArgumentException("a blend list needs a blend");
        blends = List.copyOf(blends);
    }

    /** The blend of layer {@code i}, the list repeated. */
    public PaintBlend at(int i) {
        return blends.get(i % blends.size());
    }

    public String css() {
        List<String> out = new ArrayList<>(blends.size());
        for (PaintBlend b : blends) out.add(b.css());
        return String.join(", ", out);
    }

    /** Parses a comma list of {@link PaintBlend}s; anything else is refused, so the declaration is skipped. */
    public static final class Value extends StyleValue<PaintBlendList> {

        public Value(String raw) {
            super(raw);
        }

        @Override
        protected PaintBlendList doCompute(String raw) {
            List<PaintBlend> out = new ArrayList<>();
            for (String part : raw.split(",")) {
                PaintBlend b = PaintBlend.parse(part);
                if (b == null) throw new IllegalArgumentException("not a blend that draws on text: " + part.trim());
                out.add(b);
            }
            return new PaintBlendList(out);
        }
    }
}
