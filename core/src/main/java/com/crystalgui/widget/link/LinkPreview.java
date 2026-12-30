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
 * document it advertises. Each part is empty where the page says nothing. {@code small} is a page that asks for its
 * picture as a thumbnail ({@code twitter:card} is {@code summary}), such as a profile with a square one.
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
public record LinkPreview(String title, String site, String author, String description, String picture, boolean video,
                          boolean small, String oembed) {

    public static final LinkPreview EMPTY = new LinkPreview("", "", "", "", "", false, false, "");

    public static LinkPreview page(String html, String address) {
        Found found = new Found();
        found.read(HtmlParser.document(html));
        return new LinkPreview(first(found.title, found.plainTitle), found.site, "", found.description,
                resolve(address, found.picture), found.video, found.small && !found.video, resolve(address, found.oembed));
    }

    /**
     * The page an embed's address is of, which is where its title and picture are: YouTube's, Vimeo's and Twitch's
     * players. Any other address is returned as it is.
     *
     * <pre>{@code
     * LinkPreview.pageOf("https://www.youtube.com/embed/abc?si=1");   // https://www.youtube.com/watch?v=abc
     * }</pre>
     */
    public static String pageOf(String address) {
        URI uri;
        try {
            uri = URI.create(address);
        } catch (IllegalArgumentException wrong) {
            return address;
        }
        String host = uri.getHost(), path = uri.getPath(), query = uri.getRawQuery();
        if (host == null || path == null) return address;
        host = host.startsWith("www.") ? host.substring(4) : host;
        if ((host.equals("youtube.com") || host.equals("youtube-nocookie.com")) && path.startsWith("/embed/")) {
            String id = path.substring("/embed/".length());
            if (!id.equals("videoseries")) return "https://www.youtube.com/watch?v=" + id;
            String list = parameter(query, "list");
            return list.isEmpty() ? address : "https://www.youtube.com/playlist?list=" + list;
        }
        if (host.equals("player.vimeo.com") && path.startsWith("/video/")) {
            return "https://vimeo.com/" + path.substring("/video/".length());
        }
        if (host.equals("player.twitch.tv")) {
            String channel = parameter(query, "channel"), video = parameter(query, "video");
            if (!channel.isEmpty()) return "https://www.twitch.tv/" + channel;
            if (!video.isEmpty()) return "https://www.twitch.tv/videos/" + video.replaceFirst("^v", "");
        }
        return address;
    }

    private static String parameter(@Nullable String query, String name) {
        if (query == null) return "";
        for (String each : query.split("&")) {
            if (each.startsWith(name + "=")) return each.substring(name.length() + 1);
        }
        return "";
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
                first(string(in, "author_name"), author), description, first(picture, string(in, "thumbnail_url")),
                video || string(in, "type").equals("video"), small && !string(in, "type").equals("video"), oembed);
    }

    private static final class Found {
        String title = "", plainTitle = "", site = "", description = "", picture = "", oembed = "";
        boolean video, small;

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
                case "og:description" -> description = value;
                case "twitter:card" -> small = value.equals("summary");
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
