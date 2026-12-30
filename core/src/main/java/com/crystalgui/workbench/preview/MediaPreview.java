package com.crystalgui.workbench.preview;

import com.crystalgui.document.BytesDocumentModel;
import com.crystalgui.document.Document;
import com.crystalgui.document.DocumentEditor;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.media.UIMedia;

/** A sound or film file, playing. */
final class MediaPreview implements DocumentEditor {

    private final Document document;
    private final UIElement root = new UIElement();
    private final UIMedia media;

    MediaPreview(Document document, UIMedia media) {
        this.document = document;
        this.media = media;
        root.addClass("media-preview");
        root.append(media);
        read();
        root.whileConnected(() -> document.model().onChanged().connect(this::read));
    }

    private void read() {
        if (document.model() instanceof BytesDocumentModel file) media.source(document.resource().name(), file.bytes());
    }

    @Override
    public UIElement view() {
        return root;
    }
}
