package com.crystalgui.app.watch;

import com.crystalgraphics.media.CgMedia;
import com.crystalgraphics.media.CgMediaPlayer;
import com.crystalgraphics.media.CgMediaRef;
import com.crystalgraphics.media.CgMediaResolvers;
import com.crystalgraphics.media.CgMediaTrust;
import com.crystalgraphics.media.party.CgPartyView;
import com.crystalgraphics.media.party.CgWatchParties;
import com.crystalgraphics.settings.CgGraphicsSettings;
import com.crystalgraphics.storage.web.CgWebException;
import com.crystalgraphics.storage.web.CgWebUrl;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.composite.SearchField;
import com.crystalgui.widget.display.UIImage;
import com.crystalgui.widget.media.UIMedia;
import com.crystalgui.widget.media.UIVideo;
import com.crystalgui.widget.text.UIText;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import javax.annotation.Nullable;

/*
 * The app's window: the video with its bar, the link field over it, and what plays next beside it.
 *
 * With a watch party near, the video is the party's own player, so nothing is fetched twice, and play, pause, seek and
 * speed ask the server. With none, the app owns a player and a queue of its own.
 */
final class WatchView extends UIElement {

    private final UIVideo video = new UIVideo();
    /* The same player again, blurred behind the card */
    private final UIVideo glow = new UIVideo();
    private final UIText title = new UIText("");
    private final UIText where = new UIText("");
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
    private final Button skip = new Button("Skip to next");
    private final UIElement screensHead = heading("Screens", null);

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
    private final List<CgMediaRef> mine = new ArrayList<>();
    private String failure = "";

    /* What the card and the side were last drawn from: they are rebuilt only when it changes */
    private String cardShows = "-", sideShows = "-";

    WatchView() {
        addClass("watch-together");

        UIElement search = part("watch-search");
        link.addClass("watch-link");
        link.addClass("search-pill");   // the launcher's
        link.setPlaceholder("Paste a YouTube or video link");
        link.field().setPlaceholderShownUnfocused(true);
        link.field().onSubmit.connect(text -> submit(false));
        link.onQueryChanged.connect(() -> complain(""));
        search.append(link, button("Play", "watch-go", () -> submit(false)), button("Add to queue", "", () -> submit(true)));
        problem.addClass("watch-problem");
        problem.setDisplayed(false);

        UIElement stage = part("watch-stage");
        glow.addClass("watch-glow");
        glow.controls(false);
        UIElement screen = part("watch-screen");
        video.addClass("watch-video");
        screen.append(video);
        card.addClass("watch-card");
        cardTitle.addClass("watch-card-title");
        cardBody.addClass("watch-card-body");
        cardButtons.addClass("watch-card-buttons");
        card.append(part("watch-card-icon"), cardTitle, cardBody, cardButtons);
        UIElement middle = part("watch-middle");
        middle.append(card);
        stage.append(screen, middle);

        UIElement now = part("watch-now");
        title.addClass("watch-title");
        UIElement chip = part("watch-chip");
        chip.append(part("watch-dot"), where);
        now.append(title, chip,
                button("Up next", "watch-side-toggle", () -> setState("narrow-side", !hasState("narrow-side"))));

        // A link card's look, lit by what is playing
        UIElement backdrop = part("watch-backdrop");
        backdrop.setHitTest(false);
        glow.setHitTest(false);
        backdrop.append(glow);
        UIElement player = part("watch-player");
        player.append(backdrop, stage, now);

        UIElement main = part("watch-main");
        main.append(search, problem, player);

        side.addClass("watch-side");
        screens.addClass("watch-list");
        queue.addClass("watch-list");
        queued.addClass("watch-count");
        skip.addClass("watch-skip");
        skip.onPressed.connect(this::skip);
        side.append(screensHead, screens, heading("Up next", queued), queue, skip);

        // The row is not this element: a window lays its content's root out as a column
        UIElement body = part("watch-body");
        body.append(main, side);
        append(body);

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
        if (party != null) {
            video.follow(party.media(), remote);
            glow.follow(party.media(), remote);
        } else {
            alone();
            video.follow(own, null);
            glow.follow(own, null);
        }
        setState("alone", party == null);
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
                view.play();
            }

            @Override
            public void pause() {
                view.pause();
            }

            @Override
            public void seek(double seconds) {
                view.seek(seconds);
            }

            @Override
            public void speed(float times) {
                view.speed(times);
            }
        };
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
            if (later) party.queue(text);
            else party.play(text);
        } else if (ref.kind() == CgMediaRef.Kind.HOSTED || ref.kind() == CgMediaRef.Kind.RELAYED) {
            complain("That plays only at a watch party's screen");
            return;
        } else if (later && (own != null || looking != null)) {
            mine.add(ref);
        } else {
            open(ref);
        }
        link.setText("");
    }

    private void complain(String why) {
        problem.setDisplayed(why != null && !why.isEmpty());
        problem.setText(why == null ? "" : why);
    }

    private void skip() {
        if (party != null) party.skip();
        else if (!mine.isEmpty()) open(mine.remove(0));
        else drop();
    }

    // ── Alone ────────────────────────────────────────────────────────────────

    private void open(CgMediaRef ref) {
        drop();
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
                case LOOKING -> title = "Finding the video…";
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
        } else if (own == null) {
            title = "Paste a link to watch";
            body = "YouTube, or a video file on the web.";
        }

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
        if (party != null) party.answer(allow, scope);
    }

    // ── Under it and beside it ───────────────────────────────────────────────

    private void drawNow() {
        CgMediaPlayer playing = party != null ? party.media() : own;
        video.controls(playing != null);   // an empty bar has no time and nothing to press
        String name = playing == null ? "" : video.title();
        if (name.isEmpty() && party != null && !party.ref().isNone()) name = name(party.ref());
        if (!name.equals(title.getText())) title.setText(name);
        String at = party == null ? "Watching alone" : "Screen " + (CgWatchParties.views().indexOf(party) + 1) + " · together";
        if (!at.equals(where.getText())) where.setText(at);
    }

    private void drawSide() {
        List<CgPartyView> all = CgWatchParties.views();
        List<CgMediaRef> next = party != null ? party.queued() : mine;
        /* A site is only asked for a thumbnail once the viewer has said yes to it */
        boolean thumbs = party == null || party.status() == CgPartyView.Status.OPEN;
        StringBuilder shows = new StringBuilder().append(System.identityHashCode(party)).append(thumbs).append(next);
        for (CgPartyView view : all) shows.append('|').append(System.identityHashCode(view)).append(view.ref());
        if (shows.toString().equals(sideShows)) return;
        sideShows = shows.toString();

        screensHead.setDisplayed(!all.isEmpty());
        screens.setDisplayed(!all.isEmpty());
        screens.removeAll();
        for (int i = 0; i < all.size(); i++) {
            CgPartyView view = all.get(i);
            String on = view.ref().isNone() ? "nothing on" : name(view.ref());
            Button row = button("Screen " + (i + 1) + " · " + on, "watch-row", () -> {
                party = view;
                remote = controls(view);
            });
            row.setState("shown", view == party);
            screens.append(row);
        }

        queued.setText(next.isEmpty() ? "" : String.valueOf(next.size()));
        queue.removeAll();
        for (CgMediaRef ref : next) queue.append(item(ref, thumbs));
        if (next.isEmpty()) {
            UIText none = new UIText("Nothing queued. Add a link to line it up.");
            none.addClass("watch-note");
            queue.append(none);
        }
        skip.setDisplayed(party != null ? !party.ref().isNone() : !mine.isEmpty());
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
        UIText from = new UIText(ref.kind() == CgMediaRef.Kind.YOUTUBE ? "YouTube"
                : ref.kind() == CgMediaRef.Kind.WEB ? site(ref.value()) : "This game");
        from.addClass("watch-item-from");
        row.append(picture, name, from);
        return row;
    }

    private static String site(String url) {
        try {
            return CgWebUrl.parse(url).host();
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

    private static Button button(String words, String style, Runnable press) {
        Button button = new Button(words);
        button.addClass("watch-button");
        if (!style.isEmpty()) button.addClass(style);
        button.onPressed.connect(press::run);
        return button;
    }
}
