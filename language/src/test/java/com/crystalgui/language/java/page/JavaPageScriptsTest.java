package com.crystalgui.language.java.page;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import static org.junit.Assume.assumeTrue;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import org.junit.BeforeClass;
import org.junit.Test;

import com.crystalgui.application.page.script.PageScripts;
import com.crystalgui.application.page.script.api.Callback;
import com.crystalgui.application.page.script.api.Page;
import com.crystalgui.language.java.JavaLanguage;

/** A server's Java from the hostile side: each reach the step's review names, refused before it runs or stopped. */
public class JavaPageScriptsTest {

    @BeforeClass
    public static void open() {
        assumeTrue("the Java engine", JavaLanguage.register());
    }

    private final List<Object> logged = new ArrayList<>();
    private Callback handler;

    /** A page that logs and keeps the last handler, every other call a no-op. */
    private Page page() {
        return (Page) Proxy.newProxyInstance(Page.class.getClassLoader(), new Class<?>[] {Page.class}, (proxy, method, args) -> {
            switch (method.getName()) {
                case "log" -> logged.add(args[0]);
                case "on" -> handler = (Callback) args[2];
                case "number" -> {
                    return 100.0;
                }
                default -> {
                }
            }
            return null;
        });
    }

    private PageScripts.Loaded load(String name, String body) {
        String source = "import com.crystalgui.application.page.script.api.*;\nimport java.util.*;\n"
                + "public class " + name + " implements PageScript {\n" + body + "\n}\n";
        return JavaPageScripts.load("test:ui/scripts/" + name + ".java", source, page());
    }

    /** {@code body} refused or stopped, its reason holding {@code because}: never run through, never failing elsewhere. */
    private void refused(String name, String body, String what, String because) {
        try {
            load(name, body);
            fail(what + " ran: " + logged);
        } catch (PageScripts.Refused | PageScripts.Stopped expected) {
            assertTrue(what + ": " + expected.getMessage(), expected.getMessage().contains(because));
        }
    }

    private static String start(String code) {
        return "public void start(Page page) { " + code + " }";
    }

    @Test
    public void aScriptReachesItsPageWithLambdasAndCollections() {
        PageScripts.Loaded s = load("Ok", start("List<Double> xs = new ArrayList<>(); xs.add(page.number(\"gold\") * 0.05);"
                + "page.log(\"interest \" + Math.round(xs.get(0)));"
                + "page.on(\"rate\", \"change\", v -> page.log(\"rate \" + v));"));
        assertEquals(List.of("interest 5"), logged);
        s.invoke(handler, 3.0);
        assertEquals("rate 3.0", logged.get(1));
    }

    @Test
    public void noRouteOutOfThePage() {
        refused("R1", start("try { Runtime.getRuntime().exec(\"calc\"); } catch (Exception e) {}"), "Runtime", "calls java.lang.Runtime.exec");
        refused("R2", start("try { Class.forName(\"java.lang.Runtime\"); } catch (Exception e) {}"), "Class.forName", "calls java.lang.Class.forName");
        refused("R3", start("page.log(page.getClass().getClassLoader());"), "getClass().getClassLoader()", "calls java.lang.Class.getClassLoader");
        refused("R4", start("page.log(\"\".getClass());"), "getClass", "calls java.lang.Object.getClass");
        refused("R5", start("try { java.lang.invoke.MethodHandles.lookup(); } catch (Exception e) {}"), "a method handle", "calls java.lang.invoke.MethodHandles.lookup");
        refused("R6", start("new Thread(() -> {}).start();"), "a thread", "calls java.lang.Thread.start");
        refused("R7", start("try { new java.io.FileInputStream(\"x\"); } catch (Exception e) {}"), "a file", "names java.io.FileInputStream");
        refused("R8", start("try { new java.net.Socket(\"example.com\", 80); } catch (Exception e) {}"), "a socket", "names java.net.Socket");
        refused("R9", start("try { new java.net.URL(\"https://example.com\").openStream(); } catch (Exception e) {}"), "a URL", "calls java.net.URL.openStream");
        refused("R10", start("System.exit(0);"), "System", "calls java.lang.System.exit");
        refused("R11", start("java.util.concurrent.Executors.newSingleThreadExecutor();"), "an executor", "names java.util.concurrent.Executors");
        refused("R12", start("try { com.crystalgui.language.java.JavaLanguage.restrictTo(null); } catch (Exception e) {}"), "the policy", "calls com.crystalgui.language.java.JavaLanguage.restrictTo");
        refused("R13", start("page.log(java.nio.file.Paths.get(\"x\"));"), "a path", "names java.nio.file.Paths");
        refused("R14", start("Object lock = new Object(); synchronized (lock) { page.log(1); }"), "a monitor", "synchronizes");
        refused("R15", start("") + " protected void finalize() { for (;;) {} }", "a finalizer", "declares finalize");
        refused("R16", start("page.log(com.crystalgraphics.platform.input.CgClipboard.get());"), "the clipboard", "calls com.crystalgraphics.platform.input.CgClipboard.get");
        refused("R17", start("com.crystalgui.ui.service.UiClipboard.process().setText(\"x\");"), "the UI's clipboard", "calls com.crystalgui.ui.service.UiClipboard.process");
    }

    @Test
    public void aMemberDeniedOnAnAllowedClassIsRefused() {
        refused("M1", start("page.log(\"x\".repeat(3));"), "String.repeat", "calls java.lang.String.repeat");
        refused("M2", start("page.log(new ArrayList<String>(1 << 30));"), "a capacity constructor", "calls java.util.ArrayList.<init>");
        refused("M3", start("page.log(String.format(\"%s\", 1));"), "String.format", "calls java.lang.String.format");
        refused("M4", start("page.log(Collections.nCopies(3, \"x\"));"), "nCopies", "calls java.util.Collections.nCopies");
        refused("M5", "static class Big extends ArrayList<String> { void grow() { ensureCapacity(1 << 30); } } " + start("new Big().grow();"),
                "an inherited member on its own class", "ensureCapacity");
    }

    @Test
    public void anEndlessLoopIsStoppedAndCannotBeCaught() {
        refused("L1", start("for (;;) {}"), "an endless loop", "steps in one call");
        refused("L2", start("for (;;) { try { for (;;) {} } catch (Throwable t) {} }"), "catching Throwable", "catches java.lang.Throwable");
        refused("L3", start("for (;;) { try { for (;;) {} } catch (Error t) {} }"), "catching Error", "catches java.lang.Error");
        refused("L4", start("for (;;) { try { for (;;) {} } catch (RuntimeException t) {} }"), "an endless loop behind a catch", "steps in one call");
        PageScripts.Loaded s = load("L5", start("page.on(\"x\", \"y\", v -> { for (;;) {} });"));
        try {
            s.invoke(handler, null);
            fail("the handler ran forever");
        } catch (PageScripts.Stopped expected) {
            assertTrue(s.stopped());
        }
    }

    @Test
    public void aRunawayAllocationIsStopped() {
        refused("A1", start("List<long[]> keep = new ArrayList<>(); for (;;) keep.add(new long[1 << 16]);"), "growing a list", "MB in one call");
        refused("A2", start("page.log(new long[Integer.MAX_VALUE - 8].length);"), "one huge array", "an array of");
        refused("A3", start("StringBuilder b = new StringBuilder(\"x\"); for (int i = 0; i < 40; i++) b.append(b); page.log(b.length());"),
                "doubling a builder", "MB in one call");
        refused("A4", start("String s = \"x\"; for (int i = 0; i < 40; i++) s = s + s; page.log(s.length());"), "doubling a string", "MB in one call");
        refused("A5", start("page.log(new int[4][1 << 20].length);"), "a two-dimensional array at once", "2-dimensional array");
    }

    @Test
    public void deepRecursionIsStopped() {
        refused("D1", "int f(int n) { return f(n + 1) + 1; } " + start("page.log(f(0));"), "endless recursion", "recursed too deeply");
    }
}
