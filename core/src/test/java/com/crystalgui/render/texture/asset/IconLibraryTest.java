package com.crystalgui.render.texture.asset;

import static org.junit.Assert.assertEquals;
import static org.junit.Assume.assumeTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.BeforeClass;
import org.junit.Test;

/** The shipped icons keep to the rules in {@code ui/CLAUDE.md} § Icons. */
public class IconLibraryTest {

    private static final Path ROOT = root();
    private static final Path ICONS = ROOT.resolve("core/src/main/resources/assets/crystalgui/ui/icons");
    /** A sheet is named as an icon is ({@code crystalgui:apps/projects}), and {@code apps/} is a folder of both. */
    private static final Path STYLES = ROOT.resolve("core/src/main/resources/assets/crystalgui/ui/styles");

    private static final String FOLDERS = "actions|status|files|symbols|elements|meshes|panels|window|apps|emoji";
    private static final Pattern NAMED = Pattern.compile("crystalgui:((?:" + FOLDERS + ")/[\\w-]+)(?![\\w/-])");
    private static final Pattern BUILT = Pattern.compile("\\b(ACTION|MESH) \\+ \"([\\w-]+)\"");
    private static final Pattern COMMENT = Pattern.compile("<!--.*?-->", Pattern.DOTALL);
    private static final Pattern OWN_COLOUR = Pattern.compile("#[0-9a-fA-F]{3,8}\\b|\"(?:white|black)\"");
    private static final Pattern BOX = Pattern.compile("viewBox=\"([^\"]+)\"");

    /** Folders whose icons follow {@code color}. */
    private static final Set<String> FOLLOWS = Set.of("actions", "status", "elements", "meshes", "panels", "window", "emoji");

    /** Icons in those folders whose own colour means something. */
    private static final Set<String> COLOUR_MEANS_SOMETHING = Set.of(
            "actions/add-file", "actions/add-folder", "actions/quick-fix",   // new, and something to fix
            "actions/rerun", "actions/stop-running", "actions/pin-on",       // running, and pinned
            "status/success",
            "status/error", "status/warning", "status/info");                // white marks on a disc that follows color

    /** JetBrains' own drawings at a size of their own. */
    private static final Set<String> OWN_SIZE = Set.of("actions/dropdown-corner", "actions/move-right",
            "panels/notifications", "status/error", "status/info", "status/modified", "status/warning");

    /** Each icon's SVG without its comments, by name. */
    private static final Map<String, String> DRAWINGS = new TreeMap<>();
    private static final Map<String, String> FILES = new TreeMap<>();
    /** Every Java, CSS and JSON file that ships, by path. */
    private static final Map<Path, String> SOURCES = new TreeMap<>();
    private static final Map<Path, String> WIKI = new TreeMap<>();

    @BeforeClass
    public static void read() throws IOException {
        for (Path file : under(ICONS, ".svg")) {
            String path = ICONS.relativize(file).toString().replace('\\', '/');
            String name = path.substring(0, path.length() - ".svg".length());
            FILES.put(name, text(file));
            DRAWINGS.put(name, COMMENT.matcher(text(file)).replaceAll("").replaceAll("\\s+", " ").trim());
        }
        for (String from : List.of("core/src/main", "language/src/main")) {
            for (Path file : under(ROOT.resolve(from), ".java", ".css", ".json")) SOURCES.put(file, text(file));
        }
        for (String from : List.of("docs/css", "docs/svg")) {
            if (!Files.isDirectory(ROOT.resolve(from))) continue;
            for (Path file : under(ROOT.resolve(from), ".md")) WIKI.put(file, text(file));
        }
    }

    @Test
    public void everyIconIsUsed() {
        Set<String> named = new HashSet<>();
        String all = String.join("\n", SOURCES.values());
        Matcher full = NAMED.matcher(all);
        while (full.find()) named.add(full.group(1));
        Matcher built = BUILT.matcher(all);
        while (built.find()) named.add((built.group(1).equals("ACTION") ? "actions/" : "meshes/") + built.group(2));

        List<String> unused = new ArrayList<>();
        for (String name : DRAWINGS.keySet()) {
            String light = light(name);
            // KindGlyphs builds an element's from its type, so its type is what the source names
            boolean element = light.startsWith("elements/") && all.contains('"' + light.substring("elements/".length()) + '"');
            if (!named.contains(light) && !element) unused.add(name);
        }
        assertEquals("nothing uses these, so delete them", List.of(), unused);
    }

    @Test
    public void everyNameHasAFile() {
        List<String> missing = new ArrayList<>();
        Map<Path, String> everywhere = new TreeMap<>(SOURCES);
        everywhere.putAll(WIKI);
        everywhere.forEach((file, source) -> {
            Matcher full = NAMED.matcher(source);
            while (full.find()) {
                String name = full.group(1);
                if (!DRAWINGS.containsKey(name) && !Files.exists(STYLES.resolve(name + ".css"))) {
                    missing.add(name + " in " + file.getFileName());
                }
            }
            Matcher built = BUILT.matcher(source);
            while (built.find()) {
                String name = (built.group(1).equals("ACTION") ? "actions/" : "meshes/") + built.group(2);
                if (!DRAWINGS.containsKey(name)) missing.add(name + " in " + file.getFileName());
            }
        });
        assertEquals("these names have no icon", List.of(), missing);
    }

    @Test
    public void theWikiShowsEveryIcon() {
        assumeTrue("docs/ is a submodule, and it isn't here", !WIKI.isEmpty());
        String page = WIKI.get(ROOT.resolve("docs/css/reference/images/icons.md"));
        List<String> absent = new ArrayList<>();
        for (String name : DRAWINGS.keySet()) if (!page.contains("`crystalgui:" + light(name) + "`")) absent.add(name);
        assertEquals("add a row and a picture for these to docs/css/reference/images/icons.md", List.of(), absent);
    }

    @Test
    public void namesAreLowercaseWithHyphens() {
        List<String> odd = new ArrayList<>();
        for (String name : DRAWINGS.keySet()) {
            if (!light(name).matches("(?:" + FOLDERS + ")/[a-z0-9]+(?:-[a-z0-9]+)*")) odd.add(name);
        }
        assertEquals("a folder from the list, then lowercase words with hyphens", List.of(), odd);
    }

    @Test
    public void aDarkFileIsForAnIconWithItsOwnColours() {
        List<String> needless = new ArrayList<>();
        DRAWINGS.forEach((name, drawing) -> {
            if (!name.endsWith("_dark")) return;
            String light = DRAWINGS.get(light(name));
            if (light == null) needless.add(name + " has no light file");
            else if (light.equals(drawing)) needless.add(name + " draws the same as its light file");
            else if (!OWN_COLOUR.matcher(light).find()) needless.add(name + " is for an icon that follows color");
        });
        assertEquals("these _dark files aren't needed", List.of(), needless);
    }

    @Test
    public void anIconFollowsColorUnlessItsOwnMeansSomething() {
        List<String> fixed = new ArrayList<>();
        DRAWINGS.forEach((name, drawing) -> {
            if (FOLLOWS.contains(folder(name)) && !COLOUR_MEANS_SOMETHING.contains(light(name))
                    && OWN_COLOUR.matcher(drawing).find()) fixed.add(name);
        });
        assertEquals("write currentColor in these", List.of(), fixed);
    }

    @Test
    public void anIconIsDrawnInA16UnitBox() {
        List<String> others = new ArrayList<>();
        DRAWINGS.forEach((name, drawing) -> {
            // The emoji picker's marks are a set of their own, at 24
            if (!FOLLOWS.contains(folder(name)) || folder(name).equals("emoji") || OWN_SIZE.contains(light(name))) return;
            Matcher box = BOX.matcher(drawing);
            if (!box.find() || !box.group(1).equals("0 0 16 16")) others.add(name);
        });
        assertEquals("viewBox=\"0 0 16 16\"", List.of(), others);
    }

    @Test
    public void everyIconIsCredited() throws IOException {
        List<Pattern> rows = new ArrayList<>();
        for (String line : text(ICONS.resolve("ATTRIBUTION.md")).split("\n")) {
            if (!line.startsWith("| **")) continue;
            Matcher name = Pattern.compile("`([\\w/*-]+)`").matcher(line);
            while (name.find()) rows.add(Pattern.compile(name.group(1).replace("*", "[\\w-]+")));
        }
        List<String> uncredited = new ArrayList<>();
        FILES.forEach((name, svg) -> {
            if (svg.contains("JetBrains s.r.o.")) return;
            if (rows.stream().noneMatch(row -> row.matcher(light(name)).matches())) uncredited.add(name);
        });
        assertEquals("add these to ATTRIBUTION.md", List.of(), uncredited);
    }

    private static String light(String name) {
        return name.endsWith("_dark") ? name.substring(0, name.length() - "_dark".length()) : name;
    }

    private static String folder(String name) {
        int slash = name.indexOf('/');
        return slash < 0 ? "" : name.substring(0, slash);
    }

    private static String text(Path file) throws IOException {
        return new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
    }

    private static List<Path> under(Path folder, String... endings) throws IOException {
        try (Stream<Path> files = Files.walk(folder)) {
            return files.filter(file -> Stream.of(endings).anyMatch(file.toString()::endsWith)).toList();
        }
    }

    /** The repository, found by walking up: tests run from a module's folder. */
    private static Path root() {
        for (Path at = Paths.get("").toAbsolutePath(); at != null; at = at.getParent()) {
            if (Files.isDirectory(at.resolve("core/src/main/resources/assets/crystalgui/ui/icons"))) return at;
        }
        throw new IllegalStateException("no icons above " + Paths.get("").toAbsolutePath());
    }
}
