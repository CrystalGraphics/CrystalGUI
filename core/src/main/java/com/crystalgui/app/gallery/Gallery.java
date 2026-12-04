package com.crystalgui.app.gallery;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

import javax.annotation.Nullable;

import com.crystalgui.ui.dom.UIElement;

/**
 * What one gallery app is to the shell it shares with the others ({@link GalleryPanel}): its brand, its pages in rail
 * order, how each page is built, its checks, and where it opens. The Game Gallery and the Effect Gallery are each one.
 *
 * <pre>{@code
 * static final Gallery GALLERY = Gallery.of("Effect Gallery", "Strokes, glows and shadows in CrystalGUI",
 *         "minecraft:blaze_powder", List.of(EffectPage.values()), EffectPage.TEXT, EffectPage.CHECKS,
 *         page -> switch ((EffectPage) page) { case TEXT -> new TextPage(); ... }, EffectPages::checks);
 * GalleryPanel panel = new GalleryPanel(GALLERY);
 * }</pre>
 *
 * <ul>
 *   <li>{@code checks} runs once, before the first panel lists the pages, so the Checks page lists every one.</li>
 *   <li>{@code build} answers null for a page with nothing to show: a page not built never reaches it.</li>
 * </ul>
 *
 * @param pages  every page, in rail order: each section's pages together
 * @param first  the page a new panel shows
 * @param checks the page listing every check, or null for none
 */
public record Gallery(String title, String subtitle, String icon, List<GalleryRoute> pages, GalleryRoute first,
                      @Nullable GalleryRoute checks, Function<GalleryRoute, UIElement> build, Runnable register) {

    public Gallery {
        Objects.requireNonNull(title, "title");
        pages = List.copyOf(pages);
        if (!pages.contains(first)) throw new IllegalArgumentException(first + " is not one of " + title + "'s pages");
    }

    /** {@link Gallery} from an enum's values. */
    public static Gallery of(String title, String subtitle, String icon, List<? extends GalleryRoute> pages,
                             GalleryRoute first, @Nullable GalleryRoute checks, Function<GalleryRoute, UIElement> build,
                             Runnable register) {
        return new Gallery(title, subtitle, icon, new ArrayList<>(pages), first, checks, build, register);
    }

    /** The sections, in the order their first page is listed. */
    public List<String> sections() {
        List<String> out = new ArrayList<>();
        for (GalleryRoute p : pages) if (!out.contains(p.section())) out.add(p.section());
        return out;
    }

    /** Its pages' checks, in the order added: what its Run all checks runs. */
    public List<GalleryChecks.Check> allChecks() {
        List<GalleryChecks.Check> out = new ArrayList<>();
        for (GalleryRoute p : pages) out.addAll(GalleryChecks.of(p.id()));
        return out;
    }

    /** {@code register} once per gallery, whichever panel asks first. */
    void registerOnce() {
        synchronized (REGISTERED) {
            if (REGISTERED.contains(title)) return;
            REGISTERED.add(title);
        }
        register.run();
    }

    // Threads: guarded by itself
    private static final List<String> REGISTERED = new ArrayList<>();
}
