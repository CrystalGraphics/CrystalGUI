package com.crystalgui.workbench;

import com.crystalgui.text.TextPoint;
import org.jetbrains.annotations.Nullable;

/**
 * What happens as a resource is opened: where the caret lands, and what runs once it is there.
 *
 * <pre>{@code
 * workbench.open(resource);                                                  // a tab, or the one it has
 * workbench.open(resource, EditorOpenOptions.DEFAULT.at(point).focusing());  // go to a place
 * workbench.open(resource, EditorOpenOptions.DEFAULT.then(this::mark));      // once the editor exists
 * }</pre>
 *
 * <p>Immutable: each method answers a new value.</p>
 */
public final class EditorOpenOptions {

    public static final EditorOpenOptions DEFAULT = new EditorOpenOptions(null, null, null, false, true, false);

    @Nullable private final TextPoint point;
    @Nullable private final String member;
    @Nullable private final Runnable onOpened;
    private final boolean focus;
    private final boolean revealToolWindows;
    private final boolean chosen;

    private EditorOpenOptions(@Nullable TextPoint point, @Nullable String member, @Nullable Runnable onOpened,
                              boolean focus, boolean revealToolWindows, boolean chosen) {
        this.point = point;
        this.member = member;
        this.onOpened = onOpened;
        this.focus = focus;
        this.revealToolWindows = revealToolWindows;
        this.chosen = chosen;
    }

    /** Puts the caret at {@code point}; null leaves it where it is. */
    public EditorOpenOptions at(@Nullable TextPoint point) {
        return new EditorOpenOptions(point, member, onOpened, focus, revealToolWindows, chosen);
    }

    /** Lands on a member whose line is only known once the text exists, as in a decompiled class. */
    public EditorOpenOptions member(@Nullable String member) {
        return new EditorOpenOptions(point, member, onOpened, focus, revealToolWindows, chosen);
    }

    /** Runs once the editor is showing the resource's content. */
    public EditorOpenOptions then(@Nullable Runnable onOpened) {
        return new EditorOpenOptions(point, member, onOpened, focus, revealToolWindows, chosen);
    }

    /** Gives the text editor keyboard focus. */
    public EditorOpenOptions focusing() {
        return new EditorOpenOptions(point, member, onOpened, true, revealToolWindows, chosen);
    }

    /** Leaves the tool windows as they are, where a file's kind would reveal some. */
    public EditorOpenOptions keepingToolWindows() {
        return new EditorOpenOptions(point, member, onOpened, focus, false, chosen);
    }

    /** The user picked the file in the project tree: its editor is told {@code chosen()}. */
    public EditorOpenOptions chosenByUser() {
        return new EditorOpenOptions(point, member, onOpened, focus, revealToolWindows, true);
    }

    @Nullable
    public TextPoint point() {
        return point;
    }

    @Nullable
    public String memberName() {
        return member;
    }

    @Nullable
    public Runnable callback() {
        return onOpened;
    }

    public boolean takesFocus() {
        return focus;
    }

    public boolean isChosenByUser() {
        return chosen;
    }

    public boolean revealsToolWindows() {
        return revealToolWindows;
    }
}
