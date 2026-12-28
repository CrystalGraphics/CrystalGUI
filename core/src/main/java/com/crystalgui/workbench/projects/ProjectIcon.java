package com.crystalgui.workbench.projects;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;

/**
 * A project's square: its initials on the colour its {@code project.json} names.
 *
 * <pre>{@code
 * row.append(new ProjectIcon("Quest Board", 3));      // "QB"
 * }</pre>
 */
public final class ProjectIcon extends UIElement {

    public static final String CLASS = "project-icon";

    public ProjectIcon(String name, int color) {
        addClass(CLASS);
        addClass("project-color-" + color);
        append(new UIText(initials(name)));
    }

    /** The first letters of the first two words, a word ending at a space, a hyphen or an underscore. */
    static String initials(String name) {
        StringBuilder out = new StringBuilder();
        for (String word : name.split("[\\s_-]+")) {
            if (word.isEmpty()) continue;
            out.appendCodePoint(Character.toUpperCase(word.codePointAt(0)));
            if (out.length() >= 2) break;
        }
        return out.toString();
    }
}
