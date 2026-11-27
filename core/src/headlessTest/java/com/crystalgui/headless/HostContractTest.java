package com.crystalgui.headless;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.Assume;
import org.junit.Test;

import static org.junit.Assert.assertTrue;

/**
 * <b>The runtime and an application name where they show only as an {@code ApplicationFrame}</b>, so an application
 * is written once for a window, a screen and the HUD. The runtime's package names no desktop or screen type; no
 * application names {@code WindowFrame}.
 */
public class HostContractTest {

    /** Under {@code app/}: tools that list every widget, not applications. */
    static final Set<String> TOOLS = Set.of("WidgetCensus.java");

    private static final Pattern HOST_TYPES = Pattern.compile("^import\\s+com\\.crystalgui\\.(desktop|screen)[.;]",
            Pattern.MULTILINE);
    private static final Pattern WINDOW_FRAME = Pattern.compile("^import\\s+com\\.crystalgui\\.desktop\\.window\\.WindowFrame;",
            Pattern.MULTILINE);

    @Test
    public void theRuntimeNamesNoHost() throws IOException {
        Set<String> naming = scan("application", HOST_TYPES);
        assertTrue("the runtime names a host's own types; name ApplicationFrame instead: " + naming, naming.isEmpty());
    }

    @Test
    public void noApplicationNamesAWindowFrame() throws IOException {
        Set<String> naming = scan("app", WINDOW_FRAME);
        naming.removeIf(path -> TOOLS.contains(Paths.get(path).getFileName().toString()));
        assertTrue("these applications name WindowFrame; name ApplicationFrame or WindowChrome instead: " + naming,
                naming.isEmpty());
    }

    private static Set<String> scan(String pkg, Pattern pattern) throws IOException {
        String root = System.getProperty("cgui.test.repoRoot");
        Assume.assumeNotNull(root);
        Path dir = Paths.get(root, "core", "src", "main", "java", "com", "crystalgui", pkg);
        Set<String> found = new TreeSet<>();
        try (Stream<Path> files = Files.walk(dir)) {
            for (Path file : (Iterable<Path>) files.filter(p -> p.toString().endsWith(".java"))::iterator) {
                if (pattern.matcher(new String(Files.readAllBytes(file), StandardCharsets.UTF_8)).find()) {
                    found.add(dir.relativize(file).toString().replace('\\', '/'));
                }
            }
        }
        return found;
    }
}
