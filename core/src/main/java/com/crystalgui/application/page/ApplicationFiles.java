package com.crystalgui.application.page;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

import javax.annotation.Nullable;

import com.crystalgraphics.asset.load.CgAssetMounts;
import com.crystalgraphics.net.CgServerMounts;
import com.crystalgraphics.storage.web.CgWeb;
import com.crystalgraphics.storage.web.CgWebRoute;
import com.crystalgraphics.storage.web.CgWebUrl;
import com.crystalgraphics.net.object.CgNetObjects;
import com.crystalgraphics.net.object.CgNetType;
import com.crystalgraphics.net.protocol.CgProtocolConnection;
import com.crystalgraphics.util.io.CgIO;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.Presentation;
import com.crystalgui.application.nav.Route;
import com.crystalgui.application.session.ClientSessions;
import com.crystalgui.application.state.StateKey;
import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.template.UiTemplate;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.util.ArrayList;
import java.util.function.BiConsumer;
import java.util.stream.Stream;

/**
 * An application whose pages are documents, as files: what a server offers a client that lacks its mod, and how that
 * client builds the kind back. The server writes nothing by hand; its Java declarations are described.
 *
 * <pre>{@code
 * // the server: nothing to call; a kind whose routes name documents offers itself as it is built
 * ApplicationKind.define("mybank:bank").state(ACCOUNT).routes(r -> r.page("main", "mybank:ui/bank")).start("main").build();
 *
 * // a client, as the namespace mounts: every application file of it, built and installed for that connection
 * ApplicationKind bank = ApplicationFiles.fromFile("mybank", json, connection);
 * }</pre>
 *
 * <ul>
 *   <li>The file is {@code application/<path>.json} beside the documents; its state types are their {@code net_type}
 *       files ({@code CgServerMounts.Offer#type}), declared for the connection as they mount.</li>
 *   <li>A kind's documents are checked as it is built ({@link PageValidator}): a problem stops the server's start,
 *       naming the file and the node. A client checks again and refuses a kind that fails.</li>
 *   <li>Only a state type of the kind's own namespace is offered; another's must be the client's already.</li>
 * </ul>
 */
public final class ApplicationFiles {

    /** The asset kind of an application's file, as a mount takes it. */
    public static final String KIND = "application";

    /** Where a namespace's files are read on the server when its folder is not a mounted mod's (a test, a dev source). */
    private static final Map<String, Path> SOURCES = new ConcurrentHashMap<>();

    private ApplicationFiles() {
    }

    /**
     * The kinds a client takes from a server's mount, and the document format it reads. Both sides, at start.
     *
     * <pre>{@code
     * ApplicationFiles.allowKinds();      // CgUiCommonLifecycle.onPreInit
     * }</pre>
     */
    public static synchronized void allowKinds() {
        CgServerMounts.allowKind("page", path -> path.endsWith(".cgui"));
        CgServerMounts.allowKind("sheet", path -> path.endsWith(".css"));
        CgServerMounts.allowKind(KIND, path -> path.startsWith("application/") && path.endsWith(".json"));
        // A PAGE'S SCRIPT: source only, never bytes; what runs it is the language mod's, behind its boundary
        CgServerMounts.allowKind("script", path -> path.endsWith(".js") || path.endsWith(".java"));
        CgServerMounts.supports("cgui.format", UiTemplate.FORMAT);
        // What a server's sheets and documents link to on the web, its clients may ask it for as they take them
        CgServerMounts.whenTaken("sheet", (connection, css) ->
                CgWebRoute.allowNamedBy(connection, new String(css, StandardCharsets.UTF_8)));
        BiConsumer<CgProtocolConnection<Object>, byte[]> json = (connection, file) ->
                CgWebRoute.allowNamedBy(connection, links(new String(file, StandardCharsets.UTF_8)));
        CgServerMounts.whenTaken("page", json);
        CgServerMounts.whenTaken(KIND, json);
        if (!LISTENING) {
            LISTENING = true;
            CgServerMounts.onMounts(new CgServerMounts.Mounts() {
                @Override
                public void mounted(CgProtocolConnection<Object> connection, String namespace, Path folder) {
                    LangTables.forget(namespace);
                    ClientSessions.of(connection).mounted(namespace, folder);
                }

                @Override
                public void unmounted(CgProtocolConnection<Object> connection, String namespace) {
                    LangTables.forget(namespace);
                    ClientSessions.of(connection).unmounted(namespace);
                }
            });
        }
    }

    private static boolean LISTENING;

    // A document's strings as one text the route reads links from: a bare address written as the url() it is
    private static String links(String document) {
        StringBuilder out = new StringBuilder();
        strings(new JsonParser().parse(document), out);
        return out.toString();
    }

    private static void strings(JsonElement node, StringBuilder out) {
        if (node.isJsonArray()) {
            for (JsonElement each : node.getAsJsonArray()) strings(each, out);
        } else if (node.isJsonObject()) {
            for (Map.Entry<String, JsonElement> entry : node.getAsJsonObject().entrySet()) strings(entry.getValue(), out);
        } else if (node.isJsonPrimitive() && node.getAsJsonPrimitive().isString()) {
            String text = node.getAsString();
            if (CgWebUrl.is(text)) out.append("url(").append(text).append(')');
            else out.append(text);
            out.append(";\n");
        }
    }

    /**
     * Server: offers {@code folder} as {@code namespace}'s files, for a namespace no mod mounts: a dev source, a test.
     * A mod's own namespace needs no call.
     */
    public static void source(String namespace, Path folder) {
        SOURCES.put(namespace, folder);
        CgServerMounts.offer(namespace, folder);
    }

    /** The folder {@link #source} serves {@code namespace} from, or null. */
    @Nullable
    static Path sourceOf(String namespace) {
        return SOURCES.get(namespace);
    }

    /** A reader of {@code namespace}'s files on this side, by path under {@code assets/<namespace>/}; null for none. */
    public static Function<String, String> reader(String namespace) {
        return path -> {
            Path folder = SOURCES.containsKey(namespace) ? SOURCES.get(namespace) : CgAssetMounts.folder(namespace);
            if (folder != null) {
                Path file = folder.resolve(path);
                try {
                    return Files.isRegularFile(file) ? new String(Files.readAllBytes(file), StandardCharsets.UTF_8) : null;
                } catch (IOException unreadable) {
                    return null;
                }
            }
            try (InputStream in = CgIO.openStream(namespace + ":" + path)) {
                return in == null ? null : new String(in.readAllBytes(), StandardCharsets.UTF_8);
            } catch (IOException | RuntimeException missing) {
                return null;
            }
        };
    }

    /** {@code kind}'s file: its title, icon, theme, presentation, window size, states, pages, start and sheets. */
    public static String describe(ApplicationKind kind) {
        JsonObject out = new JsonObject();
        out.addProperty("id", kind.id());
        out.addProperty("title", kind.title());
        if (kind.icon() != null) out.addProperty("icon", kind.icon());
        if (kind.theme() != null) out.addProperty("theme", kind.theme());
        out.addProperty("presents", kind.presents().name());
        JsonObject window = new JsonObject();
        if (kind.window().width() > 0) {
            window.addProperty("width", kind.window().width());
            window.addProperty("height", kind.window().height());
        }
        if (kind.window().isGlass()) window.addProperty("glass", true);
        if (!window.entrySet().isEmpty()) out.add("window", window);
        if (kind.offered()) out.addProperty("offered", true);
        if (kind.requiresScripts()) out.addProperty("requiresScripts", true);
        if (!kind.serverCommands().isEmpty()) {
            JsonArray commands = new JsonArray();
            for (ApplicationKind.ServerCommand c : kind.serverCommands()) {
                JsonObject command = new JsonObject();
                command.addProperty("id", c.id());
                command.addProperty("label", c.label());
                if (c.permission() != null) command.addProperty("permission", c.permission());
                if (c.key() != null) command.addProperty("key", c.key());
                commands.add(command);
            }
            out.add("commands", commands);
        }
        JsonArray states = new JsonArray();
        for (StateKey<?> key : kind.states()) {
            JsonObject s = new JsonObject();
            s.addProperty("name", key.name());
            s.addProperty("type", key.type().name());
            states.add(s);
        }
        out.add("states", states);
        JsonObject pages = new JsonObject();
        if (kind.routes() != null) for (Map.Entry<String, String> p : kind.routes().documents().entrySet()) pages.addProperty(p.getKey(), p.getValue());
        out.add("pages", pages);
        if (kind.start() instanceof Route.Named start) out.addProperty("start", start.name());
        JsonArray sheets = new JsonArray();
        for (String sheet : kind.sheets()) sheets.add(new JsonPrimitive(sheet));
        out.add("sheets", sheets);
        return out.toString();
    }

    /**
     * Server: checks {@code kind}'s documents and offers its files; a problem fails, naming the file and the node. What
     * {@code ApplicationKind.Builder.build} calls for a kind whose pages are documents.
     */
    public static void offer(ApplicationKind kind) {
        allowKinds();       // a mod's kind may be built before the lifecycle's own call
        String namespace = kind.id().substring(0, kind.id().indexOf(':'));
        List<String> problems = PageValidator.check(kind, reader(namespace));
        if (!problems.isEmpty()) {
            throw new IllegalStateException(kind.id() + "'s documents have " + problems.size() + " problem(s):\n  "
                    + String.join("\n  ", problems.subList(0, Math.min(20, problems.size()))));
        }
        CgServerMounts.Offer offer = CgServerMounts.offer(namespace).floor("cgui.format", UiTemplate.FORMAT);
        String file = describe(kind);
        offer.generated("application/" + kind.id().substring(namespace.length() + 1) + ".json",
                () -> file.getBytes(StandardCharsets.UTF_8));
        for (StateKey<?> key : kind.states()) {
            if (!key.type().name().startsWith(namespace + ":")) continue;
            try {
                offer.type(key.type());
            } catch (IllegalArgumentException undescribed) {
                CrystalGuiCore.LOGGER.warn("[cgui] {}'s state {} is not offered: {}", kind.id(), key.type().name(), undescribed.getMessage());
            }
        }
    }

    /**
     * Client: the kind {@code json} describes, from {@code namespace}'s mount on {@code connection}: its types the
     * connection's, its pages the mount's, checked as the server checked them, and marked as the server's.
     *
     * @throws IllegalArgumentException naming what is missing or wrong
     */
    public static ApplicationKind fromFile(String namespace, String json, CgProtocolConnection<Object> connection,
                                           Function<String, String> read) {
        JsonObject in = new JsonParser().parse(json).getAsJsonObject();
        String id = in.get("id").getAsString();
        if (!id.startsWith(namespace + ":")) throw new IllegalArgumentException(id + " is not of " + namespace);
        ApplicationKind.Builder b = ApplicationKind.define(id).fromServer(namespace).title(in.get("title").getAsString());
        if (in.has("icon")) b.icon(CgWeb.ofServer(in.get("icon").getAsString()));
        if (in.has("theme")) b.theme(in.get("theme").getAsString());
        if (in.has("presents")) b.presents(Presentation.valueOf(in.get("presents").getAsString()));
        if (in.has("window")) {
            JsonObject window = in.getAsJsonObject("window");
            b.window(w -> {
                if (window.has("width")) w.size(window.get("width").getAsFloat(), window.get("height").getAsFloat());
                if (window.has("glass") && window.get("glass").getAsBoolean()) w.glass();
            });
        }
        if (in.has("offered") && in.get("offered").getAsBoolean()) b.offered();
        if (in.has("requiresScripts") && in.get("requiresScripts").getAsBoolean()) b.requiresScripts();
        if (in.has("commands")) {
            JsonArray commands = in.getAsJsonArray("commands");
            b.commands(c -> {
                for (JsonElement e : commands) {
                    JsonObject command = e.getAsJsonObject();
                    String commandId = command.get("id").getAsString();
                    // A SERVER NAMES ONLY ITS OWN: a file's command never takes the id of one of the client's
                    if (!commandId.startsWith(namespace + ".")) throw new IllegalArgumentException(id + "'s command " + commandId + " is not of " + namespace);
                    ApplicationKind.KindCommands.ServerAdded added = c.server(commandId, command.get("label").getAsString());
                    if (command.has("permission")) added.permission(command.get("permission").getAsString());
                    if (command.has("key")) added.key(command.get("key").getAsString());
                }
            });
        }
        for (JsonElement s : in.getAsJsonArray("states")) {
            JsonObject state = s.getAsJsonObject();
            String typeName = state.get("type").getAsString();
            CgNetType<?> type = CgNetObjects.type(connection, typeName);
            if (type == null) throw new IllegalArgumentException(id + " shows " + typeName + ", which this client does not know");
            b.state(StateKey.of(state.get("name").getAsString(), type));
        }
        JsonObject pages = in.getAsJsonObject("pages");
        b.routes(r -> {
            for (Map.Entry<String, JsonElement> p : pages.entrySet()) {
                String document = p.getValue().getAsString();
                if (!document.startsWith(namespace + ":")) throw new IllegalArgumentException(id + "'s page " + p.getKey() + " is not of " + namespace);
                r.page(p.getKey(), document);
            }
        });
        if (in.has("start")) b.start(Route.named(in.get("start").getAsString()));
        for (JsonElement sheet : in.getAsJsonArray("sheets")) b.sheet(CgWeb.ofServer(sheet.getAsString()));
        ApplicationKind kind = b.build();
        List<String> problems = PageValidator.check(kind, read);
        if (!problems.isEmpty()) throw new IllegalArgumentException(id + " refused: " + problems.get(0));
        return kind;
    }

    /** Client: every application file of a mounted {@code folder}, read; a refused one logged by name. */
    public static List<ApplicationKind> fromMount(String namespace, Path folder, CgProtocolConnection<Object> connection) {
        List<ApplicationKind> out = new ArrayList<>();
        Path apps = folder.resolve("application");
        if (!Files.isDirectory(apps)) return out;
        Function<String, String> read = path -> {
            Path f = folder.resolve(path);
            try {
                return Files.isRegularFile(f) ? new String(Files.readAllBytes(f), StandardCharsets.UTF_8) : null;
            } catch (IOException unreadable) {
                return null;
            }
        };
        try (Stream<Path> files = Files.list(apps)) {
            for (Path file : (Iterable<Path>) files.filter(p -> p.toString().endsWith(".json")).sorted()::iterator) {
                try {
                    out.add(fromFile(namespace, new String(Files.readAllBytes(file), StandardCharsets.UTF_8), connection, read));
                } catch (IOException | RuntimeException refused) {
                    CrystalGuiCore.LOGGER.warn("[cgui] {}'s {} is refused: {}", namespace, file.getFileName(), refused.getMessage());
                }
            }
        } catch (IOException unreadable) {
            CrystalGuiCore.LOGGER.warn("[cgui] {}'s applications could not be read: {}", namespace, unreadable.getMessage());
        }
        return out;
    }

    @Nullable
    static String namespaceOf(String id) {
        int colon = id.indexOf(':');
        return colon <= 0 ? null : id.substring(0, colon);
    }
}
