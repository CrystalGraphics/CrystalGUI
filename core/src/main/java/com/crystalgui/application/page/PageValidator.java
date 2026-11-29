package com.crystalgui.application.page;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import javax.annotation.Nullable;

import com.crystalgraphics.net.object.CgNetField;
import com.crystalgraphics.net.object.CgNetType;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.page.expr.Expr;
import com.crystalgui.application.page.expr.ExprEnv;
import com.crystalgui.application.page.expr.ExprException;
import com.crystalgui.application.state.StateKey;
import com.crystalgui.template.mirror.DocumentExtras;
import com.crystalgui.template.UiTemplate;
import com.crystalgui.template.UiTemplates;
import com.crystalgui.ui.contract.State;
import com.crystalgui.ui.dom.UIElement;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A kind's documents checked against what it declares, before any is shown: each name an expression reads, each slot and
 * event, each action, command, call and page, each sheet and translation key. The server runs it as a kind is built and
 * fails its start; a client runs the same check on what a server sent, and refuses a document that fails.
 *
 * <pre>{@code
 * List<String> problems = PageValidator.check(Bank.APP, ApplicationFiles.reader(Bank.APP));
 * // "mybank:ui/bank: #deposit: bind.disabled reads 'carryed', which nothing names"
 * }</pre>
 *
 * <ul>
 *   <li>Each problem names the document, the node ({@code #id}, else its kind and path) and what is wrong.</li>
 *   <li>A name is a state's key, a widget's id, a value a {@code set} or {@code call} in the kind's documents names, a value a
 *       {@code push}, {@code replace} or {@code dialog} gives the page, a row's value, {@code event} or {@code index}.</li>
 *   <li>Headless: it inflates documents and reads contracts, as a dedicated server can.</li>
 * </ul>
 */
public final class PageValidator {

    private PageValidator() {
    }

    /**
     * Every problem of {@code kind}'s documents, each read through {@code read} (an asset path under
     * {@code assets/<namespace>/}, its text or null); empty when there is none.
     */
    public static List<String> check(ApplicationKind kind, Function<String, String> read) {
        List<String> problems = new ArrayList<>();
        if (kind.routes() == null) return problems;
        Map<String, String> pages = kind.routes().documents();
        Set<String> stateNames = new LinkedHashSet<>();
        List<CgNetType<?>> types = new ArrayList<>();
        for (StateKey<?> key : kind.states()) {
            types.add(key.type());
            for (CgNetField<?> f : key.type().fields()) stateNames.add(f.name());
        }
        Map<String, UiTemplate> parsed = new LinkedHashMap<>();
        for (Map.Entry<String, String> page : pages.entrySet()) {
            String asset = page.getValue();
            String text = read.apply(documentPath(asset));
            if (text == null) {
                problems.add(asset + ": the page '" + page.getKey() + "' names a document that is not there");
                continue;
            }
            try {
                parsed.put(asset, UiTemplates.parse(text, asset));
            } catch (RuntimeException bad) {
                problems.add(asset + ": " + bad.getMessage());
            }
        }
        // what documents set and what pages are given, across the kind: a value set on one page is read on it
        Set<String> locals = new HashSet<>();
        Map<String, Set<String>> routeValues = new HashMap<>();
        Map<String, UiTemplate.Live> inflated = new LinkedHashMap<>();
        for (Map.Entry<String, UiTemplate> t : parsed.entrySet()) {
            try {
                UiTemplate.Live live = t.getValue().inflateLive(Map.of());
                inflated.put(t.getKey(), live);
                collect(live, live.root(), locals, routeValues);
            } catch (RuntimeException bad) {
                problems.add(t.getKey() + ": " + bad.getMessage());
            }
        }
        Set<String> keys = translations(read);
        for (Map.Entry<String, UiTemplate.Live> entry : inflated.entrySet()) {
            String asset = entry.getKey();
            UiTemplate.Live live = entry.getValue();
            String pageName = pageOf(pages, asset);
            Set<String> names = new LinkedHashSet<>(stateNames);
            names.addAll(locals);
            names.addAll(routeValues.getOrDefault(pageName, Set.of()));
            names.add("event");
            Set<String> ids = new LinkedHashSet<>();
            ids(live.root(), ids);
            for (String id : ids) {
                // a widget's id is found before a state's key: one of the same name would hide it
                if (stateNames.contains(id)) problems.add(asset + ": #" + id + " hides the state's " + id + "; rename the element");
            }
            names.addAll(ids);
            new Walk(asset, live, names, types, pages.keySet(), keys, problems).node(live.root(), Set.of(), "");
            for (String sheet : parsed.get(asset).stylesheets()) checkSheet(sheet, read, asset, problems);
            JsonElement script = live.extras().get(live.root(), DocumentExtras.SCRIPT);
            if (script != null) checkScript(script.getAsString(), read, asset, problems);
        }
        for (String sheet : kind.sheets()) checkSheet(sheet, read, kind.id(), problems);
        return problems;
    }

    private static void checkSheet(String sheet, Function<String, String> read, String where, List<String> problems) {
        int colon = sheet.indexOf(':');
        if (colon <= 0) {
            problems.add(where + ": the sheet '" + sheet + "' is no namespace:path");
            return;
        }
        if (read.apply("ui/styles/" + sheet.substring(colon + 1) + ".css") == null && sameNamespace(where, sheet)) {
            problems.add(where + ": the sheet '" + sheet + "' is not there");
        }
    }

    private static boolean sameNamespace(String a, String b) {
        int i = a.indexOf(':'), j = b.indexOf(':');
        return i > 0 && j > 0 && a.substring(0, i).equals(b.substring(0, j));
    }

    private static void checkScript(String script, Function<String, String> read, String asset, List<String> problems) {
        if (!script.endsWith(".js") && !script.endsWith(".java")) {
            problems.add(asset + ": the script '" + script + "' is neither .js nor .java");
            return;
        }
        if (!sameNamespace(asset, script)) {
            problems.add(asset + ": the script '" + script + "' is not of its document's namespace");
            return;
        }
        if (read.apply(script.substring(script.indexOf(':') + 1)) == null) problems.add(asset + ": the script '" + script + "' is not there");
    }

    /** {@code mybank:ui/bank} to {@code ui/bank.cgui}, under its namespace's folder. */
    public static String documentPath(String asset) {
        return asset.substring(asset.indexOf(':') + 1) + ".cgui";
    }

    @Nullable
    private static String pageOf(Map<String, String> pages, String asset) {
        for (Map.Entry<String, String> e : pages.entrySet()) if (e.getValue().equals(asset)) return e.getKey();
        return null;
    }

    private static void ids(UIElement node, Set<String> into) {
        if (!node.id().isEmpty()) into.add(node.id());
        for (UIElement child : node.children()) ids(child, into);
    }

    /** The names {@code set('name', …)} and {@code call(…, 'answer', 'refused')} set, and each page's values from {@code push/replace/dialog('page', {…})}. */
    static void collect(UiTemplate.Live live, UIElement node, Set<String> locals, Map<String, Set<String>> routeValues) {
        JsonElement on = live.extras().get(node, DocumentExtras.ON);
        if (on != null && on.isJsonObject()) {
            for (Map.Entry<String, JsonElement> h : on.getAsJsonObject().entrySet()) {
                List<Expr.Action> actions;
                try {
                    actions = Expr.parseActions(h.getValue().getAsString());
                } catch (ExprException bad) {
                    continue;
                }
                for (Expr.Action a : actions) {
                    Object first = a.args().isEmpty() ? null : literal(a.args().get(0));
                    if (a.name().equals("set") && first instanceof String name) locals.add(name);
                    if (a.name().equals("call")) {
                        int args = a.args().size();
                        for (Expr into : a.args().subList(Math.min(2, args), Math.min(4, args))) {
                            if (literal(into) instanceof String name) locals.add(name);
                        }
                    }
                    if ((a.name().equals("push") || a.name().equals("replace") || a.name().equals("dialog"))
                            && first instanceof String page && a.args().size() > 1) {
                        routeValues.computeIfAbsent(page, p -> new HashSet<>()).addAll(a.args().get(1).mapKeys());
                    }
                }
            }
        }
        for (UIElement child : node.children()) collect(live, child, locals, routeValues);
    }

    /** An expression's value when it reads nothing: a literal; else null. */
    @Nullable
    private static Object literal(Expr e) {
        if (!e.names().isEmpty() || !e.functions().isEmpty()) return null;
        try {
            return e.eval(NOTHING);
        } catch (ExprException notLiteral) {
            return null;
        }
    }

    private static final ExprEnv NOTHING = new ExprEnv() {
        @Override
        public Object name(String name) {
            return UNDEFINED;
        }

        @Override
        public String translate(String key, List<Object> args) {
            return key;
        }

        @Override
        public Locale locale() {
            return Locale.ROOT;
        }
    };

    /** The namespace's {@code en_us} keys; null where it has no table (keys are then not checked). */
    @Nullable
    private static Set<String> translations(Function<String, String> read) {
        String table = read.apply("lang/en_us.json");
        if (table == null) return null;
        try {
            JsonObject keys = new JsonParser().parse(table).getAsJsonObject();
            Set<String> out = new HashSet<>();
            for (Map.Entry<String, JsonElement> e : keys.entrySet()) out.add(e.getKey());
            return out;
        } catch (RuntimeException bad) {
            return null;
        }
    }

    /** One document's nodes, in scope. */
    private record Walk(String asset, UiTemplate.Live live, Set<String> names, List<CgNetType<?>> types,
                        Set<String> pages, @Nullable Set<String> keys, List<String> problems) {

        boolean sends(String command) {
            for (CgNetType<?> t : types) if (t.command(command) != null) return true;
            return false;
        }

        boolean answers(String call) {
            for (CgNetType<?> t : types) if (t.call(call) != null) return true;
            return false;
        }

        void node(UIElement node, Set<String> rowNames, String path) {
            String where = asset + ": " + (node.id().isEmpty() ? path + node.name() : "#" + node.id());
            Map<String, JsonElement> extras = live.extras().of(node);
            Set<String> scope = rowNames;
            JsonElement each = extras.get(DocumentExtras.EACH);
            if (each != null) {
                String text = each.getAsString();
                int in = text.indexOf(" in ");
                if (in <= 0) {
                    problems.add(where + ": each is 'item in list', not '" + text + "'");
                } else {
                    expr(where, "each", text.substring(in + 4), rowNames);
                    scope = new HashSet<>(rowNames);
                    scope.add(text.substring(0, in).trim());
                    scope.add("index");
                    JsonElement key = extras.get(DocumentExtras.KEY);
                    if (key != null) expr(where, "key", key.getAsString(), scope);
                }
            }
            JsonElement when = extras.get(DocumentExtras.WHEN);
            if (when != null) expr(where, "when", when.getAsString(), rowNames);
            JsonElement bind = extras.get(DocumentExtras.BIND);
            if (bind != null) {
                for (Map.Entry<String, JsonElement> slot : bind.getAsJsonObject().entrySet()) {
                    String key = slot.getKey();
                    if (!key.equals(DocumentPage.DISABLED) && !key.equals(DocumentPage.VISIBLE) && !key.equals(DocumentPage.LABEL)
                            && DocumentPage.slotOf(node, key) == null) {
                        problems.add(where + ": bind." + key + " is no slot of " + node.name());
                    }
                    expr(where, "bind." + key, slot.getValue().getAsString(), scope);
                }
            }
            JsonElement on = extras.get(DocumentExtras.ON);
            if (on != null) {
                for (Map.Entry<String, JsonElement> handler : on.getAsJsonObject().entrySet()) {
                    if (DocumentPage.eventOf(node, handler.getKey()) == null) {
                        problems.add(where + ": on." + handler.getKey() + " is no event of " + node.name());
                    }
                    actions(where, "on." + handler.getKey(), handler.getValue().getAsString(), scope);
                }
            }
            textKeys(where, node);
            if (DocumentPage.slotOf(node, DocumentPage.LABEL) != null) problems.add(where + ": " + node.name() + " declares a slot 'label', which every element reserves");
            int i = 0;
            for (UIElement child : node.children()) node(child, scope, path + node.name() + "/" + (i++) + "/");
        }

        void expr(String where, String what, String source, Set<String> rowNames) {
            Expr e;
            try {
                e = Expr.parse(source);
            } catch (ExprException bad) {
                problems.add(where + ": " + what + ": " + bad.getMessage());
                return;
            }
            names(where, what, e, rowNames);
        }

        void names(String where, String what, Expr e, Set<String> rowNames) {
            for (String n : e.names()) {
                if (!names.contains(n) && !rowNames.contains(n)) problems.add(where + ": " + what + " reads '" + n + "', which nothing names");
            }
            for (String f : e.functions()) {
                if (!Expr.FUNCTIONS.contains(f)) problems.add(where + ": " + what + " calls " + f + "(), which is no function");
            }
            if (keys != null && e.functions().contains("t")) {
                // t('key', …) with a literal key: checked against the namespace's table
                Matcher m = Pattern.compile("\\bt\\(\\s*'([^']+)'").matcher(e.source());
                while (m.find()) if (!keys.contains(m.group(1))) problems.add(where + ": " + what + " translates '" + m.group(1) + "', which en_us lacks");
            }
        }

        void actions(String where, String what, String source, Set<String> rowNames) {
            List<Expr.Action> actions;
            try {
                actions = Expr.parseActions(source);
            } catch (ExprException bad) {
                problems.add(where + ": " + what + ": " + bad.getMessage());
                return;
            }
            Set<String> scope = new HashSet<>(rowNames);
            scope.add("event");
            for (Expr.Action a : actions) {
                if (!DocumentPage.ACTIONS.contains(a.name())) {
                    problems.add(where + ": " + what + " runs " + a.name() + "(), which is no action");
                    continue;
                }
                for (Expr arg : a.args()) names(where, what, arg, scope);
                Object first = a.args().isEmpty() ? null : literal(a.args().get(0));
                switch (a.name()) {
                    case "send" -> {
                        if (first instanceof String c && !sends(c)) problems.add(where + ": " + what + " sends '" + c + "', which no state's type has");
                    }
                    case "call" -> {
                        if (first instanceof String c && !answers(c)) problems.add(where + ": " + what + " calls '" + c + "', which no state's type answers");
                    }
                    case "push", "replace", "dialog" -> {
                        if (first instanceof String p && !pages.contains(p)) problems.add(where + ": " + what + " goes to '" + p + "', which is no page");
                    }
                    default -> {
                    }
                }
            }
        }

        @SuppressWarnings({"unchecked", "rawtypes"})
        void textKeys(String where, UIElement node) {
            if (keys == null) return;
            for (State<?, ?> slot : DocumentPage.slotsOf(node)) {
                if (!(slot.fallback() instanceof String)) continue;
                Object v = ((State) slot).read(node);
                if (v instanceof String s && s.length() > 1 && s.charAt(0) == '@' && s.charAt(1) != '@' && !keys.contains(s.substring(1))) {
                    problems.add(where + ": " + slot.key() + " translates '" + s.substring(1) + "', which en_us lacks");
                }
            }
        }
    }
}
