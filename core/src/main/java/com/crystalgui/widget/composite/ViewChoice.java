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
 * The quiet "View: Grid" dropdown beside a heading, and how what it changes comes in.
 *
 * <pre>{@code
 * Dropdown view = ViewChoice.create(List.of("Grid", "List"));
 * view.select(0);
 * view.attachSelectionListener(chosen -> {
 *     fill(chosen);
 *     ViewChoice.arrive(shown);           // it fades and rises into place
 * });
 * }</pre>
 */
public final class ViewChoice {

    public static final String CLASS = "view-choice";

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

    public static void arrive(UIElement shown) {
        shown.animate(Arrays.asList(Keyframe.at(0).set("opacity", "0").set("translate", "0 8px"),
                Keyframe.at(1).set("opacity", "1").set("translate", "0 0")), EffectTiming.of(shown, "--motion-fade", "250ms ease-out"));
    }

    private ViewChoice() {
    }
}
