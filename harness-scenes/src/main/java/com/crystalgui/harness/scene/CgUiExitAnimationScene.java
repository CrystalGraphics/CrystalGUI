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
 * Removals that wait for an exit, one toast each, every {@link #CYCLE} frames: the first slides out and goes; the second
 * is added back halfway and stays; the third's box is removed while it exits, which takes it at once; the fourth has no
 * exit to play and goes after one frame.
 *
 * <pre>{@code
 * ./gradlew :gl-debug-harness:runHarness --args="--mode=cgui-exit-animations --seconds=4" \
 *     -Dcrystalgraphics.harness.fixedDelta=0.0166667 -Dcrystalgui.harness.exitAnimations.capture=true
 * }</pre>
 *
 * With {@code capture}, the first cycle's frames are written as {@code exit-animations-<nnn>}.
 */
public class CgUiExitAnimationScene extends UiDocumentScene {

    private static final int CYCLE = 120;
    private static final boolean CAPTURE = Boolean.getBoolean("crystalgui.harness.exitAnimations.capture");

    private static final String STYLES = """
            * { box-sizing: border-box; }
            .column { color: #FFFFFF; display: flex; flex-direction: column; padding: 24px; gap: 10px; width: 420px; }
            .toast { display: flex; flex-direction: row; align-items: center; height: 48px; padding-left: 16px; border-radius: 8px;
                     background-color: #2d3748; }
            .toast text { font-size: 14px; color: #e2e8f0; }
            .toast:state(exiting) { animation: toast-out 600ms ease-in forwards; }
            .plain { background-color: #4a3d2d; }
            .plain:state(exiting) { animation: none; }
            .holder { padding: 6px; border-radius: 10px; background-color: #1a202c; }
            @keyframes toast-out { to { opacity: 0; transform: translate(80px, 0px); } }
            """;

    private UIElement column;
    private UIElement first, second, third, holder, fourth;

    @Override
    protected void style(StyleEngine styles) {
        styles.addStylesheet(StyleSheet.DEFAULT);
        styles.addStylesheet(StyleSheet.parse(STYLES, "the exit animation scene"));
    }

    @Override
    protected UIElement build(HarnessContext ctx) {
        column = new UIElement().addClass("column");
        column.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        fill();
        return column;
    }

    private void fill() {
        // Cleared at once: a new cycle, not a removal to watch
        for (UIElement each : column.children()) each.exitOnRemove(false);
        column.removeAll();
        first = toast("removed: slides out, then leaves");
        second = toast("removed, then added back: stays");
        third = toast("its box removed while it exits");
        holder = new UIElement().addClass("holder");
        holder.append(third);
        fourth = toast("no exit to play: leaves at once").addClass("plain");
        column.append(first, second, holder, fourth);
    }

    private static UIElement toast(String label) {
        UIElement toast = new UIElement().addClass("toast").exitOnRemove(true);
        toast.append(new UIText(label));
        return toast;
    }

    @Override
    protected void tick(HarnessContext ctx, FrameInfo frame) {
        long n = frame.getFrameNumber() - 1;
        int at = (int) (n % CYCLE);
        if (CAPTURE && n < CYCLE) ctx.getArtifactService().requestClipFrame(String.format("exit-animations-%03d", at));
        document().execute(() -> {
            switch (at) {
                case 0 -> {
                    if (n > 0) fill();
                }
                case 10 -> first.removeSelf();
                case 22 -> second.removeSelf();
                case 46 -> column.insertAt(1, second);
                case 50 -> third.removeSelf();
                case 58 -> holder.removeSelf();
                case 70 -> fourth.removeSelf();
                default -> { }
            }
        });
    }
}
