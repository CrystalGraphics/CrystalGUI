package com.crystalgui.conformance;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.StringReader;
import java.net.URLDecoder;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.annotation.Nullable;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.parsers.SAXParser;
import javax.xml.parsers.SAXParserFactory;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Attribute;
import org.jsoup.nodes.DataNode;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Node;
import org.jsoup.nodes.TextNode;
import org.jsoup.parser.ParseSettings;
import org.jsoup.parser.Parser;
import org.xml.sax.Attributes;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;
import org.xml.sax.ext.DefaultHandler2;

/**
 * A web-platform-tests page read from its file, and written as the picture scene reads it: one stylesheet and an element
 * tree. HTML is read as HTML, XHTML and SVG as XML, as a browser does.
 *
 * <pre>{@code
 * WptPage page = WptPage.read(wpt, "css/css-flexbox/flexbox_direction.html");
 * Files.writeString(tree, page.tree());
 * for (WptPage.Reference each : page.references()) draw(each.path());
 * }</pre>
 *
 * Sheets are joined in document order with {@code @import} inlined; a file's {@code url()} becomes a {@code wpt:} asset;
 * a {@code style} attribute becomes a rule that outranks the sheets; an element that shows a picture file gets its
 * {@code wpt:} address in {@code data-wpt-src}. No script runs.
 */
final class WptPage {

    /** A page this one says it looks like, or one it must not. */
    record Reference(String path, boolean match) {}

    /** How far two pictures may differ and still match: the most a channel may, and how many pixels may at all. */
    record Fuzzy(int minDifference, int maxDifference, int minPixels, int maxPixels) {
        static final Fuzzy NONE = new Fuzzy(0, 0, 0, 0);
    }

    private static final class Part {
        final String tag;
        final Map<String, String> attributes = new LinkedHashMap<>();
        /** Elements, and text as strings. */
        final List<Object> children = new ArrayList<>();

        Part(String tag) {
            this.tag = tag;
        }

        String attribute(String name) {
            return attributes.getOrDefault(name, "");
        }
    }

    private static final Set<String> INLINE = Set.of("span", "a", "b", "i", "em", "strong", "code", "sup", "sub", "br",
            "small", "big", "abbr", "font", "u", "s", "label", "q", "cite", "var", "kbd", "samp", "mark", "time", "nobr",
            "bdi", "bdo", "dfn", "ins", "del", "tt");
    private static final Set<String> HIDDEN = Set.of("head", "style", "title", "meta", "link", "script", "template", "base");
    private static final Set<String> KEEPS_SPACE = Set.of("pre", "textarea", "listing", "xmp", "plaintext");

    /** A rule, or a {@code style} attribute, that keeps runs of spaces; its first group is the rule's selectors. */
    private static final Pattern KEEPING = Pattern.compile(
            "([^{}]*)\\{[^{}]*white-space(?:-collapse)?\\s*:\\s*[^;}]*(?:pre|preserve|break-spaces)[^{}]*\\}");
    private static final Pattern DECLARES_KEEPING = Pattern.compile(
            "white-space(?:-collapse)?\\s*:\\s*[^;]*(?:pre|preserve|break-spaces)");
    private static final Pattern SIMPLE = Pattern.compile("([.#]?)([\\w-]+|\\*)");
    private static final Pattern CHARSET = Pattern.compile("^@charset \"([A-Za-z0-9_.:-]+)\";");
    private static final Pattern IMPORT = Pattern.compile(
            "@import\\s+(?:url\\(\\s*[\"']?([^\"')]+)[\"']?\\s*\\)|[\"']([^\"']+)[\"'])([^;]*);");
    private static final Pattern URL = Pattern.compile("url\\(\\s*([\"']?)([^\"')]*)\\1\\s*\\)");
    private static final Pattern SCHEME = Pattern.compile("^[a-zA-Z][a-zA-Z0-9+.-]*:");

    private final Path root, base;
    private final Part top;
    private final List<String> sheets = new ArrayList<>(), inline = new ArrayList<>();

    private WptPage(Path root, String path, Part top) {
        this.root = root;
        this.base = root.resolve(path).getParent();
        this.top = top;
    }

    static WptPage read(Path wpt, String path) throws IOException {
        Path root = wpt.toAbsolutePath().normalize();
        byte[] bytes = Files.readAllBytes(root.resolve(path));
        String name = path.toLowerCase(Locale.ROOT);
        Part top = null;
        if (name.endsWith(".xht") || name.endsWith(".xhtml") || name.endsWith(".svg") || name.endsWith(".xml")) {
            top = xml(bytes);
        }
        // A page that isn't well formed XML is read as HTML: a browser shows an error, and no test means to
        if (top == null) top = html(bytes);
        return new WptPage(root, path, top);
    }

    private static Part html(byte[] bytes) throws IOException {
        Parser parser = Parser.htmlParser().settings(ParseSettings.preserveCase);
        Document parsed = Jsoup.parse(new ByteArrayInputStream(bytes), declaresCharset(bytes) ? null : "windows-1252", "", parser);
        return part(parsed.child(0), false);
    }

    /** A browser reads a page that names no encoding as windows-1252. */
    private static boolean declaresCharset(byte[] bytes) {
        if (bytes.length >= 2 && ((bytes[0] & 0xFF) >= 0xFE || (bytes[0] & 0xFF) == 0xEF)) return true;
        String head = new String(bytes, 0, Math.min(bytes.length, 1024), StandardCharsets.ISO_8859_1);
        return head.toLowerCase(Locale.ROOT).contains("charset=");
    }

    /** Names in lower case, but for SVG's and MathML's, which are camel case. */
    private static Part part(Element element, boolean foreign) {
        String name = element.tagName();
        foreign |= name.equalsIgnoreCase("svg") || name.equalsIgnoreCase("math");
        Part part = new Part(foreign ? name : name.toLowerCase(Locale.ROOT));
        for (Attribute each : element.attributes()) {
            part.attributes.putIfAbsent(foreign ? each.getKey() : each.getKey().toLowerCase(Locale.ROOT), each.getValue());
        }
        if (part.tag.equals("template")) return part;
        Part group = null;
        for (Node child : element.childNodes()) {
            if (child instanceof Element inner) {
                if (inner.tagName().equalsIgnoreCase("script")) continue;
                Part made = part(inner, foreign);
                // A browser puts a table's bare columns in a colgroup; jsoup doesn't
                if (made.tag.equals("col") && part.tag.equals("table")) {
                    if (group == null) part.children.add(group = new Part("colgroup"));
                    group.children.add(made);
                } else {
                    group = null;
                    part.children.add(made);
                }
            } else if (child instanceof TextNode text) {
                (group != null ? group : part).children.add(text.getWholeText());
            } else if (child instanceof DataNode data) {
                part.children.add(data.getWholeData());
            }
        }
        return part;
    }

    /** By SAX: it gives attributes in the order written, which a DOM doesn't. */
    @Nullable
    private static Part xml(byte[] bytes) throws IOException {
        try {
            SAXParserFactory factory = SAXParserFactory.newInstance();
            factory.setNamespaceAware(false);
            factory.setValidating(false);
            // No file from outside the tests is read, and none is fetched
            factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            SAXParser parser = factory.newSAXParser();
            Builder builder = new Builder();
            parser.setProperty("http://xml.org/sax/properties/lexical-handler", builder);
            parser.parse(new ByteArrayInputStream(bytes), builder);
            return builder.top;
        } catch (ParserConfigurationException broken) {
            throw new IOException(broken);
        } catch (SAXException malformed) {
            return null;
        }
    }

    /** The tree a browser's DOM would hold: text split at comments, scripts gone, CDATA only inside a style. */
    private static final class Builder extends DefaultHandler2 {
        private final Deque<Part> open = new ArrayDeque<>();
        private final StringBuilder text = new StringBuilder();
        private Part top;
        private int script;
        private boolean data;

        @Override
        public void startElement(String uri, String local, String name, Attributes attributes) {
            flush();
            String tag = name.substring(name.indexOf(':') + 1);
            if (script > 0 || tag.equals("script")) {
                script++;
                return;
            }
            Part part = new Part(tag);
            for (int i = 0; i < attributes.getLength(); i++) part.attributes.put(attributes.getQName(i), attributes.getValue(i));
            if (open.isEmpty()) top = part;
            else open.peek().children.add(part);
            open.push(part);
        }

        @Override
        public void endElement(String uri, String local, String name) {
            flush();
            if (script > 0) script--;
            else open.pop();
        }

        @Override
        public void characters(char[] chars, int start, int length) {
            if (script == 0 && (!data || (!open.isEmpty() && open.peek().tag.equals("style")))) text.append(chars, start, length);
        }

        /** An entity of XHTML's own, such as {@code &nbsp;}: the DTD that declares it isn't read. */
        @Override
        public void skippedEntity(String name) {
            if (script == 0 && !name.startsWith("[") && !name.startsWith("%")) text.append(Parser.unescapeEntities("&" + name + ";", false));
        }

        @Override
        public void startCDATA() {
            if (!open.isEmpty() && !open.peek().tag.equals("style")) flush();
            data = true;
        }

        @Override
        public void endCDATA() {
            data = false;
        }

        @Override
        public void comment(char[] chars, int start, int length) {
            if (!open.isEmpty() && !open.peek().tag.equals("style")) flush();
        }

        @Override
        public InputSource resolveEntity(String name, String publicId, String baseURI, String systemId) {
            return new InputSource(new StringReader(""));
        }

        @Override
        public void error(SAXParseException ignored) {
        }

        private void flush() {
            if (text.length() > 0 && !open.isEmpty()) open.peek().children.add(text.toString());
            text.setLength(0);
        }
    }

    // ---- what it says about itself

    /** The pages this one names with {@code rel=match} and {@code rel=mismatch} that are among the tests. */
    List<Reference> references() {
        List<Reference> found = new ArrayList<>();
        visit(top, part -> {
            if (!part.tag.equals("link")) return;
            String rel = part.attribute("rel").trim().toLowerCase(Locale.ROOT);
            if (!rel.equals("match") && !rel.equals("mismatch")) return;
            Path target = resolve(base, part.attribute("href"));
            if (target != null) found.add(new Reference(relative(target), rel.equals("match")));
        });
        return found;
    }

    /** What its {@code fuzzy} line allows against {@code reference}: the one naming it, else the one naming none. */
    Fuzzy fuzzy(String reference) {
        Fuzzy[] general = {null}, named = {null};
        visit(top, part -> {
            if (!part.tag.equals("meta") || !part.attribute("name").equals("fuzzy")) return;
            String content = part.attribute("content").trim();
            int colon = content.indexOf(':');
            if (colon < 0) {
                general[0] = fuzzyOf(content);
                return;
            }
            Path target = resolve(base, content.substring(0, colon).trim());
            if (target != null && relative(target).equals(reference)) named[0] = fuzzyOf(content.substring(colon + 1));
        });
        return named[0] != null ? named[0] : general[0] != null ? general[0] : Fuzzy.NONE;
    }

    /** {@code maxDifference=0-2;totalPixels=0-100}, or the two ranges alone in that order. */
    @Nullable
    private static Fuzzy fuzzyOf(String text) {
        String[] part = text.split(";");
        if (part.length != 2) return null;
        int[] difference = null, pixels = null;
        for (int i = 0; i < 2; i++) {
            int equals = part[i].indexOf('=');
            String key = equals < 0 ? (i == 0 ? "maxDifference" : "totalPixels") : part[i].substring(0, equals).trim();
            String[] range = part[i].substring(equals + 1).trim().split("-");
            try {
                int last = Integer.parseInt(range[range.length - 1].trim());
                int[] value = {range.length == 2 ? Integer.parseInt(range[0].trim()) : last, last};
                if (key.equals("maxDifference")) difference = value;
                else pixels = value;
            } catch (NumberFormatException unreadable) {
                return null;
            }
        }
        return difference == null || pixels == null ? null : new Fuzzy(difference[0], difference[1], pixels[0], pixels[1]);
    }

    // ---- the tree the scene reads

    /** {@code S css}, then {@code E depth tag}, its {@code A name value}s and its children, {@code T depth text}. */
    String tree() throws IOException {
        sheets.clear();
        inline.clear();
        Part built = build(top, false);
        StringBuilder out = new StringBuilder("S\t")
                .append(encoded(String.join("\n", sheets) + "\n" + String.join("\n", inline))).append('\n');
        if (built != null) lines(built, 0, out);
        return out.toString();
    }

    @Nullable
    private Part build(Part part, boolean kept) throws IOException {
        if (HIDDEN.contains(part.tag)) {
            sheetOf(part);
            for (Object child : part.children) if (child instanceof Part inner) build(inner, kept);
            return null;
        }
        Part out = new Part(part.tag);
        out.attributes.putAll(part.attributes);
        String picture = picture(part);
        if (picture != null) out.attributes.put("data-wpt-src", picture);
        String style = part.attribute("style");
        if (!style.isBlank()) {
            String number = Integer.toString(inline.size() + 1);
            out.attributes.put("data-wpt", number);
            inline.add("[data-wpt=\"" + number + "\"]:not(#z#z#z#z#z#z) { " + sheet(style, base, 0) + " }");
        }
        kept |= KEEPS_SPACE.contains(part.tag) || DECLARES_KEEPING.matcher(style).find() || keeps(part);
        boolean flows = part.children.stream().anyMatch(c -> c instanceof Part p && INLINE.contains(p.tag));
        boolean block = !INLINE.contains(part.tag);
        for (int at = 0; at < part.children.size(); at++) {
            if (part.children.get(at) instanceof Part inner) {
                Part made = build(inner, kept);
                if (made == null) continue;
                // A br that ends a line of text takes no room; one with no line to end is a blank line
                if (made.tag.equals("br") && !endsText(out)) made.attributes.put("data-wpt-line", "");
                out.children.add(made);
                continue;
            }
            String text = (String) part.children.get(at);
            if (!kept) {
                text = text.replaceAll("[ \t\r\n\f]+", " ");
                // Among inline elements a space between words is kept; at the block's own edges it is not. Only spaces:
                // a no-break space is text
                if (!flows) text = stripSpaces(text, true, true);
                if (block) text = stripSpaces(text, at == 0, at == part.children.size() - 1);
                // A space alone between two elements goes inside the one before: a text of its own is counted by
                // :nth-child, which a text node on the web is not
                if (text.equals(" ") && !out.children.isEmpty()
                        && out.children.get(out.children.size() - 1) instanceof Part last && !last.children.isEmpty()
                        && last.children.get(last.children.size() - 1) instanceof String before) {
                    last.children.set(last.children.size() - 1, before + " ");
                    continue;
                }
            }
            if (!text.isEmpty() && (kept || !stripSpaces(text, true, true).isEmpty())) out.children.add(text);
        }
        return out;
    }

    private static final Pattern PICTURE = Pattern.compile("(?i).*\\.(png|jpe?g|gif|svg|webp|bmp|ico|apng)$");

    /** The address of the picture file {@code part} shows: an {@code img}, or what stands for one. */
    @Nullable
    private String picture(Part part) {
        String url = switch (part.tag) {
            case "img", "embed" -> part.attribute("src");
            case "object" -> part.attribute("data");
            case "input" -> part.attribute("type").equalsIgnoreCase("image") ? part.attribute("src") : "";
            default -> "";
        };
        if (url.startsWith("data:image/")) return url;
        Path target = url.isBlank() ? null : resolve(base, url);
        return target != null && PICTURE.matcher(target.toString()).matches() ? "wpt:" + relative(target) : null;
    }

    private static boolean endsText(Part parent) {
        if (parent.children.isEmpty()) return false;
        Object last = parent.children.get(parent.children.size() - 1);
        return !(last instanceof Part part) || !part.tag.equals("br") && INLINE.contains(part.tag);
    }

    /**
     * Whether a sheet read so far keeps {@code part}'s spaces, by the last compound of each selector. Too many is
     * harmless: the engine collapses them again wherever the cascade says to.
     */
    private boolean keeps(Part part) {
        for (String sheet : sheets) {
            Matcher rule = KEEPING.matcher(sheet);
            while (rule.find()) {
                for (String selector : rule.group(1).split(",")) {
                    String[] compounds = selector.trim().split("[\\s>+~]+");
                    if (names(compounds[compounds.length - 1], part)) return true;
                }
            }
        }
        return false;
    }

    private static boolean names(String compound, Part part) {
        List<String> classes = List.of(part.attribute("class").split("\\s+"));
        Matcher simple = SIMPLE.matcher(compound.replaceAll(":.*", ""));
        boolean any = false;
        while (simple.find()) {
            String kind = simple.group(1), name = simple.group(2);
            any = true;
            if (kind.equals(".") ? !classes.contains(name)
                    : kind.equals("#") ? !part.attribute("id").equals(name)
                    : !name.equals("*") && !part.tag.equalsIgnoreCase(name)) return false;
        }
        return any;
    }

    private static String stripSpaces(String text, boolean start, boolean end) {
        int from = 0, to = text.length();
        while (start && from < to && text.charAt(from) == ' ') from++;
        while (end && to > from && text.charAt(to - 1) == ' ') to--;
        return text.substring(from, to);
    }

    /** The sheet a {@code <style>} holds or a {@code <link>} names, unless it is an alternate or not CSS. */
    private void sheetOf(Part part) throws IOException {
        String type = part.attribute("type").trim().toLowerCase(Locale.ROOT);
        if (!type.isEmpty() && !type.equals("text/css")) return;
        if (part.attribute("rel").toLowerCase(Locale.ROOT).contains("alternate")) return;
        String css = null;
        Path where = base;
        if (part.tag.equals("style")) {
            StringBuilder held = new StringBuilder();
            for (Object child : part.children) if (child instanceof String text) held.append(text);
            css = held.toString();
        } else if (part.tag.equals("link") && List.of(part.attribute("rel").toLowerCase(Locale.ROOT).split("\\s+")).contains("stylesheet")) {
            Path target = resolve(base, part.attribute("href"));
            if (target == null) return;
            css = text(target);
            where = target.getParent();
        }
        if (css == null) return;
        String inlined = sheet(css, where, 0);
        String media = part.attribute("media").trim();
        sheets.add(media.isEmpty() ? inlined : "@media " + media + " {\n" + inlined + "\n}");
    }

    private String sheet(String css, Path from, int depth) throws IOException {
        css = css.replace("<!--", "").replace("-->", "");
        Matcher imported = IMPORT.matcher(css);
        StringBuilder joined = new StringBuilder();
        while (imported.find()) {
            Path target = resolve(from, imported.group(1) != null ? imported.group(1) : imported.group(2));
            String inner = "";
            if (target != null && depth <= 4) {
                inner = sheet(text(target), target.getParent(), depth + 1);
                String media = imported.group(3).trim();
                if (!media.isEmpty()) inner = "@media " + media + " {\n" + inner + "\n}";
            }
            imported.appendReplacement(joined, Matcher.quoteReplacement(inner));
        }
        imported.appendTail(joined);
        Matcher url = URL.matcher(joined);
        StringBuilder mounted = new StringBuilder();
        while (url.find()) {
            Path target = resolve(from, url.group(2).trim());
            // A file of the tests, mounted as the asset namespace `wpt`, as a game reads one of its own
            url.appendReplacement(mounted, Matcher.quoteReplacement(
                    target == null ? url.group() : "url(\"wpt:" + relative(target) + "\")"));
        }
        url.appendTail(mounted);
        return mounted.toString().replaceAll(":root\\b", "html");
    }

    /** The file a url names, from the folder of what wrote it; null for anything that is not one of the tests. */
    @Nullable
    private Path resolve(Path from, String url) {
        int cut = url.indexOf('#');
        if (cut >= 0) url = url.substring(0, cut);
        cut = url.indexOf('?');
        if (cut >= 0) url = url.substring(0, cut);
        url = url.trim();
        if (url.isEmpty() || SCHEME.matcher(url).find()) return null;
        try {
            String decoded = URLDecoder.decode(url.replace("+", "%2B"), StandardCharsets.UTF_8);
            Path path = (decoded.startsWith("/") ? root.resolve(decoded.substring(1)) : from.resolve(decoded)).normalize();
            return path.startsWith(root) && Files.isRegularFile(path) ? path : null;
        } catch (IllegalArgumentException unreadable) {
            return null;
        }
    }

    /** A sheet's text, in the encoding its byte order mark or {@code @charset} names, UTF-8 otherwise. */
    private static String text(Path file) throws IOException {
        byte[] bytes = Files.readAllBytes(file);
        if (bytes.length >= 2 && (bytes[0] & 0xFF) == 0xFE && (bytes[1] & 0xFF) == 0xFF) return new String(bytes, StandardCharsets.UTF_16);
        if (bytes.length >= 2 && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xFE) return new String(bytes, StandardCharsets.UTF_16);
        Charset named = StandardCharsets.UTF_8;
        Matcher charset = CHARSET.matcher(new String(bytes, 0, Math.min(bytes.length, 128), StandardCharsets.ISO_8859_1));
        if (charset.find() && Charset.isSupported(charset.group(1))) {
            named = Charset.forName(charset.group(1));
            // A sheet that could say so in ASCII isn't in UTF-16
            if (named.name().startsWith("UTF-16")) named = StandardCharsets.UTF_8;
        }
        return new String(bytes, named);
    }

    private String relative(Path file) {
        return root.relativize(file).toString().replace('\\', '/');
    }

    private static void lines(Part part, int depth, StringBuilder out) {
        out.append("E\t").append(depth).append('\t').append(part.tag).append('\n');
        part.attributes.forEach((name, value) -> out.append("A\t").append(name).append('\t').append(encoded(value)).append('\n'));
        for (Object child : part.children) {
            if (child instanceof Part inner) lines(inner, depth + 1, out);
            else out.append("T\t").append(depth + 1).append('\t').append(encoded((String) child)).append('\n');
        }
    }

    private static String encoded(String text) {
        return Base64.getEncoder().encodeToString(text.getBytes(StandardCharsets.UTF_8));
    }

    private static void visit(Part part, Consumer<Part> each) {
        each.accept(part);
        for (Object child : part.children) if (child instanceof Part inner) visit(inner, each);
    }
}
