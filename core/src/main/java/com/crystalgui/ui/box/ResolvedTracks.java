package com.crystalgui.ui.box;

import com.crystalgui.style.property.visual.lanes.GridLanes;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.ComputedStyle;
import com.crystalgui.style.property.layout.grid.GridTemplate;
import com.crystalgui.ui.dom.UIElement;

import dev.vfyjxf.taffy.style.GridRepetition;
import dev.vfyjxf.taffy.style.GridTemplateComponent;
import dev.vfyjxf.taffy.style.SubgridLineNames;
import dev.vfyjxf.taffy.style.TaffyDirection;
import dev.vfyjxf.taffy.style.TaffyDisplay;
import dev.vfyjxf.taffy.style.TrackSizingFunction;
import dev.vfyjxf.taffy.tree.TaffyTree;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A laid-out grid's tracks as a template of fixed lengths: CSS's resolved value of {@code grid-template-*}. */
final class ResolvedTracks {

    private ResolvedTracks() {
    }

    @Nullable
    static GridTemplate of(Box box, boolean columns) {
        if (box.appliedStyle == null || box.appliedStyle.get(LayoutProperties.DISPLAY) != TaffyDisplay.GRID) return null;
        GridTemplate written = box.appliedStyle.get(columns
                ? LayoutProperties.GRID_TEMPLATE_COLUMNS : LayoutProperties.GRID_TEMPLATE_ROWS);
        TaffyTree.GridTracks tracks = box.tree.taffy.gridTracks(box.taffyId);
        if (tracks == null) return null;
        float[] sizes = columns ? tracks.columnSize() : tracks.rowSize();
        // A subgrid's tracks are its parent's, so it answers its own line names, one set a line. Where it can't share
        // them it is `none`: outside a grid, and across a grid-lanes' lanes
        if (written.subgrid() != null) {
            if (!(box.node().parent() instanceof UIElement parent) || parent.box() == null) return GridTemplate.EMPTY;
            ComputedStyle outer = parent.box().appliedStyle;
            if (outer == null || outer.get(LayoutProperties.DISPLAY) != TaffyDisplay.GRID
                    || GridLanes.lanes(outer) && GridLanes.columns(outer) != columns) {
                return GridTemplate.EMPTY;
            }
            List<List<String>> named = written.subgrid().lines(sizes.length);
            List<SubgridLineNames.Part> lines = new ArrayList<>();
            for (int i = 0; i <= sizes.length; i++) {
                lines.add(SubgridLineNames.once(i < named.size() ? named.get(i) : List.of()));
            }
            return new GridTemplate(List.of(), List.of(), new SubgridLineNames(lines));
        }
        if (sizes.length == 0) return GridTemplate.EMPTY;
        int before = columns ? tracks.columnsBefore() : tracks.rowsBefore();
        int explicit = columns ? tracks.columnsTemplate() : tracks.rowsTemplate();

        List<GridTemplateComponent> out = new ArrayList<>(sizes.length);
        boolean backwards = columns && box.appliedStyle.get(LayoutProperties.DIRECTION) == TaffyDirection.RTL;
        for (int i = 0; i < sizes.length; i++) {
            float size = sizes[backwards ? sizes.length - 1 - i : i] / box.zoom();
            out.add(GridTemplateComponent.single(TrackSizingFunction.fixed(size)));
        }
        List<List<String>> lines = new ArrayList<>(Collections.nCopies(before, List.<String>of()));
        lines.addAll(lineNames(written, explicit));
        while (lines.size() < sizes.length + 1) lines.add(List.of());
        List<List<String>> names = lines.subList(0, sizes.length + 1);
        return new GridTemplate(out, names.stream().allMatch(List::isEmpty) ? List.of() : names);
    }

    /** The names of each line of a template with its {@code repeat()}s written out to {@code tracks} tracks. */
    private static List<List<String>> lineNames(GridTemplate grid, int tracks) {
        int fixed = 0;
        for (GridTemplateComponent each : grid.components()) {
            if (!each.isRepeat()) fixed++;
            else if (!each.isAutoRepetition()) fixed += each.getRepeat().getCount() * each.getRepeat().getTrackCount();
        }
        List<List<String>> lines = new ArrayList<>();
        List<String> line = new ArrayList<>(namesAt(grid.names(), 0));
        for (int i = 0; i < grid.components().size(); i++) {
            GridTemplateComponent each = grid.components().get(i);
            if (!each.isRepeat()) {
                lines.add(line);
                line = new ArrayList<>();
            } else {
                GridRepetition repeat = each.getRepeat();
                int times = each.isAutoRepetition() ? Math.max(0, tracks - fixed) / repeat.getTrackCount() : repeat.getCount();
                for (int r = 0; r < times; r++) {
                    line.addAll(namesAt(repeat.getLineNames(), 0));
                    for (int k = 0; k < repeat.getTrackCount(); k++) {
                        lines.add(line);
                        line = new ArrayList<>(namesAt(repeat.getLineNames(), k + 1));
                    }
                }
            }
            line.addAll(namesAt(grid.names(), i + 1));
        }
        lines.add(line);
        return lines;
    }

    private static List<String> namesAt(List<List<String>> names, int line) {
        return line < names.size() ? names.get(line) : List.of();
    }
}
