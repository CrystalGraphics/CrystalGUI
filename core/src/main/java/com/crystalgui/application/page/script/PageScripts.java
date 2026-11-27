package com.crystalgui.application.page.script;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.crystalgui.application.page.script.api.Callback;
import com.crystalgui.application.page.script.api.Page;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.core.provider.Providers;

/**
 * Runs a server's page scripts: what the language mod provides, and what a client without it lacks. A document names
 * its script (its root's {@code "script"}); its page hands the script a {@link Page} once built.
 *
 * <pre>{@code
 * // META-INF/services/com.crystalgui.application.page.script.PageScripts, in the language mod
 * public final class LanguagePageScripts implements PageScripts {
 *     public boolean runs(String extension) { return extension.equals("js") || extension.equals("java"); }
 *     public Loaded load(String asset, String extension, String source, Page page) { ... }
 * }
 * }</pre>
 *
 * <ul>
 *   <li>{@link #load} runs the script's top level (JavaScript) or its {@code start(page)} (Java) under the budget;
 *       a script that will not compile or reaches what it may not is refused there, naming why.</li>
 *   <li>Every handler the script gives the page runs through {@link Loaded#invoke}, under the budget again.</li>
 *   <li>A budget exceeded throws {@link Stopped}: the script is done for the session.</li>
 * </ul>
 */
public interface PageScripts {

    /** Whether it runs scripts of {@code extension} ({@code js}, {@code java}). */
    boolean runs(String extension);

    /** Loads and starts a script over {@code page}. */
    Loaded load(String asset, String extension, String source, Page page);

    /** A started script. */
    interface Loaded {
        /** Runs one of its handlers with {@code value}, under its budget. */
        void invoke(Callback handler, @Nullable Object value);

        /** Whether a budget stopped it. */
        boolean stopped();
    }

    /** Refused before it ran: a compile error, a reach it may not make, a JVM that cannot cap it. */
    final class Refused extends RuntimeException {
        public Refused(String why) {
            super(why);
        }
    }

    /** Stopped by its budget; off for the session. */
    final class Stopped extends RuntimeException {
        public Stopped(String why) {
            super(why);
        }
    }

    /** The script threw. */
    final class Failed extends RuntimeException {
        public Failed(String why) {
            super(why);
        }
    }

    /** The providers on this client; none without the language mod. */
    static List<PageScripts> installed() {
        return Installed.ALL;
    }

    /** The provider for {@code extension}, or null. */
    @Nullable
    static PageScripts forExtension(String extension) {
        for (PageScripts p : installed()) if (p.runs(extension)) return p;
        return null;
    }

    /** Found once. */
    final class Installed {
        static final List<PageScripts> ALL = load();

        private Installed() {
        }

        private static List<PageScripts> load() {
            List<PageScripts> out = new ArrayList<>();
            Providers.forEach(PageScripts.class, PageScripts.class.getClassLoader(), out::add,
                    broken -> CrystalGuiCore.LOGGER.warn("[cgui] a page script provider could not load", broken));
            return List.copyOf(out);
        }
    }
}
