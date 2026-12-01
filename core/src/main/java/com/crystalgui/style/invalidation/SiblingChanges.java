package com.crystalgui.style.invalidation;

import org.jetbrains.annotations.Nullable;

/**
 * What has happened to one parent's children since the last pass, so that however many changes there were, the
 * children are walked once.
 *
 * <p>The children before the first change are the ones that were there, in the same order, and so are those after the
 * last. So {@code :nth-child()} cannot have changed for the first ones, nor {@code :nth-last-child()} for the last.</p>
 */
public final class SiblingChanges {

    /** The children before this index have nothing new before them. */
    private int first = Integer.MAX_VALUE;
    /** This many at the end have nothing new after them. */
    private int untouchedAtEnd = Integer.MAX_VALUE;

    private int reachFrom = Integer.MAX_VALUE;
    @Nullable
    private InvalidationSet siblings;
    @Nullable
    private InvalidationSet belowSiblings;

    /** A child came, went or moved, leaving the first {@code before} and the last {@code after} as they were. */
    public void moved(int before, int after) {
        first = Math.min(first, before);
        untouchedAtEnd = Math.min(untouchedAtEnd, after);
    }

    /** Something changed on a child, which reaches those from {@code index} on. */
    public void reached(int index, InvalidationReach reach) {
        reachFrom = Math.min(reachFrom, index);
        siblings = InvalidationSet.join(siblings, reach.siblings());
        belowSiblings = InvalidationSet.join(belowSiblings, reach.belowSiblings());
    }

    /** Whether the child at {@code index} may have a new position from the start, or new siblings before it. */
    public boolean movedFromStart(int index) {
        return index >= first;
    }

    /**
     * How far the child at {@code index}, of {@code count}, is past all that moved, from 0 for the first one that has
     * nothing new after it. Negative for one that may have a new position from the end.
     */
    public long past(int index, int count) {
        return index - ((long) count - untouchedAtEnd);
    }

    /** The first child a change reaches now: when one before it goes, the others are further back than they were. */
    private int reachFrom() {
        return Math.min(reachFrom, first);
    }

    /** What changes on its siblings reach of the child at {@code index}: that child, or not. */
    @Nullable
    public InvalidationSet siblings(int index) {
        return index >= reachFrom() ? siblings : null;
    }

    /** As {@link #siblings}, for what is below it. */
    @Nullable
    public InvalidationSet belowSiblings(int index) {
        return index >= reachFrom() ? belowSiblings : null;
    }
}
