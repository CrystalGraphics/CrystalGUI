package com.crystalgui.workbench.dock.panel;

import com.crystalgui.style.CssDefaults;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.UIElement;

/**
 * What a view somebody contributes starts from inside our own apps, whose roots take the web's starting values: today's,
 * so a mod's panel looks as it did. Every slot a contributed view goes into passes it through here; a view of ours that
 * takes the web's says so itself.
 *
 * <pre>{@code
 * slot.setOnlyChild(ContributedContent.hosted(factory.get()));
 *
 * // in a view that is ready for the web's starting values
 * set(Attribute.CSS_DEFAULTS, CssDefaults.WEB);
 * }</pre>
 */
public final class ContributedContent {

    private ContributedContent() {
    }

    /** {@code view}, kept on today's starting values unless it said which it takes. */
    public static UIElement hosted(UIElement view) {
        if (view.cssDefaults() == CssDefaults.INHERITED) view.set(Attribute.CSS_DEFAULTS, CssDefaults.TODAY);
        return view;
    }
}
