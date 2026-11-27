package com.crystalgui.headless;

import org.junit.Assume;
import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.Assert.assertTrue;

/**
 * <b>Imports of {@code com.crystalgui.net} from outside it may fall and never rise.</b>
 *
 * <p>The application model replaces the remote widget tree; while the two stand side by side, nothing new may come to
 * depend on the old one. Every source tree of the repository is counted: {@code core}'s three source sets,
 * {@code language}, the harness scenes and every loader.</p>
 *
 * <ul>
 *   <li>The count rose: depend on the application model instead.</li>
 *   <li>The count fell: lower {@link #PINNED} to it in the same commit, so the drop is kept.</li>
 * </ul>
 */
public class NetImportsOnlyFallTest {

    /** Import lines naming {@code com.crystalgui.net} outside its own package, as last counted. */
    static final int PINNED = 204;

    private static final Pattern IMPORT = Pattern.compile("^import\\s+(static\\s+)?com\\.crystalgui\\.net[.;]",
            Pattern.MULTILINE);

    @Test
    public void importsOfTheOldStackNeverRise() throws IOException {
        String root = System.getProperty("cgui.test.repoRoot");
        Assume.assumeNotNull(root);
        Path own = Paths.get(root, "core", "src", "main", "java", "com", "crystalgui", "net");
        int[] count = {0};
        StringBuilder where = new StringBuilder();
        Files.walkFileTree(Paths.get(root), new SimpleFileVisitor<Path>() {
            @Override
            public FileVisitResult preVisitDirectory(Path directory, BasicFileAttributes attributes) {
                String name = directory.getFileName() == null ? "" : directory.getFileName().toString();
                // Build output and run folders hold copies; submodules and research checkouts are not ours.
                if (directory.equals(own) || name.equals("build") || name.equals("run") || name.equals("runs")
                        || name.startsWith(".") || name.equals("CrystalGraphics") || name.equals("taffy")
                        || name.equals("gl-debug-harness") || name.equals("research_repos") || name.equals("plan")
                        || name.equals("node_modules")) {
                    return FileVisitResult.SKIP_SUBTREE;
                }
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) throws IOException {
                if (!file.toString().endsWith(".java")) return FileVisitResult.CONTINUE;
                Matcher m = IMPORT.matcher(new String(Files.readAllBytes(file), StandardCharsets.UTF_8));
                int here = 0;
                while (m.find()) here++;
                if (here > 0) {
                    count[0] += here;
                    where.append("\n  ").append(Paths.get(root).relativize(file)).append(": ").append(here);
                }
                return FileVisitResult.CONTINUE;
            }
        });
        assertTrue(count[0] + " imports of com.crystalgui.net, pinned at " + PINNED
                + ": depend on the application model instead" + where, count[0] <= PINNED);
        assertTrue(count[0] + " imports of com.crystalgui.net, pinned at " + PINNED
                + ": lower NetImportsOnlyFallTest.PINNED to " + count[0], count[0] >= PINNED);
    }
}
