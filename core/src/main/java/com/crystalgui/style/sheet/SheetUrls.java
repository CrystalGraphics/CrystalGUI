package com.crystalgui.style.sheet;

import java.util.regex.Pattern;
import com.crystalgraphics.net.CgServerMounts;
import com.crystalgraphics.storage.web.CgWeb;
import com.crystalgraphics.storage.web.CgWebUrl;
import com.crystalgraphics.storage.web.CgWebException;
import com.crystalgraphics.storage.web.CgDataUrl;
import com.crystalgui.style.sheet.syntax.CssToken;
import com.crystalgui.style.sheet.syntax.CssTokenizer;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * A sheet's relative {@code url()}s, and the quoted paths of {@code image()}, {@code sprite()} and
 * {@code image-set()}, resolved against the sheet's own file, as a browser resolves them at parse.
 *
 * <pre>{@code
 * SheetUrls.resolve("url(icons/a.png)", "mymod:ui/styles/panel.css");      // url("mymod:ui/styles/icons/a.png")
 * SheetUrls.resolve("url(../../textures/a.png)", "mymod:ui/styles/panel.css");   // url("mymod:textures/a.png")
 * SheetUrls.resolve("url(/textures/a.png)", "mymod:ui/styles/panel.css");  // url("mymod:textures/a.png")
 * SheetUrls.resolve("url(mymod:a.png)", "mymod:ui/styles/panel.css");      // unchanged: it names its place
 * }</pre>
 *
 * <p>A sheet from the web resolves them against its address, as a browser does. It names the web, a {@code data:} URL
 * or a resource id; anything else, a file on this machine among them, resolves against its address.</p>
 *
 * <p><b>A server's files</b> (a mounted namespace, and what the web gives them) keep every web address marked as the
 * server's ({@link CgWeb#ofServer}), so it is fetched through that server, and can name no file of this machine: only
 * the web, a {@code data:} URL or a resource id.</p>
 *
 * <ul>
 *   <li>A path with a {@code :} before any {@code /} (a resource id, {@code data:}, a drive) is left as written.</li>
 *   <li>{@code ..} past the namespace's root stays at the root.</li>
 * </ul>
 */
public final class SheetUrls {

    private SheetUrls() {
    }

    /** Whether {@code file} is a server's: of a mounted namespace, or an address one of its files named. */
    public static boolean isServers(@Nullable String file) {
        if (file == null) return false;
        if (CgWeb.isOfServer(file)) return true;
        int colon = file.indexOf(':');
        return colon > 1 && !CgWebUrl.is(file) && CgServerMounts.isMounted(file.substring(0, colon));
    }

    /**
     * {@code value} with each relative {@code url()} resolved against {@code file}; unchanged with no file.
     *
     * <pre>{@code
     * String css = SheetUrls.resolve(written, "mymod:ui/bank");   // a document's inline value, as its sheets' are
     * }</pre>
     */
    public static String resolve(String value, @Nullable String file) {
        if (file == null || !mentionsUrl(value)) return value;
        CssTokenizer tokens = new CssTokenizer(value, false);
        StringBuilder out = null;
        int copied = 0;
        // Per open parenthesis, which strings directly in it are URLs
        Deque<Strings> urlStrings = new ArrayDeque<>();
        for (CssToken type = tokens.next(); type != CssToken.EOF; type = tokens.next()) {
            String path = null;
            if (type == CssToken.URL) {
                String text = tokens.text();
                path = text.substring(4, text.endsWith(")") ? text.length() - 1 : text.length()).trim();
            } else if (type == CssToken.STRING && urlStrings.peek() != null && urlStrings.peek() != Strings.NONE) {
                String text = tokens.text();
                if (text.length() >= 2) path = text.substring(1, text.length() - 1);
            } else if (type == CssToken.FUNCTION) {
                urlStrings.push(takesUrls(tokens.text()));
            } else if (type == CssToken.LEFT_PARENTHESIS) {
                urlStrings.push(Strings.NONE);
            } else if (type == CssToken.RIGHT_PARENTHESIS) {
                urlStrings.poll();
            } else if (type == CssToken.COMMA && urlStrings.peek() == Strings.FIRST) {
                // sprite("p.png", "0 0 16 16"): past the path, the strings are numbers
                urlStrings.pop();
                urlStrings.push(Strings.NONE);
            }
            if (path == null) continue;
            String resolved = against(path, file);
            if (resolved.equals(path)) continue;
            if (out == null) out = new StringBuilder(value.length() + 64);
            out.append(value, copied, tokens.start());
            char quote = resolved.indexOf('"') < 0 ? '"' : '\'';
            if (type == CssToken.URL) out.append("url(").append(quote).append(resolved).append(quote).append(')');
            else out.append(quote).append(resolved).append(quote);
            copied = tokens.end();
        }
        return out == null ? value : out.append(value, copied, value.length()).toString();
    }

    /**
     * A bare file name a document of {@code file} wrote, such as an {@code image}'s {@code src}, read as a {@code url()}
     * there would be. A CSS function is resolved as {@link #resolve} does.
     *
     * <pre>{@code
     * SheetUrls.resolvePath("art.png", "srv:ui/panel");                       // srv:ui/art.png
     * SheetUrls.resolvePath("https://example.com/a.png", "srv:ui/panel");     // marked as the server's
     * SheetUrls.resolvePath("C:/secret.png", "srv:ui/panel");                 // "": a server names no file here
     * }</pre>
     */
    public static String resolvePath(String path, String file) {
        return path.indexOf('(') >= 0 && !CgWebUrl.is(path) && !CgDataUrl.is(path) ? resolve(path, file) : against(path.trim(), file);
    }

    /** Which strings of a function are URLs: {@code url("a")}, {@code image-set("a" 1x)}, {@code sprite("a", ...)}. */
    private enum Strings {
        NONE, FIRST, ALL
    }

    private static Strings takesUrls(String function) {
        if (function.equalsIgnoreCase("url(") || function.equalsIgnoreCase("image-set(")
                || function.equalsIgnoreCase("-webkit-image-set(")) {
            return Strings.ALL;
        }
        return function.equalsIgnoreCase("image(") || function.equalsIgnoreCase("sprite(") ? Strings.FIRST : Strings.NONE;
    }

    private static boolean mentionsUrl(String value) {
        for (int i = value.indexOf('('); i >= 3; i = value.indexOf('(', i + 1)) {
            // url(, image-set(, image(, sprite(
            for (String end : new String[] {"url", "set", "age", "ite"}) {
                if (value.regionMatches(true, i - 3, end, 0, 3)) return true;
            }
        }
        return false;
    }

    /** {@code path} read from the folder of {@code file} ({@code namespace:folder/name}); as it is where it is not relative. */
    static String against(String path, String file) {
        if (path.isEmpty() || path.charAt(0) == '#') return path;
        String found = locate(path, file);
        if (!isServers(file)) {
            // A website's data: picture is the website's
            return CgWebUrl.is(file) && CgDataUrl.is(found) ? CgWeb.ofServer(found) : found;
        }
        if (CgWebUrl.is(found) || CgDataUrl.is(found)) return CgWeb.ofServer(found);
        // Nothing of this machine's: a path left as written could be a file on it
        return RESOURCE_ID.matcher(found).matches() ? found : "";
    }

    private static String locate(String path, String file) {
        if (CgWebUrl.is(file)) return againstWeb(path, file);
        int colon = path.indexOf(':'), slash = path.indexOf('/');
        if (colon >= 0 && (slash < 0 || colon < slash)) return path;
        int space = file.indexOf(':');
        // A file on this computer with no drive, as Linux's and macOS's are, has its folder too
        if (space <= 0 && !file.startsWith("/")) return path;
        List<String> parts = new ArrayList<>();
        if (path.charAt(0) != '/') {
            String[] folder = file.substring(space + 1).split("/");
            for (int i = 0; i < folder.length - 1; i++) parts.add(folder[i]);
        }
        for (String part : path.split("/")) {
            if (part.isEmpty() || part.equals(".")) continue;
            if (!part.equals("..")) parts.add(part);
            else if (!parts.isEmpty()) parts.remove(parts.size() - 1);
        }
        return file.substring(0, space + 1) + String.join("/", parts);
    }

    private static final Pattern RESOURCE_ID = Pattern.compile("[a-z0-9_.-]{2,}:[A-Za-z0-9_.-][A-Za-z0-9_./-]*");

    private static String againstWeb(String path, String sheet) {
        if (CgDataUrl.is(path) || !CgWebUrl.is(path) && RESOURCE_ID.matcher(path).matches()) return path;
        try {
            return CgWebUrl.parse(CgWeb.address(sheet)).resolve(path).toString();
        } catch (CgWebException unreadable) {
            // Left empty rather than as written: as written it could name a file of this machine
            return "";
        }
    }
}
