package com.crystalgui.language.java.page;

import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import com.crystalgui.application.page.script.PageScripts;
import com.crystalgui.application.page.script.ScriptBudget;
import com.crystalgui.application.page.script.api.Callback;
import com.crystalgui.application.page.script.api.Page;
import com.crystalgui.application.page.script.api.PageScript;
import com.crystalgui.language.engine.JavaEngine;
import com.crystalgui.language.engine.ScriptClassLoader;
import com.crystalgui.language.engine.bridge.ScriptCompiler;
import com.crystalgui.language.java.JavaLanguage;
import com.crystalgui.language.java.classpath.HostClasspath;

/**
 * A server's page script in Java: its source compiled here, refused unless every reach is allowed
 * ({@link ServerJava}), checked as it runs, and started on its page.
 *
 * <pre>{@code
 * PageScripts.Loaded s = JavaPageScripts.load("mybank:ui/scripts/Interest.java", source, page);
 * s.invoke(handler, 42.0);
 * }</pre>
 *
 * <ul>
 *   <li>The class is the file's name, one public class implementing {@code PageScript} with a no-argument
 *       constructor, in no package.</li>
 *   <li>Each run of its code (its constructor and {@code start}, each handler) is one budget entry; over it, the
 *       script is stopped for good.</li>
 *   <li>Its classes live in a loader of its own, gone with its page.</li>
 * </ul>
 */
public final class JavaPageScripts {

    private JavaPageScripts() {
    }

    /** Compiles, checks and starts {@code source} over {@code page}. */
    public static PageScripts.Loaded load(String asset, String source, Page page) {
        if (!ScriptBudget.measured()) throw new PageScripts.Refused("this JVM cannot measure a script's allocation, so none runs");
        JavaEngine engine = JavaLanguage.engine();
        if (engine == null) throw new PageScripts.Refused("Java scripts need the Java engine, which did not open");
        String className = classNameOf(asset);
        ScriptCompiler.Result compiled = engine.compiler().compile(className, source,
                HostClasspath.detect(JavaPageScripts.class.getClassLoader()), engine.releaseLevel());
        if (!compiled.successful()) {
            throw new PageScripts.Refused(asset + ": " + String.join("; ", compiled.messages()));
        }
        Map<String, byte[]> classes = compiled.classes();
        List<String> refused = ServerJava.refusals(classes);
        if (!refused.isEmpty()) {
            throw new PageScripts.Refused(asset + " " + String.join("; ", refused.subList(0, Math.min(5, refused.size()))));
        }
        ScriptClassLoader loader = new ScriptClassLoader(ServerJava.instrument(classes),
                PageScript.class.getClassLoader(), ServerJava::permits);
        Script script = new Script();
        script.run(() -> {
            Object made;
            try {
                made = loader.loadClass(className).getDeclaredConstructor().newInstance();
            } catch (ReflectiveOperationException | LinkageError unloadable) {
                Throwable cause = unloadable.getCause() != null ? unloadable.getCause() : unloadable;
                if (cause instanceof ScriptBudget.Exceeded over) throw over;
                throw new PageScripts.Refused(asset + ": " + className + " cannot be made: " + cause);
            }
            if (!(made instanceof PageScript start)) throw new PageScripts.Refused(asset + ": " + className + " is no PageScript");
            start.start(page);
        });
        return script;
    }

    /** {@code mybank:ui/scripts/Interest.java} to {@code Interest}. */
    static String classNameOf(String asset) {
        String path = asset.substring(asset.indexOf(':') + 1);
        String file = path.substring(path.lastIndexOf('/') + 1);
        return file.endsWith(".java") ? file.substring(0, file.length() - ".java".length()) : file;
    }

    /** A started script: every entry under its budget. */
    private static final class Script implements PageScripts.Loaded {
        private volatile boolean stopped;

        @Override
        public boolean stopped() {
            return stopped;
        }

        @Override
        public void invoke(Callback handler, @Nullable Object value) {
            run(() -> handler.run(value));
        }

        void run(Runnable work) {
            if (stopped) throw new PageScripts.Stopped("the script was stopped");
            try (ScriptBudget.Entry ignored = ScriptBudget.enter(ScriptBudget.DEFAULT_STEPS, ScriptBudget.DEFAULT_BYTES)) {
                work.run();
            } catch (ScriptBudget.Exceeded over) {
                stopped = true;
                throw new PageScripts.Stopped(over.getMessage());
            } catch (StackOverflowError deep) {
                stopped = true;
                throw new PageScripts.Stopped("it recursed too deeply");
            } catch (OutOfMemoryError big) {
                stopped = true;
                throw new PageScripts.Stopped("it ran out of memory");
            } catch (PageScripts.Refused | PageScripts.Stopped | PageScripts.Failed ours) {
                throw ours;
            } catch (RuntimeException thrown) {
                throw new PageScripts.Failed(thrown.toString());
            }
        }
    }
}
