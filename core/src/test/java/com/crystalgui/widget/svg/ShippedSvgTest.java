package com.crystalgui.widget.svg;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.Test;

import com.crystalgraphics.svg.SvgPicture;

/** Every SVG shipped under {@code assets/crystalgui} loads: a file the reader refuses draws nothing, with one log line. */
public class ShippedSvgTest {

    @Test
    public void everyShippedSvgLoads() throws IOException {
        Path assets = Paths.get("src/main/resources/assets/crystalgui");
        List<String> broken = new ArrayList<>();
        List<Path> files;
        try (Stream<Path> walk = Files.walk(assets)) {
            files = walk.filter(f -> f.toString().endsWith(".svg")).collect(Collectors.toList());
        }
        assertTrue("found " + files.size(), files.size() > 100);
        for (Path file : files) {
            if (SvgPicture.load("crystalgui:" + assets.relativize(file).toString().replace('\\', '/')) == null) {
                broken.add(file.toString());
            }
        }
        assertEquals("[]", broken.toString());
    }
}
