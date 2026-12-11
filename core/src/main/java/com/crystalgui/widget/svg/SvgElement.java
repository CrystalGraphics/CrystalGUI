package com.crystalgui.widget.svg;

import javax.annotation.Nullable;

import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.box.Measurable;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIElement;
import dev.vfyjxf.taffy.geometry.FloatRect;

/**
 * {@code <svg>}: a picture of shapes, drawn in a coordinate system of its own and scaled into its box. It is an element
 * like any other (give it a size, a margin, a class), and what is inside it is {@link SvgNode}s styled by the cascade.
 *
 * <pre>{@code
 * SvgElement spinner = new SvgElement().viewBox(0, 0, 100, 100).addClass("spinner");
 * spinner.append(SvgShape.circle(50, 50, 40).addClass("track"));
 * parent.append(spinner);
 *
 * .spinner { width: 48px; height: 48px; }
 * .track   { fill-color: transparent; stroke-color: #8cf; stroke-width: 8px; stroke-dasharray: 60 190; }
 * }</pre>
 *
 * <ul>
 *   <li>Without a {@code width} and {@code height} it is as big as its {@code viewBox}, or 300 by 150.</li>
 *   <li>With one side set, the other follows the {@code viewBox}'s shape.</li>
 *   <li>{@code preserveAspectRatio} says where a {@code viewBox} of another shape sits ({@code xMidYMid meet}, the web's
 *       initial) and whether it is fitted inside or covers the box ({@code slice}).</li>
 *   <li>What spills past the box is cut, as the web does for an {@code svg} that is not the root of a page.</li>
 *   <li>With no {@code viewBox}, one unit is one pixel, from the box's top-left.</li>
 * </ul>
 */
public final class SvgElement extends UIElement implements Measurable {

    public static final Name NAME = Name.of("svg");

    private static final float DEFAULT_WIDTH = 300f, DEFAULT_HEIGHT = 150f;

    @Nullable
    private float[] viewBox;
    private String preserveAspectRatio = "xMidYMid meet";

    public SvgElement() {
        super(NAME);
    }

    /**
     * The {@code svg} that {@code text} holds, its shapes in it, or null (with a warning) where it is not SVG.
     *
     * <pre>{@code
     * SvgElement icon = SvgElement.parse("<svg viewBox='0 0 24 24'><path d='M3 12 L10 19 L21 5' stroke='gold'/></svg>");
     * }</pre>
     *
     * Attributes that are style become presentation attributes, so a sheet's rule beats them; elements this engine
     * has not got yet are skipped, each named once in a warning.
     */
    @Nullable
    public static SvgElement parse(String text) {
        return SvgReader.parse(text);
    }

    /** {@code viewBox="x y w h"}: the part of the picture's coordinates shown in the box. Nothing for a zero size. */
    public SvgElement viewBox(float x, float y, float width, float height) {
        viewBox = width > 0f && height > 0f ? new float[] {x, y, width, height} : null;
        repaint();
        return this;
    }

    /** {@code preserveAspectRatio}: {@code none}, or an alignment and {@code meet} or {@code slice}. */
    public SvgElement preserveAspectRatio(String value) {
        preserveAspectRatio = value == null || value.isBlank() ? "xMidYMid meet" : value.trim();
        repaint();
        return this;
    }

    private float time;
    private boolean paused;
    private final com.crystalgui.ui.service.Animation.Hook clock = this::tickClock;

    /** Seconds of the {@code svg}'s own animation clock: what {@link SvgAnimation}'s times are measured on. */
    public float currentTime() {
        return time;
    }

    /** Moves the animation clock to {@code seconds}; every animation shows what it gives then. */
    public SvgElement setCurrentTime(float seconds) {
        time = Math.max(0f, seconds);
        applyAnimations();
        return this;
    }

    /** Stops the animation clock until {@link #unpauseAnimations}. */
    public SvgElement pauseAnimations() {
        paused = true;
        return this;
    }

    public SvgElement unpauseAnimations() {
        paused = false;
        wakeClock();
        return this;
    }

    /** Starts the clock where an animation was added; it stops by itself when the {@code svg} has none. */
    void wakeClock() {
        com.crystalgui.ui.dom.UIDocument document = document();
        if (document != null) document.animation().everyIfAbsent(this, clock);
    }

    private boolean tickClock(float delta) {
        if (!paused) time += delta;
        return applyAnimations() > 0;
    }

    private int applyAnimations() {
        return applyAnimations(this);
    }

    private int applyAnimations(UIElement from) {
        int count = 0;
        for (UIElement child : from.children()) {
            if (child instanceof SvgAnimation animation) {
                animation.apply(time);
                count++;
            }
            count += applyAnimations(child);
        }
        return count;
    }

    private final com.crystalgui.ui.service.Animation.Hook fit = this::fitForeignObjects;

    @Override
    protected void connected() {
        super.connected();
        wakeClock();
        com.crystalgui.ui.dom.UIDocument document = document();
        if (document != null) document.animation().afterLayoutIfAbsent(this, fit);
    }

    /** After each layout: the foreign objects scaled and moved as the viewBox is fitted. */
    private boolean fitForeignObjects(float delta) {
        Box box = box();
        if (box == null) return true;
        float w = box.contentBoxWidth(), h = box.contentBoxHeight();
        float[] f = viewBox == null ? new float[] {0f, 0f, 1f, 1f}
                : SvgPainter.fit(viewBox[0], viewBox[1], viewBox[2], viewBox[3], preserveAspectRatio, 0f, 0f, w, h);
        fitForeignObjects(this, f);
        return true;
    }

    private static void fitForeignObjects(UIElement from, float[] f) {
        for (UIElement child : from.children()) {
            if (child instanceof SvgForeignObject object) object.fitTo(f[0], f[1], f[2], f[3]);
            else if (child instanceof SvgGroup) fitForeignObjects(child, f);
        }
    }

    /** The node of this {@code svg} whose id is {@code id}, or null. What {@link SvgUse} and the painting servers look up. */
    @Nullable
    public SvgNode find(String id) {
        if (id == null || id.isEmpty()) return null;
        return find(this, id);
    }

    @Nullable
    private static SvgNode find(UIElement from, String id) {
        for (UIElement child : from.children()) {
            if (child instanceof SvgNode node && id.equals(node.getId())) return node;
            SvgNode deeper = find(child, id);
            if (deeper != null) return deeper;
        }
        return null;
    }

    @Nullable
    float[] viewBox() {
        return viewBox;
    }

    String aspect() {
        return preserveAspectRatio;
    }

    @Override
    public Size measure(Constraints constraints) {
        float w = viewBox == null ? DEFAULT_WIDTH : viewBox[2], h = viewBox == null ? DEFAULT_HEIGHT : viewBox[3];
        if (constraints.hasKnownWidth() && !constraints.hasKnownHeight() && viewBox != null) {
            return new Size(constraints.knownWidth(), constraints.knownWidth() * h / w);
        }
        if (constraints.hasKnownHeight() && !constraints.hasKnownWidth() && viewBox != null) {
            return new Size(constraints.knownHeight() * w / h, constraints.knownHeight());
        }
        return new Size(w, h);
    }

    /** The shape under the point, or this {@code svg} where none is: what hover, press and click are aimed at. */
    @Override
    public UIElement refineHit(float worldX, float worldY) {
        Box box = box();
        if (box == null) return this;
        org.joml.Vector3f local = box.worldToLocal().transformPosition(new org.joml.Vector3f(worldX, worldY, 0f));
        FloatRect border = box.border(), padding = box.padding();
        SvgNode shape = SvgHit.shapeAt(this, local.x - border.left - padding.left, local.y - border.top - padding.top,
                box.contentBoxWidth(), box.contentBoxHeight());
        return shape == null ? this : shape;
    }

    @Override
    public void paintContent(CgUiPaintContext ctx, Box box) {
        float width = box.contentBoxWidth(), height = box.contentBoxHeight();
        if (width <= 0f || height <= 0f) return;
        FloatRect border = box.border(), padding = box.padding();
        CgCanvas canvas = ctx.canvas();
        canvas.save();
        try {
            canvas.clip(border.left + padding.left, border.top + padding.top, width, height);
            new SvgPainter(canvas, this).paint(border.left + padding.left, border.top + padding.top, width, height);
        } finally {
            canvas.restore();
        }
    }

    /** What the shapes of an {@code svg} that changes while its box does not tell it: the picture is kept per change. */
    @Override
    public boolean paintsDynamically() {
        return false;
    }
}
