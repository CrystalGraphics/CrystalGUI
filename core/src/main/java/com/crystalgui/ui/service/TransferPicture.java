package com.crystalgui.ui.service;

import com.crystalgraphics.media.image.frames.CgImageFrames;
import com.crystalgraphics.media.image.codec.CgDecodeRequest;
import com.crystalgraphics.media.image.codec.CgImageCodecs;
import com.crystalgraphics.media.image.codec.CgImageException;
import com.crystalgraphics.media.image.codec.png.CgPngEncoder;

import javax.annotation.Nullable;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * A picture on the clipboard: a screenshot, an image copied in a browser, or one copied here.
 *
 * <pre>{@code
 * // Copy a picture file's contents, converted off the frame
 * CgJob.run(context -> TransferPicture.ofFile(bytes).prepare())
 *      .then(picture -> UiClipboard.process().put(TransferData.of(picture)));
 *
 * // Paste one as a .png
 * UiClipboard.process().read(TransferPicture.class).then(picture -> { if (picture != null) save(picture.png()); });
 * }</pre>
 *
 * <ul>
 *   <li>{@link #png} and {@link #bitmap} convert on first use, which takes tens of milliseconds for a large one.</li>
 *   <li>A moving picture keeps its first frame.</li>
 * </ul>
 */
public final class TransferPicture {

    @Nullable
    private final byte[] file;
    @Nullable
    private byte[] png;
    @Nullable
    private byte[] bitmap;

    private TransferPicture(@Nullable byte[] file, @Nullable byte[] bitmap) {
        this.file = file;
        this.bitmap = bitmap;
        if (file != null && isPng(file)) png = file;
    }

    /** A picture from a file in any format the engine reads. The bytes must not change. */
    public static TransferPicture ofFile(byte[] file) {
        return new TransferPicture(file, null);
    }

    /** RGBA8 pixels, straight alpha, rows top first. */
    public static TransferPicture ofPixels(byte[] rgba, int width, int height) {
        byte[] bitmap = new byte[8 + width * height * 4];
        ByteBuffer.wrap(bitmap).order(ByteOrder.LITTLE_ENDIAN).putInt(width).putInt(height).put(rgba, 0, width * height * 4);
        return new TransferPicture(null, bitmap);
    }

    /** {@code CgClipboard.BITMAP}'s layout, or null where {@code bytes} are not one. */
    @Nullable
    static TransferPicture ofBitmap(byte[] bytes) {
        if (bytes.length < 8) return null;
        ByteBuffer header = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        int width = header.getInt(), height = header.getInt();
        if (width < 1 || height < 1 || (long) width * height * 4 != bytes.length - 8) return null;
        return new TransferPicture(null, bytes);
    }

    /** As a PNG file. Throws {@link IllegalArgumentException} where the file is not a picture. */
    public synchronized byte[] png() {
        if (png == null) {
            byte[] pixels = bitmap();
            ByteBuffer header = ByteBuffer.wrap(pixels).order(ByteOrder.LITTLE_ENDIAN);
            int width = header.getInt(), height = header.getInt();
            byte[] rgba = new byte[pixels.length - 8];
            header.get(rgba);
            png = CgPngEncoder.encode(rgba, width, height);
        }
        return png;
    }

    /** As {@code CgClipboard.BITMAP}. Throws {@link IllegalArgumentException} where the file is not a picture. */
    public synchronized byte[] bitmap() {
        if (bitmap == null) {
            try {
                CgImageFrames frames = CgImageCodecs.decode(file, CgDecodeRequest.of("clipboard")).frames();
                ByteBuffer pixels = frames.pixels(0).duplicate();
                byte[] rgba = new byte[pixels.remaining()];
                pixels.get(rgba);
                bitmap = ofPixels(rgba, frames.width(), frames.height()).bitmap;
            } catch (CgImageException e) {
                throw new IllegalArgumentException(e.getMessage(), e);
            }
        }
        return bitmap;
    }

    /** Converts both forms now, so the copy that follows does not. */
    public TransferPicture prepare() {
        png();
        bitmap();
        return this;
    }

    private static boolean isPng(byte[] file) {
        return file.length > 8 && (file[0] & 0xFF) == 0x89 && file[1] == 'P' && file[2] == 'N' && file[3] == 'G';
    }
}
