package com.crystalgui.language.run.exec;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import static org.junit.Assume.assumeNotNull;
import static org.junit.Assume.assumeTrue;

import java.util.List;
import java.util.Map;

import org.junit.Test;

import com.crystalgui.language.engine.EngineHost;
import com.crystalgui.language.engine.bridge.JsExecutor;
import com.crystalgui.language.engine.bridge.ScriptCompiler;
import com.crystalgui.language.java.JavaLanguage;
import com.crystalgui.language.java.classpath.HostClasspath;
import com.crystalgui.language.run.ScriptPolicy;

/** A member denied on an allowed class is refused as the script reaches it, in both languages. */
public class MemberRulesAtRunTimeTest {

    private static final ScriptPolicy POLICY = ScriptPolicy.builder()
            .allow("java.util", "java.lang")
            .deny(ScriptPolicy.UNSAFE)
            .deny("java.util.List#add", "java.lang.Object#getClass")
            .denyingEverythingElse()
            .build();

    @Test
    public void javaScriptThroughTheMembrane() throws Throwable {
        EngineHost host = EngineHost.shared(EngineHost.defaultSource());
        assumeNotNull(host);
        JsExecutor js = host.adapter("com.crystalgui.language.js.rhino.exec.RhinoExecutor", JsExecutor.class);
        js.useMemberRules(POLICY::allowsMember, POLICY::allowsClass);
        try {
            assertEquals(0.0, ((Number) run(js, "var l = new java.util.ArrayList(); l.size()")).doubleValue(), 0);
            for (String reach : new String[] {"new java.util.ArrayList().add(1)", "new java.util.ArrayList().getClass()",
                    "new java.lang.StringBuilder().getClass()"}) {
                try {
                    run(js, reach);
                    fail(reach + " ran");
                } catch (Throwable refused) {
                    assertTrue(reach + ": " + refused, String.valueOf(refused.getMessage()).contains("is not reachable"));
                }
            }
        } finally {
            js.useMemberRules(null, null);
        }
    }

    private static Object run(JsExecutor js, String source) throws Throwable {
        JsExecutor.Compiled compiled = js.compile("t.js", source);
        return js.run(compiled, Map.of(), line -> { }, line -> { }, () -> null, POLICY::allowsClass);
    }

    @Test
    public void javaThroughTheMemberScan() {
        assumeTrue(JavaLanguage.register());
        ScriptCompiler.Result compiled = JavaLanguage.engine().compiler().compile("Reach",
                "import java.util.*;\npublic class Reach { public void run() {\n"
                        + "  List<String> l = new ArrayList<>(); l.size(); l.add(\"x\");\n"
                        + "  new ArrayList<String>().add(\"y\");\n"
                        + "  Object o = new StringBuilder(); o.getClass();\n} }\n",
                HostClasspath.detect(), JavaLanguage.engine().releaseLevel());
        assertTrue(String.valueOf(compiled.messages()), compiled.successful());
        List<String> refused = RefusedTypes.membersIn(compiled.classes(), POLICY::allowsMember, POLICY::allowsClass,
                MemberRulesAtRunTimeTest.class.getClassLoader());
        assertTrue(refused.toString(), refused.contains("java.util.List.add"));
        assertTrue("through a subclass: " + refused, refused.contains("java.util.ArrayList.add"));
        assertTrue("on every object: " + refused, refused.contains("java.lang.Object.getClass"));
        assertTrue("size is allowed: " + refused, !refused.contains("java.util.List.size"));
    }
}
