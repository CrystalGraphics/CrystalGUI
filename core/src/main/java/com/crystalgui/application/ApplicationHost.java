package com.crystalgui.application;

import com.crystalgraphics.world.placement.CgPlacement;
import java.util.List;
import com.crystalgui.fs.client.WorkspaceClient;
import com.crystalgui.fs.Resource;
import com.crystalgraphics.job.reply.CgReply;
import javax.annotation.Nullable;

import com.crystalgui.core.CrystalGuiCore;

/**
 * Where a runtime's applications are shown: what the {@link ApplicationRuntime} asks whenever showing is involved. The
 * runtime decides what runs and what failed; its host makes the documents, watches them, and draws the boxes.
 *
 * <pre>{@code
 * ApplicationRuntime runtime = new ApplicationRuntime();
 * runtime.useHost(myHost);          // the desktop installs itself; a runtime with none logs what it would show
 * }</pre>
 *
 * <ul>
 *   <li>Every call comes on the host's thread ({@link #execute}), but {@link #reportFailure}, which any thread may
 *       cause.</li>
 *   <li>{@link #NONE} is a dedicated server's, and a runtime's until a host is installed: no documents, failures
 *       logged.</li>
 * </ul>
 */
public interface ApplicationHost {

    /** A document of its own for an application of {@code kind}, or null to build it on the host's thread. */
    @Nullable
    ApplicationDocument openDocument(ApplicationKind kind);

    /**
     * {@code application} was built and is running. The host shows it as {@code as} (a window when null), watches
     * {@code document}, and calls {@code quit} once the player closes it.
     */
    void launched(Application application, @Nullable ApplicationDocument document, @Nullable Presentation as,
                  Runnable quit);

    /** Shows a running application in another host, its view moved and its state kept; activates it where it is. */
    void present(Application application, Presentation as);

    /** Where the next of {@code kind} shown in the world stands, {@code cssWidth} wide. A host with no world ignores it. */
    default void stands(ApplicationKind kind, CgPlacement placement, int cssWidth) {
    }

    /** Brings {@code application} forward: shown if hidden, raised if behind, focused either way. */
    void activate(Application application);

    /** Ends {@code application} as its host's close gesture does. */
    void close(Application application);

    /** Puts {@code application} away, kept, as its host's hiding gesture does; {@link #activate} shows it again. */
    void hide(Application application);

    /** {@code application} is off the list: what the host still shows for it goes. */
    void forgotten(Application application, @Nullable ApplicationDocument document);

    /**
     * The launch of {@code kind} threw; the box, the notice or the log line that says so, in the host it was asked
     * for ({@code as}, a window when null).
     */
    void couldntStart(ApplicationKind kind, @Nullable Presentation as, FaultReport report);

    /** Something failed that someone should hear of: the box with {@code title} and {@code message}. Any thread. */
    void reportFailure(@Nullable ApplicationKind kind, String title, String message, @Nullable Throwable cause);

    /** Runs {@code work} on the host's thread: at once when there is none. */
    void execute(Runnable work);

    /**
     * A launch a player asked for: where this host can show one loading, it does, and builds on the application's own
     * thread. Answers the application, or null where it was not launched.
     *
     * <pre>{@code
     * host.launchBehindLoading(runtime.applications(), kind, workspace, List.of(file)).then(app -> { ... });
     * }</pre>
     *
     * <p>An answer that is already there was not sent to build: a null then means it may be asked again later.</p>
     */
    default CgReply<Application> launchBehindLoading(ApplicationRegistry applications, ApplicationKind kind,
                                                     @Nullable WorkspaceClient workspace, List<Resource> open) {
        return CgReply.of(applications.launch(kind, workspace, open));
    }

    /**
     * {@code application}'s container has opened as the game's menu {@code menuId}: the host's container screen over it
     * is drawn where the application shows. Nothing with no frame.
     */
    default void menu(Application application, int menuId) {
    }

    /**
     * {@code app}'s {@link AppContext#theme()} changed: puts what it shows in it, and what shows it. It may still be
     * being built, and have no frame. This host's thread.
     */
    default void themed(AppContext app) {
    }

    /** Runs {@code work} on the host's thread on its next turn, never within this call. Any thread. */
    default void post(Runnable work) {
        execute(work);
    }

    /**
     * Runs {@code open}, which opens {@code kind} without bringing it forward: in the place of {@code before}, which it
     * replaces, or behind what is open where there was none. A host with one place for an application opens it as ever.
     */
    default void quietly(ApplicationKind kind, @Nullable Application before, Runnable open) {
        open.run();
    }

    /** On the host's thread: {@code app} says what it is doing and how far it is, NaN for unknown. @see AppContext#loading */
    default void loading(AppContext app, String doing, float progress) {
    }

    /** On the host's thread: {@code application}'s frame shows its loading view, or stops. Nothing with no frame. */
    default void loading(Application application, boolean loading) {
    }

    /** No host: nothing shown, failures logged. */
    ApplicationHost NONE = new ApplicationHost() {
        @Override
        public ApplicationDocument openDocument(ApplicationKind kind) {
            return null;
        }

        @Override
        public void launched(Application application, @Nullable ApplicationDocument document, @Nullable Presentation as,
                             Runnable quit) {
        }

        @Override
        public void present(Application application, Presentation as) {
        }

        @Override
        public void activate(Application application) {
        }

        @Override
        public void hide(Application application) {
        }

        @Override
        public void close(Application application) {
        }

        @Override
        public void forgotten(Application application, @Nullable ApplicationDocument document) {
        }

        @Override
        public void couldntStart(ApplicationKind kind, @Nullable Presentation as, FaultReport report) {
            CrystalGuiCore.LOGGER.error("[cgui] {}", report.text());
        }

        @Override
        public void reportFailure(@Nullable ApplicationKind kind, String title, String message, @Nullable Throwable cause) {
            CrystalGuiCore.LOGGER.error("[cgui] {}: {}", title, message, cause);
        }

        @Override
        public void execute(Runnable work) {
            work.run();
        }
    };
}
