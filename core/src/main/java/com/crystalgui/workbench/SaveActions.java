package com.crystalgui.workbench;

import java.nio.file.Path;
import com.crystalgraphics.job.reply.CgReplyError;
import com.crystalgui.core.notify.Notification;
import com.crystalgui.core.notify.Notifications;
import com.crystalgui.document.Document;
import com.crystalgui.document.DocumentState;
import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.project.SourceRoots;
import com.crystalgui.widget.display.SymbolIcon;
import com.crystalgui.fs.Resource;
import com.crystalgui.fs.client.WorkspaceClient;
import com.crystalgui.fs.client.WorkspaceDocuments;
import com.crystalgui.fs.protocol.FsError;
import com.crystalgui.render.image.CgUiImage;
import com.crystalgui.render.texture.asset.FileIconTheme;
import com.crystalgui.text.diff.ThreeWayMerge;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.overlay.Dialog;
import com.crystalgui.widget.overlay.Confirmation;
import com.crystalgui.widget.overlay.InputDialog;
import com.crystalgui.text.lang.SymbolInfo;
import com.crystalgui.workbench.decoration.FileDecoration;
import com.crystalgui.workbench.chrome.status.Breadcrumbs;
import com.crystalgui.workbench.diff.ConflictDialog;
import com.crystalgui.workbench.diff.MergeView;
import com.crystalgui.workbench.dock.DockArea;
import com.crystalgui.workbench.dock.layout.DockPanelRef;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;

/**
 * <b>Saving, and what happens when somebody else got there first</b> - plus the breadcrumb trail and the
 * presence phrasing that go with it.
 *
 * <p>The workbench's own collaborator behind Ctrl+S and the Save commands. {@link #saveActiveFile()} is
 * the ordinary path; when the server reports the file has changed since it was read, this is what opens
 * the three-way merge, and {@link #overwriteActiveFile()} is the deliberate "mine wins" the user can
 * choose from it.</p>
 *
 * <h3>A conflict is a decision, never a failure to report</h3>
 *
 * <p>A save that loses a race must not silently discard either side, so the merge view is offered with
 * the local text, the server's, and the common ancestor from local history. That is the whole reason a
 * save is more than a write.</p>
 *
 * <p>{@link #othersEditing} and {@link #othersViewing} live here for the same subject: they answer who
 * else is in the file you are about to write, which is what the presence entry shows and what the
 * conflict dialog names.</p>
 */
public final class SaveActions {

    private final Workbench workbench;

    public SaveActions(Workbench workbench) {
        this.workbench = workbench;
    }

    /**
     * The trail for whatever the active tab shows, <b>project file or not</b>.
     *
     * <p>It used to take a {@code CgPath}, which is null for every scheme but {@code project} — so a
     * decompiled class or a JDK source opened with no trail at all, in the one situation where "where am
     * I" is hardest to answer from the tab alone. A library resource carries the top-level binary name,
     * and a dotted name is already a path: splitting it gives exactly the package trail IntelliJ shows.</p>
     *
     * <p>Any other scheme falls back to a single crumb rather than nothing. A trail of one is thin, but it
     * is the file's own name in the place a reader looks for it, and it means adding a scheme never
     * silently removes the bar.</p>
     */
    List<Breadcrumbs.Crumb> trailFor(@Nullable Resource resource) {
        if (resource == null) return List.of();
        CgPath path = resource.asPath();
        if (path != null) return declaring(trailFor(path), resource);
        if (Resource.SCHEME_LIBRARY.equals(resource.scheme())) {
            return declaring(libraryTrail(resource.path()), resource);
        }
        if (LocalFiles.SCHEME.equals(resource.scheme())) {
            return declaring(diskTrail(LocalFiles.file(resource), false), resource);
        }
        String name = resource.path();
        int slash = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
        if (slash >= 0) name = name.substring(slash + 1);
        FileIconTheme theme = FileIconTheme.getDefault();
        return name.isEmpty() ? List.of()
                : declaring(List.of(new Breadcrumbs.Crumb(name, theme.imageFor(name, false, false),
                        theme.classFor(name, false))), resource);
    }

    /** Every folder down to {@code end}, outside the project, as this computer spells them. */
    List<Breadcrumbs.Crumb> diskTrail(Path end, boolean folderAtEnd) {
        FileIconTheme theme = FileIconTheme.getDefault();
        List<Breadcrumbs.Crumb> trail = new ArrayList<>();
        for (Path at = end; at != null; at = at.getParent()) {
            Path name = at.getFileName();
            String text = name != null ? name.toString() : at.toString().replace("\\", "");
            if (text.isEmpty()) continue;
            boolean folder = folderAtEnd || !trail.isEmpty();
            Path here = at;
            CgUiImage icon = folder ? theme.imageFor(text, true, false) : CgUiImage.findIcon(theme.iconFor(text, () -> here));
            trail.add(0, new Breadcrumbs.Crumb(text, icon, theme.classFor(text, folder)));
        }
        return trail;
    }

    /**
     * Gives the last crumb the glyph for what the file DECLARES, when anything can say.
     *
     * <p>A trail's leaf is the file you are in, and the tab above it already draws a class mark for
     * {@code Minecraft.java} while this drew the coffee cup every {@code .java} gets. Two answers to one
     * question, in two places a reader sees at once — which is the failure {@link SymbolIcon}'s javadoc
     * describes and the reason the tree and the tab strip both ask this rather than keeping a table.</p>
     *
     * <p>Asked HERE and not inside the three trail builders, because this is the only one of them holding
     * a {@link Resource} — a path and a binary name each name a place, and only a resource can be handed
     * to a provider. It is also the one call site, so the lookup happens once per tab change rather than
     * once per segment.</p>
     *
     * <p>Every step answers null happily: no provider, no symbol, or a symbol with no kind all leave the
     * file-type icon exactly as it was, which is still right for everything that is not a declaration.</p>
     */
    private List<Breadcrumbs.Crumb> declaring(List<Breadcrumbs.Crumb> trail, Resource resource) {
        if (trail.isEmpty()) return trail;
        SymbolInfo symbol = workbench.workspace.symbolOf(resource);
        FileDecoration decoration = workbench.decorations().resolve(resource.asPath(), false);
        boolean running = decoration != null && decoration.running();
        if (symbol == null && !running) return trail;
        List<Breadcrumbs.Crumb> out = new ArrayList<>(trail);
        Breadcrumbs.Crumb leaf = out.get(out.size() - 1);
        out.set(out.size() - 1,
                new Breadcrumbs.Crumb(leaf.text(), leaf.icon(), leaf.iconClass(), symbol, running));
        return out;
    }

    /**
     * A binary name as a trail: the packages, then the source file.
     *
     * <p>{@code java.util.concurrent.atomic.AtomicReference} becomes {@code java > util > concurrent >
     * atomic > AtomicReference.java}. The last segment gets {@code .java} appended <em>for the icon and
     * the colour only</em> — the theme keys both off an extension, and the tab beside it says the same
     * thing, so the trail matching it is what stops one reading as a different kind of file from the
     * other.</p>
     *
     * <p>The packages are marked {@code PACKAGE} outright rather than asked about. {@code roleOf} answers
     * from the project's source roots, and a library is by definition not in them — so asking returns
     * {@code FOLDER} and draws a folder against a package name.</p>
     */
    private List<Breadcrumbs.Crumb> libraryTrail(String binaryName) {
        if (binaryName.isEmpty()) return List.of();
        FileIconTheme theme = FileIconTheme.getDefault();
        String packageClass = SymbolIcon.classFor(SourceRoots.Role.PACKAGE);
        List<Breadcrumbs.Crumb> trail = new ArrayList<>();
        String[] parts = binaryName.split("\\.");
        for (int i = 0; i < parts.length; i++) {
            String part = parts[i];
            if (part.isEmpty()) continue;
            if (i == parts.length - 1) {
                // A NESTED CLASS IS ONE FILE. `Map$Entry` lives in `Map.java`, and a trail ending
                // `Entry.java` names a file that does not exist.
                String file = part.split("\\$")[0] + ".java";
                trail.add(new Breadcrumbs.Crumb(file, theme.imageFor(file, false, false),
                        theme.classFor(file, false)));
                break;
            }
            trail.add(new Breadcrumbs.Crumb(part, theme.imageFor(part, true, false), packageClass));
        }
        return trail;
    }

    /**
     * The project, then the path within it — which is what IntelliJ shows and what a bare path cannot say.
     *
     * <p>{@code segments()} is project-<em>relative</em>, so a file at the project root produced a
     * one-segment trail reading just {@code manifest.mf}: true, and useless, because the one thing a
     * breadcrumb is for is saying where among several places you are.</p>
     */
    List<Breadcrumbs.Crumb> trailFor(@Nullable CgPath path) {
        if (path == null) return List.of();
        if (path.isProjectRoot()) return folderTrail(path);
        List<Breadcrumbs.Crumb> trail = folderTrail(path.parent());
        FileIconTheme theme = FileIconTheme.getDefault();
        String name = path.name();
        Resource leaf = Resource.of(path);
        trail.add(new Breadcrumbs.Crumb(name,
                CgUiImage.findIcon(theme.iconFor(name, () -> workbench.workspace.diskPath(leaf))),
                theme.classFor(name, false)));
        return trail;
    }

    /** The project, then every folder down to {@code folder}, each drawn as what it is: module, source root, package. */
    List<Breadcrumbs.Crumb> folderTrail(CgPath folder) {
        List<Breadcrumbs.Crumb> trail = new ArrayList<>();
        FileIconTheme theme = FileIconTheme.getDefault();
        CgPath walked = CgPath.of(folder.project(), "");
        trail.add(directoryCrumb(folder.project(), walked, theme));
        for (String name : folder.segments()) {
            walked = walked.resolve(name);
            trail.add(directoryCrumb(name, walked, theme));
        }
        return trail;
    }

    /** Writes the active tab back. A stale write is reported distinctly — it has a recovery path. */
    public boolean saveActiveFile() {
        Resource target = workbench.activeResource();
        if (target == null) {
            Notifications.show(Notification.warning("No file tab active"));
            return false;
        }
        return save(target, () -> { });
    }

    /** Writes {@code target}, then runs {@code then}. False where nothing was issued or asked. */
    private boolean save(Resource target, Runnable then) {
        Document document = workbench.documents.get(target);
        if (document == null) return false;
        // Saving is where a conflict is decided
        if (document.state() == DocumentState.CONFLICTING) {
            askWhichVersionSurvives(target, document.model().encode());
            return true;
        }
        if (!document.state().isSaveable()) {
            Notifications.show(Notification.error("Refusing to save")
                    .withDetail(target.name() + " — " + document.state()));
            return false;
        }
        byte[] written = document.model().encode();
        workbench.documents.save(document)
                .then(ok -> {
                    saved(target);
                    then.run();
                })
                .onError(failure -> {
                    if (failure.is(FsError.CONFLICT)) {
                        askWhichVersionSurvives(target, written);
                        return;
                    }
                    Notifications.show(saveFailed(target, failure)
                            .withAction("Retry", () -> save(target, then)));
                });
        return true;
    }

    /**
     * The document is already marked saved by {@link WorkspaceDocuments#save} — <b>at the version the
     * bytes were taken</b>, not at the version it holds now, so an edit made while the write crossed the
     * wire leaves it dirty afterwards. This is only what the workbench has to do afterwards.
     */
    private void saved(Resource target) {
        // THE DISAGREEMENT IS OVER, whichever way it was resolved -- a successful write means this
        // buffer is now what the server holds. Leaving the mark would show a conflict badge on a file
        // that has none, which teaches people to ignore the badge.
        CgPath path = target.asPath();
        if (path != null) workbench.explorerBinding().forgetExternalChange(path);
        workbench.documentTabs.refreshTabTitles();
    }

    /**
     * Phase 5.6 — who else has this file open, phrased for a human.
     *
     * <p>{@code null} rather than an empty string when nobody is known, because the dialog omits the
     * whole line rather than drawing "nobody has it open" — which would be a claim, and the client cannot
     * make it: an empty presence list means <em>nothing has been said</em>, not that the file is
     * unoccupied.</p>
     *
     * <p><b>Who is EDITING, not who has it open.</b> That is the question that matters and the one
     * presence could not answer: two people found out they were both editing a file when the second one
     * saved and was refused. @see WorkspaceClient.Presence#whoIsEditing</p>
     */
    @Nullable
    public String othersEditing(@Nullable CgPath target) {
        // NOT A FILE, so nobody is editing it. A dock panel need not be about a path at all -- a
        // networked panel a server opened as a tab is the first one that is not, and this threw out of
        // the active-panel signal, which runs inside the click that activated the tab.
        if (target == null) return null;
        return phrase(workbench.workspace.presence().whoIsEditing(Resource.of(target)));
    }

    /**
     * Who else merely has it open, phrased the same way — <b>the softer half of presence</b>.
     *
     * <p>Somebody reading a file you are about to change is not a conflict and is still worth knowing,
     * and it is the only thing there is to say before anybody has typed.</p>
     */
    @Nullable
    public String othersViewing(@Nullable CgPath target) {
        if (target == null) return null;
        return phrase(workbench.workspace.presence().whoElseHasOpen(Resource.of(target)));
    }

    /**
     * {@code alice}, {@code alice and bob}, {@code alice and 3 others}.
     *
     * <p>Here rather than on the feature that draws it, because BOTH halves of presence are phrased and
     * the conflict dialog asks for one of them. A copy on each side is six lines that get fixed in one
     * of the two.</p>
     */
    @Nullable
    public static String phrase(List<String> people) {
        if (people.isEmpty()) return null;
        if (people.size() == 1) return people.get(0);
        if (people.size() == 2) return people.get(0) + " and " + people.get(1);
        return people.get(0) + " and " + (people.size() - 1) + " others";
    }

    private void askWhichVersionSurvives(Resource target, byte[] written) {
        // CAPTURED BEFORE ANYTHING READS: finishRead overwrites cachedContent with whatever the server
        // now holds, so a base fetched after the read is the SERVER version wearing the name of the
        // ancestor -- and a three-way merge against that reports every one of my own edits as a conflict.
        // THE LAST VERSION THIS CLIENT WROTE, which is what a common ancestor IS. Read from the local
        // history rather than from a content cache: a cache is overwritten by whatever the server now
        // holds, so a base fetched after the conflicting read is THEIRS wearing the ancestor's name --
        // and a three-way merge against that reports every one of my own edits as a conflict.
        byte[] base = workbench.workspace.history() == null
                ? null : workbench.workspace.history().mergeBase(target);
        ConflictDialog.ask(workbench, target, othersEditing(target.asPath()),
                () -> overwrite(target, written),
                () -> takeTheirs(target),
                // No base, no merge. A file that was never read has no common ancestor, and offering the
                // option and then failing is worse than not offering it.
                base == null ? null : () -> openMerge(target, written, base));
    }

    /**
     * Fetches the server's current copy and opens a three-way merge over it.
     *
     * <p>The read is what makes this asynchronous: {@code written} and {@code base} are both already in
     * hand, and only <em>theirs</em> has to come off the wire.</p>
     */
    private void takeTheirs(Resource target) {
        Document document = workbench.documents.get(target);
        if (document != null) workbench.documents.revert(document).then(ok -> saved(target));
    }

    private void openMerge(Resource target, byte[] written, byte[] base) {
        workbench.workspace.read(target)
                .then(theirs -> showMerge(target, base, written, theirs.bytes()))
                .onError(failure -> Notifications.show(saveFailed(target, failure)));
    }

    private void showMerge(Resource target, byte[] base, byte[] mine, byte[] theirs) {
        UIDocument window = workbench.document();
        if (window == null) return;

        ThreeWayMerge merge = ThreeWayMerge.of(workbench.text(base), workbench.text(mine), workbench.text(theirs));
        MergeView view = new MergeView(merge);

        Dialog dialog = new Dialog("Merge " + target.name());
        dialog.getContent().append(view);

        UIElement actions = new UIElement();
        actions.addClass(InputDialog.ACTIONS_CLASS);
        dialog.getContent().append(actions);

        Button apply = new Button("Save merged");
        Button cancel = new Button("Cancel");
        actions.append(apply);
        actions.append(cancel);

        // GATED ON EVERY CONFLICT HAVING BEEN DECIDED, not on there being none. An undecided conflict
        // still produces text -- it defaults to mine -- so an ungated button would write a merge nobody
        // read and it would look like it worked.
        Runnable syncEnabled = () -> {
            boolean ready = view.isResolved();
            apply.setEnabled(ready);
            apply.setHitTest(ready);
        };
        view.onChanged.connect(syncEnabled);
        syncEnabled.run();

        apply.onPressed.connect(() -> {
            String merged = view.mergedText();
            dialog.close();
            overwrite(target, merged.getBytes(StandardCharsets.UTF_8));
        });
        cancel.onPressed.connect(dialog::close);

        window.addOverlay(dialog, workbench);
        dialog.removeWhenClosed();
        dialog.showModal();
        window.focus().requestFocus(cancel);
    }

    /**
     * <b>Keep mine</b> — writes the active file over whatever the server holds.
     *
     * <p>Named rather than left inline inside the conflict handler, because it is one of the three
     * answers {@code ConflictDialog} offers and the only one with no other way to reach it. A branch that
     * exists only inside a modal's callback cannot be tested without driving the modal, which is how a
     * resolution path ends up being the one nobody checks.</p>
     */
    public boolean overwriteActiveFile() {
        Resource target = workbench.activeResource();
        if (target == null) return false;
        Document document = workbench.documents.get(target);
        if (document == null || !document.state().isSaveable()) return false;
        overwrite(target, document.model().encode());
        return true;
    }

    private void overwrite(Resource target, byte[] written) {
        Document document = workbench.documents.get(target);
        if (document == null) return;
        workbench.documents.save(document, WorkspaceDocuments.SaveReason.EXPLICIT, true)
                .then(ok -> saved(target))
                .onError(
                // A SECOND failure is not another conflict -- overwrite carries no etag, so it cannot be
                // refused as stale. Anything arriving here is a real error and belongs on the ordinary
                // path rather than reopening the question.
                again -> Notifications.show(saveFailed(target, again)));
    }

    /**
     * The two failures a read or a write raises, phrased once.
     *
     * <p>Returned rather than shown, so a caller can add the action it knows about — retrying an open
     * means something different from retrying a save.</p>
     */
    public static Notification openFailed(Resource resource, CgReplyError failure) {
        return Notification.error("Open failed")
                .withDetail(resource.name() + " — " + failure.detail());
    }

    /** @see #openFailed */
    private static Notification saveFailed(Resource path, CgReplyError failure) {
        return Notification.error("Save failed").withDetail(path.name() + " — " + failure.detail());
    }

    /**
     * Whether this open file has changes that are not on disk.
     *
     * <p>Compared against the bytes last read or written rather than counted from edit events: a counter
     * says "modified" after a change <em>and its undo</em>, which is exactly the state somebody is in when
     * they close a tab and get asked to save a file identical to the one already there.</p>
     *
     * <p>False for a file that is not open, and false for one whose document refused to load it. Encoding
     * <p><b>A version comparison, never an encode-and-compare.</b> {@code version() != savedVersion()} is
     * the whole test: monotonic, so it cannot be fooled by a change and its undo landing back on the same
     * bytes, and free, where the comparison it replaces serialised every open document once a frame.</p>
     */
    public boolean isDirty(CgPath path) {
        Document document = workbench.documents.get(Resource.of(path));
        return document != null && document.isDirty();
    }

    /**
     * One directory crumb, wearing the glyph for what that directory IS.
     *
     * <p>The drawable is the theme's folder, and the class is what replaces it: {@code noderole-*} is a
     * stylesheet rule and the drawable is written at DEFAULT origin, so the rule wins wherever one
     * matches and the folder stands in where none does. The same arrangement {@code FilesRenderer} uses,
     * and deliberately the same class vocabulary -- a package in the tree and a package in the trail
     * cannot drift into two different pictures if there is only one rule.</p>
     */
    private Breadcrumbs.Crumb directoryCrumb(String name, CgPath at, FileIconTheme theme) {
        SourceRoots.Role role = workbench.projectListing().roleOf(at);
        return new Breadcrumbs.Crumb(name, theme.imageFor(name, true, false),
                SymbolIcon.classFor(role));
    }

    /** Every open file with unsaved changes, in no particular order. */
    public List<CgPath> unsavedFiles() {
        List<CgPath> dirty = new ArrayList<>();
        for (Document document : workbench.documents.dirty()) {
            CgPath path = document.resource().asPath();
            if (path != null) dirty.add(path);
        }
        return dirty;
    }

    /**
     * Writes every modified file.
     *
     * <p>Issued per file rather than as one call, because they succeed and fail separately — the same
     * reasoning the drop and the paste follow. No undo grouping, though: saving is not an edit, and it is
     * not on the undo stack at all.</p>
     *
     * @return how many writes were issued
     */
    public int saveAll() {
        int issued = 0;
        for (Document document : workbench.documents.dirty()) {
            Resource resource = document.resource();
            if (workbench.workspace.isReadOnly(resource)) continue;
            issued++;
            workbench.documents.save(document)
                    .then(ok -> workbench.documentTabs.refreshTabTitles())
                    .onError(failure -> Notifications.show(saveFailed(resource, failure)));
        }
        if (issued == 0) Notifications.show(Notification.info("Nothing to save"));
        return issued;
    }

    /**
     * Whether {@code panel} may close now, asking the user first when it would discard unsaved work.
     *
     * <p>Returns <b>false</b> for a modified file and puts up a prompt, rather than trying to answer
     * "yes, eventually": the prompt is asynchronous, so there is no answer to give at the moment the dock
     * asks. Confirming closes through {@link DockArea#closePanelDiscarding}, which skips this guard —
     * without that it would ask again, forever.</p>
     *
     * <p>Only files are guarded. A tool panel — the tree, Problems — holds nothing that is not on disk, and
     * asking about it would train the answer out of the user by the time it matters.</p>
     */
    boolean confirmClose(DockPanelRef panel) {
        String state = panel.state(Workbench.PATH_STATE, "");
        if (state.isEmpty()) return true;
        Resource resource = Resource.parse(state);
        Document document = workbench.documents.get(resource);
        if (document == null || !document.isDirty()) return true;
        // ANOTHER PANE STILL SHOWS IT, and the unsaved work with it: closing one of two views discards nothing.
        int shown = 0;
        for (DockPanelRef open : workbench.dock.allPanels()) {
            if (open.equals(panel)) shown++;
        }
        if (shown > 1) return true;

        SymbolIcon icon = new SymbolIcon();
        icon.showFile(resource.name(), workbench.workspace.symbolOf(resource), workbench.workspace.diskPath(resource));
        new Confirmation("Save changes to " + resource.name() + "?")
                .icon(icon)
                .detail("Your changes will be lost if you don't save them.")
                .answer("Don't Save", () -> {
                    workbench.documents.discardOnClose(resource);
                    workbench.dock.closePanelDiscarding(panel);
                })
                // Closed only once it is written: a save that fails leaves the tab and its changes
                .primary("Save", () -> save(resource, () -> workbench.dock.closePanelDiscarding(panel)))
                .open(workbench);
        return false;
    }

}
