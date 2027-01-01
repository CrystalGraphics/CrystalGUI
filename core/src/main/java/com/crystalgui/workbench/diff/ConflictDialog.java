package com.crystalgui.workbench.diff;

import com.crystalgui.widget.display.SymbolIcon;
import com.crystalgui.fs.Resource;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.overlay.Confirmation;

import javax.annotation.Nullable;

/**
 * Somebody else changed this file. Which version survives?
 *
 * <h3>Why this is a modal dialog</h3>
 *
 * <p>The protocol half comes first: a write against a file that moved is <b>refused rather than
 * merged</b>, and {@code FsError.actualEtag} carries what the file now holds. Merging is a decision
 * with a UI attached and does not belong in a write path — this is that UI.</p>
 *
 * <p>A notification would not do. It <b>fades</b>, so a user who was not looking takes the default, and
 * the default here is "your save silently did not happen". A conflict is one of the few moments in an
 * editor where every route loses something, and that earns the interruption: the whole argument against
 * modals is that they interrupt, and this is the case where interrupting is the point.</p>
 *
 * <h3>What each answer destroys</h3>
 *
 * <table>
 *   <tr><th>Choice</th><th>What it destroys</th></tr>
 *   <tr><td><b>Merge</b></td><td>Nothing until the merge is saved. Focused where it is offered</td></tr>
 *   <tr><td><b>Keep mine</b></td><td>Their changes</td></tr>
 *   <tr><td><b>Take theirs</b></td><td>Your unsaved edits</td></tr>
 *   <tr><td><b>Cancel</b></td><td>Nothing; the file stays modified. Focused where there is no merge</td></tr>
 * </table>
 *
 * <p>Both destructive choices take a deliberate click: neither is one keystroke away, and Escape cancels.</p>
 */
public final class ConflictDialog {

    public static final String CLASS = "conflict-dialog";

    private ConflictDialog() {
    }

    /**
     * Asks which version survives.
     *
     * @param from        anything attached to the window this should open over
     * @param icon        the file's icon, as its row has it
     * @param path        the file that moved under us
     * @param otherEditor who else has it open, or {@code null} when nobody knows. Presence data — see
     *                    {@code WorkspacePresence}. A conflict with a name on it is a thing that happened;
     *                    a conflict without one is the file mysteriously changing by itself, which is the
     *                    same information and reads as a bug
     * @param onKeepMine  overwrite the server's copy with what is on screen
     * @param onTakeTheirs discard the unsaved edits and reload
     */
    public static void ask(@Nullable UIElement from, SymbolIcon icon, Resource path, @Nullable String otherEditor,
                           Runnable onKeepMine, Runnable onTakeTheirs) {
        ask(from, icon, path, otherEditor, onKeepMine, onTakeTheirs, null);
    }

    /**
     * As above, plus the third answer: <b>merge them</b>.
     *
     * <p>The other two are both destructive and the choice between them is made blind — a person is asked
     * which version survives without being shown what either one says. Most of the time neither answer is
     * the one they want, because the two sets of edits are in different parts of the file and both should
     * live. That is what {@code onMerge} opens.</p>
     *
     * @param onMerge opens a merge over the two versions, or {@code null} where there is no base to merge
     *                against — a file that was never read has no common ancestor, so the option is omitted
     *                rather than offered and then refused
     */
    public static void ask(@Nullable UIElement from, SymbolIcon icon, Resource path, @Nullable String otherEditor,
                           Runnable onKeepMine, Runnable onTakeTheirs, @Nullable Runnable onMerge) {
        // Without a window there is nowhere to ask, and either default would destroy something: the save stays refused
        if (from == null || from.document() == null) return;

        String cost = "Keeping yours overwrites it. Taking theirs discards your unsaved edits.";
        boolean named = otherEditor != null && !otherEditor.isEmpty();
        Confirmation asked = new Confirmation(path.name() + (path.isProject() ? " changed on the server" : " changed on disk"))
                .icon(icon)
                .styled(CLASS)
                .detail(named ? otherEditor + " has it open.\n" + cost : cost)
                .answer("Keep mine", onKeepMine)
                .answer("Take theirs", onTakeTheirs);
        if (onMerge != null) asked.primary("Merge\u2026", onMerge);
        asked.open(from);
    }
}
