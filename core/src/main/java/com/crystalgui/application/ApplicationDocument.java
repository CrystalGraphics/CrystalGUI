package com.crystalgui.application;

import java.util.function.Supplier;

import com.crystalgui.ui.dom.UIDocument;

/**
 * The document one application runs in, as the runtime sees it: where its tree is built and its work runs. A host
 * makes it ({@link ApplicationHost#openDocument}); the runtime builds the application there and closes it when the
 * application quits.
 *
 * <pre>{@code
 * ApplicationDocument document = host.openDocument(kind);
 * Application app = document.ask(() -> kind.factory().apply(context));   // built on its own thread
 * document.execute(app::dispose);                                     // later, from any thread
 * document.close();
 * }</pre>
 *
 * <ul>
 *   <li>{@link #ask} waits for its answer; {@link #execute} does not. Neither may be called once it is closed.</li>
 *   <li>Its {@link UIDocument} is touched on its own thread only.</li>
 * </ul>
 */
public interface ApplicationDocument {

    /** The document the application's tree lives in. */
    UIDocument document();

    /** Runs {@code work} on the document's thread and waits for it. */
    void run(Runnable work);

    /** Runs {@code work} on the document's thread and answers what it answered. */
    <T> T ask(Supplier<T> work);

    /** Posts {@code work} to the document's thread; any thread. */
    void execute(Runnable work);

    /**
     * Whether waiting on it ({@link #run}, {@link #ask}) will end: false once it is not responding or its thread has
     * stopped. Whoever must not stall asks this first.
     */
    default boolean answers() {
        return true;
    }

    /** Names it, as traces and hang reports show it. */
    void name(String name);

    /** Stops framing it while its instance is hidden, and frames it again once shown; work posted to it still runs. */
    default void suspend(boolean suspended) {
    }

    /** Ends it, with whatever it still holds. */
    void close();
}
