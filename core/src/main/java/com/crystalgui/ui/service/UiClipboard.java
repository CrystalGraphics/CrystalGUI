package com.crystalgui.ui.service;

import com.crystalgraphics.media.image.CgImages;
import com.crystalgraphics.job.CgHostThread;
import com.crystalgraphics.job.CgJobKey;
import com.crystalgraphics.job.CgJobLane;
import com.crystalgui.core.async.JobScheduler;
import com.crystalgraphics.job.reply.CgReply;
import com.crystalgraphics.platform.input.CgClipboard;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.event.CopyEvent;
import com.crystalgui.ui.event.CutEvent;
import com.crystalgui.ui.event.PasteEvent;
import com.crystalgui.ui.event.UIEvent;

import javax.annotation.Nullable;
import java.nio.file.Path;
import java.util.function.Function;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * CrystalGUI's copy and paste: what widgets and applications use. It carries Java values rather than bytes: a value
 * is written to the system clipboard in every format a {@link TransferFormat} gives it, and read back as the type
 * asked for, whether this application or another program copied it. It also raises the {@code copy}, {@code cut} and
 * {@code paste} events a UI listens for. One per process, as the system's clipboard is; the bytes go through
 * CrystalGraphics' {@link CgClipboard}.
 *
 * <pre>{@code
 * // Copy: text, or every form the source has at once
 * UiClipboard.process().setText("Five fangs");
 * UiClipboard.process().put(TransferData.of(new TransferHtml("<b>Five</b> fangs"), "Five fangs"));
 *
 * // Paste: whoever copied it, as the type asked for, or null
 * UiClipboard.process().read(TransferFiles.class).then(files -> { if (files != null) add(files.files()); });
 * }</pre>
 *
 * <p>A widget's own cut, copy and paste go through {@link #cut}, {@link #copy} and {@link #paste}, which let listeners
 * and {@link TransferProvider}s step in first:</p>
 *
 * <pre>{@code
 * UiClipboard.process().copy(this, selected());
 * UiClipboard.process().cut(this, selected(), this::deleteSelection);
 * UiClipboard.process().paste(this, this::insert);
 * }</pre>
 *
 * <p>A type of your own crosses to other programs once it has a format:</p>
 *
 * <pre>{@code
 * UiClipboard.register(new RecipeFormat());   // a TransferFormat<Recipe>, once, at startup
 * }</pre>
 *
 * <ul>
 *   <li>A typed value with no registered {@link TransferFormat} stays inside this process, and is offered only while
 *       the system still holds what was written with it.</li>
 *   <li>Other programs only see more than text where CrystalGraphics' desktop library loaded.</li>
 *   <li>{@code put(null)} keeps what was copied, so copying nothing does not discard a copy.</li>
 *   <li>The system's clipboard is read on the host's client thread, so {@link #read} answers a reply.</li>
 * </ul>
 */
public final class UiClipboard {

    private static final UiClipboard PROCESS = new UiClipboard();
    // Threads: a mod may register while a document pastes
    private static final List<TransferFormat<?>> FORMATS = new CopyOnWriteArrayList<>(TransferFormats.builtIn());

    /** The most bytes one form is read to, as Chromium's; more reads as nothing. */
    static int most = 256 << 20;

    /** {@code forms}, by format, read as a {@code type}; null where none of them is one. */
    @Nullable
    static <T> T decode(Class<T> type, Function<String, byte[]> forms) {
        for (TransferFormat<?> format : FORMATS) {
            if (format.type() == type) return type.cast(format.read(forms));
        }
        return null;
    }

    /** The process's clipboard. */
    public static UiClipboard process() {
        return PROCESS;
    }

    /** Adds a type to what is carried to and from other programs. */
    public static void register(TransferFormat<?> format) {
        FORMATS.add(format);
    }

    @Nullable
    private volatile TransferData held;
    /** The text written with {@link #held}, and the system's number after: both absent where nothing was written. */
    @Nullable
    private volatile String wrote;
    private volatile long wroteAt = -1;
    private volatile boolean written;

    /** Replaces what is held and writes its forms through. Null is ignored. */
    public void put(@Nullable TransferData data) {
        if (data == null) return;
        Map<String, byte[]> forms = new LinkedHashMap<>();
        for (TransferFormat<?> format : FORMATS) write(format, data, forms);
        held = data;
        wrote = data.text();
        written = !forms.isEmpty();
        wroteAt = -1;
        if (forms.isEmpty()) return;
        CgHostThread.CLIENT.run(() -> {
            CgClipboard.write(forms);
            wroteAt = CgClipboard.sequence();
        });
    }

    /** {@link #put} for text alone. */
    public void setText(String text) {
        put(TransferData.of(text));
    }

    private static <T> void write(TransferFormat<T> format, TransferData data, Map<String, byte[]> forms) {
        T value = data.as(format.type());
        if (value != null) format.write(value, forms);
    }

    /** What the process holds as a {@code type}, not yet checked against the system's; null when none. */
    @Nullable
    public <T> T peek(Class<T> type) {
        TransferData data = held;
        return data == null ? null : data.as(type);
    }

    /** Whether the process holds a form of {@code type}. @see #peek */
    public boolean has(Class<?> type) {
        return peek(type) != null;
    }

    /** What is on the clipboard as a {@code type}, copied here or elsewhere; null where it is none. */
    public <T> CgReply<T> read(Class<T> type) {
        if (!CgHostThread.CLIENT.isAvailable()) return CgReply.of(peek(type));
        return CgHostThread.CLIENT.call(() -> readNow(type));
    }

    /** On the client thread. */
    @Nullable
    private <T> T readNow(Class<T> type) {
        T ours = peek(type);
        // A value with nothing written beside it can't be told from the system's, so it stands
        if (ours != null && (!written || stillOurs())) return ours;
        for (TransferFormat<?> format : FORMATS) {
            if (format.type() == type) return type.cast(format.read(UiClipboard::bytes));
        }
        return null;
    }

    @Nullable
    private static byte[] bytes(String format) {
        byte[] bytes = CgClipboard.read(format);
        return bytes == null || bytes.length > most ? null : bytes;
    }

    private boolean stillOurs() {
        long now = CgClipboard.sequence();
        if (now >= 0 && wroteAt >= 0) return now == wroteAt;
        String text = wrote;
        if (text == null) return true;
        String system = CgClipboard.get();
        return system.isEmpty() || system.replace("\r\n", "\n").equals(text.replace("\r\n", "\n"));
    }

    /** Copies the picture at {@code address}, a resource id, a file or a {@code data:} URL, once read. */
    public void copyImage(String address) {
        JobScheduler.shared()
                .job(CgJobKey.of(this, "image"), CgJobLane.INTERACTIVE,
                        context -> TransferPicture.ofFile(CgImages.read(address)).prepare())
                .onDone(picture -> put(TransferData.of(picture)))
                .submit();
    }

    /** Copies {@code text} as {@code source}'s own copy: a {@link CopyEvent} may change it or stop it. */
    public void copy(UIElement source, String text) {
        CopyEvent event = new CopyEvent(source, text);
        send(source, event);
        if (!event.isDefaultPrevented() && !event.text().isEmpty()) setText(event.text());
    }

    /**
     * As {@link #copy(UIElement, String)}, with the same words as HTML, for a program that keeps formatting. A
     * {@link CopyEvent} that changes the text leaves the HTML out.
     */
    public void copy(UIElement source, String text, Supplier<String> html) {
        CopyEvent event = new CopyEvent(source, text);
        send(source, event);
        if (event.isDefaultPrevented() || event.text().isEmpty()) return;
        String formatted = event.text().equals(text) ? html.get() : "";
        if (formatted.isEmpty()) setText(event.text());
        else put(TransferData.of(new TransferHtml(formatted), text));
    }

    /** As {@link #copy} with a {@link CutEvent}, then {@code remove}; a listener that stops it keeps the text. */
    public void cut(UIElement source, String text, Runnable remove) {
        CutEvent event = new CutEvent(source, text);
        send(source, event);
        if (event.isDefaultPrevented()) return;
        if (!event.text().isEmpty()) setText(event.text());
        remove.run();
    }

    /**
     * Pastes on {@code target}: a {@link PasteEvent} first, then the best {@link TransferProvider} offered, and
     * otherwise {@code asText} with the clipboard's text, or the paths of its files, if it has either.
     */
    public void paste(UIElement target, Consumer<String> asText) {
        pasteOr(target, () -> text(asText));
    }

    /** {@link #paste} for a target whose own paste is not text. */
    public void pasteOr(UIElement target, Runnable own) {
        if (!CgHostThread.CLIENT.isAvailable()) {
            pasted(target, Collections.emptyList(), false, own);
            return;
        }
        CgHostThread.CLIENT.call(() -> new Snapshot(CgClipboard.formats(), held != null && (!written || stillOurs())))
                .then(found -> pasted(target, found.formats(), found.ours(), own));
    }

    /**
     * The ways of pasting offered on {@code target}, for a menu or a button: first those a paste would take, innermost
     * first, then the ones that are only ever chosen ({@link PasteEvent#offerForPictureLink}). Not answered where a
     * {@link PasteEvent} listener takes the paste itself. {@link #take} applies one.
     *
     * <pre>{@code
     * UiClipboard.process().offers(editor, (ways, chosen) -> {
     *     if (!ways.isEmpty()) UiClipboard.process().take(ways.get(0));
     *     else UiClipboard.process().pasteText(editor::insert);
     *     showMenu(ways, chosen);
     * });
     * }</pre>
     */
    public void offers(UIElement target, BiConsumer<List<TransferProvider<?>>, List<TransferProvider<?>>> found) {
        if (!CgHostThread.CLIENT.isAvailable()) {
            offers(target, Collections.emptyList(), false, found);
            return;
        }
        CgHostThread.CLIENT.call(() -> new Snapshot(CgClipboard.formats(), held != null && (!written || stillOurs())))
                .then(now -> offers(target, now.formats(), now.ours(), found));
    }

    private void offers(UIElement target, List<String> formats, boolean ours,
                        BiConsumer<List<TransferProvider<?>>, List<TransferProvider<?>>> found) {
        PasteEvent event = new PasteEvent(target, type -> ours && has(type) || offers(formats, type));
        send(target, event);
        if (event.isDefaultPrevented()) return;
        if (event.linkOffers().isEmpty() || !event.has(String.class)) {
            found.accept(event.offers(), List.of());
            return;
        }
        read(String.class).then(text -> found.accept(event.offers(),
                LinkedPicture.is(text) ? List.copyOf(event.linkOffers()) : List.of()));
    }

    /** Applies one of {@link #offers}, once its form of the clipboard is read. */
    public void take(TransferProvider<?> provider) {
        take(provider, () -> { });
    }

    /**
     * Writes a drag's {@code payload} on {@code target} as a paste of it would: the best {@link TransferProvider}
     * offered, and otherwise {@code asText} with its text, or the paths of its files.
     */
    public void drop(UIElement target, Object payload, Consumer<String> asText) {
        PasteEvent event = new PasteEvent(target, type -> TransferData.find(payload, type) != null);
        send(target, event);
        if (event.isDefaultPrevented()) return;
        TransferProvider<?> provider = event.offered();
        if (provider != null) {
            give(provider, payload);
            return;
        }
        String text = TransferData.find(payload, String.class);
        TransferFiles files = TransferData.find(payload, TransferFiles.class);
        if (text != null && !text.isEmpty()) asText.accept(text);
        else if (files != null) asText.accept(paths(files));
    }

    private static <T> void give(TransferProvider<T> provider, Object payload) {
        T value = TransferData.find(payload, provider.type());
        if (value != null) provider.take().accept(value);
    }

    private static String paths(TransferFiles files) {
        return files.files().stream().map(Path::toString).collect(Collectors.joining("\n"));
    }

    /** Pastes as text alone: the clipboard's, or the paths of its files. No provider is asked. */
    public void pasteText(Consumer<String> asText) {
        text(asText);
    }

    /** Empties the clipboard if it still holds {@code value}, as a cut does once it has been pasted. */
    public void discard(Object value) {
        TransferData data = held;
        if (data == null || data.as(value.getClass()) != value) return;
        CgHostThread.CLIENT.run(() -> {
            if (held != data) return;
            if (written && stillOurs()) CgClipboard.write(Collections.emptyMap());
            clear();
        });
    }

    private record Snapshot(List<String> formats, boolean ours) {
    }

    private void pasted(UIElement target, List<String> formats, boolean ours, Runnable own) {
        PasteEvent event = new PasteEvent(target, type -> ours && has(type) || offers(formats, type));
        send(target, event);
        if (event.isDefaultPrevented()) return;
        TransferProvider<?> provider = event.offered();
        if (provider != null) take(provider, own);
        else own.run();
    }

    private void text(Consumer<String> asText) {
        read(String.class).then(text -> {
            if (text != null && !text.isEmpty()) {
                asText.accept(text);
                return;
            }
            read(TransferFiles.class).then(files -> {
                if (files == null) return;
                asText.accept(paths(files));
            });
        });
    }

    private static boolean offers(List<String> formats, Class<?> type) {
        for (TransferFormat<?> format : FORMATS) {
            if (format.type() == type && !Collections.disjoint(format.formats(), formats)) return true;
        }
        return false;
    }

    private <T> void take(TransferProvider<T> provider, Runnable otherwise) {
        read(provider.type()).then(value -> {
            if (value != null) provider.take().accept(value);
            else otherwise.run();
        });
    }

    private static void send(UIElement target, UIEvent event) {
        if (target.document() != null) target.document().input().send(target, event);
    }

    /** Forgets what is held. For a test, which shares the process. */
    public void clear() {
        held = null;
        wrote = null;
        written = false;
        wroteAt = -1;
    }
}
