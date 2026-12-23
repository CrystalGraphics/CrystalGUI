package com.crystalgui.harness.scene;

import com.crystalgraphics.harness.FrameInfo;
import com.crystalgraphics.harness.config.HarnessContext;
import com.crystalgraphics.harness.ui.UiDocumentScene;
import com.crystalgraphics.trace.CgFrameRecord;
import com.crystalgraphics.trace.CgTrace;
import com.crystalgraphics.trace.CgTraceReport;
import com.crystalgraphics.trace.CgTraceSnapshot;
import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.viewport.CgUiViewport;
import com.crystalgui.widget.svg.SvgElement;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

/**
 * What a drawing costs a frame, a case at a time: still and moving, small and huge, with a filter or a mask, and what the
 * first frame of a new one costs. Prints a table and ends; the numbers of {@code docs/svg/reference/performance}.
 *
 * <p>Each number is a median with the empty page's taken off. It needs
 * {@code -Dcrystalgraphics.trace.channels=crystalgui.frame,gpu}, {@code -Dcrystalgraphics.trace.frames=20000},
 * {@code -Dcrystalgraphics.harness.fps=0} and {@code -Dcrystalgraphics.harness.vulkanValidation=false}, whose checks cost more
 * than the drawing.</p>
 */
public class CgUiSvgCostScene extends UiDocumentScene {

    private static final String STYLES = """
            .page { width: 100%; height: 100%; background-color: #1b1f2a; flex-direction: row; flex-wrap: wrap;
                    align-items: flex-start; align-content: flex-start; padding: 10px; gap: 4px; }
            .icon { width: 32px; height: 32px; }
            .big { width: 600px; height: 600px; }
            .picture { width: 32px; height: 32px; background: url("data:image/svg+xml,ICON"); }
            .whole { animation: turn 2s linear infinite; }
            .kept { will-change: transform; }
            .over { position: absolute; left: 10px; top: 10px; }
            .turn { transform-box: fill-box; transform-origin: center; animation: turn 2s linear infinite; }
            @keyframes turn { to { rotate: 360deg; } }
            """;
    /** Seconds a case settles and is measured for, and the most frames it needs. */
    private static final double SETTLES = 0.6, MEASURES = 1.6;
    private static final int ENOUGH = 300;

    private record Case(String name, Supplier<UIElement> page) {
    }

    private static final String GLOW = "<filter id='f' x='-.3' y='-.3' width='1.6' height='1.6'>"
            + "<feGaussianBlur in='SourceAlpha' stdDeviation='3' result='b'/><feFlood flood-color='#6ec6ff'/>"
            + "<feComposite in2='b' operator='in' result='g'/><feMerge><feMergeNode in='g'/><feMergeNode in='SourceGraphic'/></feMerge></filter>";
    private static final String PAPER = "<filter id='f'><feTurbulence type='fractalNoise' baseFrequency='.06' numOctaves='4' result='n'/>"
            + "<feDiffuseLighting in='n' surfaceScale='2' lighting-color='white'><feDistantLight azimuth='45' elevation='60'/></feDiffuseLighting></filter>";
    private static final String FADE = "<mask id='m'><circle fill='white' cx='50' cy='50' r='40'/></mask>";
    private static final String TURNING = "<path class='turn' fill='#ffd257' d='M46 46 H54 V54 H46 Z'/>";

    /** {@code -Dcrystalgui.harness.svgcost.only=1,5}: those cases, after the empty page's; and the trace of a frame of each. */
    private static final String ONLY = System.getProperty("crystalgui.harness.svgcost.only");

    private final List<Case> cases = chosen(
            new Case("nothing", CgUiSvgCostScene::page),
            new Case("100 icons as backgrounds, still", () -> pictures(100)),
            new Case("100 icons as svg elements, still", () -> many(100, "")),
            new Case("100 icons as svg elements, a star turning in each", () -> many(100, "turn")),
            new Case("20 shapes, one turning", () -> one("<g>" + shapes(20) + TURNING + "</g>")),
            new Case("the same in a clip path", () -> one(FADE.replace("mask", "clipPath") + "<g clip-path='url(#m)'>" + shapes(20) + TURNING + "</g>")),
            new Case("the same in a mask", () -> one(FADE + "<g mask='url(#m)'>" + shapes(20) + TURNING + "</g>")),
            new Case("the same in a glow", () -> one(GLOW + "<g filter='url(#f)'>" + shapes(20) + TURNING + "</g>")),
            new Case("the same in lit noise", () -> one(PAPER + "<g filter='url(#f)'>" + shapes(20) + TURNING + "</g>")),
            new Case("200 shapes, still", () -> one(shapes(200))),
            new Case("200 shapes, one more turning", () -> one(shapes(200) + TURNING)),
            new Case("200 shapes, all turning", () -> one("<g class='turn'>" + shapes(200) + "</g>")),
            new Case("1,000 shapes, still", () -> one(shapes(1000))),
            new Case("1,000 shapes, one more turning", () -> one(shapes(1000) + TURNING)),
            new Case("1,000 shapes, one more turning in a drawing on top", () -> one(shapes(1000)).append(svg("big over", TURNING))),
            new Case("1,000 shapes, all turning", () -> one("<g class='turn'>" + shapes(1000) + "</g>")),
            new Case("1,000 shapes as one path, all turning", () -> one("<g class='turn'><path fill='#3f7a5a' stroke='#1d3557' stroke-width='.2' d='"
                    + shapes(1000).replaceAll("<path[^>]*? d='|'/>", " ") + "'/></g>")),
            new Case("200 shapes, the svg element turning", () -> page().append(svg("big whole", shapes(200)))),
            new Case("200 shapes, the svg element turning, will-change", () -> page().append(svg("big whole kept", shapes(200)))));

    private static List<Case> chosen(Case... all) {
        if (ONLY == null) return List.of(all);
        List<Case> some = new ArrayList<>(List.of(all[0]));
        for (String each : ONLY.split(",")) some.add(all[Integer.parseInt(each.trim())]);
        return some;
    }

    private UIElement root;
    private int next = -1;
    private long started, measuring;
    private final long[] made = new long[cases.size()], from = new long[cases.size()], to = new long[cases.size()];
    private final double[] built = new double[cases.size()];

    @Override
    protected CgUiViewport.Threading threading() {
        return CgUiViewport.Threading.INLINE;
    }

    @Override
    protected void style(StyleEngine styles) {
        styles.addStylesheet(StyleSheet.parse(STYLES.replace("ICON", "<svg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 100 100'>".concat(icon("")).concat("</svg>").replace("#", "%23")), "the svg cost scene"));
    }

    @Override
    protected UIElement build(HarnessContext ctx) {
        root = new UIElement();
        return root;
    }

    @Override
    protected void tick(HarnessContext ctx, FrameInfo info) {
        if (next == cases.size()) return;
        long now = System.nanoTime(), at = CgTrace.currentFrameIndex();
        if (next >= 0) {
            if (measuring == 0L) {
                if (now - started < SETTLES * 1e9) return;
                measuring = now;
                from[next] = at;
                return;
            }
            if (now - measuring < MEASURES * 1e9 && at - from[next] < ENOUGH) return;
            to[next] = at;
        }
        if (++next == cases.size()) {
            report();
            finish();
            return;
        }
        int show = next;
        inDocument(() -> {
            long start = System.nanoTime();
            root.removeAll();
            root.append(cases.get(show).page().get());
            built[show] = (System.nanoTime() - start) / 1e6;
        });
        made[next] = at;
        started = System.nanoTime();
        measuring = 0L;
    }

    private void report() {
        CgTraceSnapshot all = CgTrace.snapshot();
        double[] zero = new double[2];
        for (int i = 1; ONLY != null && i < to.length; i++) {
            System.out.println("[svg-frame] " + CgTraceReport.of(all).frame(to[i] - 3).replace("\n", "\n[svg-frame] "));
        }
        System.out.println("[svg-cost] case | cpu ms | gpu ms | making it, ms | its slowest first frame, ms");
        for (int i = 0; i < from.length; i++) {
            List<Double> cpu = new ArrayList<>(), gpu = new ArrayList<>();
            double first = 0;
            for (CgFrameRecord f : all.frames()) {
                if (f.index() >= made[i] && f.index() < made[i] + 4 && f.hasCpu()) first = Math.max(first, f.cpuMillis());
                if (f.index() < from[i] || f.index() >= to[i] - 3) continue;
                if (f.hasCpu()) cpu.add(f.cpuMillis());
                for (CgTraceSnapshot.CounterView c : all.countersIn(f)) if (c.name().equals("gpu:ui")) gpu.add(c.value() / 1e6);
            }
            double c = median(cpu), g = median(gpu);
            if (i == 0) zero = new double[] {c, g};
            System.out.printf(Locale.ROOT, "[svg-cost] %s | %.2f | %.2f | %.1f | %.1f   (%d frames, raw %.2f / %.2f)%n", cases.get(i).name(),
                    c - zero[0], g - zero[1], built[i], first, cpu.size(), c, g);
        }
    }

    private static double median(List<Double> of) {
        double[] sorted = of.stream().mapToDouble(Double::doubleValue).sorted().toArray();
        return sorted.length == 0 ? Double.NaN : sorted[sorted.length / 2];
    }

    private static UIElement page() {
        return new UIElement().addClass("page");
    }

    private static UIElement one(String inside) {
        return page().append(svg("big", inside));
    }

    private static SvgElement svg(String classes, String inside) {
        SvgElement svg = SvgElement.parse("<svg viewBox='0 0 100 100'>" + inside + "</svg>");
        for (String each : classes.split(" ")) svg.addClass(each);
        return svg;
    }

    private static UIElement many(int count, String moving) {
        UIElement page = page();
        for (int i = 0; i < count; i++) {
            page.append(svg("icon", icon(moving)));
        }
        return page;
    }

    private static UIElement pictures(int count) {
        UIElement page = page();
        for (int i = 0; i < count; i++) page.append(new UIElement().addClass("picture"));
        return page;
    }

    private static String icon(String moving) {
        return "<circle fill='#24405e' cx='50' cy='50' r='46'/><path class='" + moving
                + "' fill='#ffd257' d='M50 14 L60 40 L88 42 L66 58 L74 86 L50 70 L26 86 L34 58 L12 42 L40 40 Z'/>";
    }

    /** {@code count} small curved shapes on a grid. */
    private static String shapes(int count) {
        int side = (int) Math.ceil(Math.sqrt(count));
        float step = 100f / side, size = step * 0.8f;
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < count; i++) {
            float x = i % side * step, y = i / side * step;
            out.append(String.format(Locale.ROOT, "<path fill='#3f7a5a' stroke='#1d3557' stroke-width='%.2f' d='M%.2f %.2f q%.2f %.2f %.2f 0 l0 %.2f q%.2f %.2f %.2f 0 Z'/>",
                    step * 0.08f, x, y + size * 0.3f, size / 2, -size * 0.4f, size, size * 0.4f, -size / 2, size * 0.4f, -size));
        }
        return out.toString();
    }
}
