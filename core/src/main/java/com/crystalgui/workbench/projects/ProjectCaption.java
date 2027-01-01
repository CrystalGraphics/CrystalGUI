package com.crystalgui.workbench.projects;

import com.crystalgui.fs.Resource;
import com.crystalgui.fs.client.WorkspaceClient;
import com.crystalgui.fs.protocol.FsMessages;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;
import com.crystalgui.workbench.chrome.menu.MenuBarView;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * A project's icon and name as the menu bar shows them, for a window that is still opening it.
 *
 * <pre>{@code
 * ApplicationKind.define("mymod:editor").windowPerResource().loadingName(ProjectCaption::of);
 * }</pre>
 */
public final class ProjectCaption {

    private ProjectCaption() {
    }

    /** For the project {@code open} starts with, or null when it opens none. Filled in once the projects are listed. */
    @Nullable
    public static UIElement of(@Nullable WorkspaceClient workspace, List<Resource> open) {
        if (workspace == null || open.isEmpty() || !open.get(0).isProject()) return null;
        String id = open.get(0).asPath().project();
        UIElement caption = new UIElement();
        caption.addClass(MenuBarView.PROJECT_CLASS).setHitTest(false);
        List<FsMessages.ProjectEntry> heard = workspace.service().projects();
        if (heard.isEmpty()) workspace.projects().then(entries -> fill(caption, workspace, id, entries));
        else fill(caption, workspace, id, heard);
        return caption;
    }

    private static void fill(UIElement caption, WorkspaceClient workspace, String id, List<FsMessages.ProjectEntry> entries) {
        for (FsMessages.ProjectEntry entry : entries) {
            if (!entry.id().equals(id)) continue;
            UIText name = new UIText(entry.displayName());
            name.addClass(MenuBarView.PROJECT_NAME_CLASS);
            UIElement chevron = new UIElement();
            chevron.addClass(MenuBarView.PROJECT_CHEVRON_CLASS);
            caption.append(ProjectIcon.of(workspace, entry));
            caption.append(name);
            caption.append(chevron);
            return;
        }
    }
}
