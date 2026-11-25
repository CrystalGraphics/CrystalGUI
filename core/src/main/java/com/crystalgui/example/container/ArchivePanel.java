package com.crystalgui.example.container;

import com.crystalgraphics.mc.container.CgItemStorage;
import com.crystalgui.net.window.Networked;
import com.crystalgui.net.window.ServerScope;
import com.crystalgui.net.window.UiType;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

/**
 * The archive's networked window, in its screen beside the slots: which page shows, projected by the server, and a
 * button back to the first, which the server answers by moving the page.
 *
 * <pre>{@code
 * ARCHIVE.open(player).storage("page", page).window(ArchivePanel.TYPE, page).show("Archive");
 * }</pre>
 */
public final class ArchivePanel extends UIElement implements Networked<CgItemStorage.Window> {

    public static final Name NAME = Name.of("archivepanel");
    public static final UiType<ArchivePanel, CgItemStorage.Window> TYPE = UiType.of("crystalgui:example_archive_page", ArchivePanel::new);

    /** Ids a test finds them by. */
    public static final String PAGE_ID = "archive-page", FIRST_ID = "archive-first";

    public UIText page = new UIText("");
    public Button first = new Button("First page");

    public ArchivePanel() {
        super(NAME);
    }

    @Override
    public void build(CgItemStorage.Window window) {
        page.setId(PAGE_ID);
        first.setId(FIRST_ID);
        append(page);
        append(first);
    }

    @Override
    public void serve(CgItemStorage.Window window, ServerScope io) {
        io.on(first, Button.ACTIVATE, ctx -> window.start(0));
        io.project(page, () -> pageText(window.start()), UIText::setText);
    }

    /** What the window shows for the page starting at {@code start}. */
    public static String pageText(int start) {
        return "Page " + (start / ContainerExamples.PAGE + 1) + " of " + ContainerExamples.PAGES;
    }
}
