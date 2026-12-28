package com.crystalgui.core.data;

/**
 * The link under a place, as a menu acts on it. Provided by the link, under {@code UiDataKeys.LINK}.
 *
 * <pre>{@code
 * PageLink link = data.get(UiDataKeys.LINK);
 * if (link != null) link.open();            // as a click would
 * }</pre>
 */
public interface PageLink {

    /** As it is written in the page. */
    String address();

    /** The words the link is on; empty where it has none. */
    default String title() {
        return "";
    }

    void open();
}
