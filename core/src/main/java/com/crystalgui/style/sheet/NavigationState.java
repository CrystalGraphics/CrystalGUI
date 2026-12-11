package com.crystalgui.style.sheet;

import javax.annotation.Nullable;

/**
 * Where an application's navigator is, as {@code @navigation} asks about it: locations are paths, a named page
 * {@code offers} being {@code /offers} and a record route {@code Offer(index=3)} being {@code /offer/3}.
 *
 * @param at        the page shown: the one being left while a navigation is under way
 * @param from      the page a navigation under way is leaving, else null
 * @param to        the page it is reaching, else null
 * @param history   {@code back}, {@code forward} or {@code reload}, how a navigation under way moves through the
 *                  history; null for one that pushes or replaces, and once it has committed
 * @param committed whether the page is shown: the {@code committed} phase, and false while one is under way
 */
public record NavigationState(@Nullable String at, @Nullable String from, @Nullable String to,
                              @Nullable String history, boolean committed) {

    /** Nothing shown: every location test fails. */
    public static final NavigationState NONE = new NavigationState(null, null, null, null, false);
}
