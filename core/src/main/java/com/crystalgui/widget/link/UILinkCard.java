package com.crystalgui.widget.link;

import com.crystalgraphics.job.CgJob;
import com.crystalgraphics.media.CgMediaPlayer;
import com.crystalgraphics.storage.web.CgWeb;
import com.crystalgraphics.storage.web.CgWebResource;
import com.crystalgui.html.view.WebLink;
import com.crystalgui.style.StyleEngine;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.ui.contract.State;
import com.crystalgui.ui.contract.StateTypes;
import com.crystalgui.ui.contract.WidgetContract;
import com.crystalgui.ui.contract.WidgetContracts;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.ShadowRoot;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.display.UIImage;
import com.crystalgui.widget.media.UIVideo;
import com.crystalgui.widget.overlay.Tooltip;
import com.crystalgui.widget.text.UIText;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.function.Consumer;
import javax.annotation.Nullable;

/**
 * A link to a web page shown as a card, as Discord embeds one: the site, the author, the title, the description
 * and a picture, read from the page itself. The title, the picture and the button on it open the page in the player's
 * browser, except that a video plays in the card where the link gives its file ({@link LinkPreview#film}).
 *
 * <pre>{@code
 * page.append(new UILinkCard("https://www.youtube.com/watch?v=aqz-KE-bpKQ"));
 * }</pre>
 *
 * <pre>{@code
 * // What you set yourself wins over what the page says
 * new UILinkCard("https://example.com/patch-notes").title("Patch 2.1").thumbnail("mymod:textures/gui/banner.png");
 * }</pre>
 *
 * <ul>
 *   <li>Nothing is fetched until the card is on a page. A link a card has shown before shows that again at once,
 *       across runs too, and changes if its page now says otherwise. A new one shows the address until the page
 *       answers.</li>
 *   <li>Only {@code http} and {@code https} links open.</li>
 *   <li>An X post is read from a third-party service ({@link LinkPreview#postSource}).</li>
 *   <li>A link to a picture or video file, such as a {@code .gif} or an {@code .mp4}, is that picture or video alone,
 *       in its own shape, with no card round it. It keeps the card where you set a title or author, or where the file
 *       can't be shown.</li>
 *   <li>A video is streamed from wherever its file is. One with no picture, such as a link to an {@code .mp4}, shows
 *       the player at once, paused.</li>
 *   <li>In a server's UI the link, and a thumbnail the server names, are fetched through the server. A picture only
 *       the linked page names is not: give the card a {@link #thumbnail} there. No video plays in one.</li>
 *   <li>Parts: {@code site}, {@code author}, {@code description}, {@code title}, {@code title-text}, {@code thumbnail}, {@code picture}, {@code play}, and {@code player} once a video has been started. States:
 *       {@code :state(pictured)}, {@code :state(video)}, {@code :state(compact)} for a small picture beside the words, {@code :state(tall)} for a tall one, {@code :state(image)} for a link to a picture file, {@code :state(bare)} where a file is shown alone, and the site's name, as {@code :state(site-youtube)}.</li>
 * </ul>
 */
public class UILinkCard extends UIElement {

    public static final Name NAME = Name.of("linkcard");

    public static final String SITE_PART = "site";
    public static final String AUTHOR_PART = "author";
    public static final String TITLE_PART = "title";
    public static final String TITLE_TEXT_PART = "title-text";
    public static final String THUMBNAIL_PART = "thumbnail";
    public static final String PICTURE_PART = "picture";
    public static final String PLAY_PART = "play";
    public static final String DESCRIPTION_PART = "description";
    public static final String PLAYER_PART = "player";

    public static final String PICTURED_STATE = "pictured";
    public static final String VIDEO_STATE = "video";
    public static final String COMPACT_STATE = "compact";
    public static final String TALL_STATE = "tall";
    public static final String IMAGE_STATE = "image";
    public static final String BARE_STATE = "bare";

    /** The most of a page's description the card shows, in characters. */
    private static final int DESCRIBED = 300;

    public static final State<UILinkCard, String> HREF = State.<UILinkCard, String>of("href", StateTypes.STRING,
                    UILinkCard::href, UILinkCard::href, "").omittedWhen("")
            .describedAs("The web address it links to.");
    public static final State<UILinkCard, String> TITLE = State.<UILinkCard, String>of("title", StateTypes.STRING,
                    c -> c.title, UILinkCard::title, "").omittedWhen("")
            .describedAs("Shown instead of the page's own title.");
    public static final State<UILinkCard, String> AUTHOR = State.<UILinkCard, String>of("author", StateTypes.STRING,
                    c -> c.author, UILinkCard::author, "").omittedWhen("")
            .describedAs("Shown instead of the page's author.");
    public static final State<UILinkCard, String> THUMBNAIL = State.<UILinkCard, String>of("thumbnail",
                    StateTypes.STRING, c -> c.thumbnail, UILinkCard::thumbnail, "").omittedWhen("")
            .describedAs("A picture shown instead of the page's own.");

    public static final WidgetContract<UILinkCard> CONTRACT = WidgetContracts.register(
            WidgetContract.of(UILinkCard.class, "linkcard").state(HREF).state(TITLE).state(AUTHOR).state(THUMBNAIL)
                    .build());

    private final UIText site = new UIText("");
    private final UIText authorText = new UIText("");
    private final Button heading = new Button();
    /* Its own text, so the title wraps: a button's label does not */
    private final UIText headingText = new UIText("");
    private final UIText described = new UIText("");
    private final UIElement frame = new UIElement();
    private final Picture picture = new Picture();
    private final Button play = new Button("");
    private final Tooltip address;

    private String href = "", title = "", author = "", thumbnail = "";
    private LinkPreview found = LinkPreview.EMPTY;
    @Nullable
    private CgWebResource loading;
    /** Raised by every new load, so a late answer for an old address is dropped. */
    private int load;
    /** The video playing in the picture's place; null until one is started. */
    @Nullable
    private Player player;
    private boolean connected;
    /** Whether {@link #found} is what the link says now, and not what it said the last time. */
    private boolean fresh;
    /** Whether a bare video has been given its shape, and whether it can't be played. */
    private boolean shaped, failed;
    private String siteState = "";

    public UILinkCard() {
        super(NAME);
        ShadowRoot shadow = attachShadow();
        site.set(Attribute.PART, SITE_PART);
        authorText.set(Attribute.PART, AUTHOR_PART);
        heading.set(Attribute.PART, TITLE_PART);
        headingText.set(Attribute.PART, TITLE_TEXT_PART);
        heading.append(headingText);
        described.set(Attribute.PART, DESCRIPTION_PART);
        frame.set(Attribute.PART, THUMBNAIL_PART);
        picture.set(Attribute.PART, PICTURE_PART);
        play.set(Attribute.PART, PLAY_PART);
        frame.append(picture);
        frame.append(play);
        shadow.append(site);
        shadow.append(authorText);
        shadow.append(heading);
        shadow.append(described);
        shadow.append(frame);
        heading.onPressed.connect(this::open);
        play.onPressed.connect(this::play);
        picture.onMouseDown.connect(event -> {
            if (event.getButtonId() == 0) play();
        });
        address = Tooltip.attach(heading, "");
        onConnected(() -> {
            UIDocument document = document();
            if (document != null) document.scheduler().every(this, this::follow);
        });
        whileConnected(() -> {
            connected = true;
            fetch();
            return () -> {
                connected = false;
                stop();
            };
        });
        show();
    }

    public UILinkCard(String href) {
        this();
        href(href);
    }

    public String href() {
        return href;
    }

    public UILinkCard href(String value) {
        if (value.equals(href)) return this;
        href = value;
        found = LinkPreview.EMPTY;
        failed = false;
        fresh = false;
        stopVideo();
        address.setText(CgWeb.address(href));
        show();
        if (connected) fetch();
        return this;
    }

    public UILinkCard title(String value) {
        title = value;
        show();
        return this;
    }

    public UILinkCard author(String value) {
        author = value;
        show();
        return this;
    }

    public UILinkCard thumbnail(String value) {
        thumbnail = value;
        show();
        return this;
    }

    /** Opens the link in the player's browser; nothing where it is not a web page. */
    public void open() {
        URI page = WebLink.of(CgWeb.address(href));
        if (page != null) WebLink.open(page);
    }

    /** What the picture and its button do: plays the card's video where it has one, else {@link #open}s the link. */
    public void play() {
        if (!playable()) open();
        else if (player != null) player.video.play();
        else watch(true);
    }

    /* The address is the page's to choose and the player opens files too; a server's UI fetches only through it */
    private boolean playable() {
        return !CgWeb.isOfServer(href) && WebLink.of(found.film()) != null;
    }

    private void watch(boolean now) {
        player = new Player();
        shaped = false;
        player.set(Attribute.PART, PLAYER_PART);
        player.video.poster(picture.src().get()).loop(found.loops()).silenced(found.loops()).autoplay(now)
                .src(found.film());
        picture.setDisplayed(false);
        play.setDisplayed(false);
        frame.append(player);
    }

    private void stopVideo() {
        if (player == null) return;
        player.removeSelf();
        player = null;
        picture.setDisplayed(true);
        play.setDisplayed(true);
    }

    /* A file alone takes its own shape, and gets the card back where it turns out not to show */
    private void follow(float seconds) {
        if (!hasState(BARE_STATE)) return;
        if (hasState(IMAGE_STATE)) {
            if (picture.failed()) show();
            return;
        }
        if (player == null || shaped && !failed) return;
        CgMediaPlayer media = player.video.player();
        if (media == null) return;
        if (media.error() != null) {
            failed = true;
            show();
        } else if (media.videoWidth() > 0 && media.videoHeight() > 0) {
            player.setVariable("--video-ratio", String.valueOf((float) media.videoWidth() / media.videoHeight()));
            shaped = true;
        }
    }

    private void stop() {
        load++;
        if (loading != null) loading.release();
        loading = null;
    }

    private void fetch() {
        stop();
        if (fresh || WebLink.of(CgWeb.address(href)) == null) return;
        int mine = load;
        String from = CgWeb.address(href);
        if (LinkPreview.isFile(from)) {
            take(LinkPreview.file(from));
            return;
        }
        if (LinkPreview.isImage(from)) {
            take(LinkPreview.image(from));
            return;
        }
        recall(mine);
        String post = LinkPreview.postSource(from);
        if (!post.isEmpty()) {
            // A server's page asks its server for this too, which refuses it: the reader's address goes nowhere
            read(CgWeb.isOfServer(href) ? CgWeb.ofServer(post) : post, mine, json -> answered(LinkPreview.post(json)));
            return;
        }
        read(href, mine, html -> CgJob.run(() -> LinkPreview.page(html, from)).then(page -> {
            if (mine != load) return;
            if (page.oembed().isEmpty()) {
                answered(page);
                return;
            }
            // Half of the answer: over a remembered one it would take the author away until the rest came
            if (found == LinkPreview.EMPTY) take(page);
            // A server's page asks its server for what it links to, too
            String more = CgWeb.isOfServer(href) ? CgWeb.ofServer(page.oembed()) : page.oembed();
            // A site whose oEmbed fails has still answered with its page
            read(more, mine, json -> answered(page.withOembed(json)), () -> answered(page));
        }));
    }

    private void read(String url, int mine, Consumer<String> then) {
        read(url, mine, then, () -> { });
    }

    private void read(String url, int mine, Consumer<String> then, Runnable failed) {
        CgWebResource resource = CgWeb.fetch(url).kind(CgWeb.Kind.DATA).start();
        loading = resource;
        resource.whenReady(bytes -> {
            resource.release();
            if (mine == load) then.accept(new String(bytes, StandardCharsets.UTF_8));
        }).onFailure(why -> {
            resource.release();
            if (mine == load) failed.run();
        });
    }

    /* What the link showed before, until its page answers. A server's page asks its server every time */
    private void recall(int mine) {
        if (found != LinkPreview.EMPTY || CgWeb.isOfServer(href)) return;
        String address = href;
        LinkPreview recent = RememberedPreviews.recent(address);
        if (recent != null) {
            take(recent);
            return;
        }
        CgJob.run(() -> RememberedPreviews.stored(address)).then(stored -> {
            if (mine == load && stored != null && found == LinkPreview.EMPTY) take(stored);
        });
    }

    private void answered(LinkPreview page) {
        // An answer that could not be read leaves what was there
        if (page == LinkPreview.EMPTY) return;
        fresh = true;
        if (!CgWeb.isOfServer(href)) RememberedPreviews.remember(href, page);
        take(page);
    }

    private void take(LinkPreview page) {
        found = page;
        show();
    }

    private void show() {
        URI page = WebLink.of(CgWeb.address(href));
        String host = page == null ? "" : page.getHost().startsWith("www.") ? page.getHost().substring(4) : page.getHost();
        String name = found.site().isEmpty() ? host : found.site();
        line(site, name);
        line(authorText, author.isEmpty() ? found.author() : author);
        String shown = !title.isEmpty() ? title : !found.title().isEmpty() ? found.title() : CgWeb.address(href);
        headingText.setText(shown);

        String about = found.description();
        line(described, about.length() <= DESCRIBED ? about : about.substring(0, DESCRIBED).trim() + "…");

        String art = thumbnail;
        if (art.isEmpty() && !found.picture().isEmpty()) {
            art = CgWeb.isOfServer(href) ? CgWeb.ofServer(found.picture()) : found.picture();
        }
        picture.src().set(art);
        boolean framed = !art.isEmpty() || playable();
        frame.setDisplayed(framed);
        setState(PICTURED_STATE, framed);
        setState(VIDEO_STATE, found.video());
        boolean image = LinkPreview.isImage(CgWeb.address(href));
        setState(IMAGE_STATE, image);
        boolean bare = title.isEmpty() && author.isEmpty()
                && (image ? !art.isEmpty() && !picture.failed() : LinkPreview.isFile(found.film()) && !failed
                        && LinkPreview.isFile(CgWeb.address(href)) && playable());
        setState(BARE_STATE, bare);
        site.setDisplayed(!bare && !name.isEmpty());
        if (bare) authorText.setDisplayed(false);
        heading.setDisplayed(!bare);
        setState(COMPACT_STATE, !art.isEmpty() && found.small());
        setState(TALL_STATE, !art.isEmpty() && found.tall() && !found.small());

        // Prefixed: the name is the page's to choose, and must not turn on a state of the card's own
        String state = name.isEmpty() ? "" : "site-" + name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-");
        if (!state.equals(siteState)) {
            if (!siteState.isEmpty()) setState(siteState, false);
            if (!state.isEmpty()) setState(state, true);
            siteState = state;
        }

        // Its first picture is the only one there is to show
        if (art.isEmpty() && playable() && player == null) watch(false);
    }

    private static final class Picture extends UIImage {
        boolean failed() {
            return hasFailed();
        }
    }

    /* The built-in styles reach a video's parts only from a sheet on its own tree */
    private static final class Player extends UIElement {

        final UIVideo video = new UIVideo();

        Player() {
            ShadowRoot shadow = attachShadow();
            video.addClass("link-card-video");
            shadow.append(video);
            whileConnected(() -> {
                UIDocument document = document();
                if (document == null) return () -> { };
                StyleEngine styles = document.styles();
                styles.addStylesheet(StyleSheet.DEFAULT, shadow);
                return () -> styles.removeStylesheet(StyleSheet.DEFAULT, shadow);
            });
        }
    }

    private static void line(UIText text, String value) {
        text.setText(value);
        text.setDisplayed(!value.isEmpty());
    }
}
