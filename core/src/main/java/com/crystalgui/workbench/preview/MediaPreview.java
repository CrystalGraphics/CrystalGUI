package com.crystalgui.workbench.preview;

import com.crystalgui.document.BytesDocumentModel;
import com.crystalgui.document.Document;
import com.crystalgui.document.DocumentEditor;
import com.crystalgui.document.FileDocumentModel;
import com.crystalgraphics.media.CgMediaPlayer;
import com.crystalgraphics.serialization.CgStateMap;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.composite.ActionButton;
import com.crystalgui.widget.media.UIMedia;
import com.crystalgui.widget.media.UIVideo;
import com.crystalgui.widget.text.UIText;
import com.crystalgui.workbench.OpenInCommands;
import com.crystalgui.workbench.editor.BinaryFileView;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/**
 * A sound or film file, playing, under what it is: its picture's size, its type and its size, and a way to open it
 * elsewhere.
 */
final class MediaPreview implements DocumentEditor {

    private final Document document;
    private final UIElement root = new UIElement();
    private final UIMedia media;
    private final UIText info = new UIText("");
    private long bytes;

    MediaPreview(Document document, UIMedia media) {
        this.document = document;
        this.media = media;
        root.addClass("media-preview");
        UIElement header = new UIElement();
        header.addClass("media-preview-header");
        info.addClass("media-preview-details");
        ActionButton open = ActionButton.command(OpenInCommands.APPLICATION).context(root);
        open.setText("Open in Associated Application");
        header.append(info, open);
        root.append(header, media);
        root.onConnected(() -> {
            UIDocument window = root.document();
            if (window != null) window.scheduler().every(root, seconds -> tell());
        });
        read();
        root.whileConnected(() -> document.model().onChanged().connect(this::read));
    }

    private void read() {
        if (document.model() instanceof FileDocumentModel streamed) {
            bytes = streamed.file().toFile().length();
            media.source(streamed.file());
        } else if (document.model() instanceof BytesDocumentModel file) {
            bytes = file.bytes().length;
            media.source(document.resource().name(), file.bytes());
        }
    }

    private void tell() {
        if (root.box() == null) return;
        CgMediaPlayer player = media.player();
        String size = player != null && player.videoWidth() > 0 ? player.videoWidth() + " × " + player.videoHeight() + "   " : "";
        double rate = player == null || !player.hasVideo() ? 0 : player.frameRate();
        if (rate > 0) size += new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.ROOT)).format(rate) + " fps   ";
        if (player != null && !player.videoTracks().isEmpty()) size += codec(player.videoTracks().get(0).codec()) + "   ";
        String now = size + document.resource().extension().toUpperCase(Locale.ROOT) + "   " + BinaryFileView.size(bytes);
        if (!now.equals(info.getText())) info.setText(now);
    }

    /** A codec's name as people write it. */
    private static String codec(String name) {
        return switch (name) {
            case "h264" -> "H.264";
            case "hevc" -> "H.265";
            default -> name.toUpperCase(Locale.ROOT);
        };
    }

    /** A film picked in the tree starts; a sound waits to be played. */
    @Override
    public void chosen() {
        if (media instanceof UIVideo) media.play();
    }

    @Override
    public <T> void writeViewState(CgStateMap<T> out) {
        media.writeViewState(out);
    }

    @Override
    public <T> void readViewState(CgStateMap<T> in) {
        media.readViewState(in);
    }

    @Override
    public UIElement view() {
        return root;
    }
}
