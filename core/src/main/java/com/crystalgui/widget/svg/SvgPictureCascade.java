package com.crystalgui.widget.svg;

import javax.annotation.Nullable;

import com.crystalgraphics.svg.SvgDocument;
import com.crystalgraphics.svg.SvgPicture;
import com.crystalgraphics.svg.SvgPictureEngine;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIDocument;

/**
 * An SVG file drawn by CrystalGUI's cascade: an {@code svg} element in a document of its own, under the built-in default
 * CSS rules alone (a page's sheets do not reach into a picture), as large as the picture is drawn. CrystalGraphics asks
 * for it for a file with CSS the basic reader lacks, or one that moves; {@link SvgKinds#register} installs it.
 *
 * <pre>{@code
 * // .spinner { background: url(mymod:ui/spinner.svg); }      its @keyframes and SMIL run
 * }</pre>
 *
 * <ul>
 *   <li>The clock starts at the first draw and runs whether or not it is being drawn.</li>
 *   <li>Nothing in it is hovered or clicked, as in a browser's images.</li>
 * </ul>
 */
final class SvgPictureCascade implements SvgPictureEngine {

    private static final String ROOT = "__svg-picture__";

    @Override
    @Nullable
    public Live open(SvgPicture picture) {
        SvgDocument styled = picture.styled(CascadeSvgSource.INSTANCE);
        return styled == null ? null : new Running(new SvgElement(styled), picture.asksSize());
    }

    private static final class Running implements Live {

        private final UIDocument ui = new UIDocument();
        private final SvgElement svg;
        private long last;
        private boolean started;
        /** Whether the viewport follows the size drawn: a restyle each time it changes, so only where asked. */
        private final boolean sized;

        Running(SvgElement svg, boolean sized) {
            this.svg = svg;
            this.sized = sized;
            svg.addClass(ROOT);
            ui.styles().addStylesheet(StyleSheet.DEFAULT);
            ui.styles().addStylesheet(StyleSheet.parse("." + ROOT + " { width: 100%; height: 100%; }"));
            ui.append(svg);
        }

        @Override
        public SvgDocument frame(float width, float height) {
            // The frame's one time, as every document's: its animations agree with the page drawing it
            ui.timeline().sample();
            long now = ui.timeline().nanos();
            float delta = started ? (now - last) / 1e9f : 0f;
            last = now;
            started = true;
            // The frame's passes without its input or its jobs: this runs inside another document's paint
            if (sized || delta == 0f) ui.styles().viewport(width, height);
            ui.animation().tick(delta);
            ui.calculateStyle(delta);
            ui.layout(width, height);
            return svg.svgDocument();
        }

        @Override
        public void close() {
            ui.remove(svg);
        }
    }
}
