package com.crystalgui.widget.composite;

import com.crystalgui.style.animation.EffectTiming;
import com.crystalgui.style.animation.Keyframe;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.input.FocusPolicy;
import com.crystalgui.ui.service.AnchoredPlacement;
import com.crystalgui.widget.overlay.Dropdown;

import java.util.Arrays;
import java.util.List;

/**
 * The quiet "View: Grid" dropdown beside a heading, and how what it changes comes in or changes over.
 *
 * <pre>{@code
 * Dropdown view = ViewChoice.create(List.of("Grid", "List"));
 * view.select(0);
 * list.addClass(ViewChoice.SWAP_CLASS);   // when it is built
 * view.attachSelectionListener(chosen -> ViewChoice.swap(list, () -> fill(chosen)));
 *
 * ViewChoice.arrive(shown);               // something new: it fades and rises into place
 * }</pre>
 *
 * <p>For {@link #swap}, name the pictures that are in both views, with one name per thing:
 * {@link BrowseTile#setPictureName}. Those travel to their new places and everything else cross-fades.</p>
 */
public final class ViewChoice {

    public static final String CLASS = "view-choice";
    /** On what {@link #swap} changes, from the start: its styles must have reached it by the first change. */
    public static final String SWAP_CLASS = "view-swap";

    public static Dropdown create(List<String> views) {
        Dropdown choice = new Dropdown();
        choice.addClass(CLASS);
        // A press leaves the focus in the search box, and Tab still comes here
        choice.setFocusPolicy(FocusPolicy.FOCUSABLE);
        choice.getMenu().setPreferredSide(AnchoredPlacement.Side.BOTTOM, 4f);
        choice.getMenu().setCrossAlign(AnchoredPlacement.CrossAlign.CENTER);
        for (String view : views) choice.addOption(view);
        return choice;
    }

    /**
     * Changes what {@code shown} holds from one view to another, on the next frame.
     *
     * @param shown a container of a settled size with {@link #SWAP_CLASS}, such as the scroller round a list
     */
    public static void swap(UIElement shown, Runnable refill) {
        shown.startViewTransition(refill);
    }

    public static void arrive(UIElement shown) {
        shown.animate(Arrays.asList(Keyframe.at(0).set("opacity", "0").set("translate", "0 8px"),
                Keyframe.at(1).set("opacity", "1").set("translate", "0 0")), EffectTiming.of(shown, "--motion-fade", "250ms ease-out"));
    }

    private ViewChoice() {
    }
}
