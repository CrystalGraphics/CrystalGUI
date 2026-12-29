package com.crystalgui.ui.service;

import com.crystalgraphics.job.CgJobLoop;
import com.crystalgraphics.platform.CgFileDialog;
import com.crystalgui.core.async.JobScheduler;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * Asks the player to pick files or a folder on their computer, with the operating system's own dialog, and answers on
 * the UI's thread.
 *
 * <p>Describe the dialog with {@link CgFileDialog}, then show it here:</p>
 *
 * <pre>{@code
 * UiFileDialog.show(CgFileDialog.file().title("Choose a skin").filter("Pictures", "*.png"),
 *         chosen -> skin.load(chosen.get(0)));
 *
 * UiFileDialog.show(CgFileDialog.folder(), chosen -> export(chosen.get(0)));
 * UiFileDialog.show(CgFileDialog.files(), chosen -> chosen.forEach(this::add));
 * }</pre>
 *
 * <p>Offer the button only where there is a dialog:</p>
 *
 * <pre>{@code
 * browse.setEnabled(CgFileDialog.isAvailable());
 * }</pre>
 *
 * <ul>
 *   <li>Nothing is called when the player cancels, or where there is no dialog.</li>
 *   <li>Cancelling the returned future closes the dialog: do it when what asked goes away.</li>
 *   <li>The paths are on the player's computer, never a server's.</li>
 * </ul>
 */
public final class UiFileDialog {

    private UiFileDialog() {
    }

    public static CompletableFuture<List<String>> show(CgFileDialog dialog, Consumer<List<Path>> chosen) {
        CgJobLoop caller = JobScheduler.shared().loop();
        CompletableFuture<List<String>> answer = dialog.show();
        answer.thenAccept(paths -> {
            if (paths.isEmpty()) return;
            caller.post(() -> chosen.accept(paths.stream().map(path -> Paths.get(path)).collect(Collectors.toList())));
        });
        return answer;
    }
}
