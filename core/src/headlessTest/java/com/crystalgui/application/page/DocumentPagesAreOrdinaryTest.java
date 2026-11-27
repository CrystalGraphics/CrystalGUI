package com.crystalgui.application.page;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import org.junit.Test;

/**
 * A page from a document is an ordinary element once built: no engine code outside the page package asks whether a
 * page came from one. The route that builds it is the one place that names it.
 */
public class DocumentPagesAreOrdinaryTest {

    private static final Path SOURCES = Path.of("src/main/java/com/crystalgui");
    private static final String PAGES = "application/page/";
    /** The route that builds a page, and the format that declares a document's keys and its live inflation. */
    private static final List<String> ALLOWED = List.of("application/nav/Routes.java", "template/UiTemplate.java",
            "template/mirror/DocumentExtras.java");

    @Test
    public void nothingOutsideThePagesAsksWhetherAPageIsADocument() throws IOException {
        assertTrue("run from the core project", Files.isDirectory(SOURCES));
        List<String> asking = new ArrayList<>();
        try (Stream<Path> files = Files.walk(SOURCES)) {
            for (Path file : (Iterable<Path>) files.filter(p -> p.toString().endsWith(".java"))::iterator) {
                String at = SOURCES.relativize(file).toString().replace('\\', '/');
                if (at.startsWith(PAGES) || ALLOWED.contains(at)) continue;
                String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
                if (text.contains("DocumentPage") || text.contains("UiTemplate.Live")) asking.add(at);
            }
        }
        assertEquals("these name a document's page outside its package", List.of(), asking);
    }
}
