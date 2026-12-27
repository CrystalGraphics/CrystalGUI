package com.crystalgui.workbench.editor;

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

/**
 * What each open stylesheet's CSS variables are, for its editor to show the colours of.
 *
 * <p>The nearest definition wins: the sheet's own, then those the project's other sheets set on {@code :root}, one in
 * the same folder before one further off, then the player's theme. Unsaved text counts. A variable only set on some
 * other element is a guess, its first value, and only where nothing else defines it: a sheet alone doesn't say what is
 * inside what.</p>
 */
public final class SheetVariables {

    /** The other sheets read for one, the nearest first: a project of thousands is not all read for a few squares. */
    private static final int MOST_SHEETS = 200;
    private static final long DEBOUNCE_MILLIS = 150;

    /** One sheet's definitions, as written. */
    private record Sheet(String text, boolean theme, Map<String, String> root, Map<String, String> elsewhere) {
    }

    private final Workbench workbench;
    private final ProjectIndex index;
    private final Signal.Action changed = new Signal.Action();
    /** Read by the job, so a sheet nobody edited is parsed once. */
    private final Map<CgPath, Sheet> read = new ConcurrentHashMap<>();
    private Map<CgPath, VariableTable> tables = Map.of();
    private boolean moved = true;
    private ThemeSet themes;

    public SheetVariables(Workbench workbench, ProjectIndex index) {
        this.workbench = workbench;
        this.index = index;
    }

    /** Keeps {@code editor} told of the variables {@code resource} sees, for as long as it is on the screen. */
    public void follow(TextEditor editor, Resource resource) {
        CgPath path = resource.asPath();
        if (path == null || !isSheet(path)) return;
        editor.whileConnected(() -> {
            editor.setVariables(tables.get(path));
            return changed.connect(() -> editor.setVariables(tables.get(path)));
        });
        moved = true;
    }

    /** Some file's text, or the list of them, is another one. */
    public void projectMoved() {
        moved = true;
    }

    /** A file was written, by this client or anything else: what was read of it is out of date. */
    public void fileChanged(CgPath path) {
        index.invalidate(path);
        moved = true;
    }

    /** Once a frame. */
    public void tick() {
        ThemeSet now = ThemeSet.current();
        if (!moved && now == themes) return;
        moved = false;
        themes = now;
        List<CgPath> open = workbench.openPaths().stream().filter(SheetVariables::isSheet).toList();
        if (open.isEmpty()) return;
        List<CgPath> sheets = workbench.crawledFiles.stream().filter(SheetVariables::isSheet).toList();
        ResolvedTheme theme = now.player();
        JobScheduler.shared().job(CgJobKey.of(this, "variables"), CgJobLane.LATENCY, ctx -> {
            Map<CgPath, VariableTable> made = new HashMap<>();
            for (CgPath each : open) made.put(each, variablesOf(each, sheets, theme));
            return made;
        }).debounce(DEBOUNCE_MILLIS).onDone(made -> {
            tables = made;
            changed.emit();
        }).submit();
    }

    public void dispose() {
        if (JobScheduler.hasShared()) JobScheduler.shared().cancelAll(this);
    }

    private static boolean isSheet(CgPath path) {
        return "css".equalsIgnoreCase(path.extension());
    }

    private VariableTable variablesOf(CgPath own, List<CgPath> sheets, ResolvedTheme theme) {
        List<CgPath> nearest = new ArrayList<>();
        for (CgPath each : sheets) if (each.project().equals(own.project()) && !each.equals(own)) nearest.add(each);
        nearest.sort(Comparator.comparingInt(each -> -shared(own, each)));
        List<Sheet> others = new ArrayList<>();
        for (CgPath each : nearest.subList(0, Math.min(MOST_SHEETS, nearest.size()))) {
            Sheet sheet = sheetAt(each);
            // A theme's are only in force where it is, and the player's is asked for below
            if (sheet != null && !sheet.theme()) others.add(sheet);
        }

        // The furthest first, so each nearer one replaces it
        Map<String, String> all = new LinkedHashMap<>();
        for (int i = others.size() - 1; i >= 0; i--) all.putAll(others.get(i).elsewhere());
        VariableTable themed = theme.variables();
        for (String name : themed.values().keySet()) all.put(name, themed.definition(name).text());
        for (int i = others.size() - 1; i >= 0; i--) all.putAll(others.get(i).root());
        Sheet mine = sheetAt(own);
        if (mine != null) {
            all.putAll(mine.elsewhere());
            all.putAll(mine.root());
        }
        return VariableTable.of(all, theme.isLight());
    }

    /** How many folders the two are both in. */
    private static int shared(CgPath a, CgPath b) {
        List<String> one = a.parent().segments(), two = b.parent().segments();
        int same = 0;
        while (same < one.size() && same < two.size() && one.get(same).equals(two.get(same))) same++;
        // Of two as near, the one in fewer folders of its own
        return same * 1024 - (two.size() - same);
    }

    /** Null until its text is here: the index says when it is. */
    private Sheet sheetAt(CgPath path) {
        String text = index.textOf(path);
        if (text == null) return null;
        Sheet known = read.get(path);
        if (known != null && known.text().equals(text)) return known;
        Sheet sheet = read(text);
        read.put(path, sheet);
        return sheet;
    }

    private static Sheet read(String text) {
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
        return new Sheet(text, theme, root, elsewhere);
    }
}
