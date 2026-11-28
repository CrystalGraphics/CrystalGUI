package com.crystalgui.core.notify;

import com.crystalgui.core.async.Broadcast;
import lombok.Getter;

import javax.annotation.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Executor;

/**
 * Something that happened and is worth telling the user about — VS Code's {@code INotification},
 * IntelliJ's {@code Notification}.
 *
 * <h3>Why this is not a String</h3>
 *
 * <p>It was one. {@code Workbench.onStatus} and {@code ShaderGraphView.onStatusChanged} were both
 * {@code Signal.Value<String>}, so "created folder" and "3 error(s): undefined variable" arrived
 * identically and were rendered identically. A severity is not decoration: it decides whether the
 * message is dismissed on the next one or held, whether it is coloured, and whether it belongs in a
 * history at all.</p>
 *
 * <h3>Actions, because the useful ones are not read-only</h3>
 *
 * <p>"copy failed" wants <em>Retry</em>; "generated file" wants <em>Open the graph</em>. Both references
 * carry actions on the notification for the same reason — without them the message names a problem and
 * leaves the user to find the fix, which is what makes a status line feel like logging rather than UI.</p>
 *
 * <p>Mutable-with-chaining rather than a record, matching {@link com.crystalgui.core.command.Command} —
 * the same builder shape, so the two read alike at a call site.</p>
 */
public final class Notification {

    public enum Severity {
        /** Ordinary progress. Transient — the next one replaces it. */
        INFO,
        /** Something is off but the operation continued. */
        WARNING,
        /** The operation failed. */
        ERROR
    }

    /** A thing the user can do about it. The label is what a button shows. */
    public record Action(String label, Runnable run) {
    }

    /** The group nothing named one belongs to. @see #getGroupId() */
    public static final String DEFAULT_GROUP = "general";

    @Getter private final Severity severity;

    /** Revisable through {@link NotificationHandle#updateMessage}, and only through it. */
    @Getter private String message;

    /**
     * When it happened, as wall-clock milliseconds.
     *
     * <h3>Stamped at construction, and with the wall clock</h3>
     *
     * <p>A notification without one cannot be ordered, grouped by day, or shown as "6:51 AM" beside
     * "Yesterday" — which is most of what makes a history readable rather than a pile. Reading the clock
     * at <em>render</em> time instead would stamp every message with the moment you happened to open the
     * panel.</p>
     *
     * <p><b>{@code currentTimeMillis}, never {@code nanoTime}.</b> This codebase already records that
     * {@code nanoTime} has an arbitrary origin and may be negative — it measures durations and says
     * nothing about when. A timestamp is a wall-clock fact.</p>
     */
    @Getter private final long timestamp = System.currentTimeMillis();

    /**
     * The lines under the title, or empty.
     *
     * <p>IntelliJ's split, and it is what makes a list scannable: the title is what you read going down
     * the column, the detail is what you read when one of them stops you. A single string forces every
     * producer to choose between a title too long to skim and a message too short to act on.</p>
     */
    @Getter private String detail = "";

    /** @see #withAttribution */
    @Getter private String attribution = "";

    /** The application that said this (its kind's id), or empty for the shell's own. @see #from */
    @Getter private String sourceId = "";

    /** The source application's name, as a list shows it. */
    @Getter private String sourceName = "";

    /**
     * Which producer this came from — IntelliJ's {@code NotificationGroup}.
     *
     * <p>Carried now although nothing reads it yet, because the two things it enables are exactly what
     * would otherwise force a model change later: per-group display settings (balloon, sticky, log-only)
     * and a "from" line in the list. A chatty producer owning the screen is the failure mode groups exist
     * to prevent.</p>
     */
    @Getter private String groupId = DEFAULT_GROUP;

    /**
     * How many times this same message has arrived — 1 for the ordinary case.
     *
     * <p>Not a count of anything the producer said: it is the collapse of a repeat, so a card can read
     * "Save failed ×4" instead of four identical cards. @see Notifications#show
     */
    @Getter private int repeats = 1;

    private final List<Action> actions = new ArrayList<>();

    /**
     * Actions that are worth offering and not worth leading with — VS Code's {@code actions.secondary}.
     *
     * <p>Its split, and the reason for it is that a card has one line of room and more than one useful
     * verb. "Retry" and "Open the log" are not equals: the first is what you almost always want and the
     * second is what you want when the first has stopped working. Rendered in the same row but quieter, so
     * the primary is the one the eye lands on.</p>
     *
     * <p>VS Code hides its secondaries behind a {@code ...} menu. Not copied: that costs a click to
     * discover a verb that fits on the card, and these cards are wider than its toasts.</p>
     */
    private final List<Action> secondaryActions = new ArrayList<>();

    /**
     * The key under which the user can silence this message for good — IntelliJ's per-notification
     * "Don't show again", VS Code's {@code neverShowAgain}.
     *
     * <p><b>An id rather than a flag</b>, because what is silenced is the <em>kind</em> of message and not
     * this instance of it: the instance is gone the moment it fades, so a flag on it would suppress
     * nothing. It is deliberately separate from {@link #groupId}, which is a whole producer — silencing
     * "this particular warning" and silencing "everything the compiler says" are different requests, and a
     * user offered only the second will take it and lose the first.</p>
     */
    @Getter
    @Nullable
    private String neverShowAgainId;

    private Notification(Severity severity, String message) {
        this.severity = severity;
        this.message = message == null ? "" : message;
    }

    public static Notification info(String message) {
        return new Notification(Severity.INFO, message);
    }

    public static Notification warning(String message) {
        return new Notification(Severity.WARNING, message);
    }

    public static Notification error(String message) {
        return new Notification(Severity.ERROR, message);
    }

    /** The lines under the title. @see #getDetail() */
    /**
     * Who or what is behind this, as its own line under the detail.
     *
     * <p>Separate from the detail because it answers a different question and is read differently: the
     * detail is what happened, this is who did it, and running the two together buries the name in a
     * sentence rather than putting it where an eye goes looking for it.</p>
     */
    public Notification withAttribution(String text) {
        this.attribution = text == null ? "" : text;
        return this;
    }

    /**
     * Which application this is from: the toast activates it on a click, and its sticky ones close with it. Posting
     * stamps the focused application when a producer says nothing; say it for something a background job reports.
     */
    public Notification from(String applicationId, String applicationName) {
        this.sourceId = applicationId == null ? "" : applicationId;
        this.sourceName = applicationName == null ? "" : applicationName;
        return this;
    }

    public Notification withDetail(String text) {
        this.detail = text == null ? "" : text;
        return this;
    }

    /** Which producer this came from. @see #getGroupId() */
    public Notification inGroup(String id) {
        this.groupId = id == null || id.isEmpty() ? DEFAULT_GROUP : id;
        return this;
    }

    /** @see NotificationHandle#updateMessage */
    void setMessage(String replacement) {
        this.message = replacement == null ? "" : replacement;
    }

    /** Counts another arrival of the same message. @see Notifications#show */
    void markRepeated() {
        repeats++;
    }

    /**
     * Whether {@code other} says the same thing this does — severity, title, detail and group.
     *
     * <p><b>Actions are deliberately not compared.</b> Two arrivals of the same failure carry equivalent
     * actions by construction, and the {@code Runnable}s are fresh lambdas every time, so comparing them
     * would make every notification unique and the collapse would never fire. The timestamp is excluded for
     * the same reason — it is what differs between two repeats, not what distinguishes them.</p>
     */
    public boolean saysTheSameAs(@Nullable Notification other) {
        return other != null
                && other.severity == severity
                && other.message.equals(message)
                && other.detail.equals(detail)
                && other.groupId.equals(groupId);
    }

    /**
     * Adds a thing the user can do about it. Order is the order they were added.
     *
     * <pre>{@code
     * Notifications.show(Notification.error("Save failed").withAction("Retry", this::save));
     * }</pre>
     *
     * Pressed on any card, the shell's toast included, {@code run} runs in the document or sequence that added it, a
     * turn later; added outside both, where it is pressed.
     */
    public Notification withAction(String label, Runnable run) {
        if (label != null && run != null) actions.add(new Action(label, atHome(run)));
        return this;
    }

    /** A quieter action, offered beside the primary ones. @see #secondaryActions */
    public Notification withSecondaryAction(String label, Runnable run) {
        if (label != null && run != null) secondaryActions.add(new Action(label, atHome(run)));
        return this;
    }

    // An application's action touches its own tree, and a toast is drawn on the shell's
    private static Runnable atHome(Runnable run) {
        Executor home = Broadcast.sequenceHere();
        return home == null ? run : () -> home.execute(run);
    }

    /** Lets the user silence this kind of message for good. @see #neverShowAgainId */
    public Notification withNeverShowAgain(String id) {
        this.neverShowAgainId = id == null || id.isEmpty() ? null : id;
        return this;
    }

    public List<Action> actions() {
        return Collections.unmodifiableList(actions);
    }

    public List<Action> secondaryActions() {
        return Collections.unmodifiableList(secondaryActions);
    }

    @Override
    public String toString() {
        return severity + ": " + message;
    }
}
