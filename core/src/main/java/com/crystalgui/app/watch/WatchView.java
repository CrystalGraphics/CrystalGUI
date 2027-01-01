package com.crystalgui.app.watch;

import com.crystalgraphics.job.CgHostThread;
import com.crystalgraphics.job.CgJob;
import com.crystalgraphics.job.CgJobLane;
import com.crystalgraphics.media.CgMedia;
import com.crystalgraphics.media.CgMediaPlayer;
import com.crystalgraphics.media.CgMediaRef;
import com.crystalgraphics.media.CgMediaResolvers;
import com.crystalgraphics.media.CgMediaTrust;
import com.crystalgraphics.media.party.CgPartyView;
import com.crystalgraphics.media.party.CgWatchParties;
import com.crystalgraphics.platform.input.CgModifiers;
import com.crystalgraphics.settings.CgGraphicsSettings;
import com.crystalgraphics.storage.config.CgConfigStorage;
import com.crystalgraphics.storage.web.CgWebException;
import com.crystalgraphics.storage.web.CgWebTrust;
import com.crystalgraphics.storage.web.CgWebUrl;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.html.view.WebLink;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.service.Input;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.composite.SearchField;
import com.crystalgui.widget.display.UIImage;
import com.crystalgui.widget.link.UILinkCard;
import com.crystalgui.widget.media.UIMedia;
import com.crystalgui.widget.media.UIVideo;
import com.crystalgui.widget.text.UIText;

import java.net.URI;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import javax.annotation.Nullable;

/*
 * The app's window: the video with its bar, the link field over it, and what plays next beside it.
 *
 * With a watch party near, the video is the party's own player, so nothing is fetched twice, and play, pause, seek and
 * speed ask the server. With none, the app owns a player and a queue of its own.
 */
final class WatchView extends UIElement {

    private static final String LINK_FILE = "link.txt";

    private final UIVideo video = new UIVideo();
    /* The same player again, blurred behind the card */
    private final UIVideo glow = new UIVideo();
    /* What is up and not started, shown as the link's own card */
    private final UILinkCard waiting = new UILinkCard();
    /* Its picture, lighting the window until there is a film to */
    private final UIImage lit = new UIImage();
    private final UIText title = new UIText("");
    private final UIText by = new UIText("");
    private final UIImage siteIcon = new UIImage();
    private final UIText where = new UIText("");
    private final UIElement now = new UIElement();
    private final UIText queued = new UIText("");
    private final SearchField link = new SearchField();
    private final UIText problem = new UIText("");

    private final UIElement card = new UIElement();
    private final UIText cardTitle = new UIText("");
    private final UIText cardBody = new UIText("");
    private final UIElement cardButtons = new UIElement();

    private final UIElement side = new UIElement();
    private final UIElement screens = new UIElement();
    private final UIElement queue = new UIElement();
    private final Button skip = new Button("Stop");
    private final Button upNext = new Button("Up next");
    private final Button play = new Button("Enter  play");
    private final Button later = new Button("Shift+Enter  queue");
    private final UIElement screensHead = heading("Screens", null);
    private final UIElement queueHead = heading("Up next", queued);

    /* The party shown, and the controls that ask it */
    @Nullable
    private CgPartyView party;
    @Nullable
    private UIMedia.Remote remote;

    /* Alone: the player is this app's */
    @Nullable
    private CgMediaPlayer own;
    @Nullable
    private CompletableFuture<CgMediaResolvers.Found> looking;
    /* The link this app plays on its own */
    @Nullable
    private CgMediaRef current;
    private final List<CgMediaRef> mine = new ArrayList<>();
    private String failure = "";
    /* The link last entered, which stays in the field */
    private String sent = "";
    /* The kept link, still to be entered: on the first frame, which knows whether a party is near */
    private boolean restoring;
    /* The links this viewer entered: nobody has to ask them whether to load one */
    private final Set<CgMediaRef> chosen = new HashSet<>();
    private final CgConfigStorage storage;

    /* What the card and the side were last drawn from: they are rebuilt only when it changes */
    private String cardShows = "-", sideShows = "-";

    WatchView(CgConfigStorage storage) {
        this.storage = storage;
        addClass("watch-together");
        // The web's certificates are read on first use, which is otherwise the first link's wait
        CgJob.executor(CgJobLane.BACKGROUND).execute(CgWebTrust::socketFactory);

        UIElement search = part("watch-search");
        link.addClass("watch-link");
        link.addClass("search-pill");   // the launcher's
        link.setPlaceholder("Paste a YouTube or video link");
        link.field().setPlaceholderShownUnfocused(true);
        link.field().onSubmit.connect(text -> submit(CgModifiers.hasShift(Input.modifiersNow())));
        link.onQueryChanged.connect(() -> {
            complain("");
            hints();
        });
        // The two things Enter does, shown inside the field while there is something to do them to
        hint(play, () -> submit(false));
        hint(later, () -> submit(true));
        search.append(link);
        String last = storage.read(LINK_FILE);
        if (last != null) {
            link.setText(last);
            restoring = true;
        }
        problem.addClass("watch-problem");
        problem.setDisplayed(false);

        UIElement stage = part("watch-stage");
        glow.addClass("watch-glow");
        glow.controls(false);
        UIElement screen = part("watch-screen");
        video.addClass("watch-video");
        waiting.addClass("watch-waiting");
        waiting.setDisplayed(false);
        waiting.onPlay(this::begin);
        screen.append(video, waiting);
        card.addClass("watch-card");
        cardTitle.addClass("watch-card-title");
        cardBody.addClass("watch-card-body");
        cardButtons.addClass("watch-card-buttons");
        card.append(part("watch-card-icon"), cardTitle, cardBody, cardButtons);
        UIElement middle = part("watch-middle");
        middle.append(card);
        stage.append(screen, middle);

        now.addClass("watch-now");
        title.addClass("watch-title");
        siteIcon.addClass("watch-site-icon");
        by.addClass("watch-by");
        by.onMouseDown.connect(event -> {
            URI channel = WebLink.of(waiting.preview().authorPage());
            if (event.getButtonId() == 0 && channel != null) WebLink.open(channel);
        });
        UIElement chip = part("watch-chip");
        chip.append(part("watch-dot"), where);
        quiet(skip, this::skip);
        quiet(upNext, () -> setState("narrow-side", !hasState("narrow-side")));
        UIElement byline = part("watch-byline");
        // The channel over how it is watched, where a video page has its subscribers
        UIElement who = part("watch-who");
        who.append(by, chip);
        byline.append(siteIcon, who, skip, upNext);
        now.append(title, byline);

        UIElement main = part("watch-main");
        main.append(search, problem, stage, now);

        side.addClass("watch-side");
        screens.addClass("watch-list");
        queue.addClass("watch-list");
        queued.addClass("watch-count");
        side.append(screensHead, screens, queueHead, queue);

        // The row is not this element: a window lays its content's root out as a column
        UIElement body = part("watch-body");
        body.append(main, side);
        // The whole window lit by what is playing, as a link card is by its picture
        UIElement backdrop = part("watch-backdrop");
        backdrop.setHitTest(false);
        glow.setHitTest(false);
        lit.addClass("watch-glow");
        lit.setHitTest(false);
        lit.setDisplayed(false);
        backdrop.append(glow, lit);
        append(backdrop, body);

        onConnected(() -> {
            UIDocument document = document();
            if (document != null) document.scheduler().every(this, seconds -> frame());
        });
        whileConnected(() -> {
            Connection closed = () -> {
                video.follow(null, null);
                glow.follow(null, null);
                drop();
            };
            return closed;
        });
    }

    // ── A frame ──────────────────────────────────────────────────────────────

    private void frame() {
        CgPartyView near = choose();
        if (near != party) {
            party = near;
            remote = near == null ? null : controls(near);
            failure = "";
            if (near != null) drop();
        }
        if (restoring) {
            restoring = false;
            // Never over what a screen already has on: that one is everybody's
            if (party == null || party.ref().isNone()) submit(false);
            else {
                sent = link.getText().trim();
                try {
                    chosen.add(CgMediaRef.parse(sent));
                } catch (IllegalArgumentException kept) {
                    // A kept link that no longer reads is only text in the field
                }
                hints();
            }
        }
        if (party != null && party.status() == CgPartyView.Status.ASKING && chosen.contains(party.ref())) {
            answer(true, CgMediaTrust.Scope.ONCE);
        }
        if (party != null) {
            video.follow(party.media(), remote);
            glow.follow(party.media(), remote);
        } else {
            alone();
            video.follow(own, null);
            glow.follow(own, null);
        }
        setState("alone", party == null);
        drawWaiting();
        drawNow();
        drawCard();
        drawSide();
    }

    /* The one shown while it is there; else one with something on, else any */
    @Nullable
    private CgPartyView choose() {
        List<CgPartyView> all = CgWatchParties.views();
        if (party != null && all.contains(party)) return party;
        for (CgPartyView view : all) {
            if (!view.ref().isNone()) return view;
        }
        return all.isEmpty() ? null : all.get(0);
    }

    private static UIMedia.Remote controls(CgPartyView view) {
        return new UIMedia.Remote() {
            @Override
            public void play() {
                tell(view::play);
            }

            @Override
            public void pause() {
                tell(view::pause);
            }

            @Override
            public void seek(double seconds) {
                tell(() -> view.seek(seconds));
            }

            @Override
            public void speed(float times) {
                tell(() -> view.speed(times));
            }
        };
    }

    /* A party is the game thread's; this is the app's own */
    private static void tell(Runnable ask) {
        CgHostThread.CLIENT.run(ask);
    }

    // ── A link ───────────────────────────────────────────────────────────────

    private void submit(boolean later) {
        String text = link.getText().trim();
        if (text.isEmpty()) return;
        CgMediaRef ref;
        try {
            ref = CgMediaRef.parse(text);
        } catch (IllegalArgumentException bad) {
            complain(bad.getMessage());
            return;
        }
        if (ref.kind() == CgMediaRef.Kind.ASSET && text.indexOf(':') < 0) {
            complain("Paste the whole link, starting with https://");
            return;
        }
        if (party != null) {
            CgPartyView to = party;
            chosen.add(ref);
            tell(later ? () -> to.queue(text) : () -> to.cue(text));
        } else if (ref.kind() == CgMediaRef.Kind.HOSTED || ref.kind() == CgMediaRef.Kind.RELAYED) {
            complain("That plays only at a watch party's screen");
            return;
        } else if (later && current != null) {
            mine.add(ref);
        } else if (address(ref).isEmpty()) {
            open(ref);   // nothing to make a card of
        } else {
            drop();
            current = ref;
        }
        sent = text;
        if (storage.isWritable()) storage.write(LINK_FILE, text);
        hints();
    }

    private void hints() {
        String text = link.getText().trim();
        boolean typed = !text.isEmpty() && !text.equals(sent);
        play.setDisplayed(typed);
        later.setDisplayed(typed);
    }

    private void hint(Button button, Runnable press) {
        button.addClass("watch-hint");
        button.onPressed.connect(press::run);
        button.setDisplayed(false);
        link.addOption(button);
    }

    private void complain(String why) {
        problem.setDisplayed(why != null && !why.isEmpty());
        problem.setText(why == null ? "" : why);
    }

    private void skip() {
        if (party != null) tell(party::skip);
        else if (!mine.isEmpty()) open(mine.remove(0));
        else drop();
    }

    /* The card's play */
    private void begin() {
        if (party != null) tell(party::play);
        else if (current != null && own == null && looking == null) open(current);
    }

    /* The card reads whatever is up, shown or not: it names the channel and holds the link to its page */
    private void drawWaiting() {
        CgMediaRef ref = party == null ? current : party.ref();
        String link = ref == null ? "" : address(ref);
        /* Reading a link reaches its site: somebody else's only once the viewer has said yes to it */
        boolean asked = party == null || party.status() == CgPartyView.Status.OPEN
                || party.status() == CgPartyView.Status.LOOKING;
        waiting.href(asked ? link : "");
        boolean unstarted = party == null ? own == null && looking == null && failure.isEmpty()
                : party.waiting() && (party.status() == CgPartyView.Status.OPEN
                        // The card needs only the link: no waiting for the video to be looked up
                        || party.status() == CgPartyView.Status.LOOKING);
        boolean shown = !link.isEmpty() && unstarted;
        waiting.setDisplayed(shown);
        /* The link's picture lights the window until the film has one of its own, once it may be asked for */
        CgMediaPlayer film = party == null ? own : party.media();
        boolean dark = film == null || party != null && party.waiting()
                || film.readyState().compareTo(CgMediaPlayer.ReadyState.HAVE_CURRENT_DATA) < 0;
        String art = !link.isEmpty() && asked && dark ? waiting.preview().picture() : "";
        lit.setDisplayed(!art.isEmpty());
        if (!art.isEmpty()) lit.src().set(art);
    }

    private static String address(CgMediaRef ref) {
        return switch (ref.kind()) {
            case YOUTUBE -> "https://www.youtube.com/watch?v=" + ref.value();
            case WEB -> ref.value();
            default -> "";
        };
    }

    // ── Alone ────────────────────────────────────────────────────────────────

    private void open(CgMediaRef ref) {
        drop();
        current = ref;
        try {
            switch (ref.kind()) {
                case ASSET -> start(CgMedia.open(ref.value()));
                case WEB -> start(CgMedia.openPublic(ref.value(), lines()));
                default -> looking = CgMediaResolvers.resolve(ref);
            }
        } catch (RuntimeException failed) {
            failure = String.valueOf(failed.getMessage());
        }
    }

    private static int lines() {
        return (int) CgGraphicsSettings.MEDIA_QUALITY.get();
    }

    private void start(CgMediaPlayer player) {
        own = player;
        player.play();
    }

    private void alone() {
        if (looking != null && looking.isDone()) {
            CompletableFuture<CgMediaResolvers.Found> done = looking;
            looking = null;
            try {
                CgMediaResolvers.Found found = done.join();
                CgMediaPlayer player = CgMedia.openPublic(found.url(), lines());
                found.prepare().accept(player);
                start(player);
            } catch (RuntimeException failed) {
                Throwable why = failed.getCause() != null ? failed.getCause() : failed;
                failure = String.valueOf(why.getMessage());
            }
        }
        if (own != null && own.ended() && !mine.isEmpty()) open(mine.remove(0));
    }

    private void drop() {
        looking = null;
        current = null;
        failure = "";
        if (own == null) return;
        video.follow(null, null);
        glow.follow(null, null);
        own.release();
        own = null;
    }

    // ── The card over the picture ────────────────────────────────────────────

    private void drawCard() {
        String title = "", body = "";
        CgPartyView.Status status = party == null ? null : party.status();
        String host = party == null ? "" : party.host();
        if (party != null) {
            switch (status) {
                case IDLE -> {
                    title = "Nothing on yet";
                    body = "Paste a link. It plays for everyone at this screen.";
                }
                case ASKING -> {
                    title = "Load video from " + host + "?";
                    body = "Your game connects to it directly.";
                }
                case REFUSED -> {
                    title = "Not loaded from " + host;
                    body = "Everyone else here may still be watching it.";
                }
                case LOOKING -> {
                    // A waiting link already shows its card
                    if (!party.waiting() || address(party.ref()).isEmpty()) title = "Finding the video…";
                }
                case FAILED -> {
                    title = "That didn't play";
                    body = party.message();
                }
                case OPEN -> {
                }
            }
        } else if (!failure.isEmpty()) {
            title = "That didn't play";
            body = failure;
        } else if (looking != null) {
            title = "Finding the video…";
        } else if (own == null && current == null) {
            title = "Paste a link to watch";
            body = "YouTube, or a video file on the web.";
        }

        // Nothing up at all: no screen to draw, only the invitation
        setState("empty", party == null ? own == null && current == null && looking == null && failure.isEmpty()
                : status == CgPartyView.Status.IDLE);

        // A message has the screen to itself
        setState("message", !title.isEmpty());

        String shows = title + "\n" + body + "\n" + status;
        if (shows.equals(cardShows)) return;
        cardShows = shows;
        card.setDisplayed(!title.isEmpty());
        cardTitle.setText(title);
        cardBody.setText(body);
        cardBody.setDisplayed(!body.isEmpty());
        cardButtons.removeAll();
        cardButtons.setDisplayed(status == CgPartyView.Status.ASKING || status == CgPartyView.Status.REFUSED);
        if (status == CgPartyView.Status.ASKING) {
            cardButtons.append(button("Not now", "", () -> answer(false, CgMediaTrust.Scope.ONCE)),
                    button("Just this once", "", () -> answer(true, CgMediaTrust.Scope.ONCE)),
                    button("Allow here", "watch-go", () -> answer(true, CgMediaTrust.Scope.SERVER)));
        } else if (status == CgPartyView.Status.REFUSED) {
            cardButtons.append(button("Load it", "watch-go", () -> answer(true, CgMediaTrust.Scope.SERVER)));
        }
    }

    private void answer(boolean allow, CgMediaTrust.Scope scope) {
        CgPartyView to = party;
        if (to != null) tell(() -> to.answer(allow, scope));
    }

    // ── Under it and beside it ───────────────────────────────────────────────

    private void drawNow() {
        CgMediaPlayer playing = party != null ? party.media() : own;
        // An empty bar has no time and nothing to press, and the card has its own button
        video.controls(playing != null && !(party != null && party.waiting()));
        CgMediaRef ref = party == null ? current : party.ref().isNone() ? null : party.ref();
        now.setDisplayed(ref != null);
        if (ref == null) return;
        /* Before there is a player, what the card has read of the link */
        String name = playing == null ? waiting.preview().title() : video.title();
        say(title, name.isEmpty() ? name(ref) : name);
        String author = playing == null ? waiting.preview().author() : playing.author();
        /* The site's own mark, asked for only once its video has been */
        boolean marked = playing != null && ref.kind() == CgMediaRef.Kind.YOUTUBE;
        say(by, author.isEmpty() ? site(ref) : marked ? author : author + " · " + site(ref));
        siteIcon.setDisplayed(marked);
        /* The channel's face; the site's where there is none */
        String face = marked ? playing.authorPicture() : waiting.preview().authorPicture();
        marked |= !face.isEmpty();
        siteIcon.setDisplayed(marked);
        by.setState("linked", WebLink.of(waiting.preview().authorPage()) != null);
        siteIcon.setState("face", !face.isEmpty());
        if (marked) siteIcon.src().set(face.isEmpty() ? "https://www.youtube.com/favicon.ico" : face);
        say(where, party == null ? "Watching alone"
                : "Watching together · Screen " + (CgWatchParties.views().indexOf(party) + 1));
        skip.setText((party != null ? party.queued() : mine).isEmpty() ? "Stop" : "Skip");
    }

    private static void say(UIText text, String words) {
        if (!words.equals(text.getText())) text.setText(words);
    }

    private void drawSide() {
        List<CgPartyView> all = CgWatchParties.views();
        List<CgMediaRef> next = party != null ? party.queued() : mine;
        /* A site is only asked for a thumbnail once the viewer has said yes to it */
        boolean thumbs = party == null || party.status() == CgPartyView.Status.OPEN;
        StringBuilder shows = new StringBuilder().append(System.identityHashCode(party)).append(thumbs).append(next);
        for (CgPartyView view : all) shows.append('|').append(System.identityHashCode(view)).append(called(view));
        if (shows.toString().equals(sideShows)) return;
        sideShows = shows.toString();

        // The side is there only while it has something to say
        boolean several = all.size() > 1;
        side.setDisplayed(several || !next.isEmpty());
        upNext.setDisplayed(several || !next.isEmpty());
        upNext.setText(next.isEmpty() ? "Screens" : "Up next · " + next.size());
        screensHead.setDisplayed(several);
        screens.setDisplayed(several);
        screens.removeAll();
        for (int i = 0; i < all.size(); i++) {
            CgPartyView view = all.get(i);
            Button row = button("Screen " + (i + 1) + " · " + called(view), "watch-row", () -> {
                party = view;
                remote = controls(view);
            });
            row.setState("shown", view == party);
            screens.append(row);
        }

        queueHead.setDisplayed(!next.isEmpty());
        queued.setText(String.valueOf(next.size()));
        queue.removeAll();
        for (CgMediaRef ref : next) queue.append(item(ref, thumbs));
    }

    /* What a screen has on */
    private static String called(CgPartyView view) {
        if (view.ref().isNone()) return "nothing on";
        String title = view.media() == null ? "" : view.media().title();
        return title.isEmpty() ? name(view.ref()) : title;
    }

    /* A link card's look: the thumbnail, and the same picture far out of focus behind the whole entry */
    private static UIElement item(CgMediaRef ref, boolean thumbs) {
        UIElement row = part("watch-item");
        String art = thumbs && ref.kind() == CgMediaRef.Kind.YOUTUBE
                ? "https://i.ytimg.com/vi/" + ref.value() + "/mqdefault.jpg" : "";
        if (!art.isEmpty()) {
            UIElement backdrop = part("watch-item-backdrop");
            backdrop.setHitTest(false);
            UIImage glow = new UIImage(art);
            glow.addClass("watch-item-glow");
            backdrop.append(glow);
            row.append(backdrop);
        }
        UIElement picture = art.isEmpty() ? new UIElement() : new UIImage(art);
        picture.addClass("watch-thumb");
        UIText name = new UIText(name(ref));
        name.addClass("watch-item-name");
        UIText from = new UIText(site(ref));
        from.addClass("watch-item-from");
        row.append(picture, name, from);
        return row;
    }

    private static String site(CgMediaRef ref) {
        if (ref.kind() == CgMediaRef.Kind.YOUTUBE) return "YouTube";
        if (ref.kind() != CgMediaRef.Kind.WEB) return "This game";
        try {
            return CgWebUrl.parse(ref.value()).host();
        } catch (CgWebException bad) {
            return "The web";
        }
    }

    /* What a link is called before anything has been asked of it: a file's name, or a video's id */
    private static String name(CgMediaRef ref) {
        String value = ref.value();
        int cut = Math.max(value.lastIndexOf('/'), value.lastIndexOf('\\'));
        String name = value.substring(cut + 1);
        int query = name.indexOf('?');
        return query > 0 ? name.substring(0, query) : name.isEmpty() ? value : name;
    }

    // ── Parts ────────────────────────────────────────────────────────────────

    private static UIElement part(String name) {
        UIElement part = new UIElement();
        part.addClass(name);
        return part;
    }

    private static UIElement heading(String words, @Nullable UIText count) {
        UIElement heading = part("watch-heading");
        heading.append(new UIText(words));
        if (count != null) heading.append(count);
        return heading;
    }

    private static void quiet(Button button, Runnable press) {
        button.addClass("watch-button");
        button.addClass("watch-quiet");
        button.onPressed.connect(press::run);
    }

    private static Button button(String words, String style, Runnable press) {
        Button button = new Button(words);
        button.addClass("watch-button");
        if (!style.isEmpty()) button.addClass(style);
        button.onPressed.connect(press::run);
        return button;
    }
}
