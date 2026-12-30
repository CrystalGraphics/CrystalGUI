package com.crystalgui.workbench.preview;

import com.crystalgraphics.media.image.codec.CgImageFormat;
import com.crystalgui.core.async.Contributions;
import com.crystalgui.core.async.Owner;
import com.crystalgui.core.dispose.Disposable;
import com.crystalgui.document.Document;
import com.crystalgui.document.DocumentEditor;
import com.crystalgui.document.DocumentKind;
import com.crystalgui.fs.Resource;
import com.crystalgui.widget.media.UIAudio;
import com.crystalgui.widget.media.UIVideo;
import com.crystalgui.workbench.WorkbenchContext;

import java.util.List;

import javax.annotation.Nullable;

/** The previews every workbench has. The last one contributed for a file is the one it gets. */
public final class FilePreviews {

    /** The extensions that are a sound, and a film. */
    static final List<String> SOUNDS = List.of("wav", "flac", "mp3", "m4a", "aac", "ogg", "opus", "ac3", "eac3");
    static final List<String> FILMS = List.of("mp4", "m4v", "mov", "mkv", "webm", "avi", "m2ts", "m3u8");

    private static final FilePreviews PROCESS = new FilePreviews();

    private final Contributions<FilePreview> contributed =
            Contributions.of("file-previews", FilePreview::id, Contributions.Conflict.SHARED);

    private FilePreviews() {
        contribute(Owner.PROCESS, FilePreview.of("crystalgui:svg", "Drawing")
                .files(DocumentKind.FilePatterns.extension("svg")).view(PicturePreview::new));
        FilePreview pictures = FilePreview.of("crystalgui:picture", "Picture").view(PicturePreview::new);
        for (CgImageFormat format : CgImageFormat.values()) {
            for (String each : format.extensions()) pictures.files(DocumentKind.FilePatterns.extension(each));
        }
        contribute(Owner.PROCESS, pictures);
        FilePreview fonts = FilePreview.of("crystalgui:font", "Font").view(FontPreview::new);
        for (String each : new String[]{"ttf", "otf", "ttc", "otc", "woff", "woff2"}) {
            fonts.files(DocumentKind.FilePatterns.extension(each));
        }
        contribute(Owner.PROCESS, fonts);
        contribute(Owner.PROCESS, FilePreview.of("crystalgui:markdown", "Markdown")
                .files(DocumentKind.FilePatterns.extension("md"), DocumentKind.FilePatterns.extension("markdown"))
                .view(MarkdownPreview::new));
        contribute(Owner.PROCESS, FilePreview.of("crystalgui:html", "Page")
                .files(DocumentKind.FilePatterns.extension("html"), DocumentKind.FilePatterns.extension("htm"))
                .view(HtmlPreview::new));
        FilePreview sounds = FilePreview.of("crystalgui:sound", "Sound").streams()
                .view(document -> new MediaPreview(document, new UIAudio()));
        for (String each : SOUNDS) {
            sounds.files(DocumentKind.FilePatterns.extension(each));
        }
        contribute(Owner.PROCESS, sounds);
        FilePreview films = FilePreview.of("crystalgui:film", "Video").streams()
                .view(document -> new MediaPreview(document, new UIVideo().autoplay(true)));
        for (String each : FILMS) {
            films.files(DocumentKind.FilePatterns.extension(each));
        }
        contribute(Owner.PROCESS, films);
        // A material is a .yaml under a materials folder; any other .yaml is only text
        contribute(Owner.PROCESS, FilePreview.of("crystalgui:material", "Material")
                .files(DocumentKind.FilePatterns.extension("yaml"), DocumentKind.FilePatterns.extension("yml"),
                        DocumentKind.FilePatterns.extension("shader"))
                .where(resource -> resource.name().endsWith(".shader") || ("/" + resource.path()).contains("/materials/"))
                .view(MaterialPreview::new));
    }

    public static FilePreviews process() {
        return PROCESS;
    }

    /** Adds {@code preview} until the answer is disposed of or {@code owner} goes. */
    public Disposable contribute(Owner owner, FilePreview preview) {
        if (!preview.complete()) throw new IllegalArgumentException(preview.id() + " needs files(...) and view(...)");
        return contributed.add(owner, preview);
    }

    public void removeOwner(Owner owner) {
        contributed.removeOwner(owner);
    }

    @Nullable
    public FilePreview forResource(Resource resource) {
        List<FilePreview> all = contributed.all();
        for (int i = all.size() - 1; i >= 0; i--) if (all.get(i).matches(resource)) return all.get(i);
        return null;
    }

    /** The preview of an open file, or null where it has none. */
    @Nullable
    public DocumentEditor open(WorkbenchContext workbench, Document document) {
        FilePreview preview = forResource(document.resource());
        return preview == null ? null : preview.create(workbench, document);
    }
}
