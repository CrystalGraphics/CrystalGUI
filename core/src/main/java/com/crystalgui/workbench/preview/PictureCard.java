package com.crystalgui.workbench.preview;

import com.crystalgraphics.media.image.CgImage;
import com.crystalgraphics.svg.SvgPicture;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.text.UIText;
import com.crystalgui.workbench.editor.BinaryFileView;

import java.util.Locale;
import java.util.function.Supplier;

import javax.annotation.Nullable;

/** A picture and its size, for a hover: a small one enlarged, a big one shrunk. It lets go of the picture when it closes. */
final class PictureCard extends UIElement {

    static final String CLASS = "picture-card";
    static final String INFO_CLASS = "picture-info";

    private static final float LARGEST = 300f, SMALL = 128f;

    private final PictureElement picture = new PictureElement(null);
    private final UIText info = new UIText("");
    private final String about;
    private boolean sized;

    /** @param open makes the picture, once this is on screen: one nobody waited for is never read */
    PictureCard(@Nullable SvgPicture drawing, Supplier<CgImage> open, String extension, int bytes) {
        addClass(CLASS);
        info.addClass(INFO_CLASS);
        about = "   " + extension.toUpperCase(Locale.ROOT) + "   " + BinaryFileView.size(bytes);
        append(picture, info);
        onConnected(() -> {
            picture.show(drawing, drawing == null ? open.get() : null);
            size();
            document().scheduler().every(this, delta -> size());
        });
    }

    /** Once the picture says how big it is, which one of pixels does when it is read. */
    private void size() {
        float w = picture.pictureWidth(), h = picture.pictureHeight();
        if (sized || w <= 0f || h <= 0f) return;
        sized = true;
        float scale = Math.min(PictureCanvas.firstZoom(w, h, SMALL), Math.min(LARGEST / w, LARGEST / h));
        picture.layout(l -> l.width(w * scale).height(h * scale));
        info.setText(Math.round(w) + " × " + Math.round(h) + about);
    }

    @Override
    protected void disconnected() {
        super.disconnected();
        picture.show(null, null);
    }
}
