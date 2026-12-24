package com.crystalgui.widget.svg;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import com.crystalgraphics.svg.SvgDocument;
import com.crystalgraphics.svg.SvgPicture;
import com.crystalgraphics.svg.SvgPictureEngine;
import com.crystalgui.core.async.UiSequence;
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
 *   <li>The clock starts at the first draw and runs whether or not it is being drawn. What one application draws of a
 *       file is in step; two applications each run their own.</li>
 *   <li>Nothing in it is hovered or clicked, as in a browser's images.</li>
 * </ul>
 */
final class SvgPictureCascade implements SvgPictureEngine {

    private static final String ROOT = "svg-picture";

    @Override
    @Nullable
    public Live open(SvgPicture picture) {
        Supplier<Running> open = () -> {
            SvgDocument styled = picture.styled(CascadeSvgSource.PICTURE);
            return styled == null ? null : new Running(new SvgElement(styled, CascadeSvgSource.PICTURE), picture.asksSize());
        };
        Running first = open.get();
        return first == null ? null : new PerOwner(open, first);
    }

    /**
     * One running copy for each application that draws the file: a document belongs to the sequence that first ran it,
     * and applications paint on sequences, and threads, of their own.
     */
    private static final class PerOwner implements Live {

        private final Supplier<Running> open;
        private final Map<Object, Running> running = new ConcurrentHashMap<>();

        PerOwner(Supplier<Running> open, Running first) {
            this.open = open;
            running.put(owner(), first);
        }

        private static Object owner() {
            UiSequence sequence = UiSequence.current();
            return sequence != null ? sequence : Thread.currentThread();
        }

        @Override
        public SvgDocument frame(float width, float height) {
            Object owner = owner();
            Running mine = running.get(owner);
            if (mine == null) {
                running.keySet().removeIf(PerOwner::gone);
                running.put(owner, mine = open.get());
            }
            return mine.frame(width, height);
        }

        private static boolean gone(Object owner) {
            return owner instanceof UiSequence sequence ? sequence.isClosed() : !((Thread) owner).isAlive();
        }
    }

    private static final class Running {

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
            ui.styles().addStylesheet(StyleSheet.parse("." + ROOT + " { width: 100%; height: 100%; color: "
                    + String.format("#%06x", CascadeSvgStyle.AMBIENT & 0xFFFFFF) + "; }"));
            ui.append(svg);
        }

        SvgDocument frame(float width, float height) {
            // The frame's one time, as every document's: its animations agree with the page drawing it
            ui.timeline().sample();
            long now = ui.timeline().nanos();
            float delta = started ? (now - last) / 1e9f : 0f;
            last = now;
            started = true;
            // The frame's passes without its input or its jobs: this runs inside another document's paint
            if (sized || delta == 0f) ui.styles().viewport(width, height);
            ui.scheduler().tick(delta);
            ui.calculateStyle(delta);
            ui.layout(width, height);
            return svg.svgDocument();
        }
    }
}
