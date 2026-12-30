package com.crystalgui.document;

import com.crystalgraphics.serialization.CgStateMap;
import com.crystalgui.ui.dom.UIElement;

/**
 * A view onto a {@link Document} — <b>the only thing in this package that names a node</b>.
 *
 * <p>And it names {@code UIElement}, not a widget: a view is an element, and which widget it is made of
 * is the editor's business. That is what lets the document layer sit below {@code widget} once the
 * document layer sit below {@code widget}, and it is why {@link DocumentModel} and this are separate —
 * the model is what the document IS, this is what one way of looking at it happens to be.</p>
 *
 * <h3>Several of these may exist for one document</h3>
 *
 * <p>Two split panes onto one file, a diff view, a preview. They share the model, the history and the
 * parse tree; each holds its own caret, scroll and folds, which is the document/view boundary the
 * engine already draws for undo.</p>
 */
public interface DocumentEditor {

    /**
     * The element the dock shows — <b>the same one every time</b>.
     *
     * <pre>{@code
     * private final UIElement view = new MyView();      // built once, in the constructor
     * @Override public UIElement view() { return view; }
     * }</pre>
     *
     * <p>It reads like a getter and it is one. Building here instead — {@code return new MyView()} —
     * hands a different element to each of the things that act on a view: what the dock shows, what the
     * editor class is stamped on, and what the Inspector is told has closed. The engine asks
     * {@code EditorService.Tab} rather than this, and the Tab asks once, so a mistake here is contained
     * — but anything holding the editor directly still gets whatever this returns.</p>
     */
    UIElement view();

    /**
     * Told when this view becomes, or stops being, the one in front.
     *
     * <p>Where a status contribution goes: a text editor reports a caret, a line ending and an
     * encoding; a shader graph reports a compile summary; a viewer reports neither.
     * <b>Deactivation is not optional</b> — a view that publishes on activation and never withdraws
     * leaves its numbers on screen underneath somebody else's tab, which is exactly how the shader
     * graph's compile summary came to sit over a plain text file.</p>
     */
    default void activated(boolean active) {
    }

    /**
     * The user picked this file in the project tree, whether it was open or not. A restored session, a jump
     * and a search result do not say this.
     *
     * <pre>{@code
     * @Override public void chosen() { player.play(); }
     * }</pre>
     */
    default void chosen() {
    }

    /**
     * This <b>opening</b> refuses edits, whatever the model would allow.
     *
     * <p>A property of the view and never of the document, which is what makes it expressible at all:
     * the same class file is read-only through the library scheme and editable when the user has its
     * source in a project, and a document is one per resource. So a diff's left pane can sit beside the
     * live document with the two sharing a model, a history and a parse tree, and only one of them
     * taking keystrokes.</p>
     *
     * <p>Default no-op, which is the honest answer for a view that has nothing to type into — a binary
     * preview is already read-only by having no editor in it.</p>
     */
    default void setReadOnly(boolean readOnly) {
    }

    /** Where you were looking — caret, scroll, folds, pan, zoom. Restored by the session. */
    default <T> void writeViewState(CgStateMap<T> out) {
    }

    /** @see #writeViewState */
    default <T> void readViewState(CgStateMap<T> in) {
    }

    /**
     * Releases what this VIEW owns — never what the document owns.
     *
     * <p>The dock rebuilds every panel on every split and drag, so anything freed here is freed for a
     * document that is still open. The parse tree, the language engine and the model's own resources
     * belong to {@link DocumentModel#dispose}, which runs when the last reference goes.</p>
     */
    default void disposeView() {
    }
}
