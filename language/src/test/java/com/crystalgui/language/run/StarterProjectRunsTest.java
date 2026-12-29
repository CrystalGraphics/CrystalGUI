package com.crystalgui.language.run;

import com.crystalgui.fs.Resource;
import com.crystalgui.fs.project.ProjectFolders;
import com.crystalgui.language.engine.EngineBand;
import com.crystalgui.language.engine.EngineHost;
import com.crystalgui.language.engine.EngineSource;
import com.crystalgui.language.engine.JavaEngine;
import com.crystalgui.language.java.exec.ScriptHost;
import com.crystalgui.language.js.JsLanguage;
import com.crystalgui.language.js.host.JsHost;
import com.crystalgui.language.run.console.RunConsole;
import com.crystalgui.language.run.exec.ScriptOutput;
import com.crystalgui.text.TextBuffer;
import org.junit.Assume;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** What New Project writes runs as it is. */
public class StarterProjectRunsTest {

    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    @Test
    public void bothStartersRunAndSayHello() throws Throwable {
        Assume.assumeTrue("no staged engine directory; run :language:stageEngines",
                EngineHost.defaultSource() != EngineSource.NONE);
        Assume.assumeTrue(JsLanguage.register(null, EngineHost.defaultSource()));
        EngineBand band = EngineBand.detect();
        EngineSource jars = EngineSource.ofPathList(
                System.getProperty("cgui.test.engineBand" + band.minimumFeatureVersion()));
        Assume.assumeTrue(!jars.jarsFor(band).isEmpty());

        Path projects = folder.getRoot().toPath();
        new ProjectFolders(projects, List.of()).create("Starters", true, true);

        PrintStream realOut = System.out;
        PrintStream realErr = System.err;
        RunConsole console = new RunConsole().attach(new TextBuffer());
        ScriptOutput.install(console);
        try (JavaEngine engine = JavaEngine.open(band, jars);
             ScriptHost java = ScriptHost.of(engine);
             JsHost js = new JsHost(JsLanguage.executor())) {
            ScriptHost.Compiled main = java.compileScript("Main.java",
                    read(projects.resolve("starters/src/main/java/Main.java")), Map.of());
            assertTrue("Main.java: " + main.messages(), main.successful());
            java.run(main.withSource(Resource.of(Resource.SCHEME_PROJECT, "starters/src/main/java/Main.java")), Map.of());

            ScriptRuntime.Compiled script = js.compileScript("Main.js",
                    read(projects.resolve("starters/src/main/js/Main.js")), Map.of());
            assertTrue("Main.js: " + script.messages(), script.successful());
            js.run(script.withSource(Resource.of(Resource.SCHEME_PROJECT, "starters/src/main/js/Main.js")), Map.of());
        } finally {
            System.setOut(realOut);
            System.setErr(realErr);
        }

        console.drain();
        assertEquals(2, console.lineCount());
        assertEquals("Hello from Java", console.lineAt(0).text());
        assertEquals("Hello from JavaScript", console.lineAt(1).text());
    }

    private static String read(Path file) throws Exception {
        return new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
    }
}
