package com.crystalgui.widget.link;

import com.crystalgraphics.media.CgVideoStills;
import com.crystalgraphics.job.CgJob;
import com.crystalgraphics.media.CgMediaPlayer;
import com.crystalgraphics.media.youtube.CgYouTube;
import com.crystalgraphics.media.youtube.CgYouTubeVideo;
import com.crystalgraphics.storage.web.CgWeb;
import com.crystalgraphics.storage.web.CgWebResource;
import com.crystalgui.core.signal.Signal;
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
import com.crystalgui.ui.service.UiClipboard;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.display.UIImage;
import com.crystalgui.widget.media.UIVideo;
import com.crystalgui.widget.text.UIText;

import java.util.function.Supplier;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.function.Consumer;
import javax.annotation.Nullable;

/**
 * A link to a web page shown as a card, as Discord embeds one: the site, the author, the title, the description
 * and a picture, read from the page itself. The site and, where it says whose page is whose, the author are links.
 * The title, the picture and the button on it open the page in the player's
 * browser, except that a video plays in the card where the link gives its file ({@link LinkPreview#film}), or where it
 * is on YouTube and the player has yt-dlp installed ({@link CgYouTube}).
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
 *   <li>A video is streamed from wherever its file is. One with no picture, such as a link to an {@code .mp4}, is shown
 *       by a frame taken from it, and like the rest has no player until play is pressed.</li>
 *   <li>Nothing of a YouTube video is fetched until play is pressed: not the look-up, not the video. A yt-dlp is
 *       started as the card is in a page, to wait for the press. Without yt-dlp
 *       play says how to install it and offers the browser. Never in a server's UI.</li>
 *   <li>In a server's UI the link, and a thumbnail the server names, are fetched through the server. A picture only
 *       the linked page names is not: give the card a {@link #thumbnail} there. No video plays in one.</li>
 *   <li>Parts: {@code backdrop} and {@code glow}, the picture blurred behind the whole card and the video over it once one plays, {@code provider} holding the site's {@code icon} and name, {@code site}, {@code byline} holding the author's {@code avatar} and {@code author}, {@code description}, {@code title}, {@code title-text}, {@code thumbnail}, {@code picture}, {@code play}, {@code player} once a video has been started, and {@code notice} ({@code notice-text}, {@code copy},
 *       {@code browse}) where one cannot be. States: {@code :state(loading)} while a pressed video is looked up,
 *       {@code :state(ready)} once one waits behind the picture, {@code :state(reading)} until a link's page answers,
 *       {@code :state(pictured)}, {@code :state(video)}, {@code :state(compact)} for a small picture beside the words, {@code :state(tall)} for a tall one, {@code :state(image)} for a link to a picture file, {@code :state(bare)} where a file is shown alone, {@code :state(linked)} on a {@code site} or {@code author} that opens a page, and the site's name, as {@code :state(site-youtube)}.</li>
 * </ul>
 */
public class UILinkCard extends UIElement {

    public static final Name NAME = Name.of("linkcard");

    public static final String BACKDROP_PART = "backdrop";
    public static final String GLOW_PART = "glow";
    public static final String PROVIDER_PART = "provider";
    public static final String ICON_PART = "icon";
    public static final String SITE_PART = "site";
    public static final String AUTHOR_PART = "author";
    public static final String BYLINE_PART = "byline";
    public static final String AVATAR_PART = "avatar";
    public static final String TITLE_PART = "title";
    public static final String TITLE_TEXT_PART = "title-text";
    public static final String THUMBNAIL_PART = "thumbnail";
    public static final String PICTURE_PART = "picture";
    public static final String PLAY_PART = "play";
    public static final String DESCRIPTION_PART = "description";
    public static final String PLAYER_PART = "player";
    public static final String NOTICE_PART = "notice";
    public static final String NOTICE_TEXT_PART = "notice-text";
    public static final String COPY_PART = "copy";
    public static final String BROWSE_PART = "browse";

    public static final String PICTURED_STATE = "pictured";
    public static final String VIDEO_STATE = "video";
    public static final String COMPACT_STATE = "compact";
    public static final String TALL_STATE = "tall";
    public static final String IMAGE_STATE = "image";
    public static final String BARE_STATE = "bare";
    public static final String LOADING_STATE = "loading";
    public static final String READING_STATE = "reading";
    public static final String LINKED_STATE = "linked";

    private static final String YOUTUBE = "https://www.youtube.com/";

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
    private final UIElement provider = new UIElement();
    private final Picture icon = new Picture();
    private final UIElement byline = new UIElement();
    private final Picture avatar = new Picture();
    /* The picture again, for the sheet to blur behind the card; clipped by its parent, so nothing else is */
    private final UIElement backdrop = new UIElement();
    private final UIImage glow = new UIImage();
    /* Over the still one while a video is up: the same frames as the player's, so the card is lit by what plays */
    @Nullable
    private Player moving;
    private final Button play = new Button("");
    /* Why a video did not start here, and what to do about it */
    private final UIElement notice = new UIElement();
    private final UIText noticeText = new UIText("");
    private final Button copy = new Button("Copy command");
    private final Button browse = new Button("Open in browser");

    private String href = "", title = "", author = "", thumbnail = "";
    @Nullable
    private Runnable pressed;
    /* Whether the link is a YouTube video this may play, asked each frame */
    private boolean youtube;
    private LinkPreview found = LinkPreview.EMPTY;
    @Nullable
    private CgWebResource loading;
    /** Raised by every new load, so a late answer for an old address is dropped. */
    private int load;
    /** The video playing in the picture's place; null until one is started. */
    @Nullable
    private Player player;
    @Nullable
    private CgJob<CgYouTubeVideo> looking;
    /** What the video is played from should {@link #player} fail; empty for none. */
    private String fallback = "";
    /** Whether play has been pressed, and whether this has already been looked up unasked. */
    /** Whether the answer has already been asked for again, in full. */
    private boolean askedAgain;
    private boolean stoodBy;
    /** The video a frame is taken from, and where that frame was put; empty until asked and until it answers. */
    private String stillOf = "", still = "";
    /** Whether a bare video's picture has given it its shape. */
    private boolean stillShaped;
    private boolean connected;
    /** Whether {@link #found} is what the link says now, and not what it said the last time. */
    private boolean fresh;
    /** Whether a bare video has been given its shape, and whether it can't be played. */
    private boolean shaped, failed;
    /** Whether the page is being read, and whether YouTube had no large picture of this one. */
    private boolean reading, lowPicture;
    private String siteState = "";

    public UILinkCard() {
        super(NAME);
        ShadowRoot shadow = attachShadow();
        backdrop.set(Attribute.PART, BACKDROP_PART);
        glow.set(Attribute.PART, GLOW_PART);
        backdrop.setHitTest(false);
        glow.setHitTest(false);
        backdrop.append(glow);
        backdrop.setDisplayed(false);
        shadow.append(backdrop);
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
        provider.set(Attribute.PART, PROVIDER_PART);
        icon.set(Attribute.PART, ICON_PART);
        icon.setDisplayed(false);
        provider.append(icon);
        provider.append(site);
        shadow.append(provider);
        byline.set(Attribute.PART, BYLINE_PART);
        avatar.set(Attribute.PART, AVATAR_PART);
        avatar.setDisplayed(false);
        byline.append(avatar);
        byline.append(authorText);
        shadow.append(byline);
        shadow.append(heading);
        shadow.append(described);
        shadow.append(frame);
        notice.set(Attribute.PART, NOTICE_PART);
        noticeText.set(Attribute.PART, NOTICE_TEXT_PART);
        copy.set(Attribute.PART, COPY_PART);
        browse.set(Attribute.PART, BROWSE_PART);
        notice.append(noticeText);
        notice.append(copy);
        notice.append(browse);
        notice.setDisplayed(false);
        shadow.append(notice);
        copy.onPressed.connect(() -> UiClipboard.process().setText(CgYouTube.INSTALL));
        browse.onPressed.connect(this::open);
        heading.onPressed.connect(this::open);
        hovers(heading, () -> CgWeb.address(href));
        hovers(site, this::home);
        hovers(authorText, () -> authorText.hasState(LINKED_STATE) ? found.authorPage() : "");
        site.onMouseDown.connect(event -> {
            if (event.getButtonId() == 0) visit(home());
        });
        authorText.onMouseDown.connect(event -> {
            if (event.getButtonId() == 0) visit(found.authorPage());
        });
        play.onPressed.connect(this::play);
        // The waiting yt-dlp retires when unused for long: the pointer coming back starts one before the press
        onMouseEnter.connect(event -> {
            if (youtube && player == null) CgYouTube.standBy();
        });
        picture.onMouseDown.connect(event -> {
            if (event.getButtonId() == 0) play();
        });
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

    /**
     * The address of the link of the card the pointer is on (its title, the site's name or the author's), and null once
     * it is on none: what a page's status bubble shows.
     *
     * <pre>{@code
     * card.onLinkHovered.connect(bubble::show);
     * }</pre>
     */
    public final Signal.Value<String> onLinkHovered = new Signal.Value<>();

    public UILinkCard href(String value) {
        if (value.equals(href)) return this;
        href = value;
        youtube = !CgWeb.isOfServer(href) && CgYouTube.plays(CgWeb.address(href));
        found = LinkPreview.EMPTY;
        failed = false;
        reading = false;
        lowPicture = false;
        fresh = false;
        askedAgain = false;
        stopLooking();
        stopVideo();
        notice.setDisplayed(false);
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
        visit(CgWeb.address(href));
    }

    /* Says where a link of the card goes while the pointer is on it */
    private void hovers(UIElement part, Supplier<String> to) {
        part.onMouseEnter.connect(event -> {
            String address = to.get();
            if (WebLink.of(address) != null) onLinkHovered.emit(address);
        });
        part.onMouseLeave.connect(event -> onLinkHovered.emit(null));
    }

    private static void visit(String address) {
        URI page = WebLink.of(address);
        if (page != null) WebLink.open(page);
    }

    /* The front page of the link's site; a short address's is the site's own */
    private String home() {
        if (youtube) return YOUTUBE;
        URI page = WebLink.of(CgWeb.address(href));
        return page == null ? "" : page.getScheme() + "://" + page.getHost() + "/";
    }

    /**
     * Hands a press on the picture or its button to {@code press}, for an application with a player of its own; null
     * gives it back to the card.
     *
     * <pre>{@code
     * card.onPlay(() -> screen.play());
     * }</pre>
     */
    public UILinkCard onPlay(@Nullable Runnable press) {
        pressed = press;
        return this;
    }

    /** What the link has said of itself so far; {@link LinkPreview#EMPTY} before anything has. */
    public LinkPreview preview() {
        return found;
    }

    /** What the picture and its button do: plays the card's video where it has one, else {@link #open}s the link. */
    public void play() {
        if (pressed != null) {
            pressed.run();
        } else if (player != null) {
            player.video.play();
        } else if (youtube) {
            lookUp();
        } else if (!playable()) open();
        else watch(found.film(), true);
    }

    private void lookUp() {
        notice.setDisplayed(false);
        if (!CgYouTube.installed()) {
            say("Playing YouTube here needs yt-dlp. Install it, then press play again: " + CgYouTube.INSTALL, true);
            return;
        }
        setState(LOADING_STATE, true);
        if (looking != null) return;
        looking = askedAgain ? CgYouTube.lookAgain(CgWeb.address(href)) : CgYouTube.look(CgWeb.address(href));
        looking.then(video -> {
            stopLooking();
            fallback = video.stream().isEmpty() ? "" : video.file();
            watch(video.best(), true);
            for (CgYouTubeVideo.Caption caption : video.captions()) {
                player.video.addTrack(() -> CgYouTube.captions(caption), caption.language(), caption.label());
            }
        }).onError(error -> {
            stopLooking();
            say("YouTube did not give this video: " + (error.cause() == null ? error.detail() : error.cause().getMessage()),
                    false);
        });
    }

    private void stopLooking() {
        if (looking != null) looking.cancel();
        looking = null;
        setState(LOADING_STATE, false);
    }

    private void say(String text, boolean install) {
        noticeText.setText(text);
        copy.setDisplayed(install);
        notice.setDisplayed(true);
    }

    /* The address is the page's to choose and the player opens files too; a server's UI fetches only through it */
    private boolean playable() {
        return !CgWeb.isOfServer(href) && WebLink.of(found.film()) != null;
    }

    private void watch(String source, boolean now) {
        player = new Player();
        shaped = false;
        player.set(Attribute.PART, PLAYER_PART);
        nameThePlayer();
        player.video.poster(picture.src().get()).loop(found.loops()).silenced(found.loops()).autoplay(now)
                .src(source);
        picture.setDisplayed(false);
        play.setDisplayed(false);
        frame.insertAt(0, player);
        // Wrapped as the player is: the built-in video styles reach a video only where its shadow root has them
        moving = new Player();
        moving.video.addClass("link-card-glow");
        moving.video.controls(false).setHitTest(false);
        moving.set(Attribute.PART, GLOW_PART);
        moving.setHitTest(false);
        backdrop.append(moving);
    }

    private void stopVideo() {
        if (player == null) return;
        moving.video.follow(null, null);
        moving.removeSelf();
        moving = null;
        player.removeSelf();
        player = null;
        picture.setDisplayed(true);
        play.setDisplayed(true);
    }

    /* A file alone takes its own shape, and gets the card back where it turns out not to show */
    private void follow(float seconds) {
        // A yt-dlp started now, so a press does not wait for one; it asks YouTube nothing
        if (youtube && !stoodBy) {
            stoodBy = true;
            if (player == null) CgYouTube.standBy();
        }
        if (!lowPicture && found.picture().endsWith("/maxresdefault.jpg") && picture.failed()) {
            lowPicture = true;
            show();
        }
        // A site with none answers its favicon's address with nothing to draw
        if (icon.failed()) icon.setDisplayed(false);
        if (player != null && youtube) {
            recover();
            if (player == null) return;
        }
        if (moving != null) moving.video.follow(player.video.player(), null);
        if (!hasState(BARE_STATE)) return;
        if (hasState(IMAGE_STATE)) {
            if (picture.failed()) show();
            return;
        }
        if (player == null) {
            shapeAsStill();
            return;
        }
        if (shaped && !failed) return;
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

    private void shapeAsStill() {
        float ratio = stillShaped || still.isEmpty() ? 0f : picture.ratio();
        if (ratio <= 0f) return;
        setVariable("--video-ratio", String.valueOf(ratio));
        stillShaped = true;
    }

    /* A video with no picture of its own is shown by a frame of it, so that its player can wait for the press */
    private void takeStill(String film) {
        if (!connected || film.equals(stillOf)) return;
        stillOf = film;
        still = "";
        stillShaped = false;
        CgVideoStills.of(film).then(made -> {
            if (!film.equals(stillOf) || made == null) return;
            still = made.toString();
            show();
        }).onError(error -> {
            if (!film.equals(stillOf)) return;
            // As a video that will not play: the card goes back to being a link
            failed = true;
            show();
        });
    }

    /* The stream, then the one file, then both asked for afresh; after that the link is all there is */
    private void recover() {
        CgMediaPlayer media = player.video.player();
        if (media == null || media.error() == null) return;
        if (!fallback.isEmpty()) {
            player.video.src(fallback);
            fallback = "";
            return;
        }
        stopVideo();
        if (!askedAgain) {
            askedAgain = true;
            lookUp();
        } else {
            say("This video could not be played here.", false);
        }
    }

    private void stop() {
        stopLooking();
        load++;
        if (loading != null) loading.release();
        loading = null;
    }

    private void fetch() {
        stop();
        if (fresh) {
            // The channel's picture comes after the rest: a card taken down in between still lacks it
            if (found.authorPicture().isEmpty()) channelPicture(load);
            return;
        }
        if (WebLink.of(CgWeb.address(href)) == null) return;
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
        // Its shape while it is read; a remembered answer takes its place below
        reading = true;
        show();
        recall(mine);
        LinkPreview video = CgWeb.isOfServer(href) ? LinkPreview.EMPTY : LinkPreview.youtube(from);
        if (video != LinkPreview.EMPTY) {
            if (found == LinkPreview.EMPTY) take(video);
            read(video.oembed(), mine, json -> {
                LinkPreview answer = video.withOembed(json);
                // Refused, as a private one is: its page may still say something
                if (answer.title().isEmpty()) {
                    readPage(from, mine);
                    return;
                }
                String known = RememberedPreviews.icon(YOUTUBE);
                answer = keepingPicture(answer);
                answered(answer.withIcon(known != null ? known : found.icon()));
                // Re-read each time, as a page is: a channel's new picture has a new address
                channelPicture(mine);
                if (!RememberedPreviews.iconChecked(YOUTUBE)) siteIcon(YOUTUBE, mine);
            }, () -> readPage(from, mine));
            return;
        }
        String post = LinkPreview.postSource(from);
        if (!post.isEmpty()) {
            // A server's page asks its server for this too, which refuses it: the reader's address goes nowhere
            read(CgWeb.isOfServer(href) ? CgWeb.ofServer(post) : post, mine, json -> answered(LinkPreview.post(json)),
                    this::gaveUp);
            return;
        }
        readPage(from, mine);
    }

    /*
     * The icon of a site whose links are not read as pages: what its home page names. The remembered one shows at once
     * and the page is asked once a run. Every card asks the one address, so the downloads are one.
     */
    private void siteIcon(String site, int mine) {
        CgJob.run(() -> RememberedPreviews.storedIcon(site)).then(stored -> {
            if (mine != load) return;
            if (stored != null) named(stored);
            read(site, mine, html -> CgJob.run(() -> LinkPreview.page(html, site).icon()).then(icon -> {
                RememberedPreviews.rememberIcon(site, icon);
                if (mine == load && !icon.isEmpty()) named(icon);
            }));
        });
    }

    /* A channel's page names its picture as the page's own */
    /* An oEmbed has no channel picture: the one heard before holds while it names the same channel */
    private LinkPreview keepingPicture(LinkPreview answer) {
        if (!answer.authorPicture().isEmpty() || !answer.authorPage().equals(found.authorPage())) return answer;
        return answer.withAuthorPicture(found.authorPicture());
    }

    private void channelPicture(int mine) {
        String page = found.authorPage();
        if (!page.startsWith("https://www.youtube.com/")) return;
        read(page, mine, html -> CgJob.run(() -> LinkPreview.page(html, page).picture()).then(face -> {
            if (mine != load || face.isEmpty()) return;
            LinkPreview with = found.withAuthorPicture(face);
            RememberedPreviews.remember(href, with);
            take(with);
        }));
    }

    private void named(String icon) {
        LinkPreview with = found.withIcon(icon);
        RememberedPreviews.remember(href, with);
        take(with);
    }

    private void readPage(String from, int mine) {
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
            read(more, mine, json -> {
                answered(keepingPicture(page.withOembed(json)));
                // A YouTube address not in the usual form is read as a page, and wants its channel's picture too
                channelPicture(mine);
            }, () -> answered(page));
        }), this::gaveUp);
    }

    /* Nothing is coming: the placeholders go, and the address stays */
    private void gaveUp() {
        reading = false;
        show();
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
            // Over the placeholder a video opens with, which has no title yet; never over an answer
            if (mine == load && stored != null && !fresh && found.title().isEmpty()) take(stored);
        });
    }

    private void answered(LinkPreview page) {
        // An answer that could not be read leaves what was there
        if (page == LinkPreview.EMPTY) {
            gaveUp();
            return;
        }
        fresh = true;
        if (!CgWeb.isOfServer(href)) RememberedPreviews.remember(href, page);
        take(page);
    }

    private void take(LinkPreview page) {
        found = page;
        reading = false;
        show();
    }

    /* The player is called what the card is, not what its stream is */
    private void nameThePlayer() {
        if (player == null) return;
        String known = !title.isEmpty() ? title : found.title();
        player.video.titled(known, author.isEmpty() ? found.author() : author);
    }

    private void show() {
        URI page = WebLink.of(CgWeb.address(href));
        String host = page == null ? "" : page.getHost().startsWith("www.") ? page.getHost().substring(4) : page.getHost();
        String name = found.site().isEmpty() ? host : found.site();
        line(site, name);
        line(authorText, author.isEmpty() ? found.author() : author);
        byline.setDisplayed(!(author.isEmpty() && found.author().isEmpty()));
        // An author set by hand is not the page's, so neither its link nor its picture is theirs
        boolean theirs = author.isEmpty();
        authorText.setState(LINKED_STATE, theirs && WebLink.of(found.authorPage()) != null);
        String face = theirs ? found.authorPicture() : "";
        if (!face.isEmpty() && CgWeb.isOfServer(href)) face = CgWeb.ofServer(face);
        avatar.src().set(face);
        // A channel's picture arrives after its name, so its place is held for it
        avatar.setDisplayed(!face.isEmpty() || theirs && found.authorPage().startsWith("https://www.youtube.com/"));
        site.setState(LINKED_STATE, page != null);
        String shown = !title.isEmpty() ? title : !found.title().isEmpty() ? found.title() : CgWeb.address(href);
        headingText.setText(shown);
        nameThePlayer();

        String about = found.description();
        line(described, about.length() <= DESCRIBED ? about : about.substring(0, DESCRIBED).trim() + "…");

        String art = thumbnail;
        if (art.isEmpty() && !found.picture().isEmpty()) {
            art = CgWeb.isOfServer(href) ? CgWeb.ofServer(found.picture()) : found.picture();
        }
        if (lowPicture) art = art.replace("/maxresdefault.jpg", "/hqdefault.jpg");
        // A page not yet read holds the places its picture and icon will take
        boolean unread = reading && found == LinkPreview.EMPTY && art.isEmpty() && page != null;
        if (art.isEmpty() && playable()) {
            takeStill(found.film());
            if (found.film().equals(stillOf)) art = still;
        }
        picture.src().set(art);
        // A kept look-up answers before the page does, so the player was made with no picture to open on
        if (player != null && youtube) player.video.poster(art);
        boolean framed = unread || !art.isEmpty() || playable();
        setState(READING_STATE, unread);
        if (player == null) play.setDisplayed(!unread);
        frame.setDisplayed(framed);
        setState(PICTURED_STATE, framed);
        setState(VIDEO_STATE, found.video());
        if (player == null && found.video()) UIVideo.warmUp(this);
        boolean image = LinkPreview.isImage(CgWeb.address(href));
        setState(IMAGE_STATE, image);
        boolean bare = title.isEmpty() && author.isEmpty()
                && (image ? !art.isEmpty() && !picture.failed() : LinkPreview.isFile(found.film()) && !failed
                        && LinkPreview.isFile(CgWeb.address(href)) && playable());
        setState(BARE_STATE, bare);
        boolean lit = !art.isEmpty() && !bare;
        backdrop.setDisplayed(lit);
        glow.src().set(lit ? art : "");
        provider.setDisplayed(!bare && !name.isEmpty());
        String mark = !unread ? found.icon() : page.getScheme() + "://" + page.getHost() + "/favicon.ico";
        if (!mark.isEmpty() && CgWeb.isOfServer(href)) mark = CgWeb.ofServer(mark);
        icon.src().set(mark);
        // Held while the address of the icon is still unknown, so the site's name does not move when it arrives
        icon.setDisplayed(true);
        if (bare) byline.setDisplayed(false);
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
    }

    private final class Picture extends UIImage {
        boolean failed() {
            return hasFailed();
        }

        /** Width over height, or 0 until it has one. */
        float ratio() {
            Size size = naturalSize();
            return size.height() > 0f ? size.width() / size.height() : 0f;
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
