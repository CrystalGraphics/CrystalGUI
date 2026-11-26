package com.crystalgui.widget.scene;

import javax.annotation.Nullable;

import org.joml.Vector3d;
import org.joml.Vector3f;

import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgraphics.mc.level.CgBlockPos;
import com.crystalgraphics.serialization.CgCodecException;
import com.crystalgraphics.serialization.CgCodecs;
import com.crystalgraphics.shape.bounds.CgAABBc;
import com.crystalgui.ui.contract.WidgetContracts;
import com.crystalgui.ui.contract.WidgetContract;
import com.crystalgui.ui.contract.StateTypes;
import com.crystalgui.ui.contract.State;
import com.crystalgui.ui.contract.StateType;
import com.crystalgui.style.GeneralGroup;
import com.crystalgui.style.property.visual.transform.Transform;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIElement;

/**
 * A note pinned to a point of a {@link SceneView}'s world: a block, a box, a line or a point, outlined in the view and
 * labelled by its children. An element like any other, so the sheet styles it, its children are its label, and it
 * takes {@code :hover} and {@code :occluded} (behind a block). model-viewer's hotspots, GuideME's annotations.
 *
 * <pre>{@code
 * tower.append(SceneMarker.block(new CgBlockPos(2, 1, 2))
 *         .content(new UIText("The controller")));            // shown on hover
 * tower.append(SceneMarker.point(2.5, 7, 2.5).pinned(true)    // shown always
 *         .content(new UIText("Lightning rod")));
 * }</pre>
 *
 * <pre>{@code
 * scenemarker { stroke: #FFFFFF; stroke-width: 1.5px; }
 * scenemarker:hover { stroke: #FFAA00FF; }
 * scenemarker:occluded { opacity: 0.35; }
 * }</pre>
 *
 * <ul>
 *   <li>Its outline is stroked in screen pixels at any distance; {@code :occluded} is behind a block.</li>
 *   <li>A child of a {@link SceneView}; elsewhere it shows nothing.</li>
 *   <li>Its box is the hotspot at its anchor (a block's or box's centre, a line's middle, the point), sized by the sheet;
 *       the pointer over it is {@code :hover}, and so is the pointer anywhere over its block where the view's pick meets
 *       it, as an image map's area. Its outline is drawn around it from the view's camera.</li>
 *   <li>{@code :occluded} lags the camera by a frame: the level is asked on the render thread.</li>
 * </ul>
 */
public class SceneMarker extends UIElement {

    public static final Name NAME = Name.of("scenemarker");

    /** A block position as {@code /tp} writes it: {@code "x y z"}. */
    private static final StateType<CgBlockPos> BLOCK_POS = StateType.of(
            CgCodecs.xmap(CgCodecs.STRING, CgBlockPos::parse, CgBlockPos::toString), CgBlockPos.class);
    /** A point as {@code /tp} writes it: {@code "x y z"}. */
    private static final StateType<Vector3d> POINT_XYZ = StateType.of(
            CgCodecs.xmap(CgCodecs.STRING, SceneMarker::parsePoint, p -> p.x + " " + p.y + " " + p.z), Vector3d.class);

    /** {@code .cgui}'s {@code block}: the block marked, {@code "x y z"}. */
    public static final State<SceneMarker, CgBlockPos> BLOCK = State.<SceneMarker, CgBlockPos>of("block", BLOCK_POS,
            m -> m.block, (m, pos) -> {
                if (pos != null) m.at(pos);
            }, null).describedAs("The block marked, as x y z.");
    /** {@code .cgui}'s {@code point}: the point marked, {@code "x y z"}. */
    public static final State<SceneMarker, Vector3d> POINT = State.<SceneMarker, Vector3d>of("point", POINT_XYZ,
            m -> m.kind == Kind.POINT ? new Vector3d(m.at[0], m.at[1], m.at[2]) : null, (m, p) -> {
                if (p != null) m.at(p.x, p.y, p.z);
            }, null).describedAs("The point marked, as x y z.");
    /** {@code .cgui}'s {@code pinned}: the label shown always rather than on hover. */
    public static final State<SceneMarker, Boolean> PINNED_STATE = State.<SceneMarker, Boolean>of("pinned", StateTypes.BOOL,
            SceneMarker::isPinned, SceneMarker::pinned, false).describedAs("Whether the label shows always.");

    public static final WidgetContract<SceneMarker> CONTRACT = WidgetContracts.register(
            WidgetContract.of(SceneMarker.class, "scenemarker")
                    .state(BLOCK).state(POINT).state(PINNED_STATE)
                    .withDescribedChildren()
                    .build());
    static final String PINNED = "pinned";

    private enum Kind { BLOCK, BOX, LINE, POINT }

    private static final int[][] EDGES = {{0, 1}, {1, 2}, {2, 3}, {3, 0}, {4, 5}, {5, 6}, {6, 7}, {7, 4}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};

    private Kind kind = Kind.POINT;
    /** Its corners (a box's min and max) or ends (a line's), or the point in the first three. */
    private final double[] at = new double[6];
    @Nullable
    private CgBlockPos block;
    private boolean occluded;
    @Nullable
    private SceneView view;

    /** Its outline as segments in its view's units, x0 y0 x1 y1 each; how many. */
    private float[] segments = new float[EDGES.length * 4];
    private int segmentCount;
    private final Vector3f projected = new Vector3f(), other = new Vector3f();
    /** Its anchor and a box's corners, made again each placing. */
    private final double[] anchorAt = new double[3], corners = new double[24];
    /** The translate it last set, and the transform that set it: a still frame makes none. */
    private float placedX = Float.NaN, placedY = Float.NaN;
    @Nullable private Box placedOn;

    /** A point marker at the origin: a document's state ({@code block}, {@code point}) sets its kind and place. */
    public SceneMarker() {
        super(NAME);
        onConnected(() -> {
            view = owner();
            if (view != null) view.addMarker(this);
        });
        // Its outline is its view's to draw: a look that changes repaints the view
        onMouseEnter.attachListener((element, event) -> repaintView(), false, false);
        onMouseLeave.attachListener((element, event) -> repaintView(), false, false);
    }

    @Override
    protected void disconnected() {
        super.disconnected();
        if (view != null) view.removeMarker(this);
        view = null;
    }

    /** The block at {@code pos}, outlined. */
    public static SceneMarker block(CgBlockPos pos) {
        return new SceneMarker().at(pos);
    }

    /** {@code box}'s edges. */
    public static SceneMarker box(CgAABBc box) {
        SceneMarker m = new SceneMarker();
        m.kind = Kind.BOX;
        m.set(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ());
        return m;
    }

    /** A line from one point to another. */
    public static SceneMarker line(double x0, double y0, double z0, double x1, double y1, double z1) {
        SceneMarker m = new SceneMarker();
        m.kind = Kind.LINE;
        m.set(x0, y0, z0, x1, y1, z1);
        return m;
    }

    /** A point. */
    public static SceneMarker point(double x, double y, double z) {
        SceneMarker m = new SceneMarker();
        m.kind = Kind.POINT;
        m.set(x, y, z, x, y, z);
        return m;
    }

    /** Marks the block at {@code pos} instead. */
    public SceneMarker at(CgBlockPos pos) {
        kind = Kind.BLOCK;
        block = pos;
        set(pos.x(), pos.y(), pos.z(), pos.x() + 1, pos.y() + 1, pos.z() + 1);
        return this;
    }

    /** Marks the point {@code (x, y, z)} of the scene. */
    public SceneMarker at(double x, double y, double z) {
        kind = Kind.POINT;
        block = null;
        set(x, y, z, x, y, z);
        return this;
    }

    // "x y z", as /tp takes a position
    private static Vector3d parsePoint(String text) {
        String[] p = text.trim().split("\\s+");
        try {
            if (p.length == 3) return new Vector3d(Double.parseDouble(p[0]), Double.parseDouble(p[1]), Double.parseDouble(p[2]));
        } catch (NumberFormatException ignored) {
            // reported below with the text
        }
        throw new CgCodecException("a point is x y z: " + text);
    }

    /** Its label: these children, shown on hover or always where {@link #pinned}. */
    public SceneMarker content(UIElement... label) {
        append(label);
        return this;
    }

    /** Whether its label shows always rather than on hover. */
    public SceneMarker pinned(boolean on) {
        if (on) addClass(PINNED);
        else removeClass(PINNED);
        return this;
    }

    public boolean isPinned() {
        return hasClass(PINNED);
    }

    /** The block it marks, or null for a box, line or point. */
    @Nullable
    public CgBlockPos block() {
        return block;
    }

    @Override
    public boolean isOccluded() {
        return occluded;
    }

    // ── Its view's side ───────────────────────────────────────────────────────────────────────

    void occluded(boolean hidden) {
        if (occluded == hidden) return;
        occluded = hidden;
        invalidateStyleMatch();
        repaintView();
    }

    /** Its anchor into {@code out} from {@code offset}: a box's centre, a line's middle, the point. */
    void anchor(double[] out, int offset) {
        out[offset] = (at[0] + at[3]) / 2;
        out[offset + 1] = (at[1] + at[4]) / 2;
        out[offset + 2] = (at[2] + at[5]) / 2;
    }

    /** A block's marker takes the pointer over its block, where its view's pick meets it, as an image map's area. */
    @Override
    public boolean hitsOutsideBox(float worldX, float worldY) {
        SceneView v = view;
        return block != null && v != null && v.pointsAt(block);
    }

    /** Whether a pick that met {@code pos} met this marker's own block, which does not hide it. */
    boolean owns(CgBlockPos pos) {
        return block != null && block.equals(pos);
    }

    /** After layout: moved onto its anchor's place in the view, its outline projected about it. */
    void place(SceneView v) {
        Box b = box();
        if (b == null) return;
        double[] a = anchorAt;
        anchor(a, 0);
        if (!v.project(a[0], a[1], a[2], projected)) {
            // Behind the eye: off the view
            translate(b, -1e5f, -1e5f);
            segmentCount = 0;
            return;
        }
        float ox = projected.x - b.width() / 2f, oy = projected.y - b.height() / 2f;
        translate(b, ox - b.x(), oy - b.y());
        segmentCount = 0;
        if (kind == Kind.LINE) {
            segment(v, at[0], at[1], at[2], at[3], at[4], at[5]);
        } else if (kind == Kind.BOX || kind == Kind.BLOCK) {
            double[] c = corners();
            for (int[] e : EDGES) {
                int p = e[0] * 3, q = e[1] * 3;
                segment(v, c[p], c[p + 1], c[p + 2], c[q], c[q + 1], c[q + 2]);
            }
        }
    }

    // A new transform only when the translate moved
    private void translate(Box b, float x, float y) {
        if (x == placedX && y == placedY && b == placedOn) return;
        placedOn = b;
        placedX = x;
        placedY = y;
        b.setTransform(Transform.translate(x, y));
    }

    private void segment(SceneView v, double x0, double y0, double z0, double x1, double y1, double z1) {
        if (!v.project(x0, y0, z0, projected) || !v.project(x1, y1, z1, other)) return;
        int i = segmentCount * 4;
        segments[i] = projected.x;
        segments[i + 1] = projected.y;
        segments[i + 2] = other.x;
        segments[i + 3] = other.y;
        segmentCount++;
    }

    // The box's eight corners, x y z each, in EDGES' order
    private double[] corners() {
        double x0 = at[0], y0 = at[1], z0 = at[2], x1 = at[3], y1 = at[4], z1 = at[5];
        double[] c = corners;
        corner(c, 0, x0, y0, z0);
        corner(c, 1, x1, y0, z0);
        corner(c, 2, x1, y0, z1);
        corner(c, 3, x0, y0, z1);
        corner(c, 4, x0, y1, z0);
        corner(c, 5, x1, y1, z0);
        corner(c, 6, x1, y1, z1);
        corner(c, 7, x0, y1, z1);
        return c;
    }

    private static void corner(double[] c, int i, double x, double y, double z) {
        c[i * 3] = x;
        c[i * 3 + 1] = y;
        c[i * 3 + 2] = z;
    }

    /**
     * Its outline, drawn by its view over the view's picture: a marker's box is its hotspot, too small to hold it. In its
     * own stroke, width and opacity, so {@code :hover} and {@code :occluded} restyle it.
     */
    void paintOutline(CgCanvas canvas) {
        if (segmentCount == 0) return;
        GeneralGroup g = getStyle().getGeneralGroup();
        int colour = g.stroke();
        float width = g.strokeWidth().resolve(0f);
        int alpha = Math.round((colour >>> 24) * Math.max(0f, Math.min(1f, g.opacity())));
        if (alpha == 0 || width <= 0f) return;
        colour = alpha << 24 | colour & 0xFFFFFF;
        for (int s = 0; s < segmentCount; s++) {
            int i = s * 4;
            canvas.spline().line(segments[i], segments[i + 1], segments[i + 2], segments[i + 3]).width(width).color(colour).draw();
        }
    }

    // ── Inside ───────────────────────────────────────────────────────────────────────────────

    private void set(double x0, double y0, double z0, double x1, double y1, double z1) {
        at[0] = x0;
        at[1] = y0;
        at[2] = z0;
        at[3] = x1;
        at[4] = y1;
        at[5] = z1;
    }

    private void repaintView() {
        SceneView v = view;
        if (v != null) v.repaint();
    }

    // The scene view it is a light child of
    @Nullable
    private SceneView owner() {
        for (UIElement e = parentElement(); e != null; e = e.parentElement()) {
            if (e instanceof SceneView v) return v;
        }
        return null;
    }
}
