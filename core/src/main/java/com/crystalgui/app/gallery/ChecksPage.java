package com.crystalgui.app.gallery;

import java.util.List;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

/** A gallery's every check, grouped by page: pass, fail with its measured value, skipped with why, or not run yet. */
public final class ChecksPage extends UIElement {

    private final Gallery gallery;

    private final UIText passed = GalleryKit.text("0", "gallery-stat-value"), failed = GalleryKit.text("0", "gallery-stat-value"),
            skipped = GalleryKit.text("0", "gallery-stat-value"), notRun = GalleryKit.text("0", "gallery-stat-value");
    private final UIElement groups = GalleryKit.element("gallery-stack");
    private int shown = -1;

    /** {@code gallery}'s checks, under its checks page's header. */
    public ChecksPage(Gallery gallery) {
        this.gallery = gallery;
        addClass("gallery-page");
        passed.addClass("gallery-pass");
        failed.addClass("gallery-fail");
        skipped.addClass("gallery-skipped");
        notRun.addClass("gallery-not-run");
        append(GalleryKit.header(gallery.checks()),
                GalleryKit.row("gallery-stats", stat(passed, "Passed"), stat(failed, "Failed"), stat(skipped, "Skipped"),
                        stat(notRun, "Not run")),
                groups);
        onConnected(() -> {
            if (document() != null) document().scheduler().every(this, d -> {
                if (shown != GalleryChecks.revision()) rebuild();
            });
        });
    }

    private static UIElement stat(UIText value, String label) {
        return GalleryKit.row("gallery-stat", value, GalleryKit.text(label, "gallery-stat-label"));
    }

    private void rebuild() {
        shown = GalleryChecks.revision();
        groups.removeAll();
        int pass = 0, fail = 0, skip = 0, none = 0;
        for (GalleryRoute page : gallery.pages()) {
            List<GalleryChecks.Check> checks = page.built() ? GalleryChecks.of(page.id()) : List.of();
            if (checks.isEmpty()) continue;
            UIElement card = GalleryKit.card(page.title(), checks.size() + (checks.size() == 1 ? " check" : " checks"));
            UIElement rows = GalleryKit.element("gallery-checks");
            for (GalleryChecks.Check check : checks) {
                GalleryChecks.Result r = GalleryChecks.result(check.id());
                if (r == null) none++;
                else switch (r.status()) {
                    case PASS -> pass++;
                    case FAIL -> fail++;
                    case SKIPPED -> skip++;
                }
                rows.append(row(check, r));
            }
            card.append(rows);
            groups.append(card);
        }
        passed.setText(String.valueOf(pass));
        failed.setText(String.valueOf(fail));
        skipped.setText(String.valueOf(skip));
        notRun.setText(String.valueOf(none));
    }

    private static UIElement row(GalleryChecks.Check check, GalleryChecks.Result r) {
        String status = r == null ? "not-run" : switch (r.status()) {
            case PASS -> "pass";
            case FAIL -> "fail";
            case SKIPPED -> "skipped";
        };
        String label = r == null ? "Not run" : switch (r.status()) {
            case PASS -> "Pass";
            case FAIL -> "Fail";
            case SKIPPED -> "Skipped";
        };
        UIElement pill = GalleryKit.chip(label, "gallery-pill", "gallery-" + status);
        UIElement words = GalleryKit.element("gallery-check-words");
        words.append(GalleryKit.text(check.id(), "gallery-check-id"), GalleryKit.text(check.claim(), "gallery-check-claim"));
        if (r != null) words.append(GalleryKit.text(r.value(), "gallery-check-value"));
        return GalleryKit.row("gallery-check", pill, words);
    }
}
