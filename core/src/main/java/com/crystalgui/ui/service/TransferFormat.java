package com.crystalgui.ui.service;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import javax.annotation.Nullable;

/**
 * How a Java type is carried on the system clipboard: the formats that hold it, and the bytes each way. A type with one
 * registered pastes from other programs, and its copies reach them.
 *
 * <pre>{@code
 * public final class ColourFormat implements TransferFormat<Colour> {
 *     public Class<Colour> type() { return Colour.class; }
 *     public List<String> formats() { return List.of(CgClipboard.TEXT); }
 *     public void write(Colour colour, Map<String, byte[]> forms) {
 *         forms.putIfAbsent(CgClipboard.TEXT, colour.hex().getBytes(StandardCharsets.UTF_8));
 *     }
 *     public Colour read(Function<String, byte[]> clipboard) {
 *         byte[] text = clipboard.apply(CgClipboard.TEXT);
 *         return text == null ? null : Colour.parse(new String(text, StandardCharsets.UTF_8));   // null: not a colour
 *     }
 * }
 *
 * UiClipboard.register(new ColourFormat());
 * }</pre>
 *
 * <ul>
 *   <li>{@link #formats} is what {@code PasteEvent.has} goes by, so it can answer true where {@link #read} then
 *       finds nothing, as for text that is not a colour.</li>
 *   <li>Write a fallback form with {@code putIfAbsent}: the copy may have given its own.</li>
 * </ul>
 */
public interface TransferFormat<T> {

    Class<T> type();

    /** The formats, by MIME name, whose presence means this type may be there. */
    List<String> formats();

    /** Adds this value's forms to a copy. */
    void write(T value, Map<String, byte[]> forms);

    /** The value in the clipboard, or null. {@code clipboard} answers a format's bytes, or null. */
    @Nullable
    T read(Function<String, byte[]> clipboard);
}
