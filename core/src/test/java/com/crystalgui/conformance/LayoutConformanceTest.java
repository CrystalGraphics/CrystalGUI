package com.crystalgui.conformance;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.Test;

import com.crystalgraphics.serialization.format.CgJsonOps;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.style.CssDefaults;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.box.Measurable;
import com.crystalgui.widget.display.UIImage;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/**
 * Pages laid out as Chrome lays them out, to within a pixel. {@code tools/conformance/layout.py} wrote down the pages and
 * Chrome's boxes: {@code subgrid.json} and {@code css_flexbox.json} are the web platform tests', and the rest Taffy's own.
 */
public class LayoutConformanceTest {

    /** CSS's initial values where CrystalGUI's differ. A page's own CSS goes over them. */
    private static final String INITIAL = "display: flex; flex-direction: row; flex-shrink: 0; flex-wrap: nowrap; align-content: stretch; "
            + "min-width: auto; min-height: auto; box-sizing: content-box; border-style: solid; border-width: 0; ";

    private static final String PARENT_HOLDS = "an absolutely positioned element's containing block is always its parent here";

    /** Why a page fails, where that's known. It counts as a failure all the same. */
    private static final Map<String, String> WHY = Map.ofEntries(
            Map.entry("abs-pos-001", PARENT_HOLDS),
            Map.entry("line-names-007", PARENT_HOLDS),
            Map.entry("grid_absolute_hoisted_descendant_auto_placement", PARENT_HOLDS),
            Map.entry("grid_absolute_hoisted_descendant_grid_area", PARENT_HOLDS),
            Map.entry("grid_absolute_static_container_static_position_content_box", PARENT_HOLDS));

    private static final Set<String> FORMS = Set.of("button", "fieldset", "input", "textarea", "select", "legend");

    private record Page(UIDocument document, UIElement body, List<JsonObject> nodes, List<UIElement> elements) {}

    private static JsonObject read(String file) throws IOException {
        try (InputStream in = Recording.stream(file)) {
            return CgJsonOps.fromText(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    private static Page build(JsonObject page) {
        // #body keeps the height of its pages, as Chrome's does: stretched, it would make theirs definite
        StringBuilder css = new StringBuilder("* { ").append(INITIAL).append("} #body { align-self: flex-start; flex-direction: column; width: 800px; position: relative; "
                + "align-items: stretch; }\n");
        if (page.has("body")) {
            css.append("#body { ");
            for (Map.Entry<String, JsonElement> each : page.getAsJsonObject("body").entrySet()) {
                css.append(each.getKey()).append(": ").append(each.getValue().getAsString()).append("; ");
            }
            css.append("}\n");
        }
        // A browser gives the whole viewport the body's writing mode
        if (page.has("body") && page.getAsJsonObject("body").has("writing-mode")) {
            css.append(":root { writing-mode: ").append(page.getAsJsonObject("body").get("writing-mode").getAsString()).append("; display: block; }\n");
            // There the pages' height is the line's length, which body fills
            css.append("#body { align-self: stretch; }\n");
        }
        // A page with floats was recorded as blocks
        if (page.has("flows") && page.get("flows").getAsBoolean()) css.append("#body { display: flow-root; }\n");
        UIDocument document = new UIDocument();
        document.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        UIElement body = new UIElement();
        body.setId("body");
        List<JsonObject> nodes = new ArrayList<>();
        List<UIElement> elements = new ArrayList<>();
        for (JsonElement each : page.getAsJsonArray("kids")) body.append(element(each.getAsJsonObject(), css, nodes, elements));
        document.styles().addStylesheet(StyleSheet.parse(css.toString()));
        document.append(body);
        // The size of the frame Chrome laid each page out in
        document.update(800f, 600f);
        return new Page(document, body, nodes, elements);
    }

    private static UIElement element(JsonObject node, StringBuilder css, List<JsonObject> nodes, List<UIElement> elements) {
        UIElement element = node.has("natural") ? picture(node.getAsJsonArray("natural"))
                : node.has("viewBox") ? drawing(node.getAsJsonArray("viewBox"))
                : node.has("spans") ? spanning(node.getAsJsonArray("spans")) : new UIElement();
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

    /** A table's cell or column covering this many columns and rows. */
    private static UIElement spanning(JsonArray spans) {
        int columns = spans.get(0).getAsInt(), rows = spans.get(1).getAsInt();
        return new UIElement() {
            @Override
            public int columnSpan() {
                return columns;
            }

            @Override
            public int rowSpan() {
                return rows;
            }
        };
    }

    /** An {@code svg} with a {@code viewBox} and no size. */
    private static UIElement drawing(JsonArray size) {
        return new SvgElement().viewBox(0f, 0f, size.get(0).getAsFloat(), size.get(1).getAsFloat());
    }

    /** An {@code img} or a {@code canvas}: a UIImage whose picture is this size. */
    private static UIElement picture(JsonArray size) {
        Measurable.Size natural = new Measurable.Size(size.get(0).getAsFloat(), size.get(1).getAsFloat());
        return new UIImage() {
            @Override
            protected Measurable.Size naturalSize() {
                return natural;
            }
        };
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
                for (Box at = box; at != null && at != page.body.box(); at = at.placedIn()) {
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

    /** Plays one recording, each page named {@code pages + its name + suffix} in the failing list. */
    private static void play(Score score, String file, String pages, String suffix) throws IOException {
        for (Map.Entry<String, JsonElement> each : read(file).entrySet()) {
            JsonObject page = each.getValue().getAsJsonObject();
            String name = each.getKey();
            List<String> without = new ArrayList<>();
            for (JsonElement reason : page.getAsJsonArray("skip")) without.add(reason.getAsString());
            // The recorder notes pages with scrollbars, which an app on the web's values has and keeps room for
            without.removeIf(why -> why.equals("scrollbar") || why.equals("overflow auto"));
            String reason = String.join(", ", without);
            if (name.equals("subgrid-item-aspect-ratio-001")) {
                score.leaveOut("Chrome fails it too");
                continue;
            }
            if (reason.equals("script")) {
                score.leaveOut("needs JavaScript to run");
                continue;
            }
            if (without.contains("iframe") || without.contains("video")) {
                score.leaveOut("frames and video, which aren't CSS");
                continue;
            }
            if (without.stream().anyMatch(FORMS::contains)) {
                score.leaveOut("form controls, which only a web page has");
                continue;
            }
            if (reason.contains("error") || reason.contains("hangs")) {
                score.leaveOut("the page can't be recorded");
                continue;
            }
            score.check(pages + name + suffix, "every element is where Chrome puts it", () -> {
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
        play(score, "grid.json", "taffy/grid/", ".html");
        play(score, "subgrid.json", "css/css-grid/subgrid/", ".html");
        score.hold();
    }

    @Test
    public void flexbox() throws IOException {
        Score score = new Score("flexbox");
        play(score, "flexbox.json", "taffy/flex/", ".html");
        score.hold();
    }

    @Test
    public void block() throws IOException {
        Score score = new Score("block");
        for (String set : List.of("block", "blockflex", "blockgrid", "gridflex")) play(score, set + ".json", "taffy/" + set + "/", ".html");
        score.hold();
    }

    @Test
    public void floats() throws IOException {
        Score score = new Score("float");
        play(score, "float.json", "taffy/float/", ".html");
        score.hold();
    }

    @Test
    public void gridLanes() throws IOException {
        Score score = new Score("grid_lanes");
        play(score, "grid_lanes.json", "taffy/grid_lanes/", ".html");
        score.hold();
    }

    @Test
    public void cssFlexbox() throws IOException {
        Score score = new Score("css_flexbox");
        play(score, "css_flexbox.json", "css/css-flexbox/", "");
        score.hold();
    }

    @Test
    public void cssTables() throws IOException {
        Score score = new Score("css_tables");
        play(score, "css_tables.json", "css/css-tables/", "");
        score.hold();
    }
}
