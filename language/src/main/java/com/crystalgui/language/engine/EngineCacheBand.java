package com.crystalgui.language.engine;

import com.crystalgraphics.storage.cache.CgCacheFiles;
import com.crystalgraphics.storage.download.CgDownloadLocations;
import com.crystalgraphics.storage.download.CgDownloads;

import java.io.IOException;
import java.net.URL;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * One band's jars in the cache, as {@code download/locations.json} pins them: where each goes, and which are not
 * there yet or fail their pin. What {@link EngineSource#cachedIn} and {@link EngineSource#downloadedFrom} share.
 *
 * <ul>
 *   <li>Reading it hashes every jar present: never on a per-frame path.</li>
 *   <li>A file name out of the shipped file becomes a path, so one naming another directory is skipped.</li>
 * </ul>
 */
final class EngineCacheBand {

    /** Every jar, in id order, so the classpath is the same whichever happened to be cached. */
    final List<Path> jars = new ArrayList<>();
    /** The ones to fetch. */
    final List<CgDownloads.Artifact> missing = new ArrayList<>();
    /** Where the band's jars live. */
    final Path directory;

    private EngineCacheBand(Path directory) {
        this.directory = directory;
    }

    /** {@code band}'s jars under {@code into}; null when the file pins none for it. */
    static EngineCacheBand of(CgDownloadLocations locations, Path into, EngineBand band) throws IOException {
        String prefix = "engine/" + band.minimumFeatureVersion() + "/";
        List<String> ids = locations.idsUnder(prefix);
        if (ids.isEmpty()) return null;
        EngineCacheBand cached = new EngineCacheBand(into.resolve(String.valueOf(band.minimumFeatureVersion())));
        for (String id : ids) {
            String fileName = id.substring(prefix.length());
            if (fileName.indexOf('/') >= 0 || fileName.indexOf('\\') >= 0 || fileName.contains("..")) continue;
            Path target = cached.directory.resolve(fileName);
            cached.jars.add(target);
            CgDownloads.Request request = CgDownloads.located(locations, id);
            if (!CgCacheFiles.isValid(target, request.digest())) {
                cached.missing.add(new CgDownloads.Artifact(fileName, request));
            }
        }
        return cached;
    }

    /** The jars as a classpath. */
    List<URL> urls() throws IOException {
        List<URL> urls = new ArrayList<>(jars.size());
        for (Path jar : jars) urls.add(jar.toUri().toURL());
        return urls;
    }
}
