package com.crystalgui.harness.scene;

import com.crystalgraphics.harness.FrameInfo;
import com.crystalgraphics.harness.config.HarnessContext;
import com.crystalgraphics.harness.ui.UiDocumentScene;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.style.CssDefaults;
import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIElement;

import java.util.ArrayList;
import java.util.List;

/**
 * The animation engine under load, for timing it: {@link #CELLS} cells, each looping one of three {@code @keyframes}
 * (a transform, opacity, a colour) with a staggered delay, and a quarter of them switching a class every
 * {@link #FLIP_FRAMES} frames, so their transitions keep retargeting. Nothing else changes, so a trace of it is the
 * engine's cost, style's and paint's.
 *
 * <pre>{@code
 * ./gradlew :gl-debug-harness:runHarness --args="--mode=cgui-motion-stress" -Dcrystalgraphics.harness.profile=300 \
 *     -Dcrystalgraphics.harness.fixedDelta=0.0166667 -Dcrystalgraphics.trace.channels=crystalgui.frame,crystalgui.flow,crystalgraphics,gpu
 * }</pre>
 */
public class CgUiMotionStressScene extends UiDocumentScene {

    static final int CELLS = 1200;
    private static final int FLIP_FRAMES = 30;

    private static final String STYLES = """
            * { box-sizing: border-box; }
            .grid { color: #FFFFFF; display: flex; flex-direction: row; flex-wrap: wrap; align-content: flex-start; gap: 4px; padding: 8px; }
            .cell { width: 18px; height: 18px; background-color: #3a6ea5; border-radius: 4px;
                    transition: background-color 400ms ease, translate 300ms ease-out; }
            .cell:nth-child(3n) { animation: spin 1.6s linear infinite; }
            .cell:nth-child(3n+1) { animation: fade 1.2s ease-in-out infinite alternate; }
            .cell:nth-child(3n+2) { animation: tint 2s ease infinite alternate; outline-style: solid; }
            .cell:nth-child(5n) { animation-delay: -0.2s; }
            .cell:nth-child(5n+1) { animation-delay: -0.4s; }
            .cell:nth-child(5n+2) { animation-delay: -0.6s; }
            .cell:nth-child(5n+3) { animation-delay: -0.8s; }
            .cell.hot { background-color: #e0a030; translate: 0 6px; }
            @keyframes spin { from { transform: rotate(0deg) scale(1); } 50% { transform: rotate(180deg) scale(0.7); }
                              to { transform: rotate(360deg) scale(1); } }
            @keyframes fade { from { opacity: 1; } to { opacity: 0.25; } }
            @keyframes tint { from { outline-color: #fff; outline-width: 0px; } to { outline-color: #8fd; outline-width: 2px; } }
            """;

    private final List<UIElement> cells = new ArrayList<>(CELLS);

    @Override
    protected void style(StyleEngine styles) {
        styles.addStylesheet(StyleSheet.DEFAULT);
        styles.addStylesheet(StyleSheet.parse(STYLES, "the motion stress scene"));
    }

    @Override
    protected UIElement build(HarnessContext ctx) {
        UIElement grid = new UIElement().addClass("grid");
        grid.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        for (int i = 0; i < CELLS; i++) {
            UIElement cell = new UIElement().addClass("cell");
            cells.add(cell);
            grid.append(cell);
        }
        return grid;
    }

    @Override
    protected void tick(HarnessContext ctx, FrameInfo frame) {
        long n = frame.getFrameNumber();
        if (n % FLIP_FRAMES != 0) return;
        int phase = (int) (n / FLIP_FRAMES % 4);
        document().execute(() -> {
            for (int i = phase; i < cells.size(); i += 4) {
                UIElement cell = cells.get(i);
                if (cell.hasClass("hot")) cell.removeClass("hot");
                else cell.addClass("hot");
            }
        });
    }
}
