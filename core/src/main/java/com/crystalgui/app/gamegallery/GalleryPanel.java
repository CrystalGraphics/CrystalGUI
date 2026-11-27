package com.crystalgui.app.gamegallery;

import java.util.EnumMap;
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
 * The Gallery's window content: a {@link TabView} rail down the left, its brand above and its check runner below, the
 * pages grouped between them (greyed until their step lands, each with its checks' state), and the page shown, each in
 * a scroller of its own that keeps its place while another shows. Styled by {@code ua/gamegallery.css}.
 *
 * <pre>{@code
 * GameGallery.KIND.open().at(GalleryPage.ITEMS).show().then(view ->
 *         GameGallery.panel(view).runChecks());   // every check, one after another, a frame at a time
 * }</pre>
 *
 * <p>The panel lives in the Gallery's own document: touch it on that document's thread, where the opened view's
 * reply and its {@code execute} run.</p>
 */
public final class GalleryPanel extends UIElement {

    public static final Name NAME = Name.of("gamegallery");

    private final TabView tabs = new TabView();
    private final Map<GalleryPage, Tab> pages = new EnumMap<>(GalleryPage.class);
    private final UIText running = GalleryKit.text("", "gg-running");
    private final Button runButton = new Button("Run all checks");
    @Nullable
    private GalleryChecks.Runner run;

    public GalleryPanel() {
        super(NAME);
        GalleryPages.register();

        tabs.addClass("gg-tabs");
        tabs.setTabSide(TabView.TabSide.LEFT);
        tabs.header().append(brand());
        for (GalleryPage.Group group : GalleryPage.Group.values()) {
            tabs.addHeading(group.title()).addClass("gg-nav-group");
            for (GalleryPage page : GalleryPage.values()) if (page.group() == group) navItem(page);
        }
        tabs.footer().append(foot());
        // Each page is built on its first showing, into a scroller of its own
        tabs.onTabSelected.connect(tab -> {
            for (Map.Entry<GalleryPage, Tab> e : pages.entrySet()) {
                if (e.getValue() != tab) continue;
                build(e.getKey(), tab);
                // A PAGE PICKED IN THE RAIL IS A STEP IN THE HISTORY; one shown by the navigator is the current already
                Navigator nav = Navigator.of(this);
                if (nav != null && nav.current() != e.getKey()) nav.push(e.getKey());
            }
        });
        append(tabs);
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

    // A built page is a tab: its icon drawn by Minecraft, its title, its checks' dot. One not built is a row saying "Soon"
    private void navItem(GalleryPage page) {
        PictureView icon = new PictureView(CgItemIcons.of(CgItemStack.of(page.icon(), 1)));
        icon.addClass("gg-nav-icon");
        if (page.built()) {
            Tab tab = tabs.addTab(page.title());
            tab.addClass("gg-nav-item");
            tab.setPreIcon(icon);
            tab.setPostIcon(new GalleryKit.CheckSummary(page, false));
            pages.put(page, tab);
            return;
        }
        UIElement soon = GalleryKit.element("gg-nav-item");
        soon.addClass("gg-soon");
        soon.append(icon, GalleryKit.text(page.title(), "gg-nav-title"), GalleryKit.chip("Soon", "gg-chip-soon"));
        tabs.rail().append(soon);
    }

    // Run all checks, and which one is running
    private UIElement foot() {
        runButton.addClass("gg-run");
        runButton.onPressed.connect(this::runChecks);
        UIElement foot = GalleryKit.element("gg-sidebar-foot");
        foot.append(runButton, running);
        return foot;
    }

    // A page in its own scroller, the first time it shows: hidden with its pane, it keeps its offset
    private static void build(GalleryPage page, Tab tab) {
        if (!tab.content().children().isEmpty()) return;
        UIElement built = GalleryPages.build(page);
        if (built == null) return;
        ScrollerView scroll = new ScrollerView();
        scroll.addClass("gg-scroll");
        scroll.append(built);
        tab.content().append(scroll);
    }

    /** Shows {@code page}, and answers this: what the Gallery's route for {@code page} shows. */
    GalleryPanel showing(GalleryPage page) {
        show(page);
        return this;
    }

    /** Shows {@code page} where it was last scrolled to; a page not built shows nothing. */
    public void show(GalleryPage page) {
        Tab tab = pages.get(page);
        if (tab == null) return;
        build(page, tab);
        tabs.selectTab(tab);
    }

    @Nullable
    public GalleryPage shown() {
        Tab selected = tabs.getSelectedTab();
        for (Map.Entry<GalleryPage, Tab> e : pages.entrySet()) if (e.getValue() == selected) return e.getKey();
        return null;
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
        Tab tab = tabs.getSelectedTab();
        UIElement stage = tab == null ? null : tab.content().querySelector(".gg-stage");
        if (stage == null) return true;
        if (stage.box() == null) return false;
        // The page's scroller, and the window's viewport where the page is wider than the window
        stage.box().scrollIntoView();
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
