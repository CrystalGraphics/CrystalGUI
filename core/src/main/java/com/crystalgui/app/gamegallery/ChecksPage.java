package com.crystalgui.app.gamegallery;

import java.util.Locale;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

/** Every check, grouped by page: pass, fail with its measured value, skipped with why, or not run yet. */
final class ChecksPage extends UIElement {

    private final UIElement list = new UIElement();
    private int shown = -1;

    ChecksPage() {
        addClass("gg-section");
        list.addClass("gg-section");
        append(new UIText("Every claim the Gallery makes, measured. Run checks runs them all."), list);
        onConnected(() -> {
            if (document() != null) document().animation().every(this, d -> {
                if (shown != GalleryChecks.revision()) rebuild();
                return true;
            });
        });
    }

    private void rebuild() {
        shown = GalleryChecks.revision();
        list.removeAll();
        for (GalleryPage page : GalleryPage.values()) {
            if (!page.built()) continue;
            for (GalleryChecks.Check check : GalleryChecks.of(page.id())) list.append(row(check));
        }
    }

    private static UIElement row(GalleryChecks.Check check) {
        GalleryChecks.Result r = GalleryChecks.result(check.id());
        String status = r == null ? "not-run" : r.status().name().toLowerCase(Locale.ROOT).replace('_', '-');
        UIText mark = new UIText(r == null ? "not run" : r.status().name().toLowerCase(Locale.ROOT));
        mark.addClass("gg-status");
        mark.addClass("gg-" + status);
        UIText id = new UIText(check.id());
        id.addClass("gg-check-id");
        UIText value = new UIText(r == null ? check.claim() : r.value());
        value.addClass("gg-check-value");
        UIElement row = new UIElement();
        row.addClass("gg-check");
        row.append(mark, id, value);
        return row;
    }
}
