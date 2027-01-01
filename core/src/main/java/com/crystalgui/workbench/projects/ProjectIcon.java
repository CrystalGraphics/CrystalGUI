package com.crystalgui.workbench.projects;

import com.crystalgraphics.api.paint.CgColor;
import com.crystalgui.fs.client.Project;
import com.crystalgui.fs.project.ProjectFolders;
import com.crystalgui.fs.client.WorkspaceClient;
import com.crystalgui.fs.protocol.FsMessages;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.display.UIImage;
import com.crystalgui.widget.text.UIText;
import org.jetbrains.annotations.Nullable;

/**
 * A project's icon: its own picture, or its initials on its colour where it has none.
 *
 * <pre>{@code
 * ProjectIcon.of(project, "Orrery", 3);    // .crystal/icon and icon_dark in the project, once they're fetched
 * new ProjectIcon("Orrery", 3);            // "O"
 * }</pre>
 */
public final class ProjectIcon extends UIElement {

    public static final String CLASS = "project-icon";

    /** Set on one that draws the project's own picture. */
    public static final String DRAWN_STATE = "drawn";

    /** Set once that picture is on screen: until then, its initials. */
    public static final String SHOWN_STATE = "shown";

    /** On each of the two pictures of a project with one for dark themes. */
    public static final String LIGHT_CLASS = "project-icon-light", DARK_CLASS = "project-icon-dark";

    private int color;

    public ProjectIcon(String name, int color) {
        this.color = color;
        addClass(CLASS);
        paint(this, color);
        append(new UIText(initials(name)));
    }

    /**
     * Changes the tile's colour in place, so it fades from the old one.
     *
     * <pre>{@code
     * icon.setColor(4);
     * icon.setColor(ProjectFolders.customColor(0x0F766E));
     * }</pre>
     */
    public ProjectIcon setColor(int color) {
        removeClass("project-color-" + this.color);
        this.color = color;
        paint(this, color);
        return this;
    }

    // A preset's pair is the theme's, by class; a custom colour's is set on the element, running into a lighter
    // neighbouring hue as the presets do: two shades of one hue look flat at a small tile's size
    static void paint(UIElement tile, int color) {
        boolean custom = ProjectFolders.isCustomColor(color);
        if (!custom) tile.addClass("project-color-" + color);
        tile.setVariable("--project-from", custom ? hex(color) : null);
        tile.setVariable("--project-to", custom ? hex(lighterNeighbour(color)) : null);
    }

    private static int lighterNeighbour(int color) {
        float[] hsv = CgColor.argb(0xFF000000 | color).toHsv();
        return CgColor.hsvArgb((hsv[0] + 40f) % 360f, hsv[1] * 0.9f, Math.min(1f, hsv[2] + 0.22f), 1f);
    }

    private static String hex(int color) {
        return String.format("#%06X", color & 0xFFFFFF);
    }

    /** As {@code project} was last listed. */
    public static ProjectIcon of(Project project, String name, int color) {
        ProjectIcon icon = new ProjectIcon(name, color);
        icon.fetch(project.workspace(), project.id(), project.icon(), project.iconDark());
        return icon;
    }

    static ProjectIcon of(WorkspaceClient workspace, FsMessages.ProjectEntry entry) {
        ProjectIcon icon = new ProjectIcon(entry.displayName(), entry.color());
        icon.fetch(workspace, entry.id(), entry.icon(), entry.iconDark());
        return icon;
    }

    void fetch(WorkspaceClient workspace, String project, FsMessages.IconFile light, FsMessages.IconFile dark) {
        boolean both = !light.hash().isEmpty() && !dark.hash().isEmpty();
        if (!light.hash().isEmpty()) {
            workspace.iconAddress(project, light).then(address -> draw(address, both ? LIGHT_CLASS : null));
        }
        if (!dark.hash().isEmpty()) {
            workspace.iconAddress(project, dark).then(address -> draw(address, both ? DARK_CLASS : null));
        }
    }

    void draw(String address, @Nullable String theme) {
        setState(DRAWN_STATE, true);
        UIImage picture = new Picture(address);
        picture.setHitTest(false);
        if (theme != null) picture.addClass(theme);
        append(picture);
    }

    // Says when it has first drawn whole, which is after its file is decoded
    private final class Picture extends UIImage {

        private boolean told;

        Picture(String address) {
            super(address);
        }

        @Override
        public void paintContent(CgUiPaintContext ctx, Box box) {
            long loading = ctx.canvas().incompleteDraws();
            super.paintContent(ctx, box);
            if (told || box.contentBoxWidth() <= 0 || ctx.canvas().incompleteDraws() != loading) return;
            told = true;
            UIDocument document = document();
            if (document != null) document.later(() -> ProjectIcon.this.setState(SHOWN_STATE, true));
        }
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
