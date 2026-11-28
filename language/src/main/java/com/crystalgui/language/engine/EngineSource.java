package com.crystalgui.language.engine;

import com.crystalgraphics.storage.download.CgDownloadLocations;
import com.crystalgraphics.storage.download.CgDownloads;
import com.crystalgraphics.job.progress.CgProgress;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

/**
 * Where a band's jars come from.
 *
 * <h3>Why this is a seam and not a constant</h3>
 *
 * <p>{@link EngineBand} says which versions are correct; that answer is the same everywhere. <em>Where
 * the files are</em> is not, and the candidates are genuinely different in kind: downloaded into the
 * cache, handed over by a Gradle configuration in a dev run, or absent. Baking any one of those in would
 * make the others a special case of it.</p>
 *
 * <p>No jar carries a band: the three together are ~44 MB. A client downloads its own once, on a worker
 * as it loads ({@link #downloadedFrom}), and everything else reads only the verified cache
 * ({@link #cachedIn}), so no thread that draws, ticks or opens a document ever waits on the network.</p>
 *
 * <h3>Nothing here is required</h3>
 *
 * <p>{@link #NONE} is a real deployment, not a failure: a dedicated server that never compiles, a build
 * that ships the editor without the engines, a platform whose band has no jars. It answers with an empty
 * list, {@code EngineClassLoader.over} refuses loudly, and the application falls back to grammar-only
 * colouring — the same three-tier degradation {@code LanguageServices} already describes.</p>
 */
public interface EngineSource {

    /** No engines anywhere. Not an error — see the class note. */
    EngineSource NONE = new EngineSource() {
        @Override
        public List<URL> jarsFor(EngineBand band) {
            return Collections.emptyList();
        }

        @Override
        public String toString() {
            return "EngineSource.NONE";
        }
    };

    /**
     * Every jar this band needs, in classpath order.
     *
     * <p>Empty means "not available here", which the caller is expected to handle. It does not mean the
     * band is wrong.</p>
     */
    List<URL> jarsFor(EngineBand band) throws IOException;

    /**
     * Jars laid out one directory per band — {@code <root>/8/}, {@code <root>/11/}, {@code <root>/17/}.
     *
     * <p>Named by the band's minimum feature version rather than by the enum constant, because the
     * directory is a deployment artifact somebody may lay out by hand and {@code 17} reads as a Java
     * version to everybody. A missing directory yields an empty list rather than throwing: a build that
     * ships only the band it targets is a legitimate build, and it must not fail on the two it omitted.</p>
     */
    static EngineSource directory(Path root) {
        return new EngineSource() {
            @Override
            public List<URL> jarsFor(EngineBand band) throws IOException {
                Path bandDirectory = root.resolve(Integer.toString(band.minimumFeatureVersion()));
                if (!Files.isDirectory(bandDirectory)) return Collections.emptyList();
                List<URL> urls = new ArrayList<>();
                try (Stream<Path> entries = Files.list(bandDirectory)) {
                    // SORTED, so the classpath order is the same on every machine. Files.list gives
                    // filesystem order, which differs between ext4 and NTFS -- and a duplicate class
                    // across two jars then resolves differently per platform, which is the kind of bug
                    // that reproduces for one person and nobody else.
                    for (Path jar : entries.sorted().toArray(Path[]::new)) {
                        if (jar.getFileName().toString().endsWith(".jar")) {
                            urls.add(jar.toUri().toURL());
                        }
                    }
                }
                return urls;
            }

            @Override
            public String toString() {
                return "EngineSource.directory(" + root + ")";
            }
        };
    }

    /**
     * An explicit list, the same for every band.
     *
     * <p>For a dev run and for tests, where a Gradle configuration has already resolved exactly the
     * right jars and asking a directory layout to rediscover them would be re-deriving a known answer.
     * Deliberately band-blind: the caller has already chosen, and pretending otherwise would let a test
     * pass while asking for the wrong band.</p>
     */
    static EngineSource of(Collection<Path> jars) {
        List<Path> copy = new ArrayList<>(jars);
        return new EngineSource() {
            @Override
            public List<URL> jarsFor(EngineBand band) throws IOException {
                List<URL> urls = new ArrayList<>(copy.size());
                for (Path jar : copy) urls.add(jar.toUri().toURL());
                return urls;
            }

            @Override
            public String toString() {
                return "EngineSource.of(" + copy.size() + " jars)";
            }
        };
    }

    /**
     * The jars named by a path-separated string — what a Gradle configuration hands over verbatim.
     *
     * <p>Entries that do not exist are dropped rather than refused. A path list assembled by a build is
     * occasionally stale, and one missing jar should surface as the engine failing to find a class it
     * needs, naming that class, rather than as a startup failure naming a file nobody was looking at.</p>
     */
    static EngineSource ofPathList(String pathList) {
        if (pathList == null || pathList.trim().isEmpty()) return NONE;
        List<Path> jars = new ArrayList<>();
        for (String entry : pathList.split(java.util.regex.Pattern.quote(File.pathSeparator))) {
            String trimmed = entry.trim();
            if (trimmed.isEmpty()) continue;
            Path jar = new File(trimmed).toPath();
            if (Files.isRegularFile(jar)) jars.add(jar);
        }
        return jars.isEmpty() ? NONE : of(jars);
    }

    /**
     * The band's jars in {@code into} as {@code download/locations.json} pins them, when every one is there and
     * matches its pin; empty otherwise. Never touches the network: what every thread but the fetch reads.
     *
     * <pre>{@code
     * EngineSource cache = EngineSource.cachedIn(CrystalGuiDownloads.LOCATIONS, cacheRoot.resolve("engines"));
     * List<URL> jars = cache.jarsFor(EngineBand.detect());   // empty until downloadedFrom has filled it
     * }</pre>
     *
     * <ul>
     *   <li>All or nothing, as the fetch is: a band missing one jar opens and then fails on a class nobody can
     *       explain.</li>
     *   <li>Each call hashes the band's jars. {@code EngineHost.shared} keeps the host once one opens, so this is
     *       paid until then, not per document.</li>
     * </ul>
     */
    static EngineSource cachedIn(CgDownloadLocations locations, Path into) {
        return new EngineSource() {
            @Override
            public List<URL> jarsFor(EngineBand band) throws IOException {
                EngineCacheBand cached = EngineCacheBand.of(locations, into, band);
                if (cached == null || !cached.missing.isEmpty()) return Collections.emptyList();
                return cached.urls();
            }

            @Override
            public String toString() {
                return "EngineSource.cachedIn(" + into + ")";
            }
        };
    }

    /**
     * Fetches a band from the locations {@code download/locations.json} lists for it, into {@code into}.
     *
     * <pre>{@code
     * // on a worker, once, as the game loads: offline it fails only after its retries and timeouts
     * boolean arrived = !EngineSource.downloadedFrom(locations, into, CgProgress.NONE).jarsFor(band).isEmpty();
     * }</pre>
     *
     * <h3>The only fetch</h3>
     *
     * <p>No jar carries a band, so this is how every client gets one: the language mod runs it on a worker as the
     * game loads, and every other reader asks {@link #cachedIn}. A band already in the cache and matching its
     * pins is answered without a request. Offline, it answers empty and the editor colours without analysing,
     * until a later launch has the network.</p>
     *
     * <h3>Verified against the jar's pin, and that is worth more than it looks</h3>
     *
     * <p>A band's jars are the ids {@code engine/<band>/<file>}, pinned to the artifacts Gradle resolved —
     * {@code checkDownloadLocations} fails the build when they drift. So a fetched jar is
     * checked against the exact bytes the build was tested with, and {@code CgCacheFiles.install} writes
     * through a {@code .part} and deletes on mismatch, so a bad transfer leaves nothing behind to be
     * mistaken for a good one next launch.</p>
     *
     * <p><b>All or nothing.</b> A band is a classpath: fifteen jars that resolve each other. A partial set
     * is worse than none, because the engine opens and then fails on whichever class was in the jar that
     * did not arrive — so one failure abandons the whole band and says so.</p>
     */
    static EngineSource downloadedFrom(CgDownloadLocations locations, Path into, CgProgress progress) {
        return new EngineSource() {
            @Override
            public List<URL> jarsFor(EngineBand band) throws IOException {
                EngineCacheBand cached = EngineCacheBand.of(locations, into, band);
                if (cached == null) return Collections.emptyList();
                if (cached.missing.isEmpty()) return cached.urls();

                // ONE BATCH, ONE BAR. Sizes are totalled first so it is determinate from its first
                // frame, each artifact names itself on the detail line, and a failure abandons the set
                // rather than leaving a partial band -- which loads and then fails on a class nobody can
                // explain. All of that is CgDownloads.Batch's, not this method's: it was fifty lines here
                // and the next consumer would have written them again.
                //
                // NO `cancelledWhen` HERE: this runs as the game loads, before there is a workbench to cancel
                // from. When it grows one, this is the line that takes the flag.
                CgDownloads.Batch.Result fetched = CgDownloads.batch(cached.missing)
                        .named("Downloading Java engine (band " + band.minimumFeatureVersion() + ")")
                        .reporting(progress)
                        .into(cached.directory);
                if (!fetched.complete()) {
                    System.err.println("[crystalgui] band " + band.minimumFeatureVersion()
                            + " was not acquired (" + fetched
                            + "); the editor will colour but not analyse");
                    return Collections.emptyList();
                }
                return cached.urls();
            }

            @Override
            public String toString() {
                return "EngineSource.downloadedFrom(engine/<band>/ -> " + into + ")";
            }
        };
    }

    /** Two sources tried in order — the first non-empty answer wins. */
    static EngineSource firstOf(EngineSource... candidates) {
        List<EngineSource> ordered = Arrays.asList(candidates);
        return new EngineSource() {
            @Override
            public List<URL> jarsFor(EngineBand band) throws IOException {
                for (EngineSource candidate : ordered) {
                    if (candidate == null) continue;
                    List<URL> found = candidate.jarsFor(band);
                    if (!found.isEmpty()) return found;
                }
                return Collections.emptyList();
            }

            @Override
            public String toString() {
                return "EngineSource.firstOf" + ordered;
            }
        };
    }
}
