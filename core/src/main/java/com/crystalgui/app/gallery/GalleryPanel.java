package com.crystalgui.app.gallery;

import com.crystalgui.style.CssDefaults;
import com.crystalgui.ui.dom.Attribute;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.annotation.Nullable;

import com.crystalgraphics.mc.item.CgItemStack;
import com.crystalgraphics.mc.render.item.CgItemIcons;
import com.crystalgui.application.nav.Navigator;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.game.PictureView;
import com.crystalgui.widget.layout.Tab;
import com.crystalgui.widget.layout.TabView;
import com.crystalgui.widget.scroll.ScrollerView;
import com.crystalgui.widget.text.UIText;

/**
 * A gallery app's window content, the shell every gallery shares: a {@link TabView} rail down the left, the gallery's
 * brand above and its check runner below, the pages grouped by section between them (greyed until built, each with its
 * checks' state), and the page shown, each in a scroller of its own that keeps its place while another shows. Styled by
 * {@code apps/gallery.css}.
 *
 * <pre>{@code
 * GalleryPanel panel = new GalleryPanel(GameGallery.GALLERY);   // an app's content, one per running app
 * GameGallery.KIND.open().at(GalleryPage.ITEMS).show().then(view ->
 *         GameGallery.panel(view).runChecks());                   // its checks, one after another, a frame at a time
 * }</pre>
 *
 * <p>The panel lives in the app's own document: touch it on that document's thread, where the opened view's reply and
 * its {@code execute} run.</p>
 */
public final class GalleryPanel extends UIElement {

    public static final Name NAME = Name.of("gallery");

    private final Gallery gallery;

    private final TabView tabs = new TabView();
    private final Map<GalleryRoute, Tab> pages = new LinkedHashMap<>();
    private final UIText running = GalleryKit.text("", "gallery-running");
    private final Button runButton = new Button("Run all checks");
    @Nullable
    private GalleryChecks.Runner run;

    public GalleryPanel(Gallery gallery) {
        super(NAME);
        set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
        this.gallery = gallery;
        gallery.registerOnce();

        tabs.addClass("gallery-rail");
        tabs.setTabSide(TabView.TabSide.LEFT);
        tabs.header().append(brand(gallery));
        for (String section : gallery.sections()) {
            tabs.addHeading(section).addClass("gallery-nav-group");
            for (GalleryRoute page : gallery.pages()) if (page.section().equals(section)) navItem(page);
        }
        tabs.footer().append(foot());
        // Each page is built on its first showing, into a scroller of its own
        tabs.onTabSelected.connect(tab -> {
            for (Map.Entry<GalleryRoute, Tab> e : pages.entrySet()) {
                if (e.getValue() != tab) continue;
                build(e.getKey(), tab);
                // A PAGE PICKED IN THE RAIL IS A STEP IN THE HISTORY; one shown by the navigator is the current already
                Navigator nav = Navigator.of(this);
                if (nav != null && nav.current() != e.getKey()) nav.push(e.getKey());
            }
        });
        append(tabs);
        show(gallery.first());

        onConnected(() -> {
            if (document() != null) document().scheduler().every(this, this::step);
        });
    }

    // A tile drawn by Minecraft, and the gallery's name
    private static UIElement brand(Gallery gallery) {
        PictureView mark = new PictureView(CgItemIcons.of(CgItemStack.of(gallery.icon(), 1)));
        mark.addClass("gallery-brand-icon");
        UIElement logo = GalleryKit.element("gallery-brand-logo");
        logo.append(mark);
        UIElement words = GalleryKit.element("gallery-brand-words");
        words.append(GalleryKit.text(gallery.title(), "gallery-brand-title"), GalleryKit.text(gallery.subtitle(), "gallery-brand-sub"));
        return GalleryKit.row("gallery-brand", logo, words);
    }

    // A built page is a tab: its icon drawn by Minecraft, its title, its checks' dot. One not built is a row saying "Soon"
    private void navItem(GalleryRoute page) {
        PictureView icon = new PictureView(CgItemIcons.of(CgItemStack.of(page.icon(), 1)));
        icon.addClass("gallery-nav-icon");
        if (page.built()) {
            Tab tab = tabs.addTab(page.title());
            tab.addClass("gallery-nav-item");
            tab.setPreIcon(icon);
            tab.setPostIcon(new GalleryKit.CheckSummary(page, false));
            pages.put(page, tab);
            return;
        }
        UIElement soon = GalleryKit.element("gallery-nav-item");
        soon.addClass("gallery-soon");
        soon.append(icon, GalleryKit.text(page.title(), "gallery-nav-title"), GalleryKit.chip("Soon", "gallery-chip-soon"));
        tabs.rail().append(soon);
    }

    // Run all checks, and which one is running
    private UIElement foot() {
        runButton.addClass("gallery-run");
        runButton.onPressed.connect(this::runChecks);
        UIElement foot = GalleryKit.element("gallery-sidebar-foot");
        foot.append(runButton, running);
        return foot;
    }

    // A page in its own scroller, the first time it shows: hidden with its pane, it keeps its offset
    private void build(GalleryRoute page, Tab tab) {
        if (!tab.content().children().isEmpty()) return;
        UIElement built = page == gallery.checks() ? new ChecksPage(gallery) : gallery.build().apply(page);
        if (built == null) return;
        ScrollerView scroll = new ScrollerView();
        scroll.addClass("gallery-scroll");
        scroll.append(built);
        tab.content().append(scroll);
    }

    /** Shows {@code page}, and answers this: what the Gallery's route for {@code page} shows. */
    public GalleryPanel showing(GalleryRoute page) {
        show(page);
        return this;
    }

    /** Shows {@code page} where it was last scrolled to; a page not built shows nothing. */
    public void show(GalleryRoute page) {
        Tab tab = pages.get(page);
        if (tab == null) return;
        build(page, tab);
        tabs.selectTab(tab);
    }

    @Nullable
    public GalleryRoute shown() {
        Tab selected = tabs.getSelectedTab();
        for (Map.Entry<GalleryRoute, Tab> e : pages.entrySet()) if (e.getValue() == selected) return e.getKey();
        return null;
    }

    /** Runs the gallery's every check, one after another, a frame at a time; each page's header shows its own. */
    public void runChecks() {
        checksFinished = false;
        run = new GalleryChecks.Runner(gallery.allChecks());
    }

    /** Whether the last {@link #runChecks} has answered its every check. Any thread. */
    public boolean checksFinished() {
        return checksFinished;
    }

    private volatile boolean checksFinished;

    /**
     * Steps {@code run} a frame, its current check's page shown and that page's first stage scrolled into view: a
     * picture is drawn only while on screen, and at a high zoom the stages sit below the fold. Frame thread.
     */
    public void stepRun(GalleryChecks.Runner run) {
        GalleryChecks.Check check = run.current();
        if (check != null) {
            for (GalleryRoute page : gallery.pages()) if (page.id().equals(check.page()) && shown() != page) show(page);
            if (revealed != check && reveal()) revealed = check;
        }
        run.frame();
    }

    // The check whose page's first stage was last scrolled into view
    @Nullable
    private GalleryChecks.Check revealed;

    // Scrolls the shown page's first stage into view; false until it has a box
    private boolean reveal() {
        Tab tab = tabs.getSelectedTab();
        UIElement stage = tab == null ? null : tab.content().querySelector(".gallery-stage");
        if (stage == null) return true;
        if (stage.box() == null) return false;
        // The page's scroller, and the window's viewport where the page is wider than the window
        stage.box().scrollIntoView();
        return true;
    }

    // Each frame: the run steps its check
    private void step(float deltaSeconds) {
        GalleryChecks.Runner r = run;
        runButton.setEnabled(r == null);
        if (r == null) {
            running.setText("");
            return;
        }
        stepRun(r);
        GalleryChecks.Check current = r.current();
        running.setText(current == null ? "" : "Checking " + current.id());
        if (r.done()) {
            run = null;
            checksFinished = true;
        }
    }
}
