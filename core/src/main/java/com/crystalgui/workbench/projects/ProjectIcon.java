package com.crystalgui.workbench.projects;

import com.crystalgraphics.util.io.CgIO;
import com.crystalgui.desktop.window.WindowIcon;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;
import org.jetbrains.annotations.Nullable;

/**
 * A project's icon: its own drawing, or its initials on its colour where it has none.
 *
 * <pre>{@code
 * new ProjectIcon("Orrery", 3, ProjectIcon.own("orrery"));   // ui/icons/orrery.svg in its resources, if there is one
 * new ProjectIcon("Orrery", 3, null);                        // "O"
 * }</pre>
 *
 * <p>A project's own drawing is only found on the computer that serves the project.</p>
 */
public final class ProjectIcon extends UIElement {

    public static final String CLASS = "project-icon";

    /** Set on one that draws the project's own icon. */
    public static final String DRAWN_STATE = "drawn";

    public ProjectIcon(String name, int color, @Nullable String icon) {
        addClass(CLASS);
        addClass("project-color-" + color);
        if (icon != null && WindowIcon.draws(icon)) {
            setState(DRAWN_STATE, true);
            append(new WindowIcon().show(icon, name));
        } else {
            append(new UIText(initials(name)));
        }
    }

    /** The name of the icon the project {@code id} keeps for itself, whether or not it has one. */
    public static String own(String id) {
        return CgIO.projectNamespace(id) + ":" + id;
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
