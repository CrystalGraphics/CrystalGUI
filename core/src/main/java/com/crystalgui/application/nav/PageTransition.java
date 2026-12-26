package com.crystalgui.application.nav;

import com.crystalgui.ui.dom.ViewTransition;
import org.jetbrains.annotations.Nullable;

/**
 * A move between an application's pages, as {@link Navigator#onPageSwap} and {@link Navigator#onPageReveal} tell it:
 * the web's {@code pageswap} and {@code pagereveal}.
 *
 * <pre>{@code
 * navigator.onPageSwap.connect(move -> {
 *     if (move.viewTransition() != null && move.to().startsWith("/settings")) move.viewTransition().types().add("slide");
 * });
 * }</pre>
 *
 * @param from           the page left, as {@link Navigator#location} writes it; null for the first page
 * @param to             the page shown
 * @param type           {@code push}, {@code back}, {@code forward}, {@code replace} or {@code reload}
 * @param viewTransition the transition the move runs in ({@code @view-transition { navigation: auto; }}), or null
 */
public record PageTransition(@Nullable String from, String to, @Nullable String type,
                             @Nullable ViewTransition viewTransition) {
}
