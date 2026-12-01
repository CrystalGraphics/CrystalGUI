package com.crystalgui.gauntlet.studio;

import com.crystalgui.application.ApplicationKind;
import com.crystalgui.template.UiTemplates;
import com.crystalgui.ui.dom.UIElement;

/**
 * The application a picture with no application of its own is taken in: its page is the UI document the shot sends, and
 * its sheet is {@link #SHEET}, which the shot sends too.
 *
 * <pre>{@code
 * StudioStage.document(json);      // before it opens: each launch shows the newest
 * StudioStage.KIND.open().show();
 * }</pre>
 */
final class StudioStage {

    static final String ID = "crystalgui:studio-stage", SHEET = "studio:stage";

    private static volatile String document = "";
    /** The document the page on screen was made from. */
    private static volatile String shown;

    // Routes, not content(): a page shown with content() doesn't get its kind's sheet
    static final ApplicationKind KIND = ApplicationKind.define(ID)
            .title("Studio")
            .window(w -> w.size(480f, 360f))
            .sheet(SHEET)
            .routes(r -> r.page("main", app -> new Page()))
            .start("main")
            .build();

    private StudioStage() {
    }

    static void document(String json) {
        shown = null;
        document = json;
    }

    /** Whether the page on screen is the newest document's, not one an earlier shot left. */
    static boolean current() {
        return document.equals(shown);
    }

    private static final class Page extends UIElement {
        Page() {
            String made = document;
            append(UiTemplates.parse(made, "the studio's stage").inflate());
            shown = made;
        }
    }
}
