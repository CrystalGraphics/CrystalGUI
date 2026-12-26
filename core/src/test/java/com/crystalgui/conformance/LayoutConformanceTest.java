package com.crystalgui.conformance;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.Test;

import com.crystalgraphics.serialization.format.CgJsonOps;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * Grids and flexboxes laid out as Chrome lays them out, to within a pixel. {@code tools/conformance/layout.py} wrote down the
 * pages and Chrome's boxes: {@code grid.json} and {@code flexbox.json} are Taffy's own, and {@code subgrid.json} the web
 * platform tests' {@code css-grid/subgrid}.
 */
public class LayoutConformanceTest {

    /** CSS's initial values where CrystalGUI's differ. A page's own CSS goes over them. */
    private static final String INITIAL = "display: flex; flex-direction: row; flex-shrink: 0; flex-wrap: nowrap; align-content: stretch; "
            + "min-width: auto; min-height: auto; box-sizing: content-box; border-style: solid; border-width: 0; ";

    private static final String PARENT_HOLDS = "an absolutely positioned element's containing block is always its parent here";
    private static final String NO_SAFE = "no safe, self-start or self-end alignment, or last baseline";
    private static final String SHRINK_TO_FIT = "a flex item that doesn't shrink keeps its content's width";

    /** Why a page fails, where that's known. It counts as a failure all the same. */
    private static final Map<String, String> WHY = Map.ofEntries(
            Map.entry("abs-pos-001", PARENT_HOLDS),
            Map.entry("line-names-007", PARENT_HOLDS),
            Map.entry("grid_absolute_hoisted_descendant_auto_placement", PARENT_HOLDS),
            Map.entry("grid_absolute_hoisted_descendant_grid_area", PARENT_HOLDS),
            Map.entry("grid_absolute_safe_static_outer_cb_tentative", PARENT_HOLDS),
            Map.entry("grid_absolute_static_container_static_position_content_box", PARENT_HOLDS),
            Map.entry("subgrid-baseline-005", NO_SAFE),
            Map.entry("subgrid-baseline-007", NO_SAFE),
            Map.entry("grid_absolute_justify_self_self_start_child_rtl", NO_SAFE),
            Map.entry("grid_justify_items_self_end_child_rtl", NO_SAFE),
            Map.entry("grid_justify_self_self_start_child_rtl", NO_SAFE),
            Map.entry("grid_safe_align_content_center_overflow", NO_SAFE),
            Map.entry("grid_safe_align_content_end_overflow", NO_SAFE),
            Map.entry("grid_safe_align_self_end_overflow", NO_SAFE),
            Map.entry("grid_safe_justify_content_center_overflow", NO_SAFE),
            Map.entry("grid_safe_justify_content_end_overflow", NO_SAFE),
            Map.entry("grid_safe_justify_self_center_overflow", NO_SAFE),
            Map.entry("grid_safe_justify_self_end_overflow", NO_SAFE),
            Map.entry("grid_justify_self_start_shrink_to_fit_excludes_margin", SHRINK_TO_FIT),
            Map.entry("grid_size_child_fixed_tracks", SHRINK_TO_FIT),
            Map.entry("xgrid_aspect_ratio_fill_child_min_width", "Taffy differs too, and leaves its own test of it out"),
            Map.entry("xgrid_span_2_max_content_minmax_max_content_min_content_indefinite", "as above"),
            Map.entry("subgrid-item-aspect-ratio-001", "as the test itself expects; Chrome fails it"),
            Map.entry("standalone-axis-size-002", "min-content stays as wide as the tracks' percentages are of"),
            Map.entry("subgrid-paint-containment-change-crash", "a list of names gives the span, as the spec says; Chrome's is 1"));

    private record Page(UIDocument document, UIElement body, List<JsonObject> nodes, List<UIElement> elements) {}

    private static JsonObject read(String file) throws IOException {
        try (InputStream in = Recording.stream(file)) {
            return CgJsonOps.fromText(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    private static Page build(JsonObject page) {
        StringBuilder css = new StringBuilder("* { ").append(INITIAL).append("} #body { flex-direction: column; width: 800px; "
                + "align-items: stretch; }\n");
        UIDocument document = new UIDocument();
        UIElement body = new UIElement();
        body.setId("body");
        List<JsonObject> nodes = new ArrayList<>();
        List<UIElement> elements = new ArrayList<>();
        for (JsonElement each : page.getAsJsonArray("kids")) body.append(element(each.getAsJsonObject(), css, nodes, elements));
        document.styles().addStylesheet(StyleSheet.parse(css.toString()));
        document.append(body);
        document.update(1000f, 5000f);
        return new Page(document, body, nodes, elements);
    }

    private static UIElement element(JsonObject node, StringBuilder css, List<JsonObject> nodes, List<UIElement> elements) {
        UIElement element = new UIElement();
        element.setId("n" + nodes.size());
        css.append("#n").append(nodes.size()).append(" { ");
        for (Map.Entry<String, JsonElement> each : node.getAsJsonObject("css").entrySet()) {
            css.append(each.getKey()).append(": ").append(each.getValue().getAsString()).append("; ");
        }
        css.append("}\n");
        nodes.add(node);
        elements.add(element);
        if (node.has("kids")) {
            for (JsonElement each : node.getAsJsonArray("kids")) element.append(element(each.getAsJsonObject(), css, nodes, elements));
        }
        return element;
    }

    /** What is wrong with a page's boxes: empty when each is where Chrome has it. */
    private static String faults(JsonObject json) {
        Page page = build(json);
        StringBuilder wrong = new StringBuilder();
        int count = 0;
        for (int i = 0; i < page.nodes.size(); i++) {
            JsonArray wants = page.nodes.get(i).getAsJsonArray("box");
            Box box = page.elements.get(i).box();
            float x = 0, y = 0, w = 0, h = 0;
            if (box != null) {
                w = box.width();
                h = box.height();
                for (Box at = box; at != null && at != page.body.box(); at = at.host()) {
                    x += at.x();
                    y += at.y();
                }
            } else if (wants.get(2).getAsFloat() == 0f && wants.get(3).getAsFloat() == 0f) {
                continue;
            }
            float[] got = {x, y, w, h};
            boolean off = false;
            // Chrome snaps to 1/64 of a pixel, and CrystalGUI to a whole one
            for (int side = 0; side < 4; side++) off |= Math.abs(wants.get(side).getAsFloat() - got[side]) > 1.02f;
            if (off && count++ < 3) {
                wrong.append(" #n").append(i).append(" is ").append(x).append(',').append(y).append(' ').append(w).append('x').append(h)
                        .append(" not ").append(wants).append(';');
            }
        }
        return count == 0 ? "" : count + " of " + page.nodes.size() + ":" + wrong;
    }

    private static void play(Score score, String file, String pages) throws IOException {
        for (Map.Entry<String, JsonElement> each : read(file).entrySet()) {
            JsonObject page = each.getValue().getAsJsonObject();
            String name = each.getKey();
            List<String> without = new ArrayList<>();
            for (JsonElement reason : page.getAsJsonArray("skip")) without.add(reason.getAsString());
            String reason = String.join(", ", without);
            if (reason.contains("button") || reason.contains("fieldset")) {
                score.leaveOut("form controls, which only a web page has");
                continue;
            }
            if (reason.contains("scrollbar")) {
                score.leaveOut("scrollbars that take up room, as a browser's own do");
                continue;
            }
            if (reason.contains("error") || reason.contains("hangs")) {
                score.leaveOut("the page can't be recorded");
                continue;
            }
            score.check(pages + name + ".html", "every element is where Chrome puts it", () -> {
                // CSS that the recorded pages can't ask for: a feature that isn't checked is a failure, not an exception
                if (!reason.isEmpty()) return "not checked yet: " + reason;
                String wrong = faults(page);
                if (wrong.isEmpty()) return null;
                return WHY.containsKey(name) ? WHY.get(name) + ":" + wrong : wrong;
            });
        }
    }

    @Test
    public void grid() throws IOException {
        Score score = new Score("grid");
        play(score, "grid.json", "taffy/grid/");
        play(score, "subgrid.json", "css/css-grid/subgrid/");
        score.hold();
    }

    @Test
    public void flexbox() throws IOException {
        Score score = new Score("flexbox");
        play(score, "flexbox.json", "taffy/flex/");
        score.hold();
    }
}
