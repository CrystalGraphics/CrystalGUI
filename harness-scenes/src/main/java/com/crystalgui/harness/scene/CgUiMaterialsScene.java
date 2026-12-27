package com.crystalgui.harness.scene;

import com.crystalgraphics.harness.FrameInfo;
import com.crystalgraphics.harness.config.HarnessContext;
import com.crystalgraphics.harness.ui.UiDocumentScene;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.style.CssDefaults;
import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

/**
 * UI materials behind boxes, from CSS: {@code material()} as a background, behind round corners and a border, as an
 * overlay, and as one layer of several. The material is the reference ui material
 * ({@code cgui_harness:aurora}), loaded at its first draw; the boxes paint it once it has.
 *
 * <p>Captures {@code materials} once the material has loaded.</p>
 */
public class CgUiMaterialsScene extends UiDocumentScene {

    private static final String STYLES = """
            * { box-sizing: border-box; }
            .row { color: #FFFFFF; display: flex; flex-direction: row; gap: 16px; padding: 16px; }
            .cell { display: flex; flex-direction: column; gap: 6px; }
            .cell text { color: #E0E0E0; }
            .swatch { width: 160px; height: 100px; }
            .plain { background-image: material(cgui_harness:aurora); }
            .round { background-image: material(cgui_harness:aurora); border-radius: 18px;
                     border: 3px solid #F0C040; }
            .over { background-color: #202830; padding: 25px 40px; overlay: material(cgui_harness:aurora);
                    overlay-origin: content-box; }
            .layered { background-image: linear-gradient(to right, #FFFFFF00, #FFFFFFC0),
                                         material(cgui_harness:aurora); }
            """;

    @Override
    protected void style(StyleEngine styles) {
        styles.addStylesheet(StyleSheet.parse(STYLES, "the materials scene"));
    }

    @Override
    protected UIElement build(HarnessContext ctx) {
        UIElement row = new UIElement().addClass("row");
        row.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        row.append(cell("A background", "plain"));
        row.append(cell("Round, with a border", "round"));
        row.append(cell("An overlay", "over"));
        row.append(cell("Under a gradient", "layered"));
        return row;
    }

    private static UIElement cell(String title, String look) {
        UIElement cell = new UIElement().addClass("cell");
        cell.append(new UIText(title));
        cell.append(new UIElement().addClass("swatch").addClass(look));
        return cell;
    }

    @Override
    protected void tick(HarnessContext ctx, FrameInfo frame) {
        long n = frame.getFrameNumber();
        if (n == 90) ctx.getArtifactService().requestCapture("materials");
        if (n == 100 && Boolean.getBoolean("crystalgui.harness.materials.exit")) finish();
    }
}
