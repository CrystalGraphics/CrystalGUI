package com.crystalgui.desktop.app;

import javax.annotation.Nullable;

import com.crystalgui.desktop.window.WindowChrome;
import com.crystalgui.ui.dom.UIElement;

/**
 * What an application with a document of its own shows, wherever it shows: its client and its title bar's pieces, made
 * at launch and closed at quit. A window, a screen or a panel draws it through portals and never takes the content out,
 * so moving between them restarts nothing.
 *
 * <pre>{@code
 * UIElement portal = view.portal(false);          // the shell's thread: a window's or a panel's
 * UIElement page = view.portal(true);             // a screen's: the content at its own size, in the middle
 * WindowChrome caption = view.caption();          // fresh portals to its title bar's pieces, or null
 * }</pre>
 *
 * <p>The last portal asked for is the one that sizes it, so a frame still animating away cannot.</p>
 */
public final class ApplicationView {

    private final AppDocument document;
    private final ClientRoot client;
    @Nullable
    private final AppDocument.Caption caption;

    private ApplicationView(AppDocument document, ClientRoot client, @Nullable AppDocument.Caption caption) {
        this.document = document;
        this.client = client;
        this.caption = caption;
    }

    /* The application's thread, once per instance */
    static ApplicationView open(AppDocument document, UIElement content) {
        ClientRoot client = document.openClient(content);
        return new ApplicationView(document, client, document.openCaption(WindowChrome.of(content), client));
    }

    public ClientRoot client() {
        return client;
    }

    /** What it shows now, or null once its window took it away. */
    @Nullable
    public UIElement content() {
        return client.content();
    }

    @Nullable
    AppDocument.Caption captionClients() {
        return caption;
    }

    /** A portal to its content for the frame that shows it next. The shell's thread. */
    public ClientPortal portal(boolean centred) {
        document.execute(() -> client.centred(centred));
        return document.portalTo(client);
    }

    /** New portals to what its content puts in a title bar, or null for none. The shell's thread. */
    @Nullable
    public WindowChrome caption() {
        return caption == null ? null : document.captionOf(caption);
    }

    /* The application has quit */
    void close() {
        document.execute(() -> {
            document.closeCaption(caption);
            document.removeClient(client);
        });
    }
}
