package com.crystalgui.ui.box;

import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.style.property.layout.grid.GridTemplate;
import com.crystalgui.ui.dom.UIElement;

import dev.vfyjxf.taffy.style.GridRepetition;
import dev.vfyjxf.taffy.style.GridTemplateComponent;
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
        // A subgrid's tracks are its parent's; `subgrid` outside a grid is `none`
        if (written.subgrid() != null && box.node().parent() instanceof UIElement parent && parent.box() != null
                && parent.box().appliedStyle != null
                && parent.box().appliedStyle.get(LayoutProperties.DISPLAY) == TaffyDisplay.GRID) {
            return written;
        }
        TaffyTree.GridTracks tracks = box.tree.taffy.gridTracks(box.taffyId);
        if (tracks == null) return null;
        float[] sizes = columns ? tracks.columnSize() : tracks.rowSize();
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
