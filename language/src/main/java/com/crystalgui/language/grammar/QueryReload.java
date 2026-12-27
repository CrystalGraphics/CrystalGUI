package com.crystalgui.language.grammar;

import com.crystalgraphics.job.CgJobLoop;
import com.crystalgraphics.mc.CgAssetReloader;
import com.crystalgraphics.mc.CgReloadListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Recolours the open files when a {@code highlights.scm} is saved in a dev run, or every resource reloads.
 *
 * <p>Only a tokenizer an editor listens to takes part: a sample coloured once has nobody to ask it again.
 * {@code folds}, {@code indents}, {@code locals} and {@code injections} are read when a file opens.</p>
 */
final class QueryReload {

    private static final String PREFIX = "crystalgui:syntax/";
    private static final String SUFFIX = "/highlights.scm";

    /** Each open tokenizer with the loop of the thread that owns it. */
    private static final Map<TreeSitterTokenizer, CgJobLoop> OPEN = Collections.synchronizedMap(new WeakHashMap<>());

    static {
        CgAssetReloader.addListener(new CgReloadListener() {
            @Override
            public void onReload() {
                reload(null);
            }

            @Override
            public void onChanged(String id) {
                if (id.startsWith(PREFIX) && id.endsWith(SUFFIX)) {
                    reload(id.substring(PREFIX.length(), id.length() - SUFFIX.length()));
                }
            }
        });
    }

    private QueryReload() {
    }

    static void opened(TreeSitterTokenizer tokenizer, CgJobLoop loop) {
        OPEN.put(tokenizer, loop);
    }

    static void closed(TreeSitterTokenizer tokenizer) {
        OPEN.remove(tokenizer);
    }

    /** Each on its own thread, where it is asked for its tokens. {@code directory} null for every language. */
    static void reload(String directory) {
        List<Map.Entry<TreeSitterTokenizer, CgJobLoop>> open;
        synchronized (OPEN) {
            open = new ArrayList<>(OPEN.size());
            for (Map.Entry<TreeSitterTokenizer, CgJobLoop> each : OPEN.entrySet()) {
                open.add(Map.entry(each.getKey(), each.getValue()));
            }
        }
        for (Map.Entry<TreeSitterTokenizer, CgJobLoop> each : open) {
            TreeSitterTokenizer tokenizer = each.getKey();
            each.getValue().post(() -> {
                if (OPEN.containsKey(tokenizer)) tokenizer.reloadHighlights(directory);
            });
        }
    }
}
