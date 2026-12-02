package com.crystalgui.gauntlet.studio;

import com.crystalgui.application.ApplicationKind;
import com.crystalgui.template.UiTemplates;
import com.crystalgui.ui.dom.ShadowRoot;
import com.crystalgui.ui.dom.UIElement;

import java.util.ArrayList;

/**
 * The application a picture with no application of its own is taken in: its page is the UI document the shot sends, and
 * its sheet is {@link #SHEET}, which the shot sends too.
 *
 * <pre>{@code
 * StudioStage.document(json);      // before it opens: each launch shows the newest
 * StudioStage.KIND.open().show();
 * }</pre>
 *
 * <p>An element with the class {@value #SHADOW} keeps its children in its shadow tree, not its light tree: a document
 * can't say that itself.</p>
 */
final class StudioStage {

    static final String ID = "crystalgui:studio-stage", SHEET = "studio:stage", SHADOW = "studio-shadow";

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
            UIElement root = UiTemplates.parse(made, "the studio's stage").inflate();
            shadow(root);
            append(root);
            shown = made;
        }

        private static void shadow(UIElement element) {
            for (UIElement child : new ArrayList<>(element.children())) shadow(child);
            if (!element.hasClass(SHADOW)) return;
            ShadowRoot root = element.attachShadow();
            for (UIElement child : new ArrayList<>(element.children())) root.append(child);
        }
    }
}
