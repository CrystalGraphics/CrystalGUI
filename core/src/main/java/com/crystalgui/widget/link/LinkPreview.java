package com.crystalgui.widget.link;

import com.crystalgui.html.parser.HtmlParser;
import com.crystalgui.html.tree.HtmlNode;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.URI;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.annotation.Nullable;

/**
 * What a web page says about itself for a link to it: its Open Graph tags, its {@code <title>}, and the oEmbed
 * document it advertises. Each part is empty where the page says nothing. {@code small} is a page that asks for its
 * picture as a thumbnail ({@code twitter:card} is {@code summary}), such as a profile with a square one. {@code tall}
 * is a picture higher than it is wide. {@code film} is a video file that plays where it is: an X post's, or one a page
 * names in {@code og:video}, {@code twitter:player:stream} or its JSON-LD. A player that is a web page, as YouTube's
 * is, is no film. {@code loops} is one that is a GIF.
 *
 * <pre>{@code
 * LinkPreview page = LinkPreview.page(html, "https://example.com/watch?v=1");
 * if (!page.oembed().isEmpty()) page = page.withOembed(json);   // adds what only oEmbed says, such as the author
 * }</pre>
 *
 * <ul>
 *   <li>Parsing a large page takes milliseconds: not on the frame thread.</li>
 *   <li>{@link #picture}, {@link #oembed}, {@link #film}, {@link #icon}, {@link #authorPage} and
 *       {@link #authorPicture} are absolute addresses, or empty.
 *       {@link #icon} is the site's own, as a browser tab shows it.</li>
 * </ul>
 */
public record LinkPreview(String title, String site, String author, String description, String picture, boolean video,
                          boolean small, boolean tall, String oembed, String film, boolean loops, String icon,
                          String authorPage, String authorPicture) {

    public static final LinkPreview EMPTY = new LinkPreview("", "", "", "", "", false, false, false, "", "", false, "",
            "", "");

    /* A post is read from FxEmbed's answer, which names no icon: X's own, from its static host, which answers where
     * x.com may not connect */
    private static final String X_ICON = "https://abs.twimg.com/favicons/twitter.3.ico";

    private static final Pattern POST = Pattern.compile(
            "https?://(?:www\\.|mobile\\.)?(?:x|twitter|fxtwitter|vxtwitter|fixupx)\\.com/(\\w+)/status/(\\d+)(?:[/?#].*)?");

    /** The most of a video's bit rate to fetch, in bits a second: about 720p, which a card and its full screen suit. */
    private static final long BITRATE = 3_000_000;

    private static final Pattern FILE = Pattern.compile(
            "(?i)https?://[^/?#]+/[^?#]*\\.(?:mp4|m4v|webm|mov|mkv|m3u8)(?:[?#].*)?");

    private static final Pattern PICTURE = Pattern.compile(
            "(?i)https?://[^/?#]+/[^?#]*\\.(?:png|apng|jpe?g|gif|webp|avif|svg)(?:[?#].*)?");

    /** Whether {@code address} is a picture file itself, animated or still, by its name. */
    public static boolean isImage(String address) {
        return PICTURE.matcher(address).matches();
    }

    /** The preview of a picture file, as {@link #file} is a video's: its name, and itself to show. */
    public static LinkPreview image(String address) {
        return new LinkPreview(name(address), "", "", "", address, false, false, false, "", "", false, "", "", "");
    }

    private static String name(String address) {
        String path = address.split("[?#]", 2)[0];
        return path.substring(path.lastIndexOf('/') + 1);
    }

    /** Whether {@code address} is a video file itself, by its name, and not a page about one. */
    public static boolean isFile(String address) {
        return FILE.matcher(address).matches();
    }

    /* A video's own page; a short is taller than its thumbnail says, so its page is read */
    private static final Pattern VIDEO = Pattern.compile(
            "https?://(?:(?:www\\.|m\\.|music\\.)?youtube\\.com/watch\\?(?:[^#]*&)?v=|youtu\\.be/)([A-Za-z0-9_-]{11})(?:[?&#].*)?");

    /**
     * What a YouTube video's address alone says: its picture and where its oEmbed is, so nothing waits on its page,
     * which is large. {@link #EMPTY} for any other address.
     *
     * <pre>{@code
     * LinkPreview quick = LinkPreview.youtube("https://youtu.be/pLBX9vdrtn4");   // the picture, at once
     * LinkPreview full = quick.withOembed(json);      // json from quick.oembed(): the title and the author
     * }</pre>
     *
     * <p>Not every video has the large picture: where {@link #picture} will not load, its {@code hqdefault.jpg} will.</p>
     */
    public static LinkPreview youtube(String address) {
        Matcher video = VIDEO.matcher(address);
        if (!video.matches()) return EMPTY;
        String id = video.group(1);
        return new LinkPreview("", "YouTube", "", "", "https://i.ytimg.com/vi/" + id + "/maxresdefault.jpg", true, false,
                false, "https://www.youtube.com/oembed?format=json&url=https%3A%2F%2Fwww.youtube.com%2Fwatch%3Fv%3D" + id,
                "", false, "", "", "");
    }

    /** This, with {@code icon} as its site's. */
    LinkPreview withIcon(String icon) {
        return new LinkPreview(title, site, author, description, picture, video, small, tall, oembed, film, loops, icon,
                authorPage, authorPicture);
    }

    /** This, with {@code face} as its author's picture. */
    LinkPreview withAuthorPicture(String face) {
        return new LinkPreview(title, site, author, description, picture, video, small, tall, oembed, film, loops, icon,
                authorPage, face);
    }

    /**
     * The preview of a video file, which has nothing to read: its name, and itself to play.
     *
     * <pre>{@code
     * if (LinkPreview.isFile(address)) preview = LinkPreview.file(address);   // never fetched as a page
     * }</pre>
     */
    public static LinkPreview file(String address) {
        return new LinkPreview(name(address), "", "", "", "", true, false, false, "", address, false, "", "", "");
    }

    public static LinkPreview page(String html, String address) {
        Found found = new Found(address);
        found.read(HtmlParser.document(html));
        // A video page's description is the uploader's notes, which its picture says more than
        String film = resolve(address, found.film);
        boolean video = found.video || !film.isEmpty();
        return new LinkPreview(first(found.title, found.plainTitle), found.site, "", video ? "" : found.description,
                resolve(address, found.picture), video, found.small && !video, found.height > found.width,
                resolve(address, found.oembed), film, false,
                resolve(address, found.icon.isEmpty() ? "/favicon.ico" : found.icon), "", "");
    }

    /**
     * Where an X post's preview is read from, or empty for any other address. X gives a plain request nothing to show,
     * so it is asked of <a href="https://github.com/FxEmbed/FxEmbed">FxEmbed</a>'s service, a third party, which is
     * thereby told each post a card shows.
     *
     * <pre>{@code
     * String api = LinkPreview.postSource("https://x.com/user/status/20");   // https://api.fxtwitter.com/user/status/20
     * if (!api.isEmpty()) preview = LinkPreview.post(json);                  // what that address answered
     * }</pre>
     */
    public static String postSource(String address) {
        Matcher post = POST.matcher(address);
        return post.matches() ? "https://api.fxtwitter.com/" + post.group(1) + "/status/" + post.group(2) : "";
    }

    /** The preview of the post {@link #postSource}'s address answered; {@link #EMPTY} where it holds none. */
    public static LinkPreview post(String json) {
        try {
            JsonObject post = new JsonParser().parse(json).getAsJsonObject().getAsJsonObject("tweet");
            JsonObject by = post.getAsJsonObject("author");
            String name = string(by, "name") + " (@" + string(by, "screen_name") + ")";
            JsonObject media = post.has("media") ? post.getAsJsonObject("media") : null;
            String profile = "https://x.com/" + string(by, "screen_name"), face = string(by, "avatar_url");
            if (media == null || !media.has("all")) {
                return new LinkPreview(name, "X", "", string(post, "text"), face, false, true, false, "", "", false, X_ICON,
                        profile, face);
            }
            JsonObject first = media.getAsJsonArray("all").get(0).getAsJsonObject();
            boolean moving = !string(first, "type").equals("photo");
            boolean tall = first.has("width") && first.get("height").getAsInt() > first.get("width").getAsInt();
            return new LinkPreview(name, "X", "", string(post, "text"), string(first, moving ? "thumbnail_url" : "url"),
                    moving, false, tall, "", moving ? film(first) : "", string(first, "type").equals("gif"), X_ICON,
                    profile, face);
        } catch (RuntimeException notAPost) {
            return EMPTY;
        }
    }

    /* Its MP4 of the highest bit rate up to BITRATE, else its smallest; the post's own address where it lists none */
    private static String film(JsonObject media) {
        String best = "";
        long bits = 0;
        if (media.has("formats")) {
            for (JsonElement each : media.getAsJsonArray("formats")) {
                JsonObject format = each.getAsJsonObject();
                if (!string(format, "container").equals("mp4") || !format.has("bitrate")) continue;
                long rate = format.get("bitrate").getAsLong();
                boolean better = best.isEmpty() || (rate <= BITRATE ? bits > BITRATE || rate > bits : rate < bits);
                if (!better) continue;
                best = string(format, "url");
                bits = rate;
            }
        }
        return best.isEmpty() ? string(media, "url") : best;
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
                video || string(in, "type").equals("video"), small && !string(in, "type").equals("video"), tall, oembed,
                film, loops, icon, first(string(in, "author_url"), authorPage), authorPicture);
    }

    private static final class Found {
        String title = "", plainTitle = "", site = "", description = "", picture = "", oembed = "";
        boolean video, small;
        int width, height;
        String film = "", icon = "";
        /* How well the icon suits being drawn small at any scale */
        private int iconRank;
        /* The og:video last named, which the og:video:type after it may say is a file */
        private String player = "";
        private final String base;

        Found(String base) {
            this.base = base;
        }

        /* An address the page names may be relative to it */
        private boolean named(String address) {
            return isFile(resolve(base, address));
        }

        void read(HtmlNode node) {
            if (node.is("meta")) {
                meta(first(attribute(node, "property"), attribute(node, "name")), attribute(node, "content").trim());
            } else if (node.is("title") && plainTitle.isEmpty()) {
                plainTitle = node.text().trim();
            } else if (node.is("link") && attribute(node, "type").equalsIgnoreCase("application/json+oembed")) {
                oembed = first(oembed, attribute(node, "href"));
            } else if (node.is("link") && attribute(node, "rel").toLowerCase(Locale.ROOT).contains("icon")) {
                icon(node);
            } else if (node.is("script") && attribute(node, "type").equalsIgnoreCase("application/ld+json")) {
                try {
                    linked(new JsonParser().parse(node.text()));
                } catch (RuntimeException notJson) {
                    // The page's other tags still say what it is
                }
            }
            for (HtmlNode child : node.children()) read(child);
        }

        private void icon(HtmlNode node) {
            String rel = attribute(node, "rel").toLowerCase(Locale.ROOT), href = attribute(node, "href");
            // A mask icon is a one-colour shape
            if (href.isEmpty() || rel.contains("mask")) return;
            // A vector is sharp at any scale, as a browser's tab prefers it. Else the smallest of 64 px and over,
            // which covers a large scale and shrinks cleanly, else the largest there is
            int size = number(attribute(node, "sizes").split("x", 2)[0]);
            if (size <= 0) size = rel.contains("apple-touch") ? 180 : href.contains(".png") ? 32 : 16;
            int rank = href.split("[?#]", 2)[0].endsWith(".svg") ? 10_000 : size >= 64 ? 5_000 - Math.min(size, 4_000) : size;
            if (rank <= iconRank) return;
            icon = href;
            iconRank = rank;
        }

        /* A VideoObject's file, however deep the JSON-LD puts it */
        private void linked(JsonElement at) {
            if (at.isJsonArray()) {
                for (JsonElement each : at.getAsJsonArray()) linked(each);
            } else if (at.isJsonObject()) {
                String content = string(at.getAsJsonObject(), "contentUrl");
                if (named(content)) film = first(film, content);
                for (var each : at.getAsJsonObject().entrySet()) linked(each.getValue());
            }
        }

        private void meta(String key, String value) {
            switch (key) {
                case "og:title" -> title = value;
                case "og:site_name" -> site = value;
                case "og:image:width" -> width = number(value);
                case "og:image:height" -> height = number(value);
                case "og:description" -> description = value;
                case "twitter:card" -> small = value.equals("summary");
                case "og:image", "og:image:secure_url" -> picture = first(picture, value);
                case "twitter:image" -> picture = first(picture, value);
                case "og:type" -> video |= value.startsWith("video");
                case "og:video", "og:video:url", "og:video:secure_url" -> {
                    video = true;
                    player = value;
                    if (named(value)) film = first(film, value);
                }
                case "og:video:type" -> {
                    String type = value.toLowerCase(Locale.ROOT);
                    if (type.startsWith("video/") || type.endsWith("mpegurl")) film = first(film, player);
                }
                case "twitter:player:stream" -> film = first(film, value);
                default -> {
                }
            }
        }
    }

    private static int number(String value) {
        return value.matches("\\d{1,6}") ? Integer.parseInt(value) : 0;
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
