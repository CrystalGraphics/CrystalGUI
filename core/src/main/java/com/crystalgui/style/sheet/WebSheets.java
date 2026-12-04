package com.crystalgui.style.sheet;

import com.crystalgraphics.job.CgJob;
import com.crystalgraphics.job.CgJobLane;
import com.crystalgraphics.storage.web.CgWeb;
import com.crystalgraphics.storage.web.CgWebResource;
import com.crystalgui.core.CrystalGuiCore;

import javax.annotation.Nullable;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The stylesheets {@code @import} reads from the web, one for each address for the whole run.
 *
 * <p>Asking starts the fetch and never waits. A sheet that imports one that has not landed has no rules yet; when it
 * does, or the file changes, the sheet is read again at its next use, on the thread using it.</p>
 *
 * <ul>
 *   <li>One that cannot be fetched is warned about once and left out, as a browser leaves it out.</li>
 * </ul>
 */
final class WebSheets {

    private static final Map<String, Entry> SHEETS = new ConcurrentHashMap<>();

    private WebSheets() {
    }

    static final class Entry {

        @Nullable
        private volatile String text;
        private volatile boolean failed;
        /** The sheets to read again when it lands or changes; weak, so a sheet nobody holds goes. */
        private final Map<StyleSheet, Boolean> readers = new WeakHashMap<>();

        /** Whether it is still on its way. */
        boolean pending() {
            return text == null && !failed;
        }

        /** Its CSS; null while pending and where it failed. */
        @Nullable
        String text() {
            return text;
        }

        synchronized void readBy(StyleSheet sheet) {
            readers.put(sheet, Boolean.TRUE);
        }

        private void arrived(byte[] bytes) {
            String read = new String(bytes, StandardCharsets.UTF_8);
            if (!read.isEmpty() && read.charAt(0) == '﻿') read = read.substring(1);
            if (read.equals(text)) return;
            text = read;
            failed = false;
            tell();
        }

        private void fail(String url, String why) {
            if (text != null) return;
            CrystalGuiCore.LOGGER.warn("Skipping '@import' of '{}': {}", url, why);
            failed = true;
            tell();
        }

        private void tell() {
            List<StyleSheet> waiting;
            synchronized (this) {
                waiting = new ArrayList<>(readers.keySet());
            }
            waiting.forEach(StyleSheet::stale);
        }
    }

    static Entry of(String url) {
        Entry known = SHEETS.get(url);
        if (known != null) return known;
        Entry entry = new Entry();
        Entry raced = SHEETS.putIfAbsent(url, entry);
        if (raced != null) return raced;
        // From a worker: told on the asking thread's job loop, a document closing first would leave it pending for all
        CgJob.executor(CgJobLane.BACKGROUND).execute(() -> {
            CgWebResource resource = CgWeb.fetch(url).kind(CgWeb.Kind.STYLESHEET).priority(CgWeb.Priority.VISIBLE).start();
            resource.onChange(entry::arrived).whenReady(entry::arrived).onFailure(why -> entry.fail(url, why));
        });
        return entry;
    }
}
