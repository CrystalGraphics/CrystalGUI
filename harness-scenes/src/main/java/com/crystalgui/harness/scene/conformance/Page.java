package com.crystalgui.harness.scene.conformance;

import com.crystalgui.ui.dom.UIDocument;

/** One test as a document: built once, framed until it is complete, photographed, dropped. */
interface Page {

    /** The test's number in the manifest. */
    int index();

    /** Its stylesheets and tree, on a fresh document. A throw costs this test alone. */
    void build(UIDocument document) throws Exception;

    /**
     * What it declares for every document, such as an {@code @font-face}, where a browser keeps it to the page; empty
     * for none. Only pages declaring exactly the same run beside each other.
     */
    default String shared() {
        return "";
    }

    /** How long the picture may stay incomplete before it is taken as it stands. */
    default long patienceNanos() {
        return 6_000_000_000L;
    }

    /** Between frames, {@code age} frames in: for what needs the styles of the first. */
    default void settle(int age) {
    }

    /** Whether what it loads itself has arrived. Text and images being drawn are the canvas's to say. */
    default boolean ready() {
        return true;
    }

    /** How its picture is held against Chrome's. */
    Comparison comparison();

    /** Takes back what the document does not own. */
    default void dispose() {
    }
}
