package com.crystalgui.language.engine;

import com.crystalgraphics.storage.download.CgDownloadLocations;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * The engine cache every thread but the load-time fetch reads: a band is answered only whole and matching its pins,
 * and never by asking the network. The locations name unreachable hosts, so a request would fail the answer.
 */
public class CachedEngineSourceTest {

    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    private static final byte[] ENGINE = "engine bytes".getBytes(StandardCharsets.UTF_8);
    private static final byte[] TOOL = "tool bytes".getBytes(StandardCharsets.UTF_8);

    private static CgDownloadLocations locations() throws Exception {
        String json = """
                {
                  "format": 1,
                  "self": ["https://example.invalid/locations.json"],
                  "repositories": {"central": ["https://central.example.invalid/{path}"]},
                  "files": {},
                  "engines": {
                    "from": ["central"],
                    "bands": {"8": {"org.example:engine:1.0": "%s", "org.example:tool:2.0": "%s"}}
                  }
                }
                """.formatted(sha1(ENGINE), sha1(TOOL));
        return CgDownloadLocations.of(json, null, null, false);
    }

    private static String sha1(byte[] bytes) throws Exception {
        StringBuilder hex = new StringBuilder("sha1:");
        for (byte b : MessageDigest.getInstance("SHA-1").digest(bytes)) hex.append(String.format("%02x", b));
        return hex.toString();
    }

    private Path band(Path cache) throws Exception {
        Path directory = Files.createDirectories(cache.resolve("8"));
        Files.write(directory.resolve("engine-1.0.jar"), ENGINE);
        Files.write(directory.resolve("tool-2.0.jar"), TOOL);
        return directory;
    }

    @Test
    public void aWholeMatchingBandIsAnsweredInIdOrder() throws Exception {
        Path cache = folder.newFolder("engines").toPath();
        band(cache);
        List<URL> jars = EngineSource.cachedIn(locations(), cache).jarsFor(EngineBand.JAVA_8);
        assertEquals(2, jars.size());
        assertTrue(jars.get(0).toString().endsWith("engine-1.0.jar"));
        assertTrue(jars.get(1).toString().endsWith("tool-2.0.jar"));
    }

    @Test
    public void aBandMissingOneJarIsNotAnswered() throws Exception {
        Path cache = folder.newFolder("engines").toPath();
        Files.delete(band(cache).resolve("tool-2.0.jar"));
        assertTrue(EngineSource.cachedIn(locations(), cache).jarsFor(EngineBand.JAVA_8).isEmpty());
    }

    @Test
    public void aJarFailingItsPinIsNotAnswered() throws Exception {
        Path cache = folder.newFolder("engines").toPath();
        Files.write(band(cache).resolve("engine-1.0.jar"), "tampered".getBytes(StandardCharsets.UTF_8));
        assertTrue(EngineSource.cachedIn(locations(), cache).jarsFor(EngineBand.JAVA_8).isEmpty());
    }

    @Test
    public void aBandTheFileDoesNotPinIsNotAnswered() throws Exception {
        Path cache = folder.newFolder("engines").toPath();
        band(cache);
        assertTrue(EngineSource.cachedIn(locations(), cache).jarsFor(EngineBand.JAVA_17).isEmpty());
    }
}
