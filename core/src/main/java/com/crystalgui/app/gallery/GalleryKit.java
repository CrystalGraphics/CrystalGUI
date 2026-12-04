package com.crystalgui.app.gallery;

import javax.annotation.Nullable;

import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

/**
 * The pieces every gallery page is built from, so the pages of every gallery app read as one product: a header naming
 * what the page shows and the API it uses, cards, tiles on a stage, chips. Styled by {@code ua/gallery.css}.
 *
 * <pre>{@code
 * append(GalleryKit.header(GalleryPage.ITEMS));
 * UIElement card = GalleryKit.card("Animated", "Drawn again only while they move");
 * card.append(GalleryKit.row("gg-tiles", GalleryKit.tile(view, "Glint")));
 * append(card);
 * }</pre>
 */
public final class GalleryKit {

    private GalleryKit() {
    }

    /** The page's header: its title, what it shows, the API it uses, and how its checks stand. */
    public static UIElement header(GalleryRoute page) {
        UIElement heading = element("gg-heading");
        heading.append(text(page.title(), "gg-heading-title"), new CheckSummary(page, true));
        UIElement apis = element("gg-chips");
        for (String api : page.apis()) apis.append(chip(api, "gg-chip-code"));
        UIElement header = element("gg-header");
        header.append(heading, text(page.lead(), "gg-heading-lead"), apis);
        return header;
    }

    /** A card with a title and an optional line under it; the caller appends its content. */
    public static UIElement card(String title, @Nullable String subtitle) {
        UIElement card = element("gg-card");
        UIElement head = element("gg-card-head");
        head.append(text(title, "gg-card-title"));
        if (subtitle != null) head.append(text(subtitle, "gg-card-sub"));
        card.append(head);
        return card;
    }

    /** {@code content} on a stage, captioned under it. */
    public static UIElement tile(UIElement content, String caption) {
        return tile(content, caption, false);
    }

    /** {@code content} on a stage, captioned, with a second line naming what it is. */
    public static UIElement tile(UIElement content, String caption, String detail) {
        UIElement tile = tile(content, caption, false);
        tile.append(text(detail, "gg-tile-detail"));
        return tile;
    }

    /** As {@link #tile(UIElement, String, String)}, {@code content} filling its stage edge to edge: a picture that
     * frames itself (an entity, a block), clipped by the stage and nothing inside it. */
    public static UIElement fullTile(UIElement content, String caption, String detail) {
        UIElement tile = tile(content, caption, true);
        tile.append(text(detail, "gg-tile-detail"));
        return tile;
    }

    private static UIElement tile(UIElement content, String caption, boolean full) {
        UIElement stage = element("gg-stage");
        if (full) stage.addClass("gg-stage-full");
        stage.append(content);
        UIElement tile = element("gg-tile");
        tile.append(stage, text(caption, "gg-tile-caption"));
        return tile;
    }

    public static UIElement chip(String label, String... classes) {
        UIText chip = text(label, "gg-chip");
        for (String c : classes) chip.addClass(c);
        return chip;
    }

    public static UIElement row(String cls, UIElement... children) {
        UIElement row = element(cls);
        row.append(children);
        return row;
    }

    public static UIElement element(String cls) {
        UIElement e = new UIElement();
        e.addClass(cls);
        return e;
    }

    public static UIText text(String value, String cls) {
        UIText t = new UIText(value);
        t.addClass(cls);
        return t;
    }

    /** How a page's checks stand, kept current as results land: a dot, and with {@code words} "5 of 6 checks pass". */
    public static final class CheckSummary extends UIElement {

        private final GalleryRoute page;
        private final UIText label = new UIText("");
        private int shown = -1;

        public CheckSummary(GalleryRoute page, boolean words) {
            this.page = page;
            addClass("gg-summary");
            append(element("gg-summary-dot"));
            if (words) append(label);
            else addClass("gg-summary-compact");
            onConnected(() -> {
                UIDocument d = document();
                if (d != null) d.animation().every(this, dt -> {
                    if (shown != GalleryChecks.revision()) refresh();
                    return true;
                });
            });
            refresh();
        }

        private void refresh() {
            shown = GalleryChecks.revision();
            int total = 0, passed = 0, failed = 0, skipped = 0;
            for (GalleryChecks.Check check : GalleryChecks.of(page.id())) {
                total++;
                GalleryChecks.Result r = GalleryChecks.result(check.id());
                if (r == null) continue;
                switch (r.status()) {
                    case PASS -> passed++;
                    case FAIL -> failed++;
                    case SKIPPED -> skipped++;
                }
            }
            String state = failed > 0 ? "gg-fail" : passed + skipped == total && total > 0 ? "gg-pass" : "gg-not-run";
            for (String c : new String[] {"gg-fail", "gg-pass", "gg-not-run"}) toggleClass(c, c.equals(state));
            setDisplayed(total > 0);
            if (failed > 0) label.setText(failed + " of " + total + " checks failing");
            else if (passed + skipped == 0) label.setText(total + (total == 1 ? " check" : " checks") + ", not run");
            else label.setText(passed + " of " + total + " checks pass" + (skipped > 0 ? ", " + skipped + " skipped" : ""));
        }
    }
}
