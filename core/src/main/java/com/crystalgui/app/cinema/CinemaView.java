package com.crystalgui.app.cinema;

import com.crystalgraphics.job.CgHostThread;
import com.crystalgraphics.job.CgJob;
import com.crystalgraphics.job.CgJobLane;
import com.crystalgraphics.media.CgMedia;
import com.crystalgraphics.media.CgWorldScreen;
import com.crystalgraphics.media.party.CgScreenRequests;
import com.crystalgraphics.net.CgNetwork;
import com.crystalgraphics.media.CgMediaPlayer;
import com.crystalgraphics.media.CgMediaRef;
import com.crystalgraphics.media.CgMediaResolvers;
import com.crystalgraphics.media.CgMediaTrust;
import com.crystalgraphics.media.party.CgPartyView;
import com.crystalgraphics.media.party.CgWatchParties;
import com.crystalgraphics.media.youtube.CgYouTube;
import com.crystalgraphics.platform.input.CgModifiers;
import com.crystalgraphics.settings.CgGraphicsSettings;
import com.crystalgraphics.storage.config.CgConfigStorage;
import com.crystalgraphics.storage.web.CgWeb;
import com.crystalgraphics.storage.web.CgWebException;
import com.crystalgraphics.storage.web.CgWebResource;
import com.crystalgraphics.storage.web.CgWebTrust;
import com.crystalgraphics.storage.web.CgWebUrl;
import com.crystalgui.widget.media.TheaterHost;
import com.crystalgui.core.data.DataProvider;
import com.crystalgui.core.data.DataKey;
import com.crystalgui.core.command.Commands;
import com.crystalgui.widget.overlay.ContextMenu;
import com.crystalgui.widget.collection.list.DragReorder;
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
import com.google.gson.JsonParser;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

import javax.annotation.Nullable;

/*
 * The app's window: the video with its bar, the link field over it, and beside it what plays next, over the link's
 * playlist or what was watched before.
 *
 * With a watch party near, the video is the party's own player, so nothing is fetched twice, and play, pause, seek and
 * speed ask the server. With none, the app owns a player and a queue of its own.
 */
final class CinemaView extends UIElement implements DataProvider, TheaterHost {

    private static final String LINK_FILE = "link.txt";
    /* A video watched to a line: its link, a tab, its title. Newest first */
    private static final String RECENT_FILE = "recent.txt";
    private static final int MOST_RECENT = 12;
    /* How long an unanswered change to the queue is shown as done */
    private static final long SERVER_ANSWERS = 2_000_000_000L;
    /* After the id in the kept playlist: its order is the viewer's */
    private static final String ARRANGED = "\tarranged";
    /* Before the id of each video taken out of the kept playlist */
    private static final String REMOVED = "-";
    /* The last playlist read, its id on the first line: shown at once when the app opens again */
    private static final String MIX_FILE = "mix.txt";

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
    private final Button upNext = new Button("Up next");
    private final Button toWorld = new Button("Put in world");
    private final Button share = new Button("Share");
    private final Button play = new Button("Enter  play");
    private final Button later = new Button("Shift+Enter  queue");
    private final UIElement screensHead = heading("Screens", null);
    private final UIElement queueHead = heading("Up next", queued);
    private final UIText queueEmpty = new UIText("Drag a video here, or Shift+Enter on a link");
    private final UIText moreTitle = new UIText("");
    private final UIText moreAbout = new UIText("");
    private final UIElement moreHead = part("cinema-panel-head");
    private final UIElement more = new UIElement();

    /* The party shown, and the controls that ask it */
    @Nullable
    private CgPartyView party;
    @Nullable
    private UIMedia.Remote remote;

    /* Alone: the player is this app's */
    /* What plays with no watch party near: the window's no more than a placed screen's */
    private final CinemaPlayback playback = CinemaPlayback.SHARED;
    private String sent = "";
    /* The kept link, still to be entered: on the first frame, which knows whether a party is near */
    private boolean restoring;
    /* The links this viewer entered: nobody has to ask them whether to load one */
    private final Set<CgMediaRef> chosen = new HashSet<>();
    private final CgConfigStorage storage;

    private record Video(String link, CgMediaRef ref, String title, String channel, String length) {
    }

    /* The playlist of the viewer's own link, and what was watched before it */
    private final List<Video> mix = new ArrayList<>();
    private final List<Video> recent = new ArrayList<>();
    private String mixList = "", mixFor = "";
    private boolean mixArranged;
    /* What the viewer took out of the playlist, so reading it again does not bring it back */
    private final Set<CgMediaRef> mixRemoved = new LinkedHashSet<>();
    private final Set<String> asked = new HashSet<>();
    private final Map<CgMediaRef, String> titles = new HashMap<>();
    /* One row a video, kept: a row made again would slide in again */
    private final Map<Video, UIElement> rows = new HashMap<>();
    private String moreShows = "";

    /* A queued entry's row and the name in it, by link and which of its repeats: kept, so a move slides it */
    private record Queued(UIElement row, UIText name) {
    }

    private final Map<String, Queued> queuedRows = new HashMap<>();
    private final DragReorder reorder;
    @Nullable
    private UIElement pressed;
    /* The row a drag brought into the queue, which becomes the entry's own */
    @Nullable
    private Queued landed;
    @Nullable
    private CgMediaRef landedRef;
    private boolean dragged;
    /* The queue as it will be once the server has done what was just asked, and as it was when asked */
    @Nullable
    private List<CgMediaRef> predicted;
    private List<CgMediaRef> asWas = List.of();
    private long askedAt;
    @Nullable
    private CgMediaRef watched;
    /* Bumped by what the side shows that no list of it says */
    private int sideVersion;

    /* What the card and the side were last drawn from: they are rebuilt only when it changes */
    private String cardShows = "-", sideShows = "-";

    @Override
    @Nullable
    public Object getData(DataKey<?> key) {
        return key == TheaterHost.KEY ? this : null;
    }

    @Override
    public boolean isTheater() {
        return hasState("theater");
    }

    @Override
    public void theater(boolean on) {
        setState("theater", on);
    }

    CinemaView(CgConfigStorage storage) {
        this.storage = storage;
        addClass("crystal-cinema");
        // The web's certificates are read on first use, which is otherwise the first link's wait
        CgJob.executor(CgJobLane.BACKGROUND).execute(CgWebTrust::socketFactory);

        UIElement search = part("cinema-search");
        link.addClass("cinema-link");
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
        problem.addClass("cinema-problem");
        problem.setDisplayed(false);

        UIElement stage = part("cinema-stage");
        glow.addClass("cinema-glow");
        glow.controls(false);
        UIElement screen = part("cinema-screen");
        video.addClass("cinema-video");
        waiting.addClass("cinema-waiting");
        waiting.setDisplayed(false);
        waiting.onPlay(this::begin);
        screen.append(video, waiting);
        card.addClass("cinema-card");
        cardTitle.addClass("cinema-card-title");
        cardBody.addClass("cinema-card-body");
        cardButtons.addClass("cinema-card-buttons");
        card.append(part("cinema-card-icon"), cardTitle, cardBody, cardButtons);
        UIElement middle = part("cinema-middle");
        middle.append(card);
        stage.append(screen, middle);

        now.addClass("cinema-now");
        title.addClass("cinema-title");
        siteIcon.addClass("cinema-site-icon");
        by.addClass("cinema-by");
        by.onMouseDown.connect(event -> {
            URI channel = WebLink.of(waiting.preview().authorPage());
            if (event.getButtonId() == 0 && channel != null) WebLink.open(channel);
        });
        // Only in a window too narrow to keep the side beside the video
        quiet(upNext, () -> setState("side-open", !hasState("side-open")));
        upNext.addClass("cinema-side-toggle");
        quiet(toWorld, this::putInWorld);
        quiet(share, () -> tell(() -> CinemaScreens.share(playback)));
        UIElement byline = part("cinema-byline");
        UIElement who = part("cinema-who");
        who.append(by);
        byline.append(siteIcon, who, toWorld, share, upNext);
        now.append(title, byline);

        UIElement main = part("cinema-main");
        main.append(search, problem, stage, now);

        side.addClass("cinema-side");
        screens.addClass("cinema-list");
        queue.addClass("cinema-list");
        more.addClass("cinema-list");
        queued.addClass("cinema-count");
        queueEmpty.addClass("cinema-empty");
        moreTitle.addClass("cinema-panel-title");
        moreAbout.addClass("cinema-panel-about");
        moreHead.append(moreTitle, moreAbout);
        side.append(screensHead, screens, queueHead, queue, queueEmpty, moreHead, more);
        reorder = new DragReorder(side);
        CinemaCommands.register();
        // On the view, never a row: a menu is a child of what it is attached to, and a press on it would press the row
        ContextMenu.attach(this, Commands.process(),
                on -> videoRow(on) == null ? null : ContextMenu.of(CinemaCommands.QUEUE_ITEM));
        readKept();

        // The row is not this element: a window lays its content's root out as a column
        UIElement body = part("cinema-body");
        body.append(main, side);
        // The whole window lit by what is playing, as a link card is by its picture
        UIElement backdrop = part("cinema-backdrop");
        backdrop.setHitTest(false);
        glow.setHitTest(false);
        lit.addClass("cinema-glow");
        lit.setHitTest(false);
        lit.setDisplayed(false);
        backdrop.append(glow, lit);
        append(backdrop, body);

        onConnected(() -> {
            UIDocument document = document();
            if (document != null) document.scheduler().every(this, seconds -> frame());
        });
        whileConnected(() -> () -> {
            video.follow(null, null);
            glow.follow(null, null);
        });
    }

    // ── A frame ──────────────────────────────────────────────────────────────

    private void frame() {
        CgPartyView near = choose();
        if (near != party) {
            party = near;
            remote = near == null ? null : controls(near);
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
            video.follow(playback.player(), null);
            glow.follow(playback.player(), null);
        }
        drawWaiting();
        drawNow();
        drawCard();
        readMix();
        remember();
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
        if (text.isEmpty() || !enter(text, later)) return;
        sent = text;
        if (storage.isWritable()) storage.write(LINK_FILE, text);
        hints();
    }

    /* Puts a link up, or behind what is; false where it was not taken */
    private boolean enter(String text, boolean later) {
        CgMediaRef ref;
        try {
            ref = CgMediaRef.parse(text);
        } catch (IllegalArgumentException bad) {
            complain(bad.getMessage());
            return false;
        }
        if (ref.kind() == CgMediaRef.Kind.ASSET && text.indexOf(':') < 0) {
            complain("Paste the whole link, starting with https://");
            return false;
        }
        if (party != null) {
            CgPartyView to = party;
            chosen.add(ref);
            tell(later ? () -> to.queue(text) : () -> to.cue(text));
        } else if (ref.kind() == CgMediaRef.Kind.HOSTED || ref.kind() == CgMediaRef.Kind.RELAYED) {
            complain("That plays only at a watch party's screen");
            return false;
        } else if (later && playback.current() != null) {
            playback.queue().add(ref);
        } else if (address(ref).isEmpty()) {
            open(ref);   // nothing to make a card of
        } else {
            drop();
            playback.cue(ref);
        }
        return true;
    }

    // ── The queue ────────────────────────────────────────────────────────────

    private List<CgMediaRef> queueNow() {
        List<CgMediaRef> real = party != null ? party.queued() : playback.queue();
        if (predicted != null && (party == null || !real.equals(asWas) || System.nanoTime() - askedAt > SERVER_ANSWERS)) {
            predicted = null;
        }
        return predicted != null ? predicted : real;
    }

    private void predict(List<CgMediaRef> next) {
        asWas = List.copyOf(party.queued());
        predicted = next;
        askedAt = System.nanoTime();
    }

    private void move(int from, int to) {
        if (party == null) {
            playback.queue().add(to, playback.queue().remove(from));
        } else {
            List<CgMediaRef> next = new ArrayList<>(party.queued());
            if (from >= next.size()) return;
            next.add(Math.min(to, next.size() - 1), next.remove(from));
            tell(() -> party.move(from, to));
            predict(next);
        }
    }

    /* A press on a queued entry: it plays, and those ahead of it are passed over */
    private void jump(int index) {
        if (index < 0 || index >= queueNow().size()) return;
        if (party == null) {
            CgMediaRef ref = playback.queue().get(index);
            playback.queue().subList(0, index + 1).clear();
            open(ref);
            return;
        }
        CgPartyView to = party;
        List<CgMediaRef> next = new ArrayList<>(to.queued());
        chosen.add(next.get(index));
        tell(() -> to.jump(index));
        predict(new ArrayList<>(next.subList(index + 1, next.size())));
    }

    /* The queued or listed video's row that {@code in} is, or is part of */
    @Nullable
    private UIElement videoRow(@Nullable UIElement in) {
        for (UIElement at = in; at != null; at = at.parentElement()) {
            if (at.parentElement() == queue || at.parentElement() == more) return at;
        }
        return null;
    }

    /* Takes that video out of its list */
    void unqueue(UIElement in) {
        UIElement row = videoRow(in);
        if (row == null || row.parentElement() == queue && predicted != null) return;
        reorder.dismiss(row, () -> takeOut(row));
    }

    private void takeOut(UIElement row) {
        if (row.parentElement() == more) {
            unlist(more.children().indexOf(row));
            return;
        }
        int index = queue.children().indexOf(row);
        if (index < 0) return;
        queuedRows.values().removeIf(each -> each.row() == row);
        row.removeSelf();
        if (party == null) {
            playback.queue().remove(index);
            return;
        }
        CgPartyView to = party;
        List<CgMediaRef> next = new ArrayList<>(to.queued());
        if (index >= next.size()) return;
        next.remove(index);
        tell(() -> to.remove(index));
        predict(next);
    }

    /* A press on a video in the side: it plays, and the queue stays */
    private void playNow(Video video) {
        titles.put(video.ref(), video.title());
        if (party != null) {
            chosen.add(video.ref());
            tell(() -> party.play(video.link()));
        } else if (address(video.ref()).isEmpty()) {
            enter(video.link(), false);
        } else {
            open(video.ref());
        }
        sideVersion++;
    }

    /* A video from the side dropped into the queue */
    private void add(Video video, int at) {
        CgMediaRef ref = video.ref();
        titles.put(ref, video.title());
        landedRef = ref;
        if (party != null) {
            CgPartyView to = party;
            List<CgMediaRef> next = new ArrayList<>(to.queued());
            next.add(Math.min(at, next.size()), ref);
            tell(() -> to.queue(at, ref));
            // With nothing on it goes up instead, which the server says
            if (!to.ref().isNone()) predict(next);
        } else if (playback.current() != null) {
            playback.queue().add(Math.min(at, playback.queue().size()), ref);
        } else {
            drop();
            playback.cue(ref);
        }
    }

    /* The playlist, or what was watched, put in the viewer's own order */
    private void arrange(int from, int to) {
        List<Video> shown = mix.isEmpty() ? recent : mix;
        if (from >= shown.size()) return;
        shown.add(Math.min(to, shown.size() - 1), shown.remove(from));
        moreShows = order(shown);
        if (!storage.isWritable()) return;
        if (shown == recent) {
            storage.write(RECENT_FILE, lines(recent));
        } else {
            mixArranged = true;
            writeMix();
        }
    }

    private void writeMix() {
        if (!storage.isWritable()) return;
        StringBuilder kept = new StringBuilder(mixList).append(mixArranged ? ARRANGED : "").append('\n').append(lines(mix));
        for (CgMediaRef gone : mixRemoved) kept.append(REMOVED).append(gone.value()).append('\n');
        storage.write(MIX_FILE, kept.toString());
    }

    /* The playlist's, or what was watched: gone from this viewer's list, and the rows below slide up */
    private void unlist(int index) {
        List<Video> shown = mix.isEmpty() ? recent : mix;
        if (index >= shown.size()) return;
        Video gone = shown.remove(index);
        moreShows = order(shown);
        UIElement row = rows.remove(gone);
        if (row != null) row.removeSelf();
        if (shown == recent) {
            if (storage.isWritable()) storage.write(RECENT_FILE, lines(recent));
        } else {
            mixRemoved.add(gone.ref());
            writeMix();
        }
        sideVersion++;
    }

    private static String order(List<Video> videos) {
        StringBuilder order = new StringBuilder();
        for (Video each : videos) order.append(each.link()).append(' ');
        return order.toString();
    }

    private boolean overQueue(float x, float y) {
        return side.containsSurfacePoint(x, y) && moreHead.toLocal(x, y).y < 0;
    }

    private Queued queuedRow(CgMediaRef ref, boolean thumbs) {
        // What a playlist said of it, where it came from one
        Video known = Stream.concat(mix.stream(), recent.stream()).filter(v -> v.ref().equals(ref)).findFirst().orElse(null);
        UIElement row = row(ref, titles.getOrDefault(ref, ""), known == null ? site(ref) : known.channel(),
                known == null ? "" : known.length(), thumbs);
        row.addClass("cinema-pick");
        row.addClass("cinema-queued");
        row.onMouseDown.connect(event -> {
            if (event.getButtonId() != 0 || predicted != null) return;
            pressed = row;
            reorder.press(row, event.getPosition().x(), event.getPosition().y(), this::move);
        });
        row.onMouseUp.connect(event -> {
            boolean click = event.getButtonId() == 0 && !reorder.swallowClick() && pressed == row;
            pressed = null;
            if (click) jump(queue.children().indexOf(row));
        });
        return new Queued(row, (UIText) ((UIElement) row.children().get(2)).children().get(0));
    }

    private void drawQueue(List<CgMediaRef> next, boolean thumbs) {
        List<UIElement> rows = new ArrayList<>(next.size());
        Set<String> kept = new HashSet<>();
        Map<CgMediaRef, Integer> repeats = new HashMap<>();
        for (CgMediaRef ref : next) {
            if (thumbs) askTitle(ref);
            String key = ref.toString() + thumbs + repeats.merge(ref, 1, Integer::sum);
            Queued queued = queuedRows.get(key);
            if (queued == null) {
                if (landed != null && ref.equals(landedRef)) {
                    queued = landed;
                    landed = null;
                } else {
                    queued = queuedRow(ref, thumbs);
                }
                queuedRows.put(key, queued);
            }
            String title = titles.getOrDefault(ref, "");
            say(queued.name(), title.isEmpty() ? name(ref) : title);
            kept.add(key);
            rows.add(queued.row());
        }
        queuedRows.keySet().retainAll(kept);
        reorder.rearrange(() -> {
            for (UIElement row : List.copyOf(queue.children())) {
                if (!rows.contains(row)) row.removeSelf();
            }
            for (int i = 0; i < rows.size(); i++) {
                if (i >= queue.children().size() || queue.children().get(i) != rows.get(i)) queue.insertAt(i, rows.get(i));
            }
        });
    }

    // ── Beside it ────────────────────────────────────────────────────────────

    /* The viewer's own link only: reading its playlist reaches YouTube */
    private void readMix() {
        if (sent.equals(mixFor)) return;
        mixFor = sent;
        String list = CgYouTube.playlist(sent);
        if (list == null) list = "";
        if (!list.equals(mixList)) {
            mixList = list;
            mix.clear();
            mixArranged = false;
            mixRemoved.clear();
            sideVersion++;
        }
        if (list.isEmpty() || !asked.add(list)) return;
        String of = list;
        /* One kept from last time is already up, and a newer one takes its place without a show */
        boolean shown = !mix.isEmpty();
        CgYouTube.listing(sent).then(videos -> {
            if (!of.equals(mixList)) return;
            List<Video> read = new ArrayList<>();
            for (CgYouTube.Listed each : videos) {
                String at = "https://www.youtube.com/watch?v=" + each.id() + "&list=" + of;
                read.add(new Video(at, CgMediaRef.parse(at), each.title(), each.channel(), each.length()));
                titles.put(CgMediaRef.parse(at), each.title());
            }
            read.removeIf(each -> mixRemoved.contains(each.ref()));
            if (mixArranged) {
                // The viewer's order holds: what is still listed keeps its place, what is new goes after
                Map<CgMediaRef, Integer> placed = new HashMap<>();
                for (Video each : mix) placed.putIfAbsent(each.ref(), placed.size());
                read.sort(Comparator.comparingInt(each -> placed.getOrDefault(each.ref(), placed.size())));
            }
            if (read.equals(mix)) return;
            mix.clear();
            mix.addAll(read);
            more.setState("arriving", !shown);
            sideVersion++;
            writeMix();
        }).onError(error -> asked.remove(of));
    }

    /* What has played here, once it has a name to keep it under */
    private void remember() {
        CgMediaPlayer playing = party != null ? party.media() : playback.player();
        CgMediaRef ref = party == null ? playback.current() : party.ref();
        if (playing == null || ref == null || playing.paused() || ref.equals(watched)) return;
        String at = address(ref), name = video.title();
        double seconds = playing.duration();
        if (at.isEmpty() || name.isEmpty() || !(seconds > 0)) return;
        watched = ref;
        titles.put(ref, name);
        recent.removeIf(each -> each.ref().equals(ref));
        String author = playing.author();
        recent.add(0, new Video(at, ref, name, author.isEmpty() ? site(ref) : author, clock(seconds)));
        while (recent.size() > MOST_RECENT) recent.remove(recent.size() - 1);
        sideVersion++;
        if (storage.isWritable()) storage.write(RECENT_FILE, lines(recent));
    }

    private static String clock(double seconds) {
        if (Double.isInfinite(seconds)) return "LIVE";
        int all = (int) Math.round(seconds), hours = all / 3600, minutes = all / 60 % 60;
        String tail = (all % 60 < 10 ? ":0" : ":") + all % 60;
        return hours > 0 ? hours + (minutes < 10 ? ":0" : ":") + minutes + tail : minutes + tail;
    }

    /* A video to a line, its parts between tabs */
    private static String lines(List<Video> videos) {
        StringBuilder out = new StringBuilder();
        for (Video each : videos) {
            out.append(each.link()).append('\t').append(plain(each.title())).append('\t').append(plain(each.channel()))
                    .append('\t').append(each.length()).append('\n');
        }
        return out.toString();
    }

    private static String plain(String words) {
        return words.replace('\t', ' ').replace('\n', ' ');
    }

    private void readKept() {
        String last = storage.read(RECENT_FILE);
        if (last != null) read(last.split("\n"), 0, recent);
        String kept = storage.read(MIX_FILE);
        if (kept == null) return;
        String[] lines = kept.split("\n");
        mixArranged = lines[0].endsWith(ARRANGED);
        mixList = mixArranged ? lines[0].substring(0, lines[0].length() - ARRANGED.length()) : lines[0];
        read(lines, 1, mix);
        for (String line : lines) {
            if (line.startsWith(REMOVED)) mixRemoved.add(CgMediaRef.youtube(line.substring(REMOVED.length())));
        }
    }

    private void read(String[] lines, int from, List<Video> into) {
        for (int i = from; i < lines.length; i++) {
            String[] parts = lines[i].split("\t", -1);
            if (parts.length < 4) continue;
            try {
                CgMediaRef ref = CgMediaRef.parse(parts[0]);
                into.add(new Video(parts[0], ref, parts[1], parts[2], parts[3]));
                titles.put(ref, parts[1]);
            } catch (IllegalArgumentException unreadable) {
                // A line that is no longer a link is dropped
            }
        }
    }

    /* A queued link this viewer never pasted: YouTube names it from its address alone */
    private void askTitle(CgMediaRef ref) {
        if (ref.kind() != CgMediaRef.Kind.YOUTUBE || titles.putIfAbsent(ref, "") != null) return;
        String page = URLEncoder.encode(address(ref), StandardCharsets.UTF_8);
        CgWebResource answer = CgWeb.fetch("https://www.youtube.com/oembed?format=json&url=" + page)
                .kind(CgWeb.Kind.DATA).start();
        answer.whenReady(bytes -> {
            answer.release();
            try {
                titles.put(ref, new JsonParser().parse(new String(bytes, StandardCharsets.UTF_8))
                        .getAsJsonObject().get("title").getAsString());
                sideVersion++;
            } catch (RuntimeException unreadable) {
                // It stays under its id
            }
        }).onFailure(why -> answer.release());
    }

    private void hints() {
        String text = link.getText().trim();
        boolean typed = !text.isEmpty() && !text.equals(sent);
        play.setDisplayed(typed);
        later.setDisplayed(typed);
    }

    private void hint(Button button, Runnable press) {
        button.addClass("cinema-hint");
        button.onPressed.connect(press::run);
        button.setDisplayed(false);
        link.addOption(button);
    }

    private void complain(String why) {
        problem.setDisplayed(why != null && !why.isEmpty());
        problem.setText(why == null ? "" : why);
    }

    /* The card's play */
    private void begin() {
        if (party != null) tell(party::play);
        else if (playback.current() != null && playback.player() == null && !playback.looking()) open(playback.current());
    }

    /* The card reads whatever is up, shown or not: it names the channel and holds the link to its page */
    private void drawWaiting() {
        CgMediaRef ref = party == null ? playback.current() : party.ref();
        String link = ref == null ? "" : address(ref);
        /* Reading a link reaches its site: somebody else's only once the viewer has said yes to it */
        boolean asked = party == null || party.status() == CgPartyView.Status.OPEN
                || party.status() == CgPartyView.Status.LOOKING;
        waiting.href(asked ? link : "");
        boolean unstarted = party == null ? playback.player() == null && !playback.looking() && playback.failure().isEmpty()
                : party.waiting() && (party.status() == CgPartyView.Status.OPEN
                        // The card needs only the link: no waiting for the video to be looked up
                        || party.status() == CgPartyView.Status.LOOKING);
        boolean shown = !link.isEmpty() && unstarted;
        waiting.setDisplayed(shown);
        /* The link's picture lights the window until the film has one of its playback.player(), once it may be asked for */
        CgMediaPlayer film = party == null ? playback.player() : party.media();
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
        playback.open(ref);
    }

    private void alone() {
        playback.tick();
    }

    /* A screen of the viewer's own, in their world: the desktop gets out of the way until it is put down */
    private void putInWorld() {
        if (playback.current() == null) return;
        if (playback.player() == null && !playback.looking()) open(playback.current());
        tell(() -> CinemaScreens.hang(playback));
    }

    /* Lets go of the viewer's own video, for a watch party's or another link */
    private void drop() {
        if (playback.player() != null) {
            video.follow(null, null);
            glow.follow(null, null);
        }
        if (!playback.onAScreen()) playback.stop();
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
        } else if (!playback.failure().isEmpty()) {
            title = "That didn't play";
            body = playback.failure();
        } else if (playback.looking()) {
            title = "Finding the video…";
        } else if (playback.player() == null && playback.current() == null) {
            title = "Paste a link to watch";
            body = "YouTube, or a video file on the web.";
        }

        // Nothing up at all: no screen to draw, only the invitation
        setState("empty", party == null ? playback.player() == null && playback.current() == null && !playback.looking() && playback.failure().isEmpty()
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
                    button("Allow here", "cinema-go", () -> answer(true, CgMediaTrust.Scope.SERVER)));
        } else if (status == CgPartyView.Status.REFUSED) {
            cardButtons.append(button("Load it", "cinema-go", () -> answer(true, CgMediaTrust.Scope.SERVER)));
        }
    }

    private void answer(boolean allow, CgMediaTrust.Scope scope) {
        CgPartyView to = party;
        if (to != null) tell(() -> to.answer(allow, scope));
    }

    // ── Under it and beside it ───────────────────────────────────────────────

    private void drawNow() {
        CgMediaPlayer playing = party != null ? party.media() : playback.player();
        // An empty bar has no time and nothing to press, and the card has its own button
        video.controls(playing != null && !(party != null && party.waiting()));
        CgMediaRef ref = party == null ? playback.current() : party.ref().isNone() ? null : party.ref();
        now.setDisplayed(ref != null);
        if (ref == null) return;
        /* Before there is a player, what the card has read of the link */
        String name = playing == null ? waiting.preview().title() : video.title();
        say(title, name.isEmpty() ? name(ref) : name);
        String author = playing == null ? waiting.preview().author() : playing.author();
        /* The site's own mark, asked for only once its video has been */
        boolean marked = playing != null && ref.kind() == CgMediaRef.Kind.YOUTUBE;
        say(by, author.isEmpty() ? site(ref) : marked ? author : author + " · " + site(ref));
        /* The channel's face; the site's where there is none */
        String face = marked ? playing.authorPicture() : waiting.preview().authorPicture();
        marked |= !face.isEmpty();
        siteIcon.setDisplayed(marked);
        by.setState("linked", WebLink.of(waiting.preview().authorPage()) != null);
        siteIcon.setState("face", !face.isEmpty());
        if (marked) siteIcon.src().set(face.isEmpty() ? "https://www.youtube.com/favicon.ico" : face);
    }

    private static void say(UIText text, String words) {
        if (!words.equals(text.getText())) text.setText(words);
    }

    private void drawSide() {
        // The rows are the hand's while one is held
        if (reorder.isDragging()) {
            dragged = true;
            return;
        }
        if (dragged) {
            dragged = false;
            sideShows = "";
        }
        List<CgPartyView> all = CgWatchParties.views();
        List<CgMediaRef> next = queueNow();
        CgMediaRef up = party == null ? playback.current() : party.ref();
        /* A site is only asked for a thumbnail once the viewer has said yes to it */
        boolean thumbs = party == null || party.status() == CgPartyView.Status.OPEN;
        StringBuilder shows = new StringBuilder().append(System.identityHashCode(party)).append(thumbs).append(next)
                .append(up).append(sideVersion);
        for (CgPartyView view : all) shows.append('|').append(System.identityHashCode(view)).append(called(view));
        List<CgPartyView> shared = all.stream().filter(view -> view.object().isMine()).toList();
        List<CgWorldScreen> own = CgWorldScreen.all();
        for (CgWorldScreen screen : own) {
            shows.append('|').append(System.identityHashCode(screen)).append(screen.following()).append(screen.inHand());
        }
        if (shows.toString().equals(sideShows)) return;
        sideShows = shows.toString();

        boolean several = all.size() > 1;
        // A watch party's screen is already in the world
        toWorld.setDisplayed(party == null && playback.current() != null);
        // On a server, which may be the game's own: the screen is everybody's, and saved
        // Only where the server would take it: nothing is picked up to be refused where it is put down
        share.setDisplayed(party == null && playback.current() != null && CgNetwork.client() != null
                && CgScreenRequests.PLACE.granted());
        upNext.setText(next.isEmpty() ? "Up next" : "Up next · " + next.size());
        screensHead.setDisplayed(several || !own.isEmpty() || !shared.isEmpty());
        screens.setDisplayed(several || !own.isEmpty() || !shared.isEmpty());
        screens.removeAll();
        for (int i = 0; i < own.size(); i++) screens.append(ownScreen(own.get(i), i));
        for (CgPartyView view : shared) screens.append(sharedScreen(view));
        for (int i = 0; several && i < all.size(); i++) {
            CgPartyView view = all.get(i);
            Button row = button("Screen " + (i + 1) + " · " + called(view), "cinema-row", () -> {
                party = view;
                remote = controls(view);
            });
            row.setState("shown", view == party);
            screens.append(row);
        }

        queued.setText(next.isEmpty() ? "" : String.valueOf(next.size()));
        drawQueue(next, thumbs);
        queueEmpty.setDisplayed(next.isEmpty());
        drawMore(up);
    }

    /* One of the viewer's own: press to find it in the world, move it or take it down */
    private UIElement ownScreen(CgWorldScreen screen, int index) {
        UIElement row = part("cinema-own");
        row.append(button("Your screen " + (index + 1), "cinema-row", () -> tell(screen::highlight)),
                button(screen.following() ? "Stay here" : "Follow me", "cinema-quiet",
                        () -> tell(() -> screen.following(!screen.following()))),
                button(screen.inHand() ? "Put back" : "Hold", "cinema-quiet",
                        () -> tell(() -> screen.inHand(!screen.inHand()))),
                button("Move", "cinema-quiet", () -> tell(() -> CinemaScreens.move(screen))),
                button("Take down", "cinema-quiet", () -> tell(screen::remove)));
        return row;
    }

    /* One the viewer shared on the server */
    private UIElement sharedScreen(CgPartyView view) {
        UIElement row = part("cinema-own");
        row.append(button("Shared · " + called(view), "cinema-row", () -> {
                    party = view;
                    remote = controls(view);
                }));
        if (CgScreenRequests.PLACE.granted()) {
            row.append(button("Move", "cinema-quiet", () -> tell(() -> CinemaScreens.move(view))));
        }
        row.append(button("Take down", "cinema-quiet",
                        () -> tell(() -> CgScreenRequests.SCREENS.remove(view.object().id()))));
        return row;
    }

    /* The link's own playlist; for one with none, what was watched */
    private void drawMore(@Nullable CgMediaRef up) {
        List<Video> shown = mix.isEmpty() ? recent : mix;
        moreHead.setDisplayed(!shown.isEmpty());
        String title = "Recently watched", about = "";
        if (!mix.isEmpty()) {
            Video seed = mix.get(0);
            for (Video each : mix) {
                if (mixList.equals("RD" + each.ref().value())) seed = each;
            }
            boolean made = mixList.startsWith("RD");
            title = made ? "Mix - " + seed.title() : "Playlist";
            about = made ? "Mixes are playlists YouTube makes for you" : mix.size() + " videos";
        } else {
            more.setState("arriving", false);
        }
        say(moreTitle, title);
        say(moreAbout, about);
        moreAbout.setDisplayed(!about.isEmpty());

        String order = order(shown);
        if (!order.equals(moreShows)) {
            moreShows = order;
            rows.keySet().retainAll(shown);
            more.removeAll();
            for (Video each : shown) more.append(rows.computeIfAbsent(each, this::picked));
        }
        for (Video each : shown) {
            UIElement row = rows.get(each);
            if (row != null) row.setState("shown", each.ref().equals(up));
        }
    }

    /* A row that a press plays and a drag queues */
    private UIElement picked(Video video) {
        UIElement row = row(video.ref(), video.title(), video.channel(), video.length(), true);
        row.addClass("cinema-pick");
        row.onMouseDown.connect(event -> {
            if (event.getButtonId() != 0) return;
            pressed = row;
            // A row that came in one at a time must not do it again for having moved
            more.setState("arriving", false);
            reorder.press(row, event.getPosition().x(), event.getPosition().y(), this::arrange)
                    .orInto(queue, () -> {
                        queueEmpty.setDisplayed(false);
                        landed = queuedRow(video.ref(), true);
                        say(landed.name(), video.title());
                        return landed.row();
                    }, this::overQueue, at -> add(video, at));
        });
        row.onMouseUp.connect(event -> {
            boolean click = event.getButtonId() == 0 && !reorder.swallowClick() && pressed == row;
            pressed = null;
            if (click) playNow(video);
        });
        return row;
    }

    /* What a screen has on */
    private static String called(CgPartyView view) {
        if (view.ref().isNone()) return "nothing on";
        String title = view.media() == null ? "" : view.media().title();
        return title.isEmpty() ? name(view.ref()) : title;
    }

    /* A playlist's row: the thumbnail with its length, then the name over the channel */
    private static UIElement row(CgMediaRef ref, String title, String channel, String length, boolean thumbs) {
        UIElement row = part("cinema-item");
        UIText marker = new UIText("▶");
        marker.addClass("cinema-item-marker");
        UIElement thumb = part("cinema-thumb");
        if (thumbs && ref.kind() == CgMediaRef.Kind.YOUTUBE) {
            UIImage picture = new UIImage("https://i.ytimg.com/vi/" + ref.value() + "/mqdefault.jpg");
            picture.addClass("cinema-picture");
            picture.setHitTest(false);
            thumb.append(picture);
        }
        if (!length.isEmpty()) {
            UIText badge = new UIText(length);
            badge.addClass("cinema-length");
            badge.setHitTest(false);
            thumb.append(badge);
        }
        UIText name = new UIText(title.isEmpty() ? name(ref) : title);
        name.addClass("cinema-item-name");
        UIText from = new UIText(channel);
        from.addClass("cinema-item-from");
        UIElement words = part("cinema-item-words");
        words.append(name, from);
        // The whole row is what is pressed
        marker.setHitTest(false);
        thumb.setHitTest(false);
        words.setHitTest(false);
        name.setHitTest(false);
        from.setHitTest(false);
        row.append(marker, thumb, words);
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
        UIElement heading = part("cinema-heading");
        heading.append(new UIText(words));
        if (count != null) heading.append(count);
        return heading;
    }

    private static void quiet(Button button, Runnable press) {
        button.addClass("cinema-button");
        button.addClass("cinema-quiet");
        button.onPressed.connect(press::run);
    }

    private static Button button(String words, String style, Runnable press) {
        Button button = new Button(words);
        button.addClass("cinema-button");
        if (!style.isEmpty()) button.addClass(style);
        button.onPressed.connect(press::run);
        return button;
    }
}
