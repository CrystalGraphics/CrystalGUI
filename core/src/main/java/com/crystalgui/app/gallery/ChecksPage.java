package com.crystalgui.app.gallery;

import java.util.List;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

/** A gallery's every check, grouped by page: pass, fail with its measured value, skipped with why, or not run yet. */
public final class ChecksPage extends UIElement {

    private final Gallery gallery;

    private final UIText passed = GalleryKit.text("0", "gg-stat-value"), failed = GalleryKit.text("0", "gg-stat-value"),
            skipped = GalleryKit.text("0", "gg-stat-value"), notRun = GalleryKit.text("0", "gg-stat-value");
    private final UIElement groups = GalleryKit.element("gg-stack");
    private int shown = -1;

    /** {@code gallery}'s checks, under its checks page's header. */
    public ChecksPage(Gallery gallery) {
        this.gallery = gallery;
        addClass("gg-page");
        passed.addClass("gg-pass");
        failed.addClass("gg-fail");
        skipped.addClass("gg-skipped");
        notRun.addClass("gg-not-run");
        append(GalleryKit.header(gallery.checks()),
                GalleryKit.row("gg-stats", stat(passed, "Passed"), stat(failed, "Failed"), stat(skipped, "Skipped"),
                        stat(notRun, "Not run")),
                groups);
        onConnected(() -> {
            if (document() != null) document().animation().every(this, d -> {
                if (shown != GalleryChecks.revision()) rebuild();
                return true;
            });
        });
    }

    private static UIElement stat(UIText value, String label) {
        return GalleryKit.row("gg-stat", value, GalleryKit.text(label, "gg-stat-label"));
    }

    private void rebuild() {
        shown = GalleryChecks.revision();
        groups.removeAll();
        int pass = 0, fail = 0, skip = 0, none = 0;
        for (GalleryRoute page : gallery.pages()) {
            List<GalleryChecks.Check> checks = page.built() ? GalleryChecks.of(page.id()) : List.of();
            if (checks.isEmpty()) continue;
            UIElement card = GalleryKit.card(page.title(), checks.size() + (checks.size() == 1 ? " check" : " checks"));
            UIElement rows = GalleryKit.element("gg-checks");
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
        UIElement pill = GalleryKit.chip(label, "gg-pill", "gg-" + status);
        UIElement words = GalleryKit.element("gg-check-words");
        words.append(GalleryKit.text(check.id(), "gg-check-id"), GalleryKit.text(check.claim(), "gg-check-claim"));
        if (r != null) words.append(GalleryKit.text(r.value(), "gg-check-value"));
        return GalleryKit.row("gg-check", pill, words);
    }
}
