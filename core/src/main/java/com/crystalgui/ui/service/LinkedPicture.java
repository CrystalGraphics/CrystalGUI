package com.crystalgui.ui.service;

import com.crystalgraphics.image.codec.CgDecodeRequest;
import com.crystalgraphics.image.codec.CgImageCaps;
import com.crystalgraphics.image.codec.CgImageCodecs;
import com.crystalgraphics.image.codec.CgImageException;
import com.crystalgraphics.job.CgJobKey;
import com.crystalgraphics.job.progress.CgProgress;
import com.crystalgraphics.job.progress.CgProgressState;
import com.crystalgraphics.job.progress.CgProgressTracker;
import com.crystalgraphics.storage.web.CgWeb;
import com.crystalgraphics.storage.web.CgWebResource;
import com.crystalgui.core.async.JobScheduler;
import com.crystalgui.html.parser.HtmlParser;
import com.crystalgui.html.tree.HtmlNode;

import javax.annotation.Nullable;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * A picture somebody pasted as its address: {@code https://…/cat.gif}, or a {@code data:image/…} URL. It is
 * downloaded once, kept as the file it is, so a moving picture stays moving, and judged by its bytes, never by how
 * the address ends. An address that turns out to be a web page, as a Tenor or Giphy share link is, gives the picture
 * the page names for its link preview ({@code og:image}), one step and no further.
 *
 * <pre>{@code
 * if (LinkedPicture.is(text)) {
 *     LinkedPicture.Download download = LinkedPicture.fetch(CgJobKey.of(this, "link"), text,
 *             picture -> show(picture.fileName(), picture.file()),
 *             why -> label.setText(why));
 *     // while it runs: download.progress() is in bytes
 * }
 * }</pre>
 *
 * <ul>
 *   <li>Only for what a person pasted or dropped: it contacts whatever site the address names.</li>
 *   <li>It shows in the status bar with a cancel button, as a job does.</li>
 *   <li>The player's web settings apply, so it may be refused outright, and plain {@code http} usually is.</li>
 * </ul>
 *
 * @param name      a file name without its extension, taken from the address
 * @param extension what the bytes are: {@code png}, {@code jpg}, {@code gif}, {@code webp}, {@code bmp}, {@code svg}
 * @param file      the file as the site sent it
 */
public record LinkedPicture(String name, String extension, byte[] file) {

    private static final int LONGEST_NAME = 60;
    /** A page names its picture in its head, so no more of one is parsed. */
    private static final int PAGE_HEAD = 512 * 1024;
    private static final String A_PAGE = "That link is a web page, not a picture.";

    public String fileName() {
        return name + "." + extension;
    }

    /** Whether {@code text} is one address a picture could be at. It says nothing of what is there. */
    public static boolean is(@Nullable String text) {
        if (text == null) return false;
        String link = text.trim();
        if (link.chars().anyMatch(Character::isWhitespace)) return false;
        return starts(link, "https://") || starts(link, "http://") || starts(link, "data:image/");
    }

    /**
     * Downloads the picture at {@code link}. One of {@code done} and {@code refused} runs, during the scheduler's drain;
     * neither does where it is cancelled, or replaced by another under {@code key}.
     *
     * @param refused why not, as a sentence
     */
    public static Download fetch(CgJobKey key, String link, Consumer<LinkedPicture> done, Consumer<String> refused) {
        Download download = new Download(link.trim(), done, refused);
        JobScheduler.shared().follow(key, download);
        return download;
    }

    /** One picture on its way. {@link JobScheduler#cancel} by its key stops it. */
    public static final class Download implements JobScheduler.Followed {

        /** The address being downloaded: the pasted one, then the picture its page names. */
        private String link;
        private String name;
        private CgWebResource resource;
        private boolean fromPage;
        private final CgProgressTracker tracker = new CgProgressTracker(System::currentTimeMillis);
        private final Consumer<LinkedPicture> done;
        private final Consumer<String> refused;
        private long total = -1, got = -1;
        private boolean cancelled;

        private Download(String link, Consumer<LinkedPicture> done, Consumer<String> refused) {
            this.link = link;
            this.name = nameOf(link);
            this.done = done;
            this.refused = refused;
            this.resource = CgWeb.fetch(link).start();
            tracker.begin("Downloading " + name, -1, CgProgress.Unit.BYTES);
        }

        /** In bytes; its total is -1 until the site has said. */
        @Override
        public CgProgressState progress() {
            CgProgressState now = resource.progress();
            if (now != null && (now.total() != total || now.done() != got)) {
                if (now.total() != total) {
                    tracker.begin("Downloading " + name, total = now.total(), CgProgress.Unit.BYTES);
                }
                tracker.advance(got = now.done());
            }
            return tracker.state();
        }

        public boolean isCancelled() {
            return cancelled;
        }

        @Override
        public boolean finished() {
            if (resource.state() == CgWebResource.State.LOADING) return false;
            byte[] bytes = resource.bytes();
            String why = resource.failure();
            resource.release();
            Result result = bytes == null ? new Result(null, refusal(link, why)) : read(name, bytes);
            if (A_PAGE.equals(result.refusal) && !fromPage) {
                String named = pictureOf(link, bytes);
                if (named != null) {
                    follow(named);
                    return false;
                }
            }
            if (result.picture != null) done.accept(result.picture);
            else refused.accept(result.refusal);
            return true;
        }

        private void follow(String picture) {
            fromPage = true;
            link = picture;
            name = nameOf(picture);
            total = got = -1;
            tracker.begin("Downloading " + name, -1, CgProgress.Unit.BYTES);
            resource = CgWeb.fetch(picture).start();
        }

        @Override
        public void cancel() {
            cancelled = true;
            resource.release();
        }
    }

    private record Result(@Nullable LinkedPicture picture, @Nullable String refusal) {
    }

    private static Result read(String name, byte[] bytes) {
        String head = new String(bytes, 0, Math.min(bytes.length, 4096), StandardCharsets.UTF_8)
                .trim().toLowerCase(Locale.ROOT);
        if (head.startsWith("<") || head.startsWith("\ufeff<")) {
            // A page may draw an SVG inside itself, so a page is told apart first
            if (!head.contains("<html") && !head.contains("<!doctype html") && head.contains("<svg")) {
                return new Result(new LinkedPicture(name, "svg", bytes), null);
            }
            return new Result(null, A_PAGE);
        }
        try {
            String format = CgImageCodecs.info(bytes, CgDecodeRequest.of(name).caps(CgImageCaps.strict()))
                    .format().name().toLowerCase(Locale.ROOT).replace("jpeg", "jpg");
            return new Result(new LinkedPicture(name, format, bytes), null);
        } catch (CgImageException unreadable) {
            return new Result(null, "What that link holds is not a picture this can read.");
        }
    }

    /** The picture a page names for its link preview, as an absolute web address; null where it names none. */
    @Nullable
    private static String pictureOf(String address, byte[] page) {
        String text = new String(page, 0, Math.min(page.length, PAGE_HEAD), StandardCharsets.UTF_8);
        Deque<HtmlNode> nodes = new ArrayDeque<>();
        nodes.add(HtmlParser.document(text));
        String second = null;
        while (!nodes.isEmpty()) {
            HtmlNode node = nodes.removeFirst();
            nodes.addAll(node.children());
            String named = node.is("meta") ? node.attribute("content") : node.is("link") ? node.attribute("href") : null;
            if (named == null || named.isBlank()) continue;
            if ("og:image".equals(node.attribute("property"))) return webAddress(address, named);
            if (second == null && ("twitter:image".equals(node.attribute("name"))
                    || "image_src".equals(node.attribute("rel")))) {
                second = named;
            }
        }
        return second == null ? null : webAddress(address, second);
    }

    @Nullable
    private static String webAddress(String page, String named) {
        try {
            String address = URI.create(page).resolve(named.trim()).toString();
            return starts(address, "https://") || starts(address, "http://") ? address : null;
        } catch (IllegalArgumentException unwritable) {
            return null;
        }
    }

    private static String refusal(String link, @Nullable String why) {
        if (why == null) return "The picture could not be downloaded.";
        // The engine's reasons begin with the address, which the person has just pasted
        int at = why.indexOf(": ");
        String reason = at >= 0 && why.regionMatches(true, 0, link, 0, Math.min(8, link.length()))
                ? why.substring(at + 2) : why;
        return "The picture could not be downloaded: " + reason;
    }

    private static String nameOf(String link) {
        if (starts(link, "data:")) return "pasted";
        int end = link.length();
        for (char cut : new char[] {'?', '#'}) {
            int at = link.indexOf(cut);
            if (at >= 0 && at < end) end = at;
        }
        String path = link.substring(link.indexOf("//") + 2, end);
        while (path.endsWith("/")) path = path.substring(0, path.length() - 1);
        int slash = path.lastIndexOf('/');
        if (slash < 0) return "pasted";
        String last = path.substring(slash + 1);
        int dot = last.lastIndexOf('.');
        if (dot > 0) last = last.substring(0, dot);
        String safe = last.replaceAll("[^A-Za-z0-9 ._-]", "-").replaceAll("^[. ]+|[. ]+$", "");
        if (safe.length() > LONGEST_NAME) safe = safe.substring(0, LONGEST_NAME);
        return safe.isEmpty() ? "pasted" : safe;
    }

    private static boolean starts(String text, String prefix) {
        return text.regionMatches(true, 0, prefix, 0, prefix.length());
    }
}
