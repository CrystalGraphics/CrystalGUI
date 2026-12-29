package com.crystalgui.ui.box;

import com.crystalgui.style.property.visual.lanes.GridLanes;
import com.crystalgraphics.api.canvas.CgCanvas;
import com.crystalgraphics.api.vector.CgVectorPath;
import com.crystalgui.style.ComputedStyle;
import com.crystalgui.style.CssLength;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.property.visual.OutlineStyle;
import com.crystalgui.style.property.visual.border.BorderStyle;
import com.crystalgui.style.property.visual.color.StyleColor;
import com.crystalgui.style.property.visual.rule.GapDecoration;
import com.crystalgui.style.property.visual.rule.RuleBreak;
import com.crystalgui.style.property.visual.rule.RuleInset;
import com.crystalgui.style.property.visual.rule.RuleList;
import com.crystalgui.style.property.visual.rule.RuleOverlap;
import com.crystalgui.style.property.visual.rule.RuleVisibility;
import dev.vfyjxf.taffy.style.FlexDirection;
import dev.vfyjxf.taffy.style.TaffyDisplay;
import dev.vfyjxf.taffy.style.TaffyPosition;
import dev.vfyjxf.taffy.tree.TaffyTree;

import java.util.ArrayList;
import java.util.List;

/**
 * The lines drawn in the gaps of a multi-column, flex or grid container (CSS Gaps 1): {@code column-rule-*} down the gaps
 * between columns, {@code row-rule-*} across those between rows.
 *
 * <p>Worked out at paint from where the layout put things, so a container with no rule costs one style read. A grid's
 * tracks come from Taffy ({@link TaffyTree#watchTracks}), a flex container's lines and gaps from its items, a
 * multi-column container's from {@link ColumnLayout}. A rule is cut into segments, one per track it runs along, and a
 * segment is drawn or not by {@code rule-break} and {@code rule-visibility-items}.</p>
 *
 * <p>In a flex container the pattern runs across all its lines from the side placement starts at, and every gap has
 * items beside it, so {@code around}, {@code between} and {@code all} draw the same there. {@code rule-break: none}
 * joins a gap that lines up from line to line into one rule. A multi-column container has no row rules.</p>
 */
final class GapRules {

    private GapRules() {
    }

    /** One drawn run of a rule: {@code a} to {@code b} along a gap at {@code pos}, in the box's device pixels. */
    static final class Seg {
        boolean column;
        float pos, a, b;
        int index, count;
        boolean capA, capB;
        float crossGap;

        @Override
        public String toString() {
            return (column ? "column " : "row ") + pos + " from " + a + " to " + b + " #" + index + "/" + count;
        }
    }

    /** What an axis's properties say, resolved once per paint. */
    private static final class Spec {
        final GapDecoration.Axis axis;
        final RuleList<OutlineStyle> styles;
        final RuleList<CssLength> widths;
        final RuleList<StyleColor> colors;
        final RuleBreak ruleBreak;
        final RuleVisibility visibility;
        final RuleInset capStart, capEnd, junctionStart, junctionEnd;
        final boolean draws;

        Spec(ComputedStyle style, GapDecoration.Axis axis) {
            this.axis = axis;
            styles = style.get(axis.style);
            widths = style.get(axis.width);
            colors = style.get(axis.color);
            ruleBreak = style.get(axis.ruleBreak);
            visibility = style.get(axis.visibility);
            capStart = style.get(axis.capStart);
            capEnd = style.get(axis.capEnd);
            junctionStart = style.get(axis.junctionStart);
            junctionEnd = style.get(axis.junctionEnd);
            boolean any = false;
            for (RuleList.Item<OutlineStyle> item : styles.items()) {
                for (OutlineStyle s : item.values()) any |= s != OutlineStyle.NONE;
            }
            draws = any;
        }
    }

    /** Whether {@code style} draws any rule: what decides if a grid's tracks are asked for. */
    static boolean draws(ComputedStyle style) {
        // The style of both axes starts at none, so a box no rule names costs these two lookups
        if (!style.isSet(GapDecoration.COLUMN.style) && !style.isSet(GapDecoration.ROW.style)) return false;
        return new Spec(style, GapDecoration.COLUMN).draws || new Spec(style, GapDecoration.ROW).draws;
    }

    /** Whether {@code box}'s tracks are kept on it after each layout: a grid that draws rules, or one laid in lanes. */
    static boolean watch(TaffyTree taffy, Box box, ComputedStyle style) {
        // Every grid's are recorded, for Box.gridColumns()
        boolean grid = style.get(LayoutProperties.DISPLAY) == TaffyDisplay.GRID;
        taffy.watchTracks(box.taffyId, grid);
        return grid && (draws(style) || GridLanes.lanes(style));
    }

    static void paint(Box box, ComputedStyle style, CgCanvas canvas) {
        if (!draws(style)) return;
        Spec column = new Spec(style, GapDecoration.COLUMN), row = new Spec(style, GapDecoration.ROW);
        if (!column.draws && !row.draws) return;
        List<Seg> segs = segments(box, style, column, row);
        if (segs.isEmpty()) return;
        float zoom = box.zoom();
        float font = style.get(StylePropertyRegistry.FONT_SIZE);
        int current = style.get(StylePropertyRegistry.COLOR);
        boolean rowsFirst = style.get(GapDecoration.OVERLAP) == RuleOverlap.COLUMN_OVER_ROW;
        // The one painted over goes last
        for (int pass = 0; pass < 2; pass++) {
            boolean columns = (pass == 1) == rowsFirst;
            for (Seg seg : segs) {
                if (seg.column == columns) draw(canvas, seg, seg.column ? column : row, seg.column ? row : column, zoom, font, current);
            }
        }
    }

    // ── geometry ──

    /** Every segment the container's rules are drawn in, whatever their style: where the layout put its gaps. */
    static List<Seg> segments(Box box, ComputedStyle style) {
        return segments(box, style, new Spec(style, GapDecoration.COLUMN), new Spec(style, GapDecoration.ROW));
    }

    private static List<Seg> segments(Box box, ComputedStyle style, Spec column, Spec row) {
        List<Seg> segs = new ArrayList<>();
        if (box.columns != null) {
            multicolumn(box, segs);
        } else if (style.get(LayoutProperties.DISPLAY) == TaffyDisplay.GRID) {
            if (box.tracks != null) grid(box, style, column, row, segs);
        } else if (style.get(LayoutProperties.DISPLAY) == TaffyDisplay.FLEX) {
            flex(box, style, column, row, segs);
        }
        return segs;
    }

    private static void multicolumn(Box box, List<Seg> out) {
        float[] rules = box.columns.rules;
        int gaps = rules.length / 3;
        for (int i = 0; i < gaps; i++) {
            Seg s = new Seg();
            s.column = true;
            s.pos = rules[i * 3];
            s.a = rules[i * 3 + 1];
            s.b = rules[i * 3 + 2];
            s.index = i;
            s.count = gaps;
            s.capA = s.capB = true;
            out.add(s);
        }
    }

    private static void grid(Box box, ComputedStyle style, Spec column, Spec row, List<Seg> out) {
        TaffyTree.GridTracks t = box.tracks;
        List<Box> items = items(box);
        int n = items.size();
        float[] x0 = new float[n], y0 = new float[n], x1 = new float[n], y1 = new float[n];
        for (int i = 0; i < n; i++) {
            Box b = items.get(i);
            x0[i] = b.x;
            y0[i] = b.y;
            x1[i] = b.x + b.width;
            y1[i] = b.y + b.height;
        }
        float columnGap = gapOf(t.columnStart(), t.columnSize()), rowGap = gapOf(t.rowStart(), t.rowSize());
        if (column.draws) {
            gridAxis(out, true, column, t.columnStart(), t.columnSize(), t.rowStart(), t.rowSize(), x0, x1, y0, y1, rowGap);
        }
        if (row.draws) {
            gridAxis(out, false, row, t.rowStart(), t.rowSize(), t.columnStart(), t.columnSize(), y0, y1, x0, x1, columnGap);
        }
    }

    private static float gapOf(float[] start, float[] size) {
        float last = Float.NaN;
        // The two can differ by a track where a grid's implicit ones are not sized
        for (int i = 0; i + 1 < Math.min(start.length, size.length); i++) {
            if (size[i] > 0f && size[i + 1] > 0f) return start[i + 1] - (start[i] + size[i]);
            last = 0f;
        }
        return Float.isNaN(last) ? 0f : last;
    }

    /**
     * The rules of one axis of a grid: {@code p*} the tracks the gaps are between (columns for a column rule), {@code q*}
     * the tracks each rule runs along, and every item's extent on both.
     */
    private static void gridAxis(List<Seg> out, boolean columnRule, Spec spec, float[] ps, float[] pz, float[] qs,
                                 float[] qz, float[] ip0, float[] ip1, float[] iq0, float[] iq1, float crossGap) {
        List<Integer> tracks = new ArrayList<>();
        for (int i = 0; i < pz.length; i++) if (pz[i] > 0f) tracks.add(i);
        List<Integer> lanes = new ArrayList<>();
        for (int i = 0; i < qz.length; i++) if (qz[i] > 0f) lanes.add(i);
        int gaps = tracks.size() - 1;
        if (gaps < 1 || lanes.isEmpty()) return;
        RuleVisibility visibility = spec.visibility == RuleVisibility.NORMAL ? RuleVisibility.AROUND : spec.visibility;
        for (int g = 0; g < gaps; g++) {
            int left = tracks.get(g), right = tracks.get(g + 1);
            float mid = (ps[left] + pz[left] + ps[right]) / 2f;
            boolean[] shown = new boolean[lanes.size()];
            boolean[] spanned = new boolean[lanes.size()];
            for (int l = 0; l < lanes.size(); l++) {
                int lane = lanes.get(l);
                boolean before = false, after = false, spans = false;
                for (int i = 0; i < ip0.length; i++) {
                    if (iq1[i] <= qs[lane] + 0.01f || iq0[i] >= qs[lane] + qz[lane] - 0.01f) continue;
                    if (ip1[i] > ps[left] + 0.01f && ip0[i] < ps[left] + pz[left] - 0.01f) before = true;
                    if (ip1[i] > ps[right] + 0.01f && ip0[i] < ps[right] + pz[right] - 0.01f) after = true;
                    if (ip0[i] < mid - 0.01f && ip1[i] > mid + 0.01f) spans = true;
                }
                spanned[l] = spans;
                shown[l] = switch (visibility) {
                    case ALL -> true;
                    case BETWEEN -> before && after;
                    default -> before || after;
                };
            }
            boolean broken = spec.ruleBreak != RuleBreak.NONE;
            int l = 0;
            while (l < lanes.size()) {
                if (!shown[l] || broken && spanned[l]) {
                    l++;
                    continue;
                }
                int end = l;
                // Without breaks, neighbouring lanes that show join into one rule
                while (!broken && end + 1 < lanes.size() && shown[end + 1]) end++;
                int first = lanes.get(l), last = lanes.get(end);
                Seg s = new Seg();
                s.column = columnRule;
                s.pos = mid;
                s.a = qs[first];
                s.b = qs[last] + qz[last];
                s.index = g;
                s.count = gaps;
                s.capA = l == 0;
                s.capB = end == lanes.size() - 1;
                s.crossGap = crossGap;
                out.add(s);
                l = end + 1;
            }
        }
    }

    private static void flex(Box box, ComputedStyle style, Spec column, Spec row, List<Seg> out) {
        FlexDirection direction = style.get(LayoutProperties.FLEX_DIRECTION);
        boolean columnFlow = direction == FlexDirection.COLUMN || direction == FlexDirection.COLUMN_REVERSE;
        List<Box> items = items(box);
        int n = items.size();
        if (n < 2) return;
        // In the frame where the main axis is x; a column flow swaps the axes, and with them what each rule is
        float[] m0 = new float[n], m1 = new float[n], c0 = new float[n], c1 = new float[n];
        for (int i = 0; i < n; i++) {
            Box b = items.get(i);
            m0[i] = columnFlow ? b.y : b.x;
            m1[i] = m0[i] + (columnFlow ? b.height : b.width);
            c0[i] = columnFlow ? b.x : b.y;
            c1[i] = c0[i] + (columnFlow ? b.width : b.height);
        }
        // Lines: items whose cross extents overlap, in order of where they start across
        Integer[] order = new Integer[n];
        for (int i = 0; i < n; i++) order[i] = i;
        java.util.Arrays.sort(order, (p, q) -> Float.compare(c0[p], c0[q]));
        List<List<Integer>> lines = new ArrayList<>();
        List<float[]> extents = new ArrayList<>();
        for (int i : order) {
            List<Integer> line = lines.isEmpty() ? null : lines.get(lines.size() - 1);
            float[] extent = extents.isEmpty() ? null : extents.get(extents.size() - 1);
            if (line != null && c0[i] < extent[1] - 0.5f) {
                line.add(i);
                extent[0] = Math.min(extent[0], c0[i]);
                extent[1] = Math.max(extent[1], c1[i]);
            } else {
                List<Integer> fresh = new ArrayList<>();
                fresh.add(i);
                lines.add(fresh);
                extents.add(new float[] {c0[i], c1[i]});
            }
        }
        float lowest = Float.MAX_VALUE, highest = -Float.MAX_VALUE;
        List<Seg> along = new ArrayList<>();
        for (int li = 0; li < lines.size(); li++) {
            List<Integer> line = lines.get(li);
            line.sort((p, q) -> Float.compare(m0[p], m0[q]));
            float[] extent = extents.get(li);
            for (int k = 0; k + 1 < line.size(); k++) {
                int a = line.get(k), b = line.get(k + 1);
                if (m0[b] - m1[a] < 0.01f && m1[a] > m0[b]) continue;
                Seg s = new Seg();
                s.column = !columnFlow;
                s.pos = (m1[a] + m0[b]) / 2f;
                s.a = extent[0];
                s.b = extent[1];
                s.capA = li == 0;
                s.capB = li == lines.size() - 1;
                along.add(s);
                out.add(s);
            }
            for (int i : line) {
                lowest = Math.min(lowest, m0[i]);
                highest = Math.max(highest, m1[i]);
            }
        }
        // The pattern runs across the whole container, not again in each line, from the side placement starts at
        boolean mainReversed = direction == FlexDirection.ROW_REVERSE || direction == FlexDirection.COLUMN_REVERSE;
        // rule-break: none: a gap that lines up from one line to the next is one rule through the gap between them
        if ((columnFlow ? row : column).ruleBreak == RuleBreak.NONE) {
            List<Seg> joined = new ArrayList<>();
            for (Seg each : along) {
                Seg same = null;
                for (Seg kept : joined) if (Math.abs(kept.pos - each.pos) < 0.5f) same = kept;
                if (same == null) {
                    joined.add(each);
                } else {
                    same.a = Math.min(same.a, each.a);
                    same.b = Math.max(same.b, each.b);
                    same.capA = same.capA || each.capA;
                    same.capB = same.capB || each.capB;
                    out.remove(each);
                }
            }
            along.clear();
            along.addAll(joined);
        }
        for (int i = 0; i < along.size(); i++) {
            along.get(i).count = along.size();
            along.get(i).index = mainReversed ? along.size() - 1 - i : i;
        }
        boolean crossReversed = style.get(LayoutProperties.FLEX_WRAP).isReverse();
        for (int li = 0; li + 1 < lines.size(); li++) {
            Seg s = new Seg();
            s.column = columnFlow;
            s.pos = (extents.get(li)[1] + extents.get(li + 1)[0]) / 2f;
            s.a = lowest;
            s.b = highest;
            s.index = crossReversed ? lines.size() - 2 - li : li;
            s.count = lines.size() - 1;
            s.capA = s.capB = true;
            out.add(s);
        }
    }

    private static List<Box> items(Box box) {
        List<Box> items = new ArrayList<>();
        for (Box child : box.hosted) {
            if (child.hostOverride != null) continue;
            if (child.node.computedStyle().get(LayoutProperties.POSITION) == TaffyPosition.ABSOLUTE) continue;
            items.add(child);
        }
        return items;
    }

    // ── painting ──

    private static void draw(CgCanvas canvas, Seg seg, Spec spec, Spec across, float zoom, float font, int current) {
        OutlineStyle line = spec.styles.at(seg.index, seg.count);
        if (line == OutlineStyle.NONE) return;
        float width = length(spec.widths.at(seg.index, seg.count), font, seg.crossGap) ;
        int color = spec.colors.at(seg.index, seg.count).resolve(current);
        if (width <= 0f || (color >>> 24) == 0) return;
        float crossWidth = length(across.widths.at(0, 1), font, 0f);
        float a = seg.a + inset(seg.capA ? spec.capStart : spec.junctionStart, seg.capA, seg);
        float b = seg.b - inset(seg.capB ? spec.capEnd : spec.junctionEnd, seg.capB, seg);
        if (!seg.capA && spec.junctionStart.overlapJoin()) a -= crossWidth / 2f;
        if (!seg.capB && spec.junctionEnd.overlapJoin()) b += crossWidth / 2f;
        if (!(b > a)) return;
        stroke(canvas, seg.column, seg.pos / zoom - width / 2f, a / zoom, b / zoom, width, line, color);
    }

    /** {@code length} in the box's own pixels: an {@code em} of the container's font, a percentage of {@code basis}. */
    private static float length(CssLength length, float font, float basis) {
        return switch (length.unit()) {
            case EM -> length.value() * font;
            case PERCENT -> length.fraction() * basis;
            default -> length.value();
        };
    }

    /** How far in an end is pulled: positive shortens, and {@code overlap-join} reaches half the crossing gap out. */
    private static float inset(RuleInset inset, boolean cap, Seg seg) {
        if (inset.overlapJoin()) return cap ? 0f : -seg.crossGap / 2f;
        return inset.length().resolve(seg.crossGap);
    }

    /** A rule {@code width} wide from {@code a} to {@code b} along its gap, its near edge at {@code at} across. */
    private static void stroke(CgCanvas canvas, boolean column, float at, float a, float b, float width,
                               OutlineStyle line, int color) {
        if (line == OutlineStyle.DOTTED) {
            float mid = at + width / 2f;
            CgVectorPath.Builder path = CgVectorPath.builder();
            if (column) path.moveTo(mid, a).lineTo(mid, b);
            else path.moveTo(a, mid).lineTo(b, mid);
            canvas.stroke(path.build(), BorderLines.dashes(BorderStyle.DOTTED, width, b - a, false), color);
        } else if (line == OutlineStyle.DASHED) {
            float mark = width * 3f;
            for (float p = a; p < b; p += mark * 2f) rect(canvas, column, at, p, width, Math.min(mark, b - p), color);
        } else if (line == OutlineStyle.DOUBLE) {
            rect(canvas, column, at, a, width / 3f, b - a, color);
            rect(canvas, column, at + width * 2f / 3f, a, width / 3f, b - a, color);
        } else if (line == OutlineStyle.GROOVE || line == OutlineStyle.OUTSET
                || line == OutlineStyle.RIDGE || line == OutlineStyle.INSET) {
            // A left or top border of the style; inset is ridge and outset groove, as between collapsed borders
            BorderStyle as = line == OutlineStyle.GROOVE || line == OutlineStyle.OUTSET ? BorderStyle.GROOVE : BorderStyle.RIDGE;
            float edge = BorderLines.edgeWidth(as, width);
            rect(canvas, column, at, a, edge, b - a, BorderLines.edgeColour(as, color, true));
            rect(canvas, column, at + edge, a, width - edge, b - a,
                    BoxPainter.shaded(color, as == BorderStyle.GROOVE ? BorderStyle.OUTSET : BorderStyle.INSET, true));
        } else {
            rect(canvas, column, at, a, width, b - a, color);
        }
    }

    /** {@code across} wide and {@code along} long, at {@code at} across and {@code from} along. */
    private static void rect(CgCanvas canvas, boolean column, float at, float from, float across, float along, int color) {
        if (column) canvas.fill(at, from, across, along, color);
        else canvas.fill(from, at, along, across, color);
    }
}
