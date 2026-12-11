package com.crystalgui.style.sheet;

import javax.annotation.Nullable;

/**
 * Where an application's navigator is, as {@code @navigation} asks about it: locations are paths, a named page
 * {@code offers} being {@code /offers} and a record route {@code Offer(index=3)} being {@code /offer/3}.
 *
 * @param at        the page shown
 * @param from      the page the last navigation left, null before the first
 * @param to        the page the last navigation reached: {@code at}, once one has happened
 * @param history   {@code back}, {@code forward} or {@code reload}, how the last navigation moved through the history;
 *                  null for one that pushed or replaced
 * @param committed whether a page is shown: the {@code committed} phase
 */
public record NavigationState(@Nullable String at, @Nullable String from, @Nullable String to,
                              @Nullable String history, boolean committed) {

    /** Nothing shown: every location test fails. */
    public static final NavigationState NONE = new NavigationState(null, null, null, null, false);
}
