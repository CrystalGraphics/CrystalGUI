package com.crystalgui.fs.client;

import com.crystalgraphics.storage.config.CgConfigStorage;
import com.crystalgui.core.async.SerialQueue;

import javax.annotation.Nullable;
import java.util.Base64;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * File contents by hash: a file read once is not asked for again while its bytes are the same, this session or
 * the next.
 */
final class ContentCache {

    private static final long MEMORY_BYTES = 32L * 1024 * 1024;
    /** Larger files are kept only for the session. */
    private static final int STORED_BYTES = 4 * 1024 * 1024;

    private final Map<String, byte[]> recent = new LinkedHashMap<>(16, 0.75f, true);
    private long held;
    @Nullable
    private CgConfigStorage storage;
    @Nullable
    private SerialQueue writes;

    synchronized void store(@Nullable CgConfigStorage storage, SerialQueue writes) {
        this.storage = storage;
        this.writes = writes;
    }

    @Nullable
    synchronized byte[] get(String hash) {
        byte[] content = recent.get(hash);
        if (content != null || storage == null) return content;
        String stored = storage.read(hash);
        if (stored == null || stored.isEmpty()) return null;
        try {
            content = Base64.getDecoder().decode(stored);
        } catch (IllegalArgumentException damaged) {
            return null;
        }
        remember(hash, content);
        return content;
    }

    synchronized void put(String hash, byte[] content) {
        if (hash.isEmpty() || recent.containsKey(hash)) return;
        remember(hash, content);
        CgConfigStorage disk = storage;
        if (disk == null || writes == null || !disk.isWritable() || content.length > STORED_BYTES) return;
        writes.run(() -> disk.write(hash, Base64.getEncoder().encodeToString(content)));
    }

    private void remember(String hash, byte[] content) {
        recent.put(hash, content);
        held += content.length;
        Iterator<byte[]> oldest = recent.values().iterator();
        while (held > MEMORY_BYTES && recent.size() > 1 && oldest.hasNext()) {
            held -= oldest.next().length;
            oldest.remove();
        }
    }
}
