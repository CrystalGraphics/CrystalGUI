package com.crystalgui.application;

import javax.annotation.Nullable;

import com.crystalgui.application.nav.Navigator;
import com.crystalgui.ui.dom.UIElement;

/**
 * An application a client opened: what {@code KIND.open().show()} answers, to reach into it from outside, on its own
 * thread.
 *
 * <pre>{@code
 * GameGallery.KIND.open().at(GalleryPage.CHECKS).show().then(view -> view.execute(() -> {
 *     GalleryPanel panel = (GalleryPanel) view.nav().page();
 *     panel.runChecks();
 * }));
 * }</pre>
 *
 * <ul>
 *   <li>{@link #execute} is the only safe way in: the application's tree is its own thread's.</li>
 *   <li>{@link #nav()} throws for a kind with no routes.</li>
 * </ul>
 */
public final class ApplicationView {

    private final AppContext app;
    private final Application application;
    @Nullable
    private final ApplicationDocument document;

    ApplicationView(AppContext app, Application application, @Nullable ApplicationDocument document) {
        this.app = app;
        this.application = application;
        this.document = document;
    }

    public AppContext app() {
        return app;
    }

    public Application application() {
        return application;
    }

    /** Its root: the navigator for a kind with routes, else its content. Read on its thread. */
    @Nullable
    public UIElement view() {
        return application.content();
    }

    /** Its root navigator. Read on its thread. */
    public Navigator nav() {
        return app.nav();
    }

    /** Runs {@code work} on the application's own thread, without waiting; at once when there is none. */
    public void execute(Runnable work) {
        if (document != null) document.execute(work);
        else work.run();
    }
}
