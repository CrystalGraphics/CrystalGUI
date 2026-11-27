package com.crystalgui.application.session;

import javax.annotation.Nullable;

/**
 * <b>Why an application's session ended</b>, and the same answer on both sides of the wire.
 *
 * <pre>{@code
 * session.onClosed(reason -> { if (reason == CloseReason.CONNECTION_LOST) saveForLater(); });
 * session.close(CloseReason.SERVER);
 * }</pre>
 *
 * <p>It used to differ per side, and the old javadoc said so outright: the server was handed a reason
 * NAME and the client "the detail string the wire carried". So the same panel class, asked the same
 * question, got {@code "NOT_VALID"} on one side and {@code "no longer valid"} on the other — and a
 * teardown that branched on it worked on exactly one of them.</p>
 */
public enum CloseReason {

        /** The server asked — {@code window.close(…)} or {@code host.close(window, …)}. */
        SERVER,
        /** The user closed the frame. {@code ui/close}, the direction that used to be missing. */
        CLIENT,
        /** Its {@code stillValid} answered false. */
        NOT_VALID,
        /** The peer went away: a logout, a kick, a server stop. Nothing was sent; nobody was there. */
        CONNECTION_LOST,
        /** The player's client cannot show the kind: answered at once, by the client. */
        UNSUPPORTED,
        /** An open was refused: by the kind's {@code onAsk}, or under a floor the mod named. */
        REFUSED,
        /** Its state never arrived on the client: the error was shown and it closed. */
        NOT_ARRIVED,

    /**
     * The CLIENT discarded it to stay under its retention cap — nobody asked for it.
     *
     * <p>Deliberately not {@code CLIENT}: that means a person decided, and a server may reasonably write
     * a decision down. An eviction is the client running out of room, and recording it as a decision is
     * how a workspace comes back missing the panels somebody had open.</p>
     */
    RETENTION,

    /**
     * A code this build does not know.
     *
     * <p>Only reachable across a version gap — a newer server naming a reason an older client has never
     * heard of. Answering something rather than throwing is deliberate: a window ending is not the
     * moment to fail, and a panel that cannot tell why it closed can still close.</p>
     */
    UNKNOWN;

    /** Parses a wire code, never throwing: an unrecognised one is {@link #UNKNOWN}. */
    public static CloseReason parse(@Nullable String code) {
        if (code == null || code.isEmpty()) return UNKNOWN;
        for (CloseReason reason : values()) {
            if (reason.name().equals(code)) return reason;
        }
        return UNKNOWN;
    }
}
