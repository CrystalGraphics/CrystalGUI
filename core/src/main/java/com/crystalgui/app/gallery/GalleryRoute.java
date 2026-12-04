package com.crystalgui.app.gallery;

import java.util.List;

/**
 * One page of a gallery app, as its rail lists it: a route of the app's navigator, so a page picked is a step in its
 * history. An app's page enum implements it, and its {@link Gallery} lists them in rail order.
 *
 * <pre>{@code
 * public enum EffectPage implements GalleryRoute {
 *     TEXT("Text", "Effects", true, "minecraft:name_tag", "Every effect kind on a word.", "CgEffect");
 *     ...
 * }
 * }</pre>
 */
public interface GalleryRoute {

    String title();

    /** The rail's section it is listed under: pages of one section sit together, in the order of the gallery's list. */
    String section();

    /** Whether it is built: one that is not is listed greyed, marked as coming, and shows nothing. */
    boolean built();

    /** The item Minecraft draws as its icon in the rail; a name every era knows. */
    String icon();

    /** One sentence on what the page shows, under its title. */
    String lead();

    /** The API the page demonstrates, named on its header. */
    List<String> apis();

    /** Its checks' page id, as {@link GalleryChecks} files them: unique across every gallery. */
    String id();
}
