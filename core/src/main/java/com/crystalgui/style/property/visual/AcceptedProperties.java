package com.crystalgui.style.property.visual;

import com.crystalgui.style.property.StyleProperty;
import com.crystalgui.style.property.StylePropertyRegistry;

/**
 * Chromium's properties that a sheet may write here and that draw nothing yet, or never will: they cascade, inherit and
 * serialise like any property, with Chromium's own keywords, so a sheet written for the web loads whole and
 * {@code @supports} answers as Chromium does.
 *
 * <ul>
 *   <li>{@code buffered-rendering}, {@code color-rendering}: SVG's rendering hints, which Chromium reads and ignores.</li>
 *   <li>{@code speak}: CSS 2's aural property; nothing reads aloud here.</li>
 *   <li>{@code overscroll-container-type}: the experimental overscroll areas.</li>
 *   <li>{@code animation-navigation-behavior}: an animation across a document navigation; there is none.</li>
 *   <li>{@code app-region}: a web app's draggable title bar.</li>
 *   <li>{@code continue}, {@code block-ellipsis}: the parts of {@code line-clamp} that the web's experimental shorthand
 *       separates; {@code line-clamp} here already ends a clamped text with an ellipsis.</li>
 *   <li>{@code image-animation}: registered here but <b>not</b> ignored: {@code BoxPainter} holds an element's own
 *       animated pictures on a frame for {@code paused} and {@code stopped} (CrystalGraphics' {@code CgFrameHold}).</li>
 * </ul>
 *
 * <pre>{@code
 * @supports (speak: none) { ... }       // true, as in Chromium
 * }</pre>
 */
public final class AcceptedProperties {

    public enum Rendering {
        AUTO, DYNAMIC, STATIC
    }

    public enum ColorRendering {
        AUTO, OPTIMIZESPEED, OPTIMIZEQUALITY
    }

    public enum OverscrollContainerType {
        NONE, AUTO, PUSH, OVERLAY
    }

    public enum Speak {
        NONE, NORMAL, SPELL_OUT, DIGITS, LITERAL_PUNCTUATION, NO_PUNCTUATION
    }

    public enum NavigationBehavior {
        ABRUPT, CONTINUOUS
    }

    public enum AppRegion {
        NONE, DRAG, NO_DRAG
    }

    public enum Continue {
        NORMAL, COLLAPSE, WEBKIT_LEGACY
    }

    public enum BlockEllipsis {
        NO_ELLIPSIS, ELLIPSIS
    }

    public enum ImageAnimation {
        NORMAL, RUNNING, PAUSED, STOPPED
    }

    public static final StyleProperty<Rendering> BUFFERED_RENDERING =
            StylePropertyRegistry.create("buffered-rendering", Rendering.class, Rendering.AUTO);
    public static final StyleProperty<ColorRendering> COLOR_RENDERING =
            StylePropertyRegistry.create("color-rendering", ColorRendering.class, ColorRendering.AUTO).setInheritable(true);
    public static final StyleProperty<OverscrollContainerType> OVERSCROLL_CONTAINER_TYPE =
            StylePropertyRegistry.create("overscroll-container-type", OverscrollContainerType.class, OverscrollContainerType.AUTO);
    public static final StyleProperty<Speak> SPEAK =
            StylePropertyRegistry.create("speak", Speak.class, Speak.NORMAL).setInheritable(true);
    public static final StyleProperty<NavigationBehavior> ANIMATION_NAVIGATION_BEHAVIOR =
            StylePropertyRegistry.create("animation-navigation-behavior", NavigationBehavior.class, NavigationBehavior.ABRUPT);
    public static final StyleProperty<AppRegion> APP_REGION =
            StylePropertyRegistry.create("app-region", AppRegion.class, AppRegion.NONE);
    public static final StyleProperty<Continue> CONTINUE =
            StylePropertyRegistry.create("continue", Continue.class, Continue.NORMAL)
                    // `-webkit-legacy` has a leading hyphen the enum's name cannot carry
                    .parsing(parser -> raw -> parser.parse(raw.trim().equalsIgnoreCase("-webkit-legacy") ? "webkit-legacy" : raw));
    public static final StyleProperty<BlockEllipsis> BLOCK_ELLIPSIS =
            StylePropertyRegistry.create("block-ellipsis", BlockEllipsis.class, BlockEllipsis.NO_ELLIPSIS).setInheritable(true);
    public static final StyleProperty<ImageAnimation> IMAGE_ANIMATION =
            StylePropertyRegistry.create("image-animation", ImageAnimation.class, ImageAnimation.NORMAL).setInheritable(true);

    private AcceptedProperties() {
    }

    /** Forces the class, so its properties register. */
    public static void init() {
    }
}
