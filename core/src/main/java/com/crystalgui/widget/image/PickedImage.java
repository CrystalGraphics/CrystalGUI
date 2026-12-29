package com.crystalgui.widget.image;

import java.util.Base64;

/**
 * The picture an {@link ImagePicker} ended with, as a file ready to be written.
 *
 * <pre>{@code
 * picker.onPicked.connect(picked -> files.write("icon." + picked.extension(), picked.bytes()));
 * UIImage preview = new UIImage(picked.address());
 * }</pre>
 *
 * @param extension {@code png}, {@code jpg}, {@code gif}, {@code webp}, {@code bmp} or {@code svg}
 * @param bytes     the file. Not to be changed
 */
public record PickedImage(String extension, byte[] bytes) {

    /** As a {@code data:} address, for showing it. */
    public String address() {
        String type = switch (extension) {
            case "svg" -> "svg+xml";
            case "jpg" -> "jpeg";
            case "apng" -> "png";
            default -> extension;
        };
        return "data:image/" + type + ";base64," + Base64.getEncoder().encodeToString(bytes);
    }
}
