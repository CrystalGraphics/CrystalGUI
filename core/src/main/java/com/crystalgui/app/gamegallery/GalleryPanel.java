package com.crystalgui.app.gamegallery;

import java.util.EnumMap;
import java.util.Map;

import javax.annotation.Nullable;

import com.crystalgraphics.mc.item.CgItemStack;
import com.crystalgraphics.mc.render.item.CgItemIcons;
import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.game.PictureView;
import com.crystalgui.widget.layout.PageStack;
import com.crystalgui.widget.scroll.ScrollerView;
import com.crystalgui.widget.text.UIText;

/**
 * The Gallery's window content: a sidebar of pages that stays put (greyed until their step lands, each with its checks'
 * state), and the page shown, which scrolls on its own. Styled by {@code ua/gamegallery.css}.
 *
 * <pre>{@code
 * GameGallery.openOn(desktop).withPanel(panel -> {
 *     panel.show(GalleryPage.ITEMS);
 *     panel.runChecks();           // every check, one after another, a frame at a time
 * });
 * }</pre>
 *
 * <p>The panel lives in the Gallery's own document: touch it on that document's thread, as {@code withPanel} does.</p>
 */
public final class GalleryPanel extends UIElement {

    public static final Name NAME = Name.of("gamegallery");

    private final PageStack<GalleryPage> pages = new PageStack<>();
    private final ScrollerView scroll = new ScrollerView();
    private final Map<GalleryPage, UIElement> items = new EnumMap<>(GalleryPage.class);
    private final UIText running = GalleryKit.text("", "gg-running");
    private final Button runButton = new Button("Run all checks");
    @Nullable
    private GalleryChecks.Runner run;

    public GalleryPanel() {
        super(NAME);
        GalleryPages.register();

        UIElement side = GalleryKit.element("gg-sidebar");
        side.append(brand());
        UIElement nav = GalleryKit.element("gg-nav");
        for (GalleryPage.Group group : GalleryPage.Group.values()) {
            nav.append(GalleryKit.text(group.title(), "gg-nav-group"));
            for (GalleryPage page : GalleryPage.values()) if (page.group() == group) nav.append(navItem(page));
        }
        side.append(nav, GalleryKit.element("gg-spacer"), foot());

        pages.addClass("gg-pages");
        pages.setPageFactory(GalleryPages::build);
        scroll.addClass("gg-scroll");
        scroll.append(pages);
        append(side, scroll);
        show(GalleryPage.ITEMS);

        onConnected(() -> {
            if (document() != null) document().animation().every(this, this::step);
        });
    }

    // A tile drawn by Minecraft, and the Gallery's name
    private static UIElement brand() {
        PictureView mark = new PictureView(CgItemIcons.of(CgItemStack.of("minecraft:emerald", 1)));
        mark.addClass("gg-brand-icon");
        UIElement logo = GalleryKit.element("gg-brand-logo");
        logo.append(mark);
        UIElement words = GalleryKit.element("gg-brand-words");
        words.append(GalleryKit.text("Game Gallery", "gg-brand-title"), GalleryKit.text("Minecraft, drawn in CrystalGUI", "gg-brand-sub"));
        return GalleryKit.row("gg-brand", logo, words);
    }

    // Its icon drawn by Minecraft, its title, and its checks' dot or "Soon"; a press shows it, as the launcher's rows
    private UIElement navItem(GalleryPage page) {
        UIElement item = GalleryKit.element("gg-nav-item");
        PictureView icon = new PictureView(CgItemIcons.of(CgItemStack.of(page.icon(), 1)));
        icon.addClass("gg-nav-icon");
        item.append(icon, GalleryKit.text(page.title(), "gg-nav-title"));
        if (page.built()) {
            item.append(new GalleryKit.CheckSummary(page, false));
            item.onMouseDown.attachListener((el, event) -> {
                if (event.getButtonId() != CgMouseCodes.LEFT_BUTTON) return;
                event.stopPropagation();
                show(page);
            }, false, true);
        } else {
            item.addClass("gg-soon");
            item.append(GalleryKit.chip("Soon", "gg-chip-soon"));
        }
        items.put(page, item);
        return item;
    }

    // Run all checks, and which one is running
    private UIElement foot() {
        runButton.addClass("gg-run");
        runButton.onPressed.connect(this::runChecks);
        UIElement foot = GalleryKit.element("gg-sidebar-foot");
        foot.append(runButton, running);
        return foot;
    }

    /** Shows {@code page}, scrolled to its top; a page not built shows nothing. */
    public void show(GalleryPage page) {
        if (!page.built()) return;
        if (pages.current() != page) scroll.setScroll(0f, 0f);
        pages.show(page);
        for (Map.Entry<GalleryPage, UIElement> e : items.entrySet()) e.getValue().toggleClass("gg-current", e.getKey() == page);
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

    /** Runs every check, one after another, a frame at a time; each page's header shows its own as they land. */
    public void runChecks() {
        run = new GalleryChecks.Runner(GalleryChecks.all());
    }

    /**
     * Steps {@code run} a frame, its current check's page shown and that page's first stage scrolled into view: a
     * picture is drawn only while on screen, and at a high zoom the stages sit below the fold. Frame thread.
     */
    public void stepRun(GalleryChecks.Runner run) {
        GalleryChecks.Check check = run.current();
        if (check != null) {
            for (GalleryPage page : GalleryPage.values()) if (page.id().equals(check.page()) && shown() != page) show(page);
            if (revealed != check && reveal()) revealed = check;
        }
        run.frame();
    }

    // The check whose page's first stage was last scrolled into view
    @Nullable
    private GalleryChecks.Check revealed;

    // Scrolls the shown page's first stage into view; false until it has a box
    private boolean reveal() {
        GalleryPage page = shown();
        UIElement built = page == null ? null : pages.built(page);
        UIElement stage = built == null ? null : built.querySelector(".gg-stage");
        if (stage == null) return true;
        if (stage.box() == null) return false;
        // The page's own scroller only: the panel around it never scrolls
        stage.box().scrollIntoView(Box.Reach.NEAREST);
        return true;
    }

    // Each frame: the run steps its check
    private boolean step(float deltaSeconds) {
        GalleryChecks.Runner r = run;
        runButton.setEnabled(r == null);
        if (r == null) {
            running.setText("");
            return true;
        }
        stepRun(r);
        GalleryChecks.Check current = r.current();
        running.setText(current == null ? "" : "Checking " + current.id());
        if (r.done()) run = null;
        return true;
    }
}
