package com.crystalgui.language.run.view;

import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.Resource;
import com.crystalgui.language.run.RunSessions;
import com.crystalgui.workbench.decoration.FileDecoration;
import com.crystalgui.workbench.decoration.FileDecorationProvider;

import javax.annotation.Nullable;

/** Marks each script that is running, which puts a dot on its icon in the project tree, its tab and the breadcrumbs. */
final class RunningFiles implements FileDecorationProvider {

    private static final FileDecoration RUNNING = FileDecoration.ofRunning();

    private final RunSessions sessions;

    RunningFiles(RunSessions sessions) {
        this.sessions = sessions;
    }

    @Override
    public String label() {
        return "Running scripts";
    }

    @Override
    @Nullable
    public FileDecoration decorationFor(CgPath path) {
        return path != null && sessions.isActive(Resource.of(path)) ? RUNNING : null;
    }
}
