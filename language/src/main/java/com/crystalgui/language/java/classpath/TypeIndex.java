package com.crystalgui.language.java.classpath;

import com.crystalgui.text.lang.ProjectSources;
import com.crystalgui.language.platform.ScriptService;

import com.crystalgui.text.SimilarNames;

import com.crystalgui.text.lang.SymbolKind;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Every type name on the classpath, so an unimported one can be offered and imported on accept — §15.4.
 *
 * <h3>Names only, from the classpath's own directory structure</h3>
 *
 * <p>A class file's <em>path</em> already spells its binary name, so building this needs no parsing and no
 * classloading at all — reading {@code java/util/ArrayList.class} out of a jar's central directory is
 * enough. That matters more than it sounds: <b>loading</b> the classes to enumerate them would run every
 * static initialiser on the classpath, which for a Minecraft host means initialising the game.</p>
 *
 * <h3>Built once, lazily, and shared by every document</h3>
 *
 * <p>The classpath does not change while the process runs, so this is per-engine rather than per-document.
 * The first query pays for the scan; there is no background warm-up, because a warm-up that runs at startup
 * pays the cost on every launch including the ones where nobody opens a Java file.</p>
 *
 * <h3>What it deliberately does not do</h3>
 *
 * <p>No members, no signatures, no hierarchy — those all need the class file's <em>contents</em> and belong
 * to the compiler, which already has them. This answers exactly one question: "what types exist whose simple
 * name starts like this". Anything more is a second, worse copy of ECJ's own index.</p>
 */
public final class TypeIndex {

    // ── VISIBILITY NOTE ────────────────────────────────────────────────────────────────────────
    //
    // This was package-private, and the widening is deliberate rather than incidental: "which types are
    // on the classpath" stopped being a Java-only question when a .js file gained `Java.type("a.b.C")`
    // completion, and the answer is the same scan of the same classpath. A second index for JavaScript
    // would be fifty thousand entries and one filesystem walk, duplicated, to answer identically.
    //
    // Only the query surface is public -- `matching`, `kindOf`, `Entry`, `Match`, `Kind`. The scanning,
    // the caches and the class-file reading stay package-private, so a caller cannot reach past the
    // question into how it is answered.

    /**
     * One type: enough to draw a row, write the import, and later find its bytes.
     *
     * <p>{@code container} is where the class file lives — {@code jar:}, {@code dir:} or {@code jrt:} and a
     * root. The <b>same String instance</b> is shared by every entry from one archive, so this costs a
     * pointer per entry rather than a copy, which matters at fifty thousand of them.</p>
     */
    /**
     * A type the classpath holds.
     *
     * <h3>Two spellings, because a NESTED type has two</h3>
     *
     * <p>{@code WorldSettings.GameType} is what an author writes and what an import must say;
     * {@code WorldSettings$GameType} is what the class file is called. For a top-level type they are the
     * same string, which is why one field served until nested types were indexed at all.</p>
     *
     * @param packageName for a nested type this is the ENCLOSING TYPE, not a package — so
     *                    {@link #qualifiedName} spells the importable name and {@code simpleName} stays
     *                    what somebody types to find it
     * @param binaryName  the class file's own name, {@code $} and all
     */
    public record Entry(String simpleName, String packageName, String container, String binaryName) {

        /** A top-level type, whose two spellings are the same. */
        public Entry(String simpleName, String packageName, String container) {
            this(simpleName, packageName, container,
                    packageName.isEmpty() ? simpleName : packageName + "." + simpleName);
        }

        public String qualifiedName() {
            return packageName.isEmpty() ? simpleName : packageName + "." + simpleName;
        }

        /** From the BINARY name — a nested type does not live at {@code Outer/Inner.class}. */
        String classFilePath() {
            return binaryName.replace('.', '/') + ".class";
        }
    }

    /**
     * A scan wider than this is a classpath problem, not an index problem.
     *
     * <p>The cap exists so a pathological classpath degrades into a smaller index rather than into a stalled
     * editor — and it is logged when hit, because an index that silently stops halfway looks like a missing
     * type rather than a truncated scan.</p>
     *
     * <p>Public because it is the number §7.3's memory budget has to be checked against: the budget is
     * about a FULL index rather than about whichever classpath a machine happens to have, and this is
     * what a full one means. @see TypeIndexScaleBenchmark</p>
     */
    public static final int MAX_TYPES = 60_000;

    /** Kept to a handful so the popup is not a wall of near-identical names. */
    private static final int MAX_RESULTS = 40;

    /**
     * Packages get their own, larger budget, because they are FEW and cutting them is what shows.
     *
     * <p>Forty is the right size for a list of types: it is a sample of something unbounded, and a
     * narrower query gives a better one. A package list is not that — {@code net.minecraft} has
     * twenty-seven sub-packages and that is the whole answer, so trimming it does not sample anything,
     * it just loses {@code block}, {@code item}, {@code nbt} and most of the rest with nothing to
     * suggest they existed. A package tree is wide at the top and shallow, so this bounds a pathological
     * classpath without ever biting a real one.</p>
     */
    private static final int MAX_PACKAGES = 500;

    /**
     * The types directly in ONE package get the package budget, not the search budget.
     *
     * <p>Forty is right for a <em>search</em>: {@link #matching} is asked about a simple name and the
     * classpath is unbounded, so its answer is a sample and a narrower query gives a better one. An
     * import query is not a search. {@code java.util.} names a set that is finite, closed and known —
     * ninety-six types on a modern JDK — and IntelliJ shows the whole of it, scrolled.</p>
     *
     * <p>Capping it at forty samples nothing: it truncates by ALPHABET, so {@code java.util.} stopped
     * inside the {@code F}s and {@code List}, {@code Map} and {@code Set} were absent from their own
     * package. The list is sorted by name, so the missing half is always the same half — which reads as
     * the index not having those types rather than as a cap, because everything shown is correct.</p>
     *
     * <p>This is exactly the argument {@link #MAX_PACKAGES} already makes one field up, and it applies
     * with more force here: a sub-package list is a few dozen, and a package's type list is a few
     * hundred at worst. Both bound a pathological classpath without ever biting a real one.</p>
     */
    private static final int MAX_PACKAGE_TYPES = 500;

    private final List<String> classpath;
    private List<Entry> entries;

    /** Qualified name to entry, so the hierarchy walk can find an ancestor outside its own container. */
    private final java.util.Map<String, Entry> byName = new java.util.HashMap<>();

    /** Written last by the build, so a reader that sees it true sees {@code byName} whole -- lock-free. */
    private volatile boolean ready;

    public TypeIndex(List<String> classpath) {
        this.classpath = classpath == null ? List.of() : List.copyOf(classpath);
    }

    /**
     * What {@link #matching} found, and whether there was more of it.
     *
     * <p>The second half is not bookkeeping. A completion list built from a truncated index must be
     * reported {@link com.crystalgui.text.lang.CompletionList#incomplete}, or the session filters the forty
     * names it was given locally and never asks again as the query narrows — so typing {@code CgTex} shows
     * whatever forty things started with {@code C}, and the type actually being typed is not among them.</p>
     */
    public record Match(List<Entry> entries, boolean truncated) {
    }

    /**
     * Types whose simple name matches {@code prefix}, best first.
     *
     * <h3>Subsequence, not just prefix — because the consumer matches that way</h3>
     *
     * <p>This filtered with {@code startsWith} while {@link com.crystalgui.core.search.SearchMatcher},
     * which ranks the list afterwards, matches scattered characters. An index that pre-filters more
     * strictly than the thing consuming it is worse than no index: typing {@code CgRenderer} found nothing,
     * because <em>nothing</em> starts with that — {@code CgCurveBatch}, {@code CgQuadBatch} and
     * {@code CgTextRenderer} were never handed over to be ranked. The one row that did appear had survived
     * from an earlier, shorter query's batch, which made it look like an index with a single entry in it.
     * </p>
     *
     * <p>The two filters have to agree, and this is the side that moves: the matcher's rule is the one the
     * user can see working on every other row in the popup.</p>
     *
     * <h3>A cheap test first, because this runs over every type on the machine</h3>
     *
     * <p>{@code SearchMatcher}'s subsequence tier is a small dynamic program — right for ranking forty
     * candidates and far too much for fifty thousand on every keystroke. {@link #isSubsequence} is a single
     * linear scan with no allocation, and it is <b>exactly the same predicate</b>: anything it rejects the
     * DP would also reject, so nothing is lost by asking the cheap question first.</p>
     */
    /**
     * A view of this index that hides what a policy refuses.
     *
     * <p>A <b>view</b> and not a copy, because the index is shared per classpath and holds fifty thousand
     * entries: filtering it would mean a second scan and a second fifty thousand, and the policy is a
     * property of the <em>asker</em> rather than of the classpath. The filter is applied to the answer, so
     * two callers with different policies read the same index.</p>
     *
     * <p>A {@link Predicate} rather than the policy type, so this package stays free of {@code language.run}
     * — the same reason every crossing into an engine is a JDK type.</p>
     */
    public Filtered filtered(Predicate<String> allowsClass) {
        return filtered(allowsClass, ProjectSources.NONE);
    }

    /** The classpath and one project's types, less what {@code allowsClass} refuses. */
    public Filtered filtered(Predicate<String> allowsClass, ProjectSources project) {
        return new Filtered(this, allowsClass, project);
    }

    /** @see #filtered */
    public static final class Filtered {

        private final TypeIndex index;
        private final Predicate<String> allowsClass;

        private final ProjectSources project;

        private Filtered(TypeIndex index, Predicate<String> allowsClass, ProjectSources project) {
            this.project = project;
            this.index = index;
            this.allowsClass = allowsClass;
        }

        /**
         * As {@link TypeIndex#matching}, minus what the policy refuses.
         *
         * <p>{@code truncated} is carried through unchanged: it says the index had more to give, which is
         * still true after filtering and is what makes the consumer ask again as the query narrows.</p>
         */
        public Match matching(String prefix) {
            Match all = index.matching(prefix, project);
            if (allowsClass == null) return all;
            List<Entry> kept = new ArrayList<>(all.entries().size());
            for (Entry entry : all.entries()) {
                if (allowsClass.test(entry.qualifiedName())) kept.add(entry);
            }
            return new Match(kept, all.truncated());
        }

        /** As {@link TypeIndex#allUnder}, minus what the policy refuses. */
        public Match allUnder(String qualifiedPrefix) {
            Match all = index.allUnder(qualifiedPrefix, project);
            if (allowsClass == null) return all;
            List<Entry> kept = new ArrayList<>(all.entries().size());
            for (Entry entry : all.entries()) {
                if (allowsClass.test(entry.qualifiedName())) kept.add(entry);
            }
            return new Match(kept, all.truncated());
        }

        /** As {@link TypeIndex#childrenOf}, minus what the policy refuses. */
        public Children childrenOf(String parentPackage, String partialSegment) {
            Children all = index.childrenOf(parentPackage, partialSegment, project);
            if (allowsClass == null) return all;
            List<Entry> kept = new ArrayList<>(all.types().size());
            for (Entry entry : all.types()) {
                if (allowsClass.test(entry.qualifiedName())) kept.add(entry);
            }
            // Packages are not filtered: a policy names CLASSES, and a package that holds one refused
            // class and twenty permitted ones still exists. Hiding it would make the permitted twenty
            // unreachable.
            return new Children(all.packages(), kept, all.truncated());
        }

        public Kind kindOf(Entry entry) {
            return index.kindOf(entry);
        }
    }

    /**
     * Every type whose <b>qualified</b> name begins with {@code qualifiedPrefix}.
     *
     * <p>A different question from {@link #matching}, which asks about a SIMPLE name and is what a
     * completion prefix wants. This one answers "what is under this package", which is what a dot after
     * {@code java.util} asks — and there is no way to phrase it as a simple-name query, because the thing
     * being narrowed is the package rather than the class.</p>
     *
     * <p>Bounded like the other, and for the same reason: {@code java.} covers most of the JDK, and a
     * consumer that took the whole answer would be building thirty thousand completion rows to show
     * twenty. Truncation is reported so the session asks again as the query narrows.</p>
     */
    /**
     * How many types the scan found — a question <em>about</em> the index, not a way past it.
     *
     * <p>Every other public method is bounded by {@link #MAX_RESULTS}, deliberately, so none of them can
     * answer this: {@code allUnder("java")} stops at forty because a consumer taking the whole answer
     * would be building thirty thousand rows to show twenty. That left the size unobservable, and this
     * class's own comments assert "fifty thousand entries" in three places with nothing having counted
     * them. Builds the index if it has not been built.</p>
     *
     * <p>Cheap and honest to expose: it returns an {@code int}, hands out no {@link Entry}, and is what
     * {@code TypeIndexScaleBenchmark} reads to answer §23 row 7.</p>
     */
    public int size() {
        ensureBuilt();
        return entries.size();
    }

    /** Over the classpath alone. */
    public Match allUnder(String qualifiedPrefix) {
        return allUnder(qualifiedPrefix, ProjectSources.NONE);
    }

    public Match allUnder(String qualifiedPrefix, ProjectSources project) {
        if (qualifiedPrefix == null || qualifiedPrefix.isEmpty()) return new Match(List.of(), false);
        ensureBuilt();
        List<Entry> under = new ArrayList<>();
        boolean truncated = false;
        // THE WORKSPACE FIRST, and first for two reasons. A project file outranks a jar publishing the
        // same name -- the ordering the whole stack uses -- and, more practically, it must never be the
        // thing the cap drops: `net.minecraft` alone holds ~4,300 classes, so a workspace type walked
        // second would be truncated away by a package it has nothing to do with. @see #projectEntries
        for (Entry entry : projectEntries(project)) {
            if (!startsUnder(entry.packageName(), qualifiedPrefix)) continue;
            under.add(entry);
        }
        for (Entry entry : entries) {
            // THE PACKAGE, NOT THE QUALIFIED NAME. `entry.packageName()` is shared between every entry of
            // one package, so this is a prefix test on an interned string rather than a concatenation per
            // entry -- which matters at fifty thousand of them, walked on a keystroke.
            if (!startsUnder(entry.packageName(), qualifiedPrefix)) continue;
            if (under.size() >= MAX_RESULTS) {
                truncated = true;
                break;
            }
            under.add(entry);
        }
        return new Match(under, truncated);
    }

    /** What sits directly under one package: its sub-package names, and the types in it. */
    public record Children(List<String> packages, List<Entry> types, boolean truncated) {
    }

    /** Over the classpath alone. */
    public Children childrenOf(String parentPackage, String partialSegment) {
        return childrenOf(parentPackage, partialSegment, ProjectSources.NONE);
    }

    /**
     * The one query an {@code import} line needs: sub-packages and types <b>directly</b> under a package.
     *
     * <h3>Why neither of the other two can answer it</h3>
     *
     * <p>{@link #matching} takes a simple name, and an import is a qualified one. {@link #allUnder}
     * matches on a dot boundary, so a half-typed segment — {@code java.ut} — is not a package and matches
     * nothing, which is exactly when a completion list should be helping.</p>
     *
     * <h3>The cap belongs on the ANSWER, not on the scan</h3>
     *
     * <p>A capped scan truncates by <em>alphabet</em>. {@code net.minecraft} holds about 4,300 classes, so
     * stopping after forty entries stops inside {@code net.minecraft.client} — and the sub-packages
     * derived from those forty were {@code entity}, {@code gui}, {@code multiplayer} and a handful more,
     * with {@code block}, {@code item}, {@code init}, {@code nbt} and most of the rest simply absent.
     * Worse, {@code net.minecraft.client.Minecraft} was missing from its own package while two classes
     * alphabetically before it were shown.</p>
     *
     * <p>So this is a full pass with the two output lists bounded <b>separately</b>, and both bounds are
     * sized for a package rather than for a search: a sub-package set is a few dozen and a package's own
     * types a few hundred, so in practice the whole of both survives. @see #MAX_PACKAGE_TYPES</p>
     *
     * @param parentPackage the completed part, {@code ""} for the top level
     * @param partialSegment what has been typed of the next segment, possibly empty
     */
    public Children childrenOf(String parentPackage, String partialSegment, ProjectSources project) {
        ensureBuilt();
        String parent = parentPackage == null ? "" : parentPackage;
        String partial = partialSegment == null ? "" : partialSegment;
        String prefix = parent.isEmpty() ? "" : parent + ".";

        // SORTED AND DEDUPED. A package is a segment shared by everything in it, so the same name arrives
        // once per class -- thousands of times for `net.minecraft.block`. A segment the workspace and a
        // jar both declare lands here once, which is right: `com` is one package however many roots
        // contribute to it.
        java.util.TreeSet<String> packages = new java.util.TreeSet<>();
        List<Entry> types = new ArrayList<>();

        // THE WORKSPACE FIRST -- see the note in `allUnder` for why the order is load-bearing.
        boolean truncated = collectChildren(projectEntries(project), parent, partial, prefix, packages, types);
        truncated |= collectChildren(entries, parent, partial, prefix, packages, types);

        List<String> named = new ArrayList<>(packages);
        if (named.size() > MAX_PACKAGES) {
            named = new ArrayList<>(named.subList(0, MAX_PACKAGES));
            truncated = true;
        }
        return new Children(named, types, truncated);
    }

    /**
     * One source's contribution to {@link #childrenOf} — its own types, and the next segment of its
     * sub-packages.
     *
     * <p>Its own method because there are two sources and the body is twenty lines: a second transcription
     * of it would be a second place for the dot-boundary arithmetic to be wrong, and the two would agree
     * for as long as nobody edited one of them.</p>
     *
     * @return whether the type cap was reached; the caller ORs it across sources
     */
    private static boolean collectChildren(Iterable<Entry> from, String parent, String partial,
                                           String prefix, Set<String> packages, List<Entry> types) {
        boolean truncated = false;
        for (Entry entry : from) {
            String owner = entry.packageName();
            if (owner.equals(parent)) {
                if (!startsWith(entry.simpleName(), partial)) continue;
                if (types.size() >= MAX_PACKAGE_TYPES) {
                    truncated = true;
                    continue;
                }
                types.add(entry);
                continue;
            }
            if (!prefix.isEmpty() && !owner.startsWith(prefix)) continue;
            if (prefix.isEmpty() && owner.isEmpty()) continue;

            String remainder = prefix.isEmpty() ? owner : owner.substring(prefix.length());
            int dot = remainder.indexOf('.');
            String segment = dot < 0 ? remainder : remainder.substring(0, dot);
            if (startsWith(segment, partial)) packages.add(segment);
        }
        return truncated;
    }

    /** Case-insensitive, because a completion list is matched the way names are typed rather than spelt. */
    private static boolean startsWith(String candidate, String prefix) {
        return prefix.isEmpty() || candidate.regionMatches(true, 0, prefix, 0, prefix.length());
    }

    /** Whether {@code packageName} is at or under {@code prefix}, on a dot boundary. */
    private static boolean startsUnder(String packageName, String prefix) {
        String bare = prefix.endsWith(".") ? prefix.substring(0, prefix.length() - 1) : prefix;
        if (!packageName.startsWith(bare)) return false;
        return packageName.length() == bare.length() || packageName.charAt(bare.length()) == '.';
    }

    /** Over the classpath alone. */
    public Match matching(String prefix) {
        return matching(prefix, ProjectSources.NONE);
    }

    public Match matching(String prefix, ProjectSources project) {
        if (prefix == null || prefix.isEmpty()) return new Match(List.of(), false);
        ensureBuilt();
        String needle = prefix.toLowerCase(Locale.ROOT);
        List<Entry> prefixed = new ArrayList<>();
        List<Entry> scattered = new ArrayList<>();
        // THE WORKSPACE'S OWN TYPES, walked first so they hold the head of each tier. @see #projectEntries
        List<Entry> projectPrefixed = new ArrayList<>();
        List<Entry> projectScattered = new ArrayList<>();
        for (Entry entry : projectEntries(project)) {
            String candidate = entry.simpleName().toLowerCase(Locale.ROOT);
            if (candidate.startsWith(needle)) projectPrefixed.add(entry);
            else if (isSubsequence(needle, candidate)) projectScattered.add(entry);
        }
        for (Entry entry : entries) {
            String candidate = entry.simpleName().toLowerCase(Locale.ROOT);
            if (candidate.startsWith(needle)) {
                if (prefixed.size() < MAX_RESULTS) prefixed.add(entry);
            } else if (scattered.size() < MAX_RESULTS && isSubsequence(needle, candidate)) {
                scattered.add(entry);
            }
            // BOUNDED PER BUCKET, and the scan stops only when BOTH are full.
            //
            // A single combined bound truncated by ALPHABET rather than by quality: entries are walked in
            // name order, so a cheap query whose scattered matches fill the quota early ends the scan
            // before the letter the user actually typed. `CgText` returned four rows and none of them was
            // CgTexture -- a plain prefix hit, sitting past the cut-off because a few hundred unrelated
            // subsequence matches had already used it up. `CgRenderer` was unaffected only because its
            // longer, rarer character run matched almost nothing on the way.
            if (prefixed.size() >= MAX_RESULTS && scattered.size() >= MAX_RESULTS) break;
        }

        // A real prefix hit beats any scattered one, whatever their lengths -- the same tier ordering
        // SearchMatcher applies, kept here so this list arrives already in the order the ranking will
        // agree with rather than being reshuffled a step later.
        prefixed.sort(BY_BREVITY);
        scattered.sort(BY_BREVITY);
        projectPrefixed.sort(BY_BREVITY);
        projectScattered.sort(BY_BREVITY);

        // TIER FIRST, THEN PROXIMITY -- a real prefix hit beats any scattered one whatever it belongs to,
        // and within a tier the workspace's own code beats the classpath's. That is IntelliJ's order (its
        // weighers rank by match quality and only then by proximity) and it matters most in the case that
        // prompted it: typing `Formatter` in a file that declares one offered java.util.Formatter,
        // java.util.logging.Formatter and a JavaFX accessor, and not the class in the next tab.
        List<Entry> hits = new ArrayList<>(projectPrefixed);
        hits.addAll(prefixed);
        hits.addAll(projectScattered);
        hits.addAll(scattered);

        boolean truncated = hits.size() > MAX_RESULTS;
        return new Match(truncated ? new ArrayList<>(hits.subList(0, MAX_RESULTS)) : hits, truncated);
    }

    /**
     * The workspace's declared types, as index entries.
     *
     * <h3>Derived per query, and deliberately not held</h3>
     *
     * <p>This index is built once per CLASSPATH and cached across documents — a jar does not change while
     * the editor is open. A workspace does: every file created, renamed or deleted changes this answer, so
     * an entry list stored beside {@code entries} would be stale with nothing to invalidate it, and the
     * failure would be a type that exists and is never offered.</p>
     *
     * <p>The cost is a walk over the project's names per query, against a classpath scan of up to sixty
     * thousand that already happens on the same keystroke. The provider answers from the crawl with no
     * I/O, which is what makes that affordable.</p>
     *
     * <p>{@code container} is a marker rather than a real root: there are no bytes to read, so
     * {@link #kindOf} falls through to its documented CLASS default. That is the honest answer here — a
     * project type has no class file to state otherwise, and the alternative is parsing source during a
     * keystroke to choose an icon.</p>
     */
    private static List<Entry> projectEntries(ProjectSources project) {
        List<String> names;
        try {
            names = project.declaredTypes();
        } catch (RuntimeException unavailable) {
            return List.of();
        }
        if (names == null || names.isEmpty()) return List.of();
        List<Entry> out = new ArrayList<>(names.size());
        for (String name : names) {
            if (name == null || name.isEmpty()) continue;
            int dot = name.lastIndexOf('.');
            String simple = dot < 0 ? name : name.substring(dot + 1);
            String pkg = dot < 0 ? "" : name.substring(0, dot);
            out.add(new Entry(simple, pkg, PROJECT_CONTAINER));
        }
        return out;
    }

    /** Where a workspace type "lives". Shared, so every project entry costs a pointer. */
    private static final String PROJECT_CONTAINER = "project:";

    /** Shortest first, then alphabetical — a total order, so the list cannot permute between keystrokes. */
    private static final Comparator<Entry> BY_BREVITY =
            Comparator.comparingInt((Entry e) -> e.simpleName().length()).thenComparing(Entry::simpleName);

    /** Whether every character of {@code needle} appears in {@code candidate}, in order. Both lower-case. */
    private static boolean isSubsequence(String needle, String candidate) {
        if (needle.length() > candidate.length()) return false;
        int at = 0;
        for (int i = 0; i < candidate.length() && at < needle.length(); i++) {
            if (candidate.charAt(i) == needle.charAt(at)) at++;
        }
        return at == needle.length();
    }

    /** Over the classpath alone. */
    public List<String> similar(String simpleName) {
        return similar(simpleName, ProjectSources.NONE);
    }

    /**
     * Qualified names of types a keystroke or two away from {@code simpleName} — "did you mean".
     *
     * <p>A separate walk from {@link #matching}, not a mode of it: that one asks "what starts like this",
     * this asks "what is this a misspelling of", and {@code Strimg} answers the second and not the first.
     * The distance function cuts off past the tolerance, and the length pre-check in {@code SimilarNames}
     * skips most of the index before it is ever computed, so this stays affordable over fifty thousand
     * entries — it runs on a hover, not a keystroke, and never on a name that resolved.</p>
     *
     * <p>Two packages offering the same simple name both come back, in a fixed order, so the correction
     * can offer each and say which is which; ranking is by simple name and the qualified names then follow
     * their simple name's rank.</p>
     */
    public List<String> similar(String simpleName, ProjectSources project) {
        if (simpleName == null || simpleName.isEmpty()) return List.of();
        ensureBuilt();
        // HOISTED, because both passes below need it and it is derived per call. @see #projectEntries
        List<Entry> own = projectEntries(project);
        Set<String> simple = new LinkedHashSet<>();
        for (Entry entry : own) simple.add(entry.simpleName());
        for (Entry entry : entries) simple.add(entry.simpleName());
        List<String> rankedSimple = SimilarNames.rank(simpleName, simple);
        if (rankedSimple.isEmpty()) return List.of();

        List<String> qualified = new ArrayList<>();
        for (String candidate : rankedSimple) {
            // THE WORKSPACE FIRST, so a misspelling of the author's own type suggests their file rather
            // than a jar that happens to share the name.
            for (Entry entry : own) {
                if (entry.simpleName().equals(candidate)) qualified.add(entry.qualifiedName());
            }
            for (Entry entry : entries) {
                if (entry.simpleName().equals(candidate)) qualified.add(entry.qualifiedName());
            }
        }
        return qualified;
    }

    // ── What a type IS, read from its access flags ──────────────────────────────────────────────

    /**
     * The kind and abstractness of {@code entry}, read from its class file.
     *
     * <h3>Lazily, and only for what is being shown</h3>
     *
     * <p>The path spells the NAME and says nothing about what the type is — everything else is in the access
     * flags, and reading those means opening the file. Doing it during the scan would mean opening fifty
     * thousand of them, which is tens of seconds; doing it for the forty rows a query returns is a handful
     * of milliseconds, and the answer is memoised because the same names come back on every keystroke.</p>
     *
     * <p>Through ASM, which is already here for the mapping layer, rather than by hand-parsing the constant
     * pool to reach one {@code u2}. {@code SKIP_CODE} and friends are unnecessary — {@code getAccess} and
     * {@code getSuperName} read the header without visiting anything.</p>
     *
     * <p><b>Failure is silent and answers CLASS.</b> An unreadable entry is a jar that changed under us or a
     * malformed class, and the right response is the majority answer rather than no row at all: the name is
     * still correct and still worth offering.</p>
     */
    public Kind kindOf(Entry entry) {
        return kinds.computeIfAbsent(entry.qualifiedName(), name -> readKind(entry));
    }

    /**
     * Whether the type named {@code qualifiedName} is a throwable, or null when the index does not hold
     * it -- a project type, which has no class file here, or a name that is not a type at all.
     *
     * <p>{@link #kindOf}'s answer, memo and all, so Go to File and a tree row asking "is this an
     * exception" cannot disagree.</p>
     *
     * <p><b>Never builds the index, and never waits for it</b>: null until a build has finished. The
     * build holds this index's lock for the whole classpath walk, and the caller is painting.</p>
     */
    public Boolean isThrowable(String qualifiedName) {
        if (!ready) return null;
        Entry entry = byName.get(qualifiedName);
        return entry == null ? null : kindOf(entry).kind() == SymbolKind.EXCEPTION;
    }

    /** What the icon layer needs: what it is, and whether it is abstract. */
    public record Kind(SymbolKind kind, boolean isAbstract) {
    }

    private static final Kind PLAIN_CLASS = new Kind(SymbolKind.CLASS, false);

    private final java.util.concurrent.ConcurrentHashMap<String, Kind> kinds =
            new java.util.concurrent.ConcurrentHashMap<>();

    private Kind readKind(Entry entry) {
        byte[] bytes = bytesOf(entry);
        if (bytes == null) return PLAIN_CLASS;
        try {
            org.objectweb.asm.ClassReader reader = new org.objectweb.asm.ClassReader(bytes);
            int access = reader.getAccess();
            boolean isAbstract = (access & org.objectweb.asm.Opcodes.ACC_ABSTRACT) != 0;

            // ORDER MATTERS: an annotation is also an interface, and an enum is also a class, so the most
            // specific flag has to be tested first. Reversed, every annotation would draw as an interface.
            if ((access & org.objectweb.asm.Opcodes.ACC_ANNOTATION) != 0) {
                return new Kind(SymbolKind.ANNOTATION, false);
            }
            if ((access & org.objectweb.asm.Opcodes.ACC_INTERFACE) != 0) {
                // An interface is abstract by definition; saying so would put the abstract mark on every
                // one of them, which is noise rather than information.
                return new Kind(SymbolKind.INTERFACE, false);
            }
            if ((access & org.objectweb.asm.Opcodes.ACC_ENUM) != 0) {
                return new Kind(SymbolKind.ENUM, false);
            }
            String superName = reader.getSuperName();
            if ("java/lang/Record".equals(superName)) return new Kind(SymbolKind.RECORD, false);
            if (isThrowable(superName, entry.container(), 0)) {
                return new Kind(SymbolKind.EXCEPTION, isAbstract);
            }
            return new Kind(SymbolKind.CLASS, isAbstract);
        } catch (RuntimeException malformed) {
            return PLAIN_CLASS;
        }
    }

    /**
     * Whether {@code internalName}'s hierarchy reaches {@code Throwable}.
     *
     * <p>Walked rather than tested against a list of names, because the interesting exceptions are the ones
     * a project declares itself and those are three or four hops from anything nameable. Bounded, because a
     * malformed or circular hierarchy must not hang a keystroke — and because past a handful of hops the
     * answer is essentially always no.</p>
     *
     * <p>Each ancestor is looked for in the SAME container first and then across the index, since a
     * project's exception hierarchy is normally in one place and the JDK's roots are not.</p>
     */
    private boolean isThrowable(String internalName, String container, int depth) {
        if (internalName == null || depth > MAX_HIERARCHY_HOPS) return false;
        if ("java/lang/Throwable".equals(internalName)) return true;
        if ("java/lang/Object".equals(internalName)) return false;

        String binary = internalName.replace('/', '.');
        byte[] bytes = bytesFrom(container, internalName + ".class");
        if (bytes == null) {
            Entry located = byName.get(binary);
            if (located == null) return false;
            bytes = bytesOf(located);
            container = located.container();
        }
        if (bytes == null) return false;
        try {
            return isThrowable(new org.objectweb.asm.ClassReader(bytes).getSuperName(), container, depth + 1);
        } catch (RuntimeException malformed) {
            return false;
        }
    }

    /** Deep enough for a project's own exception hierarchy, shallow enough to never be felt. */
    private static final int MAX_HIERARCHY_HOPS = 8;

    private byte[] bytesOf(Entry entry) {
        byte[] fromContainer = bytesFrom(entry.container(), entry.classFilePath());
        if (fromContainer != null) return fromContainer;
        // THE LIVE RUNTIME, when the container has nothing under that path.
        //
        // The path is built from the READABLE name, and on an obfuscated host no jar entry is called
        // that -- `net/minecraft/client/Minecraft.class` is `ave.class` on disk. So this missed for every
        // Minecraft type and every one of them drew the plain-class glyph, an enum included. It was
        // invisible while the picker's rows were mostly JDK, where the two names agree.
        //
        // The same service that renamed the entry in the first place can produce the bytes, so this asks
        // it rather than teaching the index a second thing about obfuscation. @see #scan
        try {
            if (!ScriptService.live()) return null;
            return ScriptService.liveBytes().bytesOf(entry.binaryName().replace('.', '/'));
        } catch (Exception | LinkageError unavailable) {
            // A kind nobody could read is a plain class, which is what the caller already defaults to.
            return null;
        }
    }

    /** Reads one class file out of whichever kind of container it came from. */
    private static byte[] bytesFrom(String container, String classFilePath) {
        if (container == null) return null;
        try {
            if (container.startsWith("jar:")) {
                File archive = new File(container.substring(4));
                if (!archive.isFile()) return null;
                try (ZipFile zip = new ZipFile(archive)) {
                    ZipEntry found = zip.getEntry(classFilePath);
                    if (found == null) return null;
                    try (java.io.InputStream in = zip.getInputStream(found)) {
                        return in.readAllBytes();
                    }
                }
            }
            if (container.startsWith("dir:")) {
                Path file = Path.of(container.substring(4)).resolve(classFilePath);
                return Files.isRegularFile(file) ? Files.readAllBytes(file) : null;
            }
            if (container.startsWith("jrt:")) {
                FileSystem jrt = FileSystems.getFileSystem(URI.create("jrt:/"));
                Path file = jrt.getPath(container.substring(4), classFilePath);
                return Files.isRegularFile(file) ? Files.readAllBytes(file) : null;
            }
        } catch (IOException | RuntimeException unreadable) {
            return null;
        }
        return null;
    }

    private synchronized void ensureBuilt() {
        if (entries != null) return;
        List<Entry> built = new ArrayList<>();
        // THE PLATFORM FIRST, and first because of the cap: if anything is going to be dropped it must not
        // be java.lang.
        scanPlatform(built);
        for (String element : classpath) {
            if (built.size() >= MAX_TYPES) break;
            try {
                File file = new File(element);
                if (!file.exists()) continue;
                if (file.isDirectory()) scanDirectory(file.toPath(), built);
                else scanArchive(file, built);
            } catch (IOException | RuntimeException failed) {
                // ONE BAD ENTRY MUST NOT EMPTY THE INDEX. A classpath routinely names things that are not
                // there any more, and an index that gave up on the first would silently offer nothing.
                System.err.println("[crystalgui] type index skipped " + element + ": " + failed);
            }
        }
        if (built.size() >= MAX_TYPES) {
            System.err.println("[crystalgui] type index truncated at " + MAX_TYPES
                    + " types; unimported-type completion will not offer everything on the classpath");
        }
        built.sort(Comparator.comparing(Entry::simpleName));
        for (Entry entry : built) byName.putIfAbsent(entry.qualifiedName(), entry);
        entries = Collections.unmodifiableList(built);
        ready = true;
    }

    /**
     * The JDK's own types, which are not on the classpath at all.
     *
     * <h3>The bug this exists for</h3>
     *
     * <p>Typing {@code System} offered {@code SystemClock}, {@code SystemUtils} and six more from log4j —
     * and not {@code java.lang.System}. The index scanned {@link HostClasspath#detect()}, which is
     * classpath entries, and since Java 9 the platform classes are in the <b>jrt image</b> rather than in
     * any jar on it. So the index had never contained {@code List}, {@code Map} or {@code String} either;
     * the omission was invisible because the only thing it feeds is unimported-type completion, and every
     * type anyone actually reached for was already imported.</p>
     *
     * <p>ECJ resolves those types perfectly well, which is what made this hard to see: the analyser is
     * given {@code includeRunningVMBootclasspath = true}, a different mechanism entirely.</p>
     *
     * <h3>Java 8 has no jrt, and says so by throwing</h3>
     *
     * <p>{@code FileSystems.getFileSystem("jrt:/")} raises {@code ProviderNotFoundException} on 8, which is
     * the honest signal to fall back to {@code sun.boot.class.path}. Written as a catch rather than a
     * version check because the version check would be a second way of asking the same question, and the
     * two can disagree on a stripped or modular runtime.</p>
     */
    private static void scanPlatform(List<Entry> into) {
        try {
            FileSystem jrt = FileSystems.getFileSystem(URI.create("jrt:/"));
            Path modules = jrt.getPath("/modules");
            try (Stream<Path> walk = Files.walk(modules)) {
                walk.filter(Files::isRegularFile).forEach(path -> {
                    if (into.size() >= MAX_TYPES) return;
                    // /modules/java.base/java/lang/System.class -> java/lang/System.class
                    if (path.getNameCount() < 3) return;
                    add(path.subpath(2, path.getNameCount()).toString().replace('\\', '/'), into,
                            "jrt:/modules/" + path.getName(1));
                });
            }
            return;
        } catch (Exception noJrt) {
            // Java 8, or a runtime with no jrt provider. Fall through.
        }
        String boot = System.getProperty("sun.boot.class.path");
        if (boot == null) return;
        for (String element : boot.split(File.pathSeparator)) {
            if (into.size() >= MAX_TYPES) break;
            try {
                File file = new File(element);
                if (file.isFile()) scanArchive(file, into);
            } catch (IOException | RuntimeException unreadable) {
                System.err.println("[crystalgui] type index skipped boot entry " + element
                        + ": " + unreadable);
            }
        }
    }

    private static void scanArchive(File file, List<Entry> into) throws IOException {
        String container = "jar:" + file.getPath();
        try (ZipFile archive = new ZipFile(file)) {
            Enumeration<? extends ZipEntry> zipEntries = archive.entries();
            while (zipEntries.hasMoreElements() && into.size() < MAX_TYPES) {
                add(zipEntries.nextElement().getName(), into, container);
            }
        }
    }

    private static void scanDirectory(Path root, List<Entry> into) throws IOException {
        String container = "dir:" + root;
        try (Stream<Path> walk = Files.walk(root)) {
            walk.filter(Files::isRegularFile).forEach(path -> {
                if (into.size() >= MAX_TYPES) return;
                add(root.relativize(path).toString().replace(File.separatorChar, '/'), into, container);
            });
        }
    }

    /** Turns {@code java/util/ArrayList.class} into an entry, or ignores it. */
    private static void add(String path, List<Entry> into, String container) {
        if (!path.endsWith(".class")) return;
        // Neither of these is a type anybody writes.
        if (path.endsWith("package-info.class") || path.endsWith("module-info.class")) return;

        // WHAT THE RUNTIME CALLS IT, which on an obfuscated host is not what the jar calls it. Applied
        // here rather than at each scan site because all three of them end up in this method, and a
        // classpath entry that skipped the rename would put Notch names in the completion list for one
        // source and readable ones for another.
        //
        // Identity everywhere but an obfuscated Minecraft client, where without it the index holds `ave`
        // and friends: typing `Minecr` offered MinecraftForge and MinecraftServer -- real, unobfuscated
        // Forge classes -- and never net.minecraft.client.Minecraft, so nothing could offer the import
        // either. @see ScriptService#runtimeClassName
        String internalName = path.substring(0, path.length() - ".class".length());
        String binary = ScriptService.runtimeClassName(internalName).replace('/', '.');
        if (otherNode(binary)) return;

        // A NESTED TYPE IS INDEXED UNDER THE NAME AN AUTHOR WRITES, not discarded.
        //
        // This used to be `if (binary.indexOf('$') >= 0) return;`, on the true observation that
        // `Map$Entry` cannot be imported under that name -- and it threw away every nested type on the
        // classpath to say so. `net.minecraft.world.WorldSettings.GameType` is perfectly importable and
        // was in no index, so Go To File could not find it, no completion offered it, and Ctrl+B had
        // nothing to navigate to. Meanwhile the class loads and runs, because the RUNTIME never consults
        // any of this -- which is what makes the symptom read as "that class does not exist" from an
        // editor that is executing it successfully in the next pane.
        //
        // What that guard was RIGHT about is anonymous and local classes: `Minecraft$1` through
        // `Minecraft$16` are unwritable in any spelling and filled the list ahead of `Minecraft` itself.
        // They are told apart by their first character -- the JLS gives an anonymous class a number, and
        // a local one a number followed by its name -- so a segment starting with a digit is not
        // something anybody can type.
        //
        // AFTER THE RENAME, NOT BEFORE, and that ordering is still the whole of it. 1.7.10 obfuscation
        // gives an inner class a TOP-LEVEL Notch name -- `avf.class`, no dollar in it anywhere -- so a
        // check against the path sees nothing, and the dollar only appears once the name is translated
        // back.
        int nestedAt = binary.indexOf('$');
        if (nestedAt >= 0) {
            if (!writableNestedName(binary)) return;
            // The ENCLOSING TYPE takes the place of the package: `qualifiedName()` then spells the
            // importable form and the simple name stays what somebody types to find it.
            String enclosing = binary.substring(0, binary.lastIndexOf('$')).replace('$', '.');
            String nested = binary.substring(binary.lastIndexOf('$') + 1);
            if (nested.isEmpty() || !Character.isJavaIdentifierStart(nested.charAt(0))) return;
            if (enclosing.startsWith("sun.") || enclosing.contains(".internal.")) return;
            into.add(new Entry(nested, enclosing, container, binary));
            return;
        }
        // NOT FOR USERS. `sun.` and anything with an `internal` package segment is implementation detail
        // that the compiler will refuse or warn about; offering it is offering a mistake. IntelliJ hides
        // the same set. Filtered here rather than per-source so the classpath gets it too.
        if (binary.startsWith("sun.") || binary.contains(".internal.")) return;
        int lastDot = binary.lastIndexOf('.');
        String simple = lastDot < 0 ? binary : binary.substring(lastDot + 1);
        String packageName = lastDot < 0 ? "" : binary.substring(0, lastDot);
        if (simple.isEmpty() || !Character.isJavaIdentifierStart(simple.charAt(0))) return;

        // KIND IS UNKNOWABLE FROM THE PATH -- telling a class from an interface needs the file's access
        // flags. CLASS is the honest majority answer and the icon is the only thing that reads it; the
        // alternative is opening every entry on the classpath to colour a letter.
        into.add(new Entry(simple, packageName, container));
    }

    /**
     * A per-node package, and in group 1 the node: {@code fabric.v1165} from CrystalGUI's
     * {@code com.crystalgui.mc.fabric.v1165.} and CrystalGraphics' {@code com.crystalgraphics.mc.modern.fabric.v1165.},
     * {@code v1122} from a LaunchWrapper host's {@code com.crystalgui.mc.v1122.}. Both mods spell a node alike.
     */
    private static final Pattern NODE_PACKAGE = Pattern.compile(
            "^com\\.crystal(?:gui|graphics)\\.mc\\.(?:modern\\.)?((?:fabric\\.|forge\\.|neoforge\\.)?v\\d+)\\.");

    /** The node a class belongs to, or null; memoised per class, since the service is asked per scanned file. */
    private static final ClassValue<String> NODE_OF = new ClassValue<>() {
        @Override
        protected String computeValue(Class<?> type) {
            Matcher node = NODE_PACKAGE.matcher(type.getName());
            return node.find() ? node.group(1) : null;
        }
    };

    /**
     * Whether {@code binary} is another node's copy of a host class.
     *
     * <p>A merged jar carries each host class once per (loader, Minecraft version), relocated into that
     * node's package, and only the running node's are ever loaded — the rest would offer one name up to 54
     * times. The running node is the package of {@link ScriptService#runningNodeClass()}, the game host's
     * class. With no game, or a host in no node package (a dev run), nothing is hidden.</p>
     */
    private static boolean otherNode(String binary) {
        Matcher node = NODE_PACKAGE.matcher(binary);
        if (!node.find()) return false;
        Class<?> host = ScriptService.runningNodeClass();
        String running = host == null ? null : NODE_OF.get(host);
        return running != null && !running.equals(node.group(1));
    }

    /**
     * Whether every nesting segment of {@code binary} is a name somebody could write.
     *
     * <p>The JLS numbers an anonymous class ({@code Outer$1}) and prefixes a local one with a number
     * ({@code Outer$1Helper}), so a segment beginning with a digit belongs to neither an import nor a
     * completion list. Every segment is checked rather than only the last, because the enclosing chain
     * has to be writable too — {@code Outer$1$Inner} is a member of something unnameable.</p>
     */
    private static boolean writableNestedName(String binary) {
        int from = 0;
        while (true) {
            int at = binary.indexOf('$', from);
            String segment = at < 0 ? binary.substring(from) : binary.substring(from, at);
            if (segment.isEmpty() || !Character.isJavaIdentifierStart(segment.charAt(0))) return false;
            if (at < 0) return true;
            from = at + 1;
        }
    }
}
