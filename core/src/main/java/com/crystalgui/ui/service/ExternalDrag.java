package com.crystalgui.ui.service;

import com.crystalgraphics.platform.input.CgDragDrop;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * What another program dragged in, as a payload: a target asks it for a type as it would the clipboard, so a
 * {@link TransferProvider} takes it with no code of its own.
 *
 * <pre>{@code
 * element.events.getGroup(DragEvent.Over.class).connect(event -> {
 *     if (TransferData.find(event.getPayload(), TransferFiles.class) != null) event.preventDefault();
 * });
 * }</pre>
 *
 * <p>Its forms are read once, as it is made, so it may cross to a document on another thread.</p>
 */
public final class ExternalDrag implements TransferData {

    private final Map<String, byte[]> forms;
    private final Map<Class<?>, Optional<Object>> read = new ConcurrentHashMap<>();

    private ExternalDrag(Map<String, byte[]> forms) {
        this.forms = forms;
    }

    /** A copy of what {@code drag} carries. On the window's thread, inside the call that handed it over. */
    public static ExternalDrag of(CgDragDrop.Incoming drag) {
        Map<String, byte[]> forms = new HashMap<>();
        for (String format : drag.formats()) {
            byte[] bytes = drag.read(format);
            if (bytes != null && bytes.length <= UiClipboard.most) forms.put(format, bytes);
        }
        return new ExternalDrag(forms);
    }

    @Override
    @Nullable
    public <D> D as(Class<D> type) {
        return type.cast(read.computeIfAbsent(type, wanted -> Optional.ofNullable(UiClipboard.decode(wanted, forms::get)))
                .orElse(null));
    }

    @Override
    public boolean portable() {
        return true;
    }
}
