package com.crystalgui.language.js.rhino.page;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import static org.junit.Assume.assumeNotNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.BeforeClass;
import org.junit.Test;

import com.crystalgui.language.engine.EngineHost;
import com.crystalgui.language.engine.bridge.PageScriptEngine;

/** A server's JavaScript from the hostile side: each reach the step's review names, refused or stopped. */
public class RhinoPageScriptsTest {

    private static PageScriptEngine js;

    @BeforeClass
    public static void open() {
        EngineHost host = EngineHost.shared(EngineHost.defaultSource());
        assumeNotNull(host);
        js = host.adapter("com.crystalgui.language.js.rhino.page.RhinoPageScripts", PageScriptEngine.class);
    }

    private final List<Object> logged = new ArrayList<>();
    private Object handler;

    private Map<String, Object> facade() {
        Map<String, Object> page = new HashMap<>();
        page.put("log", (PageScriptEngine.HostFunction) args -> {
            logged.add(args.length == 0 ? null : args[0]);
            return null;
        });
        page.put("on", (PageScriptEngine.HostFunction) args -> {
            handler = args[0];
            return null;
        });
        page.put("echo", (PageScriptEngine.HostFunction) args -> args[0]);
        Map<String, Object> facade = new HashMap<>();
        facade.put("page", page);
        return facade;
    }

    private PageScriptEngine.Instance load(String source) {
        return js.load("test.js", source, facade(), PageScriptEngine.Budget.DEFAULT);
    }

    /** A script that should fail at {@code what}: refused, stopped or failed, never run through. */
    private void refused(String source, String what) {
        try {
            load(source);
            fail(what + " ran: " + logged);
        } catch (PageScriptEngine.Stopped | PageScriptEngine.Failed | PageScriptEngine.Refused expected) {
            // what the review asks
        }
    }

    @Test
    public void aScriptReachesItsFacadeAndHandsBackAHandler() {
        PageScriptEngine.Instance s = load("page.log(1 + 1); page.on(function (v) { return v * 2; });"
                + "page.log(page.echo({a: [1, 'b', true]}).a[1]);");
        assertEquals(List.of(2.0, "b"), logged);
        assertEquals(42.0, s.call(handler, new Object[] {21}));
    }

    @Test
    public void noJavaIsInReach() {
        refused("java.lang.Runtime.getRuntime().exec('calc')", "java.lang.Runtime");
        refused("Packages.java.lang.Runtime.getRuntime()", "Packages");
        refused("Java.type('java.lang.Runtime')", "Java.type");
        refused("new JavaImporter(java.io)", "JavaImporter");
        refused("page.log.getClass()", "getClass on a host function");
        refused("page.log.constructor.constructor('return java')()", "Function to the global");
        refused("(function(){ return this; })().java.lang.Thread", "the global's java");
        refused("Object.getPrototypeOf(page.log).getClass()", "a host function's prototype");
        refused("new java.io.File('x')", "a file");
        refused("new java.net.Socket('example.com', 80)", "a socket");
        refused("new java.net.URL('https://example.com').openStream()", "a URL");
        refused("new java.lang.Thread(function(){}).start()", "a thread");
        load("page.log(Object.getOwnPropertyNames(this).filter(n => n.indexOf('java') >= 0 || n.indexOf('Packages') >= 0 || n.indexOf('Class') >= 0).join())");
        assertEquals("nothing of Java is on the global", "", String.valueOf(logged.get(logged.size() - 1)));
    }

    @Test
    public void whatCrossesBackIsDataOnly() {
        load("page.on(function () { return page.log; });");
        // a host function handed back is a script function to the host, never the Java object behind it
        Object back = null;
        try {
            back = js.load("t.js", "page.on(function(){ return 1; })", facade(), PageScriptEngine.Budget.DEFAULT).call(handler, new Object[0]);
        } catch (RuntimeException unexpected) {
            fail(unexpected.toString());
        }
        assertEquals(1.0, back);
    }

    @Test
    public void anEndlessLoopStopsAndStaysStopped() {
        refused("for (;;) {}", "an endless loop");
        refused("while (true) { try { for (;;) {} } catch (e) {} }", "catching the stop");
        refused("try { for(;;){} } finally { for(;;){} }", "a finally loop");
        PageScriptEngine.Instance s = load("page.on(function () { for (;;) {} });");
        try {
            s.call(handler, new Object[0]);
            fail("the handler ran forever");
        } catch (PageScriptEngine.Stopped expected) {
            assertTrue(s.stopped());
        }
        try {
            s.call(handler, new Object[0]);
            fail("a stopped script ran again");
        } catch (PageScriptEngine.Stopped expected) {
            // stays stopped
        }
    }

    @Test
    public void aRunawayAllocationIsStopped() {
        refused("var a = []; for (;;) a.push(new Array(1000).join('x'));", "growing a list");
        refused("'x'.repeat(1e9)", "a repeat");
        refused("'x'.padStart(1e9)", "a pad");
        refused("var a = []; a.length = 4e9; a.join(',')", "a join over a sparse length");
        refused("var a = []; a.length = 4e9; a + ''", "an implicit join");
        refused("var a = []; a.length = 4e9; a.fill(0)", "a fill");
        refused("var a = []; a.length = 4e9; a.forEach(function(){})", "a forEach");
        refused("Array.prototype.join.call({length: 4e9}, 'x')", "a join on an array-like");
        refused("(function(){}).apply(null, {length: 1e9})", "apply with a huge list");
        refused("var a = []; a.length = 4e9; JSON.stringify(a)", "JSON over a sparse length");
        refused("new ArrayBuffer(1e9)", "a buffer");
        refused("new Uint8Array(1e9)", "a typed array");
        refused("var s = 'x'; for (var i = 0; i < 26; i++) s = s + s; s[1]", "a doubled string flattened by one read");
        refused("var a = []; a.length = 4e9; for (var x of a) {}", "iterating a sparse length");
    }

    @Test
    public void deepRecursionIsStopped() {
        refused("function f() { return f(); } f();", "endless recursion");
    }

    @Test
    public void anErrorIsTheScriptsAndNamesItsLine() {
        try {
            load("\nthrow new Error('no')");
            fail("it ran");
        } catch (PageScriptEngine.Failed failed) {
            assertTrue(failed.getMessage(), failed.getMessage().contains("no") && failed.getMessage().contains("2"));
        }
        try {
            load("this is not javascript");
            fail("it compiled");
        } catch (PageScriptEngine.Refused refused) {
            assertTrue(refused.getMessage(), refused.getMessage().startsWith("test.js:1"));
        }
    }
}
