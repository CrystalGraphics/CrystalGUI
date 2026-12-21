package com.crystalgui.desktop.notification;

import com.crystalgui.core.signal.Connection;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.core.notify.Notification;
import com.crystalgui.core.notify.NotificationDisplay;
import com.crystalgui.core.notify.NotificationEvent;
import com.crystalgui.core.notify.NotificationGroups;
import com.crystalgui.core.notify.NotificationService;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.application.Application;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.dom.UIDocument;

import java.util.ArrayList;
import java.util.List;

/**
 * The transient half of a notification — IntelliJ's balloons, VS Code's {@code NotificationsToasts}.
 *
 * <h3>Why both surfaces exist</h3>
 *
 * <p>A balloon is seen and a list is consulted. Neither replaces the other: a message that only ever
 * appears in a panel you were not looking at may as well not have arrived, and a message that only ever
 * flashed past cannot be gone back to. Both references show the same notification twice for that reason,
 * and this draws the {@link NotificationCard} the history draws, from the same model.</p>
 *
 * <h3>Everything fades, errors included — unless a group says otherwise</h3>
 *
 * <p>Every balloon leaves on its own after {@link #LINGER_MS}, and is held open while the pointer is on it.
 * An earlier pass made {@code WARNING} and {@code ERROR} sticky on the grounds that a failure removing
 * itself unseen is a failure never told about — see {@link #LINGER_MS} for why that reasoning does not hold
 * once there is a history and an unread mark to carry it.</p>
 *
 * <p><b>Which notifications appear here at all is the group's decision, not this layer's.</b> Everything
 * used to get a balloon for a purely structural reason — the balloon layer was the thing subscribing, so
 * there was no way to say "log this one" short of not sending it. {@link NotificationGroups} carries
 * IntelliJ's per-group display type, overridable by the user, and sticky is one of its values: reachable
 * for a group whose messages must be acknowledged, rather than a property of being an error.</p>
 *
 * <h3>Fading, and where the timing lives</h3>
 *
 * <p>Both fades are the sheet's: a balloon fades in from its {@code @starting-style}, and out under
 * {@code :state(exiting)}, since it is removed with {@link UIElement#exitOnRemove}, which keeps it until its fade has
 * played. Java never learns how long either takes; it only decides when a balloon leaves.</p>
 */
public class NotificationBalloons extends UIElement {

    public static final Name NAME = Name.of("notificationballoons");

    public static final String LAYER_CLASS = "__balloons__";
    public static final String BALLOON_CLASS = "__balloon__";


    /**
     * How long a balloon stays up before it starts to leave — <b>every severity, including errors</b>.
     *
     * <h3>Errors used to be sticky, and that was wrong</h3>
     *
     * <p>The argument for holding a failure until dismissed was that one which removed itself while you were
     * reading something else is a failure you were never told about. The answer is that it <em>is</em> still
     * told: the history keeps it and the bell carries an unread dot, so the balloon is not the record and
     * never needed to behave like one. IntelliJ fades errors and warnings for exactly that reason, and a
     * failure that demands a click before the screen is usable again is its own kind of noise — especially
     * when several arrive at once.</p>
     *
     * <p>Ten seconds rather than six because the same number now has to cover a title <em>and</em> a detail
     * line <em>and</em> reaching for an action. Anyone actually reading one is holding it open anyway: the wait
     * pauses while the pointer is on it.</p>
     */
    public static final float LINGER_MS = 10_000f;

    /**
     * How many auto-dismissing balloons may be up at once.
     *
     * <p>A cap rather than a queue: these are transient, so holding one back until a slot frees means
     * showing it long after the thing it describes, which is worse than not showing it at all. The oldest
     * leaves to make room and is still in the history.</p>
     */
    public static final int MAX_VISIBLE = 4;

    /** One balloon on screen, and its wait before it leaves. */
    private static final class Live {
        final NotificationCard card;
        /** Nanoseconds of its wait still to run, counted only while the pointer is off it. */
        long remaining = (long) (LINGER_MS * 1e6);
        /** When the running wait ends, on the document's clock. */
        long deadline;
        /** Whether a wait is running: its timer may already be gone with a detach. */
        boolean waiting;
        Connection timer = Connection.DISCONNECTED;

        Live(NotificationCard card) {
            this.card = card;
        }
    }

    private final List<Live> live = new ArrayList<>();

    public NotificationBalloons() {
        super(NAME);
        addClass(LAYER_CLASS);
        whileConnected(() -> NotificationService.current().onDidChange.subscribe(this::apply));
        // A wait is the layer's, so it goes with a detach: what is left of each is kept, read on the clock it was set on,
        // and moved to another window it runs on from there
        whileConnected(() -> {
            UIDocument attached = document();
            for (Live entry : live) wait(entry);
            return () -> {
                for (Live entry : live) hold(entry, attached.timeline().nanos());
            };
        });
        // NOT setHitTest(false): that applies to the whole subtree, so the balloons' own close buttons and
        // action links would stop taking the pointer too. The layer is sized to its content instead, so
        // there is nothing of it to click beside them.
    }

    /**
     * One model change.
     *
     * <p>A {@link NotificationEvent.Kind#REMOVED} takes the balloon with it. That covers two things which
     * arrive identically and deserve the same answer: a producer <em>withdrawing</em> what it said through
     * {@code NotificationHandle.close()}, where leaving the toast up would be showing a retracted message;
     * and an entry ageing out of the history, which at a hundred deep means a storm violent enough that the
     * toast is stale too.</p>
     *
     * <p>A clear is ignored — "Clear all" empties the log, and the balloons on screen are already leaving
     * on their own.</p>
     */
    private void apply(NotificationEvent event) {
        Notification notification = event.notification();
        if (notification == null) return;
        switch (event.kind()) {
            case ADDED -> {
                // THE GROUP DECIDES, not this layer. Everything used to get a balloon for the structural
                // reason that the balloon layer was the thing subscribing -- there was no way to say "log
                // this one" short of not sending it. @see NotificationGroups
                if (showsABalloon(notification)) show(notification);
            }
            case CHANGED -> {
                if (showsABalloon(notification)) restate(notification);
            }
            // A WITHDRAWN NOTIFICATION TAKES ITS BALLOON WITH IT. The producer has said it no longer
            // applies, so leaving the toast up would be showing a message the model has retracted -- the
            // one case where a balloon outliving its entry is wrong rather than merely transient.
            case REMOVED -> dismiss(notification);
            default -> { }
        }
    }

    private static boolean showsABalloon(Notification notification) {
        NotificationDisplay display = NotificationService.current().groups().displayOf(notification.getGroupId());
        return display == NotificationDisplay.BALLOON || display == NotificationDisplay.STICKY_BALLOON;
    }

    /** Whether this one waits to be dismissed rather than leaving on its own. @see NotificationDisplay */
    private static boolean isSticky(Notification notification) {
        return NotificationService.current().groups().displayOf(notification.getGroupId())
                == NotificationDisplay.STICKY_BALLOON;
    }

    private void dismiss(Notification notification) {
        for (Live entry : live) {
            if (entry.card.notification() == notification) {
                beginLeaving(entry);
                return;
            }
        }
    }

    /** Puts one up. Newest at the bottom, which is where the eye already is after the last one. */
    private void show(Notification notification) {
        NotificationCard card = new NotificationCard(notification);
        Live entry = new Live(card);
        card.withClose(() -> beginLeaving(entry));
        // A CLICK ON THE TOAST GOES TO WHO SAID IT: its links and close mark stop the press, so what reaches the card
        // is a click on the message itself.
        card.onMouseDown.attachListener((element, event) -> activateSource(notification), false, true);
        card.addClass(BALLOON_CLASS);
        card.exitOnRemove(true);
        // NOT WHILE THE POINTER IS ON IT. Ten seconds is enough to read a title and not always enough to read a detail
        // and reach for an action, so a balloon that kept counting down could vanish from under someone about to click
        // "Retry". Enter and leave are the card's whole chain, its links included.
        card.onMouseEnter.attachListener((element, event) -> hold(entry), false, false);
        card.onMouseLeave.attachListener((element, event) -> wait(entry), false, false);
        append(card);
        live.add(entry);
        wait(entry);
        evictOldest();
    }

    private void activateSource(Notification notification) {
        String source = notification.getSourceId();
        if (source.isEmpty() || !isConnected()) return;
        Desktop desktop = Desktop.ifPresent(document());
        if (desktop == null) return;
        for (Application running : desktop.applications().running()) {
            if (desktop.applications().kindOf(running).id().equals(source)) {
                desktop.runtime().host().activate(running);
                return;
            }
        }
    }

    /** Sends the oldest balloons away until the cap is met; one leaving is off the list at once. */
    private void evictOldest() {
        while (live.size() > MAX_VISIBLE) beginLeaving(live.get(0));
    }

    /**
     * A repeat re-texts the balloon already up and <b>restarts its clock</b>, rather than adding another.
     *
     * <p>Restarting is the difference from the history's handling: a balloon is a claim on your attention
     * right now, so a message that just happened again deserves the full linger. Without it a repeat could
     * arrive a fraction of a second before the card faded and be gone before it was read.</p>
     *
     * <p>If nothing is up for it — it faded, or was dismissed — the repeat is shown as a fresh balloon,
     * which is what "it happened again" means once the previous one is gone.</p>
     */
    private void restate(Notification notification) {
        for (Live entry : live) {
            if (entry.card.notification() != notification) continue;
            entry.card.restate();
            entry.remaining = (long) (LINGER_MS * 1e6);
            wait(entry);
            return;
        }
        show(notification);
    }

    /** Dismisses one by hand — the close button, and what the cap uses. It fades out as the sheet says, then goes. */
    private void beginLeaving(Live entry) {
        if (!live.remove(entry)) return;
        entry.timer.disconnect();
        remove(entry.card);
    }

    /**
     * Runs what is left of its wait, unless the pointer is on it or its group waits to be dismissed. A sticky
     * balloon still counts against the cap, so a producer that sets it cannot fill the screen.
     */
    private void wait(Live entry) {
        entry.timer.disconnect();
        entry.waiting = false;
        UIDocument document = document();
        if (document == null || entry.card.isHovered() || isSticky(entry.card.notification())) return;
        entry.waiting = true;
        entry.deadline = UIDocument.timeOf(this) + entry.remaining;
        entry.timer = document.scheduler().after(this, entry.remaining / 1e9, () -> beginLeaving(entry));
    }

    /** Pauses its wait while the pointer is on it. */
    private void hold(Live entry) {
        hold(entry, UIDocument.timeOf(this));
    }

    /** Keeps what is left of its wait at {@code now}, on its document's clock, and stops it. */
    private void hold(Live entry, long now) {
        if (!entry.waiting) return;
        entry.waiting = false;
        entry.remaining = Math.max(0L, entry.deadline - now);
        entry.timer.disconnect();
    }

    /** How many are on screen and not leaving. For tests and diagnostics. */
    public int liveCount() {
        return live.size();
    }
}
