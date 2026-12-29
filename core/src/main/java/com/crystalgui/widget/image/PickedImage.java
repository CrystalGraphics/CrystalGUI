package com.crystalgui.widget.image;

import com.crystalgraphics.media.image.codec.CgImageTypes;
import java.util.Base64;

/**
 * The picture an {@link ImagePicker} ended with, as a file ready to be written.
 *
 * <pre>{@code
 * picker.onPicked.connect(picked -> files.write("icon." + picked.extension(), picked.bytes()));
 * UIImage preview = new UIImage(picked.address());
 * }</pre>
 *
 * @param extension one of {@link CgImageTypes#extensions()}
 * @param bytes     the file. Not to be changed
 */
public record PickedImage(String extension, byte[] bytes) {

    /** As a {@code data:} address, for showing it. */
    public String address() {
        return "data:" + CgImageTypes.mimeTypeOfExtension(extension) + ";base64," + Base64.getEncoder().encodeToString(bytes);
    }
}
