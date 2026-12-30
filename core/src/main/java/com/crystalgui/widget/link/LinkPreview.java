package com.crystalgui.widget.link;

import com.crystalgui.html.parser.HtmlParser;
import com.crystalgui.html.tree.HtmlNode;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.URI;
import javax.annotation.Nullable;

/**
 * What a web page says about itself for a link to it: its Open Graph tags, its {@code <title>}, and the oEmbed
 * document it advertises. Each part is empty where the page says nothing.
 *
 * <pre>{@code
 * LinkPreview page = LinkPreview.page(html, "https://example.com/watch?v=1");
 * if (!page.oembed().isEmpty()) page = page.withOembed(json);   // adds what only oEmbed says, such as the author
 * }</pre>
 *
 * <ul>
 *   <li>Parsing a large page takes milliseconds: not on the frame thread.</li>
 *   <li>{@link #picture} and {@link #oembed} are absolute addresses.</li>
 * </ul>
 */
public record LinkPreview(String title, String site, String author, String picture, boolean video, String oembed) {

    public static final LinkPreview EMPTY = new LinkPreview("", "", "", "", false, "");

    public static LinkPreview page(String html, String address) {
        Found found = new Found();
        found.read(HtmlParser.document(html));
        return new LinkPreview(first(found.title, found.plainTitle), found.site, "",
                resolve(address, found.picture), found.video, resolve(address, found.oembed));
    }

    /** This, with what {@code json} adds. What is not an oEmbed document leaves it as it is. */
    public LinkPreview withOembed(String json) {
        JsonElement parsed;
        try {
            parsed = new JsonParser().parse(json);
        } catch (RuntimeException notJson) {
            return this;
        }
        if (!parsed.isJsonObject()) return this;
        JsonObject in = parsed.getAsJsonObject();
        return new LinkPreview(first(string(in, "title"), title), first(string(in, "provider_name"), site),
                first(string(in, "author_name"), author), first(picture, string(in, "thumbnail_url")),
                video || string(in, "type").equals("video"), oembed);
    }

    private static final class Found {
        String title = "", plainTitle = "", site = "", picture = "", oembed = "";
        boolean video;

        void read(HtmlNode node) {
            if (node.is("meta")) {
                meta(first(attribute(node, "property"), attribute(node, "name")), attribute(node, "content").trim());
            } else if (node.is("title") && plainTitle.isEmpty()) {
                plainTitle = node.text().trim();
            } else if (node.is("link") && attribute(node, "type").equalsIgnoreCase("application/json+oembed")) {
                oembed = first(oembed, attribute(node, "href"));
            }
            for (HtmlNode child : node.children()) read(child);
        }

        private void meta(String key, String value) {
            switch (key) {
                case "og:title" -> title = value;
                case "og:site_name" -> site = value;
                case "og:image", "og:image:secure_url" -> picture = first(picture, value);
                case "twitter:image" -> picture = first(picture, value);
                case "og:type" -> video |= value.startsWith("video");
                case "og:video", "og:video:url" -> video = true;
                default -> {
                }
            }
        }
    }

    private static String attribute(HtmlNode node, String name) {
        @Nullable String value = node.attribute(name);
        return value == null ? "" : value;
    }

    private static String string(JsonObject in, String key) {
        JsonElement value = in.get(key);
        return value != null && value.isJsonPrimitive() ? value.getAsString() : "";
    }

    private static String first(String preferred, String otherwise) {
        return preferred.isEmpty() ? otherwise : preferred;
    }

    private static String resolve(String base, String address) {
        if (address.isEmpty()) return "";
        try {
            return URI.create(base).resolve(address).toString();
        } catch (IllegalArgumentException wrong) {
            return "";
        }
    }
}
