package com.crystalgui.workbench.editor;

import java.util.function.Function;
import com.crystalgraphics.job.CgJobKey;
import com.crystalgraphics.job.CgJobLane;
import com.crystalgui.core.async.JobScheduler;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.core.signal.Signal;
import com.crystalgui.fs.CgPath;
import com.crystalgui.fs.Resource;
import com.crystalgui.style.sheet.syntax.CssSyntax;
import com.crystalgui.style.theme.ResolvedTheme;
import com.crystalgui.style.theme.ThemeSet;
import com.crystalgui.style.variable.VariableTable;
import com.crystalgui.widget.texteditor.TextEditor;
import com.crystalgui.workbench.Workbench;
import com.crystalgui.workbench.search.ProjectIndex;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * What the CSS variables of each open stylesheet, HTML page and SVG are, for its editor to show the colours of.
 *
 * <p>The nearest definition wins: the sheet's own, then those the project's other sheets set on {@code :root}, one in
 * the same folder before one further off, then the player's theme. Unsaved text counts. A variable only set on some
 * other element is a guess, its first value, and only where nothing else defines it: a sheet alone doesn't say what is
 * inside what. A page's own are the ones in its {@code <style>}, and no other file sees those.</p>
 */
public final class SheetVariables {

    /** The other sheets read for one, the nearest first: a project of thousands is not all read for a few squares. */
    private static final int MOST_SHEETS = 200;
    private static final long DEBOUNCE_MILLIS = 150;
    private static final Pattern STYLE = Pattern.compile("<style\\b[^>]*>(.*?)</style", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

    /** What one sheet sets, as written. */
    private record Definitions(boolean theme, Map<String, String> root, Map<String, String> elsewhere) {
        static final Definitions NONE = new Definitions(false, Map.of(), Map.of());
    }

    private record Sheet(String text, Definitions definitions) {
    }

    /** All a table is made from: while it is the same, so is the table. */
    private record Inputs(Definitions own, List<Definitions> others, ResolvedTheme theme) {
    }

    private record Made(Inputs from, VariableTable table) {
    }

    private record Nearest(List<CgPath> of, List<CgPath> paths) {
    }

    private final Workbench workbench;
    private final Function<String, ProjectIndex> indexOf;
    private final Signal.Action changed = new Signal.Action();
    /** Read by the job, so a sheet nobody edited is parsed once. */
    private final Map<CgPath, Sheet> read = new ConcurrentHashMap<>();
    private final Map<CgPath, Made> made = new ConcurrentHashMap<>();
    private final Map<CgPath, Nearest> nearest = new ConcurrentHashMap<>();
    /** Whether the last job was without some sheet's text, which any news may be the arrival of. */
    private volatile boolean waiting;

    private Map<CgPath, VariableTable> tables = Map.of();
    private boolean moved = true;
    /** Whether {@link #moved} is about a stylesheet for certain, and not some file of the project. */
    private boolean sheetMoved = true;
    private ThemeSet themes;
    private List<CgPath> files;
    private List<CgPath> sheets = List.of();
    /** The open sheets' and pages' text at the last job. */
    private Map<CgPath, String> open = Map.of();

    public SheetVariables(Workbench workbench, Function<String, ProjectIndex> indexOf) {
        this.workbench = workbench;
        this.indexOf = indexOf;
    }

    /** Keeps {@code editor} told of the variables {@code resource} sees, for as long as it is on the screen. */
    public void follow(TextEditor editor, Resource resource) {
        CgPath path = resource.asPath();
        if (path == null || !hasRules(path)) return;
        editor.whileConnected(() -> {
            editor.setVariables(tables.get(path));
            return changed.connect(() -> editor.setVariables(tables.get(path)));
        });
        moved = sheetMoved = true;
    }

    /** Some file's text, or the list of them, is another one. */
    public void projectMoved() {
        moved = true;
    }

    /** A file was written, by this client or anything else: what was read of it is out of date. */
    public void fileChanged(CgPath path) {
        indexOf.apply(path.project()).invalidate(path);
        if (hasRules(path)) moved = sheetMoved = true;
    }

    /** Once a frame. */
    public void tick() {
        ThemeSet now = ThemeSet.current();
        if (!moved && now == themes) return;
        boolean sheetsMoved = now != themes || sheetMoved || waiting;
        moved = sheetMoved = false;
        themes = now;
        if (files != workbench.sourceIndex().crawledFiles()) {
            files = workbench.sourceIndex().crawledFiles();
            List<CgPath> found = files.stream().filter(SheetVariables::isSheet).toList();
            sheetsMoved |= !found.equals(sheets);
            // The same list while it says the same, as what is nearest is kept by it
            if (!found.equals(sheets)) sheets = found;
        }
        Map<CgPath, String> opened = new HashMap<>();
        workbench.sourceIndex().forEachUnsaved((path, text) -> {
            if (hasRules(path)) opened.put(path, text);
        });
        sheetsMoved |= !opened.equals(open);
        open = opened;
        if (!sheetsMoved || opened.isEmpty()) return;
        List<CgPath> wanted = List.copyOf(opened.keySet()), all = sheets;
        ResolvedTheme theme = now.player();
        JobScheduler.shared().job(CgJobKey.of(this, "variables"), CgJobLane.LATENCY, ctx -> tablesOf(wanted, all, theme))
                .debounce(DEBOUNCE_MILLIS).onDone(next -> {
                    if (next.equals(tables)) return;
                    tables = next;
                    changed.emit();
                }).submit();
    }

    /** What the job does. A sheet's table is the last one again where nothing it is made from is different. */
    Map<CgPath, VariableTable> tablesOf(List<CgPath> open, List<CgPath> sheets, ResolvedTheme theme) {
        boolean[] missing = {false};
        Map<CgPath, VariableTable> out = new HashMap<>();
        for (CgPath own : open) {
            Inputs from = inputsOf(own, sheets, theme, missing);
            Made last = made.get(own);
            if (last == null || !last.from().equals(from)) made.put(own, last = new Made(from, tableOf(from)));
            out.put(own, last.table());
        }
        waiting = missing[0];
        made.keySet().retainAll(open);
        nearest.keySet().retainAll(open);
        return out;
    }

    public void dispose() {
        if (JobScheduler.hasShared()) JobScheduler.shared().cancelAll(this);
    }

    private static boolean isSheet(CgPath path) {
        return "css".equalsIgnoreCase(path.extension());
    }

    private static boolean isPage(CgPath path) {
        return "html".equalsIgnoreCase(path.extension()) || "htm".equalsIgnoreCase(path.extension())
                || "svg".equalsIgnoreCase(path.extension());
    }

    private static boolean hasRules(CgPath path) {
        return isSheet(path) || isPage(path);
    }

    private static String stylesOf(String page) {
        StringBuilder styles = new StringBuilder();
        for (Matcher each = STYLE.matcher(page); each.find(); ) styles.append(each.group(1).replace("<![CDATA[", "").replace("]]>", "")).append('\n');
        return styles.toString();
    }

    private Inputs inputsOf(CgPath own, List<CgPath> sheets, ResolvedTheme theme, boolean[] missing) {
        List<Definitions> others = new ArrayList<>();
        for (CgPath each : nearestTo(own, sheets)) {
            Definitions definitions = definitionsAt(each, missing);
            // A theme's are only in force where it is, and the player's is asked for apart
            if (definitions != Definitions.NONE && !definitions.theme()) others.add(definitions);
        }
        return new Inputs(definitionsAt(own, missing), others, theme);
    }

    private static VariableTable tableOf(Inputs from) {
        // The furthest first, so each nearer one replaces it
        Map<String, String> all = new LinkedHashMap<>();
        List<Definitions> others = from.others();
        for (int i = others.size() - 1; i >= 0; i--) all.putAll(others.get(i).elsewhere());
        VariableTable themed = from.theme().variables();
        for (String name : themed.values().keySet()) all.put(name, themed.definition(name).text());
        for (int i = others.size() - 1; i >= 0; i--) all.putAll(others.get(i).root());
        all.putAll(from.own().elsewhere());
        all.putAll(from.own().root());
        return VariableTable.of(all, from.theme().isLight());
    }

    private List<CgPath> nearestTo(CgPath own, List<CgPath> sheets) {
        Nearest known = nearest.get(own);
        if (known != null && known.of() == sheets) return known.paths();
        List<CgPath> paths = new ArrayList<>();
        for (CgPath each : sheets) if (each.project().equals(own.project()) && !each.equals(own)) paths.add(each);
        paths.sort(Comparator.comparingInt(each -> -shared(own, each)));
        List<CgPath> kept = List.copyOf(paths.subList(0, Math.min(MOST_SHEETS, paths.size())));
        nearest.put(own, new Nearest(sheets, kept));
        return kept;
    }

    /** How many folders the two are both in. */
    private static int shared(CgPath a, CgPath b) {
        List<String> one = a.parent().segments(), two = b.parent().segments();
        int same = 0;
        while (same < one.size() && same < two.size() && one.get(same).equals(two.get(same))) same++;
        // Of two as near, the one in fewer folders of its own
        return same * 1024 - (two.size() - same);
    }

    /** None until its text is here: the index says when it is. */
    private Definitions definitionsAt(CgPath path, boolean[] missing) {
        String text = indexOf.apply(path.project()).textOf(path);
        if (text == null) {
            missing[0] = true;
            return Definitions.NONE;
        }
        Sheet known = read.get(path);
        if (known != null && known.text().equals(text)) return known.definitions();
        Definitions now = read(isPage(path) ? stylesOf(text) : text);
        // The ones it had, where the edit was to something else: comparing what a table is made from is then quick
        if (known != null && known.definitions().equals(now)) now = known.definitions();
        read.put(path, new Sheet(text, now));
        return now;
    }

    private static Definitions read(String text) {
        Map<String, String> root = new LinkedHashMap<>(), sometimes = new LinkedHashMap<>(), elsewhere = new LinkedHashMap<>();
        boolean theme = false;
        for (CssSyntax.Rule rule : CssSyntax.rules(text)) {
            if (rule.selectors().isEmpty()) continue;
            boolean isRoot = false;
            for (CssSyntax.Selector each : rule.selectors()) {
                boolean isTheme = each.text().equals("theme") || each.text().equals("scheme");
                theme |= isTheme;
                isRoot |= isTheme || each.text().equals(":root");
            }
            for (CssSyntax.Declaration each : rule.declarations()) {
                if (!each.isCustom()) continue;
                if (!isRoot || rule.scope() != null) elsewhere.putIfAbsent(each.name(), each.value());
                else if (rule.media() != null) sometimes.putIfAbsent(each.name(), each.value());
                else root.put(each.name(), each.value());
            }
        }
        sometimes.forEach(root::putIfAbsent);
        return root.isEmpty() && elsewhere.isEmpty() ? Definitions.NONE : new Definitions(theme, root, elsewhere);
    }
}
