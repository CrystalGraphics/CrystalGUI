package com.crystalgui.core;

import com.crystalgraphics.job.CgJobKey;
import com.crystalgraphics.job.CgJobLane;
import com.crystalgui.core.async.JobScheduler;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/**
 * Shows a file or folder of this computer in its own programs.
 *
 * <pre>{@code
 * SystemFiles.reveal(file);      // the file manager, with the file selected; a folder is opened
 * SystemFiles.open(file);        // whatever this computer opens it with
 * SystemFiles.terminal(folder);  // a terminal there; a file's folder for a file
 * }</pre>
 *
 * <p>Each returns at once and only logs a failure. The path must be on this computer: a server's file is not.</p>
 */
public final class SystemFiles {

    private static final String SYSTEM = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
    private static final boolean WINDOWS = SYSTEM.startsWith("win");
    private static final boolean MAC = SYSTEM.startsWith("mac");

    private SystemFiles() {
    }

    /** What this computer calls its file manager, for a menu row. */
    public static String managerName() {
        return WINDOWS ? "Explorer" : MAC ? "Finder" : "Files";
    }

    public static void reveal(Path path) {
        if (Files.isDirectory(path)) {
            open(path);
            return;
        }
        String file = path.toString();
        // Explorer takes "/select," and the path as two arguments, so a path with spaces is quoted on its own
        if (WINDOWS) launch(path, new ProcessBuilder("explorer.exe", "/select,", file));
        else if (MAC) launch(path, new ProcessBuilder("open", "-R", file));
        else later(path, () -> {
            String address = path.toUri().toString().replace(",", "%2C");
            Process shown = new ProcessBuilder("dbus-send", "--session", "--print-reply",
                    "--dest=org.freedesktop.FileManager1", "/org/freedesktop/FileManager1",
                    "org.freedesktop.FileManager1.ShowItems", "array:string:" + address, "string:").start();
            // No file manager answering: its folder, unselected
            if (shown.waitFor() != 0) new ProcessBuilder("xdg-open", path.getParent().toString()).start();
        });
    }

    public static void open(Path path) {
        String file = path.toString();
        launch(path, WINDOWS ? new ProcessBuilder("explorer.exe", file)
                : new ProcessBuilder(MAC ? "open" : "xdg-open", file));
    }

    public static void terminal(Path path) {
        Path folder = Files.isDirectory(path) ? path : path.getParent();
        if (MAC) {
            launch(folder, new ProcessBuilder("open", "-a", "Terminal", folder.toString()));
            return;
        }
        // Started in the folder rather than told it, so no path reaches a shell
        later(folder, () -> {
            String[][] terminals = WINDOWS
                    ? new String[][]{{"wt.exe", "-d", "."}, {"cmd.exe", "/c", "start", "cmd.exe"}}
                    : new String[][]{{"x-terminal-emulator"}, {"gnome-terminal"}, {"konsole"}, {"xterm"}};
            IOException missing = null;
            for (String[] terminal : terminals) {
                try {
                    new ProcessBuilder(terminal).directory(folder.toFile()).start();
                    return;
                } catch (IOException e) {
                    missing = e;
                }
            }
            throw missing;
        });
    }

    private static void launch(Path path, ProcessBuilder program) {
        later(path, program::start);
    }

    private interface Launch {
        void run() throws IOException, InterruptedException;
    }

    private static void later(Path path, Launch launch) {
        JobScheduler.shared().job(CgJobKey.of(new Object(), "system-files"), CgJobLane.BACKGROUND, context -> {
            launch.run();
            return null;
        }).submit().onError(error -> CrystalGuiCore.LOGGER.warn("[cgui] could not show {}: {}", path, error.toString()));
    }
}
