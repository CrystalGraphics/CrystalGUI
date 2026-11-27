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
 * <b>{@code ScreenKind} and {@code ScreenContext} are the container screens' alone</b>, until containers become
 * applications and both go. An application is shown as a screen with {@code presents(Presentation.SCREEN)}.
 *
 * <ul>
 *   <li>A class outside {@link #ALLOWED} names one: make it an application kind instead.</li>
 *   <li>A class in it no longer does: take it off the list in the same commit.</li>
 * </ul>
 */
public class ScreenKindOnlyForContainersTest {

    /** Main sources that may name them, relative to {@code core/src/main/java/com/crystalgui/}. */
    static final Set<String> ALLOWED = Set.of(
            "app/screens/InventoryScreen.java",
            "screen/CgUiScreen.java",
            "screen/ContainerView.java",
            "screen/GameScreen.java",
            "screen/ScreenContext.java",
            "screen/ScreenKind.java",
            "screen/ServerScreens.java",
            "widget/game/ContainerScreenKind.java",
            "widget/game/ContainerSlots.java");

    private static final Pattern NAMED = Pattern.compile("\\b(ScreenKind|ScreenContext)\\b");

    @Test
    public void onlyContainerScreensNameThem() throws IOException {
        String root = System.getProperty("cgui.test.repoRoot");
        Assume.assumeNotNull(root);
        Path main = Paths.get(root, "core", "src", "main", "java", "com", "crystalgui");
        Set<String> naming = new TreeSet<>();
        try (Stream<Path> files = Files.walk(main)) {
            for (Path file : (Iterable<Path>) files.filter(p -> p.toString().endsWith(".java"))::iterator) {
                if (NAMED.matcher(new String(Files.readAllBytes(file), StandardCharsets.UTF_8)).find()) {
                    naming.add(main.relativize(file).toString().replace('\\', '/'));
                }
            }
        }
        Set<String> added = new TreeSet<>(naming);
        added.removeAll(ALLOWED);
        assertTrue("these name ScreenKind or ScreenContext; show them as an application kind instead: " + added,
                added.isEmpty());
        Set<String> gone = new TreeSet<>(ALLOWED);
        gone.removeAll(naming);
        assertTrue("these no longer name them; take them off ALLOWED: " + gone, gone.isEmpty());
    }
}
