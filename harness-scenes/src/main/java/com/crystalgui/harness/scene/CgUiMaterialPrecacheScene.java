package com.crystalgui.harness.scene;

import java.util.ArrayList;
import java.util.List;

import com.crystalgraphics.api.material.CgMaterial;
import com.crystalgraphics.api.material.CgMaterialDefinition;
import com.crystalgraphics.asset.load.CgAssetRef;
import com.crystalgraphics.asset.load.CgVfxAssets;
import com.crystalgraphics.harness.FrameInfo;
import com.crystalgraphics.harness.config.HarnessContext;
import com.crystalgraphics.harness.ui.UiDocumentScene;
import com.crystalgraphics.material.CgMaterialProxy;
import com.crystalgraphics.asset.kind.CgLookKinds;
import com.crystalgraphics.render.draw.CgInstanceKind;
import com.crystalgraphics.render.draw.CgPipeline;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.style.CssDefaults;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

/**
 * The gate for UI materials' precache: once a UI material asset is loaded, every combination of its switched and one-of
 * keywords is built, and drawing it misses no pipeline. Prints {@code [ui-material-precache] PASS} or a line a failure,
 * and ends itself.
 */
public class CgUiMaterialPrecacheScene extends UiDocumentScene {

    private static final int SETTLE = 90, DRAWN = 40;

    private CgAssetRef<CgMaterialDefinition> card, ink;
    private final List<CgMaterial> boxes = new ArrayList<>();
    private UIElement panel;
    private UIText large, small;
    private volatile int shownAt = -1;
    private long misses;
    private int failed;

    @Override
    protected void style(StyleEngine styles) {
        styles.addStylesheet(StyleSheet.parse("""
                * { box-sizing: border-box; }
                .root { display: flex; flex-direction: column; color: #FFFFFF; padding: 20px; gap: 10px; align-items: flex-start; }
                .panel { width: 120px; height: 40px; }
                .shown.panel { background-image: material(cgui_harness:precache_card); }
                .shown.large { fill-image: material(cgui_harness:precache_ink); }
                .shown.small { fill-image: material(cgui_harness:precache_ink); }
                .large { font-size: 48px; }
                .small { font-size: 8px; }
                """));
    }

    @Override
    protected UIElement build(HarnessContext ctx) {
        card = CgVfxAssets.ref(CgLookKinds.MATERIAL, "cgui_harness:precache_card");
        ink = CgVfxAssets.ref(CgLookKinds.MATERIAL, "cgui_harness:precache_ink");
        CgVfxAssets.instance().prefetch(List.of(card, ink));
        panel = new UIElement().addClass("panel");
        large = new UIText("Loaded");
        large.addClass("large");
        small = new UIText("and built");
        small.addClass("small");
        UIElement root = new UIElement().addClass("root").append(panel).append(large).append(small);
        root.set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        return root;
    }

    @Override
    protected void tick(HarnessContext ctx, FrameInfo frame) {
        int at = (int) frame.getFrameNumber();
        String failure = card.failure() != null ? card.failure() : ink.failure();
        if (failure != null) {
            System.out.println("[ui-material-precache] FAIL " + failure);
            finish();
        } else if (shownAt < 0 && at >= SETTLE && card.loaded() != null && ink.loaded() != null) {
            built(card.loaded(), new String[][]{{null, "STRIPES"}, {null, "SHAPE_SOFT", "SHAPE_HARD"}},
                    CgInstanceKind.ELEMENT, boxes);
            built(ink.loaded(), new String[][]{{null, "WAVES"}, {null, "MSDF_MODE"}, {null, "WORLD_LABEL"}},
                    CgInstanceKind.QUAD, null);
            misses = CgPipeline.misses();
            shownAt = at;
            document().execute(() -> {
                panel.addClass("shown");
                large.addClass("shown");
                small.addClass("shown");
            });
        } else if (shownAt >= 0 && at == shownAt + DRAWN) {
            long drawn = CgPipeline.misses() - misses;
            if (drawn != 0) {
                failed++;
                System.out.println("[ui-material-precache] FAIL " + drawn + " pipelines missed at their draws");
            }
            System.out.println("[ui-material-precache] " + (failed == 0 ? "PASS" : failed + " failed"));
            finish();
        }
    }

    /** Checks each combination of {@code dimensions} is built, collecting the materials into {@code into}. */
    private void built(CgMaterialDefinition definition, String[][] dimensions, CgInstanceKind kind,
                       List<CgMaterial> into) {
        List<CgMaterial> variants = new ArrayList<>(List.of(CgMaterial.of(definition)));
        for (String[] dimension : dimensions) {
            List<CgMaterial> next = new ArrayList<>();
            for (CgMaterial m : variants) {
                for (String keyword : dimension) next.add(keyword == null ? m : m.keyword(keyword, true));
            }
            variants = next;
        }
        int unbuilt = 0;
        for (CgMaterial m : variants) if (!CgMaterialProxy.of(m).pipeline(kind).isBuilt()) unbuilt++;
        if (unbuilt > 0) {
            failed++;
            System.out.println("[ui-material-precache] FAIL " + definition.id() + ": " + unbuilt + " of "
                    + variants.size() + " not built when loaded");
        }
        if (into != null) into.addAll(variants);
    }

    @Override
    protected void paintOver(CgUiPaintContext paint) {
        if (shownAt < 0) return;
        for (int i = 0; i < boxes.size(); i++) {
            paint.canvas().box(20 + i * 70, 260, 60, 40).material(boxes.get(i)).draw();
        }
    }
}
