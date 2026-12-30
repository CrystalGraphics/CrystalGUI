package com.crystalgui.workbench;

import com.crystalgraphics.job.CgJobKey;
import com.crystalgraphics.job.CgJobLane;
import com.crystalgui.core.async.JobScheduler;
import com.crystalgui.core.notify.Notification;
import com.crystalgui.core.notify.Notifications;
import com.crystalgui.ui.service.LinkedPicture;
import com.crystalgui.ui.service.TransferFiles;

import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;

/**
 * A pasted picture, film or sound address as a file, so whatever takes pasted files takes it: it is downloaded, written beside the
 * clipboard's other temporary files and handed on. A refusal is a notification.
 *
 * <pre>{@code
 * if (LinkedPicture.is(text)) LinkedFiles.fetch(text, files -> FilePaste.open(workbench, files));
 * }</pre>
 */
public final class LinkedFiles {

    private LinkedFiles() {
    }

    /** {@code then} runs with the one file, during the scheduler's drain; not where it failed or was cancelled. */
    public static void fetch(String link, Consumer<TransferFiles> then) {
        LinkedPicture.fetchFile(CgJobKey.of(new Object(), "linked-picture"), link,
                picture -> JobScheduler.shared()
                        .job(CgJobKey.of(new Object(), "linked-file"), CgJobLane.INTERACTIVE, context -> {
                            List<Path> written = ClipboardFiles.write(
                                    List.of(new ClipboardFiles.Item(picture.fileName(), picture.file())), context);
                            return new TransferFiles(written, false);
                        })
                        .onDone(then)
                        .submit(),
                why -> Notifications.show(Notification.warning(why).withDetail(shortened(link))));
    }

    private static String shortened(String link) {
        return link.length() <= 120 ? link : link.substring(0, 119) + "\u2026";
    }
}
