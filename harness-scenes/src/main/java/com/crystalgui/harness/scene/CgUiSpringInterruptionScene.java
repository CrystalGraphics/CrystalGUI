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

import java.util.ArrayList;
import java.util.List;

/**
 * What an interrupted transition keeps of its speed, one row per case: each card sets off, and at 0.3 s is sent
 * somewhere else. A timed curve interrupting a timed one does what the web does; a spring, or anything interrupting one,
 * leaves at the speed it had; a move retargeted only downward keeps its sideways speed. It plays again every
 * {@link #CYCLE} frames.
 *
 * <pre>{@code
 * ./gradlew :gl-debug-harness:runHarness --args="--mode=cgui-spring-interruptions --seconds=4" \
 *     -Dcrystalgraphics.harness.fixedDelta=0.0166667 -Dcrystalgui.harness.springInterruptions.capture=true
 * }</pre>
 *
 * With {@code capture}, the first cycle's frames are written as {@code spring-interruptions-<nnn>}.
 */
public class CgUiSpringInterruptionScene extends UiDocumentScene {

    /** Frames from one start to the next: the motions last at most 1.3 s. */
    private static final int CYCLE = 100;
    /** The frame each card is sent somewhere else: 0.3 s at 60 a second. */
    private static final int INTERRUPT = 18;
    private static final boolean CAPTURE = Boolean.getBoolean("crystalgui.harness.springInterruptions.capture");

    private static final String STYLES = """
            * { box-sizing: border-box; }
            .rows { color: #FFFFFF; display: flex; flex-direction: column; padding: 16px; gap: 10px; }
            .row { display: flex; flex-direction: row; align-items: center; gap: 12px; height: 44px; }
            .label { width: 230px; font-size: 13px; color: #ddd; }
            .track { display: flex; flex-direction: column; width: 560px; height: 44px; background-color: #222831; border-radius: 6px; }
            .card { width: 36px; height: 36px; margin-top: 4px; margin-left: 4px; border-radius: 6px;
                    background-color: #4a90d9; }
            .timed-timed .card { transition: margin-left 1s linear; }
            .timed-timed.go .card { margin-left: 260px; }
            .timed-timed.far .card { margin-left: 120px; }
            .timed-spring .card { transition: margin-left 1s linear; }
            .timed-spring.go .card { margin-left: 260px; }
            .timed-spring.far .card { margin-left: 120px; transition: margin-left 1s spring(0.2); }
            .spring-timed .card { transition: margin-left 1s spring(0.2); }
            .spring-timed.go .card { margin-left: 260px; }
            .spring-timed.far .card { margin-left: 120px; transition: margin-left 1s ease; }
            .spring-spring .card { transition: margin-left 1s spring(0.2); }
            .spring-spring.go .card { margin-left: 260px; }
            .spring-spring.far .card { margin-left: 120px; transition: margin-left 1s spring(0.35); }
            .component .card { transform: translate(0px, 0px); transition: transform 1s spring(0.2); background-color: #d98a4a; }
            .component .track { height: 120px; }
            .component { height: 120px; }
            .component.go .card { transform: translate(400px, 0px); }
            .component.far .card { transform: translate(400px, 80px); }
            .row.reset .card { transition: none; }
            """;

    private final List<UIElement> rows = new ArrayList<>();

    @Override
    protected void style(StyleEngine styles) {
        styles.addStylesheet(StyleSheet.DEFAULT);
        styles.addStylesheet(StyleSheet.parse(STYLES, "the spring interruption scene"));
    }

    @Override
    protected UIElement build(HarnessContext ctx) {
        UIElement all = new UIElement().addClass("rows");
        all.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        row(all, "timed-timed", "timed, then timed: the web's");
        row(all, "timed-spring", "timed, then a spring: speed kept");
        row(all, "spring-timed", "a spring, then timed: speed kept");
        row(all, "spring-spring", "a spring, then a spring");
        row(all, "component", "sent down only: across kept");
        return all;
    }

    private void row(UIElement all, String kind, String label) {
        UIElement row = new UIElement().addClass("row").addClass(kind);
        UIElement track = new UIElement().addClass("track");
        track.append(new UIElement().addClass("card"));
        row.append(new UIText(label).addClass("label"));
        row.append(track);
        all.append(row);
        rows.add(row);
    }

    @Override
    protected void tick(HarnessContext ctx, FrameInfo frame) {
        long n = frame.getFrameNumber() - 1;
        int at = (int) (n % CYCLE);
        if (CAPTURE && n < CYCLE) ctx.getArtifactService().requestClipFrame(String.format("spring-interruptions-%03d", at));
        if (at > 1 && at != INTERRUPT) return;
        document().execute(() -> {
            for (UIElement row : rows) {
                if (at == 0) {
                    // Back at the start at once: no transition while it goes
                    row.addClass("reset");
                    row.removeClass("far");
                    row.removeClass("go");
                } else if (at == 1) {
                    row.removeClass("reset");
                    row.addClass("go");
                } else {
                    row.addClass("far");
                }
            }
        });
    }
}
