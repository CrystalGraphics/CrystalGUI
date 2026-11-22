package com.crystalgui.app.gamegallery;

import java.util.EnumMap;
import java.util.Map;

import javax.annotation.Nullable;

import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.layout.PageStack;
import com.crystalgui.widget.text.UIText;

/**
 * The Gallery's window content: a header with Run checks, the pages at the left (greyed until their step lands), the
 * page shown. Styled by {@code ua/gamegallery.css}.
 *
 * <pre>{@code
 * GalleryPanel panel = GameGallery.openOn(desktop).panel();
 * panel.show(GalleryPage.CUSTOM);
 * panel.runChecks();           // every check, one after another, a frame at a time
 * }</pre>
 */
public final class GalleryPanel extends UIElement {

    public static final Name NAME = Name.of("gamegallery");

    private final PageStack<GalleryPage> pages = new PageStack<>();
    private final Map<GalleryPage, Button> buttons = new EnumMap<>(GalleryPage.class);
    private final UIText running = new UIText("");
    @Nullable
    private GalleryChecks.Runner run;

    public GalleryPanel() {
        super(NAME);
        GalleryPages.register();
        UIElement header = new UIElement();
        header.addClass("gg-header");
        UIText title = new UIText("Game Gallery");
        title.addClass("gg-title");
        Button runButton = new Button("Run checks");
        runButton.onPressed.connect(this::runChecks);
        running.addClass("gg-caption");
        header.append(title, running, runButton);

        UIElement side = new UIElement();
        side.addClass("gg-pages");
        for (GalleryPage page : GalleryPage.values()) {
            Button b = new Button(page.built() ? page.title() : page.title() + " (" + page.step() + ")");
            b.addClass("gg-page");
            b.setEnabled(page.built());
            b.onPressed.connect(() -> show(page));
            buttons.put(page, b);
            side.append(b);
        }

        pages.addClass("gg-content");
        pages.setPageFactory(GalleryPages::build);
        UIElement body = new UIElement();
        body.addClass("gg-body");
        body.append(side, pages);
        append(header, body);
        show(GalleryPage.CUSTOM);

        onConnected(() -> {
            if (document() != null) document().animation().every(this, this::step);
        });
    }

    /** Shows {@code page}; a page not built shows nothing. */
    public void show(GalleryPage page) {
        if (!page.built()) return;
        pages.show(page);
        for (Map.Entry<GalleryPage, Button> e : buttons.entrySet()) e.getValue().toggleClass("gg-current", e.getKey() == page);
    }

    @Nullable
    public GalleryPage shown() {
        return pages.current();
    }

    /** The page built for {@code page}, building it now if it was never shown; null for a page not built. */
    @Nullable
    public UIElement page(GalleryPage page) {
        if (!page.built()) return null;
        GalleryPage was = pages.current();
        UIElement built = pages.built(page);
        if (built != null) return built;
        pages.show(page);
        built = pages.built(page);
        if (was != null) pages.show(was);
        return built;
    }

    /** Runs every check, one after another, a frame at a time; the Checks page shows them as they land. */
    public void runChecks() {
        run = new GalleryChecks.Runner(GalleryChecks.all());
    }

    // Each frame: the run steps its check
    private boolean step(float deltaSeconds) {
        GalleryChecks.Runner r = run;
        if (r == null) return true;
        GalleryChecks.Check before = r.current();
        // A check's page shows while it runs: a picture is drawn only while shown
        if (before != null) {
            for (GalleryPage page : GalleryPage.values()) if (page.id().equals(before.page()) && shown() != page) show(page);
        }
        r.frame();
        GalleryChecks.Check current = r.current();
        running.setText(current == null ? "" : "running " + current.id());
        if (r.done()) run = null;
        return true;
    }
}
