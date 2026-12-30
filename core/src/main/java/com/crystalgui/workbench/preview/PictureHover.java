package com.crystalgui.workbench.preview;

import com.crystalgraphics.media.image.codec.CgImageTypes;
import com.crystalgraphics.media.image.CgImages;
import com.crystalgraphics.job.CgJobKey;
import com.crystalgraphics.job.CgJobLane;
import com.crystalgraphics.svg.SvgPicture;
import com.crystalgraphics.util.io.CgIO;
import com.crystalgui.core.async.JobScheduler;
import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.Resource;
import com.crystalgui.fs.project.SourceRoots;
import com.crystalgui.text.Rope;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.fs.protocol.FsMessages;
import com.crystalgui.fs.client.ProjectCopy;
import com.crystalgui.widget.media.UIAudio;
import com.crystalgui.widget.media.UIMedia;
import com.crystalgui.widget.media.UIVideo;
import com.crystalgui.widget.texteditor.doc.HoverCards;
import com.crystalgui.workbench.LocalFiles;
import com.crystalgui.workbench.Workbench;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.regex.Pattern;

import javax.annotation.Nullable;

/**
 * The picture, film or sound some text names, shown while the pointer rests on it, in any language.
 *
 * <pre>
 * background-image: url("card.png");          a file beside this one, or from the project's resources
 * new SvgElement("mymod:ui/potion.svg")       a mod's, the game's or a project's own, by its address
 * .icon("&#64;orrery:orrery")                     an icon, by its name in ui/icons
 * </pre>
 *
 * <p>A file open here is shown with its unsaved edits. An address on the web isn't: resting on one would fetch it.</p>
 */
public final class PictureHover implements HoverCards {

    /** What comes before an icon's name, in CSS and in Java. */
    private static final Pattern ICON = Pattern.compile("(?i)\\bicon\\(\\s*[\"']?$");
    private static final Pattern ICON_NAME = Pattern.compile("@?[a-z0-9_.-]+:[a-z0-9_./-]+");
    /** A longer line is a file with no lines in it, such as a minified one. */
    private static final int LONGEST_LINE = 10_000;

    private final Workbench workbench;
    private final Resource file;

    public PictureHover(Workbench workbench, Resource file) {
        this.workbench = workbench;
        this.file = file;
    }

    @Override
    @Nullable
    public Card at(Rope text, int offset) {
        int row = text.offsetToPoint(offset).row();
        int start = text.lineStartOffset(row);
        if (text.lineEndOffset(row) - start > LONGEST_LINE) return null;
        String line = text.line(row);
        int from = Math.min(offset - start, line.length()), to = from;
        while (from > 0 && inAddress(line.charAt(from - 1))) from--;
        while (to < line.length() && inAddress(line.charAt(to))) to++;
        if (from == to) return null;
        String address = line.substring(from, to);
        boolean icon = ICON.matcher(line.substring(0, from)).find() && ICON_NAME.matcher(address).matches();
        boolean media = isFilm(address) || isSound(address);
        if (!icon && !media && !CgImageTypes.isPicture(address)) return null;
        String named = icon ? address.replaceFirst(":", ":ui/icons/") + ".svg" : address;

        int colon = named.indexOf(':');
        if (colon >= 0 && (colon + 1 == named.length() || named.startsWith("//", colon + 1))) return null;
        CgPath path = colon < 0 ? beside(named) : ofProject(named.substring(0, colon), named.substring(colon + 1));
        Path outside = colon < 0 ? LocalFiles.beside(file, named) : null;
        if (path == null && colon < 0 && outside == null) return null;
        return new Card(start + from, ready -> load(path, outside, named, ready));
    }

    private static boolean inAddress(char c) {
        return Character.isLetterOrDigit(c) || "_-./:@$~%+".indexOf(c) >= 0;
    }

    private static boolean isFilm(String address) {
        return FilePreviews.FILMS.contains(extensionOf(address));
    }

    private static boolean isSound(String address) {
        return FilePreviews.SOUNDS.contains(extensionOf(address));
    }

    private static String extensionOf(String address) {
        return address.substring(address.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
    }

    /** A file in this project that {@code relative} can mean: from this one's folder, its resources, or the project. */
    @Nullable
    private CgPath beside(String relative) {
        CgPath here = file.asPath();
        if (here == null) return null;
        CgPath root = CgPath.of(here.project(), "");
        for (CgPath from : new CgPath[] {here.parent(), root.resolve(SourceRoots.RESOURCES), root}) {
            if (from == null) continue;
            CgPath found;
            try {
                found = from.resolve(relative);
            } catch (IllegalArgumentException outside) {
                continue;
            }
            if (workbench.sourceIndex().crawledFiles().contains(found) || workbench.sourceIndex().unsavedText(found) != null) return found;
        }
        return null;
    }

    /** Where this project's own address is, whose files may be on another computer; null for anyone else's. */
    @Nullable
    private CgPath ofProject(String space, String path) {
        CgPath here = file.asPath();
        return here == null || !space.equals(CgIO.projectNamespace(here.project())) ? null
                : CgPath.of(here.project(), SourceRoots.RESOURCES).resolve(path);
    }

    private void load(@Nullable CgPath path, @Nullable Path outside, String address, Consumer<UIElement> ready) {
        if (isFilm(address) || isSound(address)) {
            play(path, outside, address, ready);
            return;
        }
        if (outside != null) {
            workbench.workspace.read(LocalFiles.resource(outside)).then(found -> read(address, found.bytes(), ready));
            return;
        }
        String unsaved = path == null ? null : workbench.sourceIndex().unsavedText(path);
        if (unsaved != null) read(address, unsaved.getBytes(StandardCharsets.UTF_8), ready);
        else if (path != null) workbench.workspace.read(Resource.of(path)).then(found -> read(address, found.bytes(), ready));
        else read(address, null, ready);
    }

    /** A project's file is read whole to be played, so a bigger one has no card. */
    private static final long LARGEST_READ = 32L << 20;

    /** A file on this computer and a resource stream; a project's file is read. */
    private void play(@Nullable CgPath path, @Nullable Path outside, String address, Consumer<UIElement> ready) {
        UIMedia media = isFilm(address) ? new UIVideo() : new UIAudio();
        String extension = extensionOf(address);
        if (path == null) {
            String at = outside == null ? address : outside.toAbsolutePath().toString().replace('\\', '/');
            ready.accept(new MediaCard(media, each -> each.src(at), extension, 0));
            return;
        }
        ProjectCopy copy = workbench.workspace.copy(path.project());
        FsMessages.TreeEntry entry = copy == null ? null : copy.entry(path.path());
        if (entry != null && entry.size() > LARGEST_READ) return;
        String name = address.substring(Math.max(address.lastIndexOf('/'), address.lastIndexOf(':')) + 1);
        workbench.workspace.read(Resource.of(path)).then(found -> ready.accept(
                new MediaCard(media, each -> each.source(name, found.bytes()), extension, found.bytes().length)));
    }

    /** What a job hands back: the picture's bytes, and what is drawn where it is a drawing. */
    private record Found(byte[] bytes, @Nullable SvgPicture drawing) {
    }

    private void read(String address, @Nullable byte[] known, Consumer<UIElement> ready) {
        String extension = extensionOf(address);
        JobScheduler.shared().job(CgJobKey.of(this, "read"), CgJobLane.LATENCY, ctx -> find(address, known)).onDone(found -> {
            if (found == null) return;
            ready.accept(new PictureCard(found.drawing(), () -> CgImages.of(address, found.bytes()), extension,
                    found.bytes().length));
        }).submit();
    }

    /** Null for one that isn't there or can't be read, which shows nothing. */
    @Nullable
    private static Found find(String address, @Nullable byte[] known) {
        try {
            byte[] bytes = known;
            if (bytes == null) {
                try (InputStream in = CgIO.openStream(address)) {
                    if (in == null) return null;
                    bytes = in.readAllBytes();
                }
            }
            if (!CgImageTypes.isSvg(address)) return new Found(bytes, null);
            return new Found(bytes, SvgPicture.draft(new String(bytes, StandardCharsets.UTF_8), address.indexOf(':') < 0 ? null : address));
        } catch (Exception missing) {
            return null;
        }
    }
}
