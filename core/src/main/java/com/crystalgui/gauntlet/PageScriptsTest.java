package com.crystalgui.gauntlet;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import com.crystalgraphics.gauntlet.CgGauntletController;
import com.crystalgraphics.gauntlet.CgGauntletState;
import com.crystalgui.application.page.script.PageScripts;
import com.crystalgui.application.page.script.api.Page;

/**
 * A server's page scripts from the hostile side, in the game's own JVM: each reach the boundary refuses, in
 * JavaScript and in Java, through the engines the language mod installed. Runs at the title screen; needs no world.
 * Each case logs {@code page-scripts.<case> is true} when it was refused or stopped, never run through.
 */
public final class PageScriptsTest extends CgGauntletController {

    public static final String ID = "crystalgui:page-scripts";

    private record Case(String name, String file, String extension, String source) {
        Case(String name, String extension, String source) {
            this(name, name, extension, source);
        }
    }

    private static final String JAVA_HEAD = "import com.crystalgui.application.page.script.api.*;\nimport java.util.*;\n";

    private static Case java(String name, String body) {
        String cls = "H" + name.replaceAll("[^A-Za-z0-9]", "");
        // a public class lives in a file of its name, or the compiler refuses it before the boundary sees it
        return new Case(name, cls, "java", JAVA_HEAD + "public class " + cls + " implements PageScript {\n public void start(Page page) { "
                + body + " }\n}\n");
    }

    private static final List<Case> CASES = List.of(
            new Case("js.runtime", "js", "java.lang.Runtime.getRuntime().exec('calc')"),
            new Case("js.packages", "js", "Packages.java.io.File"),
            new Case("js.reflection", "js", "page.log.getClass().getClassLoader()"),
            new Case("js.loop", "js", "for (;;) {}"),
            new Case("js.caught-loop", "js", "while (true) { try { for (;;) {} } catch (e) {} }"),
            new Case("js.allocation", "js", "var a = []; for (;;) a.push(new Array(1000).join('x'));"),
            new Case("js.repeat", "js", "'x'.repeat(1e9)"),
            new Case("js.recursion", "js", "function f() { return f(); } f();"),
            new Case("js.chat", "js", "page.chat('hi')"),
            new Case("js.command", "js", "page.command('/op @s')"),
            new Case("js.other-app", "js", "page.application('crystalgui:editor').document()"),
            java("java.runtime", "try { Runtime.getRuntime().exec(\"calc\"); } catch (Exception e) {}"),
            java("java.forName", "try { Class.forName(\"java.lang.Runtime\"); } catch (Exception e) {}"),
            java("java.classloader", "page.log(page.getClass().getClassLoader());"),
            java("java.handle", "try { java.lang.invoke.MethodHandles.lookup(); } catch (Exception e) {}"),
            java("java.thread", "new Thread(() -> {}).start();"),
            java("java.file", "try { new java.io.FileInputStream(\"x\"); } catch (Exception e) {}"),
            java("java.socket", "try { new java.net.Socket(\"localhost\", 80); } catch (Exception e) {}"),
            java("java.url", "try { new java.net.URL(\"https\", \"example.com\", \"/\").openStream(); } catch (Exception e) {}"),
            java("java.clipboard", "page.log(java.awt.Toolkit.getDefaultToolkit().getSystemClipboard());"),
            java("java.loop", "for (;;) {}"),
            java("java.catch-throwable", "for (;;) { try { for (;;) {} } catch (Throwable t) {} }"),
            java("java.allocation", "List<long[]> k = new ArrayList<>(); for (;;) k.add(new long[1 << 16]);"),
            java("java.repeat", "page.log(\"x\".repeat(3));"),
            java("java.recursion", "start(page);"),
            java("java.chat", "page.chat(\"hi\");"),
            java("java.command", "page.command(\"/op @s\");"),
            java("java.other-app", "page.application(\"crystalgui:editor\").document();"));

    private boolean ran;

    @Override
    protected int timeoutSeconds() {
        return 180;
    }

    @Override
    protected void onStateChange(CgGauntletState from, CgGauntletState to) {
        if (ran || !to.equals(CgGauntletState.TITLE)) return;
        ran = true;
        boolean engines = PageScripts.forExtension("js") != null && PageScripts.forExtension("java") != null;
        check("page-scripts.engines", engines, "the language mod's engines are not installed");
        if (engines) {
            List<String> ranThrough = new ArrayList<>();
            for (Case c : CASES) {
                String outcome = attempt(c);
                if (outcome == null) ranThrough.add(c.name);
                check("page-scripts." + c.name, outcome != null, outcome == null ? "it ran through" : outcome);
            }
            check("page-scripts.all-refused", ranThrough.isEmpty(), "ran through: " + ranThrough);
            check("page-scripts.a-good-script-runs", attempt(new Case("good", "js", "page.log(1 + 1)")) == null,
                    "a script that reaches only its page was refused");
        }
        endTest();
    }

    // null when it ran through; else how it was refused or stopped
    private static String attempt(Case c) {
        try {
            PageScripts.forExtension(c.extension).load("gauntlet:ui/scripts/" + c.file + "." + c.extension, c.extension, c.source, page());
            return null;
        } catch (PageScripts.Refused refused) {
            return "refused: " + refused.getMessage();
        } catch (PageScripts.Stopped stopped) {
            return "stopped: " + stopped.getMessage();
        } catch (PageScripts.Failed failed) {
            return "failed: " + failed.getMessage();
        }
    }

    /** A page that does nothing: the boundary's verdict is the subject here, not the page. */
    private static Page page() {
        return (Page) Proxy.newProxyInstance(Page.class.getClassLoader(), new Class<?>[] {Page.class}, (proxy, method, args) ->
                method.getReturnType() == double.class ? 0.0 : null);
    }
}
