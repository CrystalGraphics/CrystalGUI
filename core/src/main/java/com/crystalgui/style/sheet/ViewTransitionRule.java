package com.crystalgui.style.sheet;

import com.crystalgui.style.sheet.syntax.CssSyntax;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * {@code @view-transition { navigation: auto; types: slide; }}: an application's pages move with a view transition.
 *
 * <pre>{@code
 * @view-transition { navigation: auto; }
 * ::view-transition-old(root) { animation-name: fade-away; }
 * }</pre>
 *
 * <p>The last sheet that has one, and the last rule in it, decides. Only a sheet's own text is read, not what it imports.</p>
 *
 * @param auto  {@code navigation: auto}; {@code none}, the initial, leaves a page change as it is
 * @param types the types the transition has, for {@code :active-view-transition-type()}
 */
public record ViewTransitionRule(boolean auto, List<String> types) {

    private static final Map<StyleSheet, ViewTransitionRule> READ = Collections.synchronizedMap(new WeakHashMap<>());
    private static final ViewTransitionRule NONE = new ViewTransitionRule(false, List.of());
    private static final Map<StyleSheet, Integer> AT = Collections.synchronizedMap(new WeakHashMap<>());

    /** What {@code sheet} says, or {@code none} for no rule. */
    public static ViewTransitionRule of(StyleSheet sheet) {
        Integer revision = AT.get(sheet);
        ViewTransitionRule had = READ.get(sheet);
        if (had != null && revision != null && revision == sheet.revision()) return had;
        ViewTransitionRule read = read(sheet.source());
        READ.put(sheet, read);
        AT.put(sheet, sheet.revision());
        return read;
    }

    private static ViewTransitionRule read(String text) {
        if (!text.contains("@view-transition")) return NONE;
        ViewTransitionRule out = NONE;
        for (CssSyntax.Rule rule : CssSyntax.rules(text)) {
            if (rule.atRule() == null || !rule.atRule().equalsIgnoreCase("@view-transition")) continue;
            boolean auto = false;
            List<String> types = new ArrayList<>();
            for (CssSyntax.Declaration each : rule.declarations()) {
                String name = each.name().toLowerCase(java.util.Locale.ROOT);
                if (name.equals("navigation")) auto = each.value().trim().equalsIgnoreCase("auto");
                else if (name.equals("types") && !each.value().trim().equalsIgnoreCase("none")) {
                    for (String type : each.value().trim().split("\\s+")) if (!type.isEmpty()) types.add(type);
                }
            }
            out = new ViewTransitionRule(auto, List.copyOf(types));
        }
        return out;
    }
}
