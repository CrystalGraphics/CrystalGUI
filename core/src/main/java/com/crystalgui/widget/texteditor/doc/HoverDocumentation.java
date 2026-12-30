package com.crystalgui.widget.texteditor.doc;

import com.crystalgui.style.transition.TransitionSpec;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.text.WordOperations;
import com.crystalgui.text.decoration.TrackedRange;
import com.crystalgui.text.diagnostic.Diagnostic;
import com.crystalgui.text.wrap.LineProjection;
import com.crystalgui.text.wrap.ProjectedLines;

import com.crystalgui.widget.texteditor.part.EditorViewPart;
import com.crystalgui.widget.texteditor.TextEditor;
import com.crystalgui.widget.texteditor.part.EditorViewPart;
import com.crystalgui.widget.texteditor.suggest.CompletionSession;
import java.util.List;

/**
 * The hover trigger for the Quick Documentation popup — <b>when</b> it opens and closes, and nothing
 * about what is in it.
 *
 * <h3>A collaborator beside the editor, not a view part</h3>
 *
 * <p>It draws nothing, so it is not an {@link EditorViewPart}; it is the shape {@code CompletionSession}
 * already has — a piece of the editor living in its package and reaching it through package-private
 * accessors. It came out of {@code TextEditor} because a rest timer, a grace timer, a stickiness rule and
 * a word-under-pointer query are a self-contained mechanism, and the widget was already the largest class
 * in the package before it arrived.</p>
 *
 * <h3>Every rule here exists because its absence was visible</h3>
 *
 * <ul>
 *   <li><b>A delay</b>, or crossing a line of code strobes popups.</li>
 *   <li><b>The delay does not restart within one word</b>, or the box appears only if the pointer is
 *       perfectly still — which reads as the feature working intermittently.</li>
 *   <li><b>A grace before hiding</b>, because the box opens <em>below</em> the token: reaching for it
 *       leaves the token immediately, and the editor's {@code Leave} and the popup's {@code Enter} are
 *       two dispatches whose order within a frame is not something to depend on.</li>
 *   <li><b>Nothing hides on the move itself.</b> The way to the popup can cross other words, so leaving the token
 *       only starts the grace, once, and reaching the popup or coming back stops it.</li>
 *   <li><b>A scroll closes it</b>, unless it is pinned: the word it is for has moved.</li>
 * </ul>
 */
public final class HoverDocumentation {

    private final TextEditor editor;

    public HoverDocumentation(TextEditor editor) {
        this.editor = editor;
    }

    private static float finiteOrZero(float value) {
        return Float.isFinite(value) ? value : 0f;
    }

    /**
     * How long the pointer rests on a token before its documentation is asked for: the sheet's
     * {@code --editor-hover-delay}. This stands in without a sheet.
     */
    private static final float DEFAULT_DELAY_SECONDS = 0.3f;

    /**
     * How long the popup survives the pointer leaving the word.
     *
     * <p><b>This grace is what makes the popup reachable at all</b>, and it is not a nicety. The box opens
     * below the token, so moving the pointer towards it leaves the token immediately — and the editor's
     * {@code Leave} and the popup's {@code Enter} are two separate dispatches whose order within a frame is
     * not something to depend on. Hiding on {@code Leave} means the popup vanishes the instant you reach
     * for it, every time; a grace makes the two orderings indistinguishable. VS Code's
     * {@code editor.hover.sticky} is the same idea with a different name.</p>
     */
    private static final float GRACE_SECONDS = 0.125f;

    /** How long after a document gets its language before the popup is warmed, behind the file's opening. */
    private static final float WARM_AFTER_SECONDS = 0.5f;
    private boolean warmed;

    private boolean enabled = true;
    private int wordUnderPointer = -1;
    private int shownFor = -1;
    /** The rest on a word before its documentation is asked for: re-aimed by each new word. */
    private Connection rest = Connection.DISCONNECTED;
    /** Over no word with a box up: it goes once this runs out. */
    private Connection grace = Connection.DISCONNECTED;
    /** Off the word the box is for, with the grace running. */
    private boolean leaving;
    private float pointedX = Float.NaN, pointedY = Float.NaN;
    private float seenTop = Float.NaN, seenLeft = Float.NaN;

    /** {@code Show on Mouse Move} — IntelliJ's own name for this, and on by default as it is there. */
    public void setEnabled(boolean value) {
        this.enabled = value;
        if (!value) editor.closeQuickDocumentation();
    }

    public boolean isEnabled() {
        return enabled;
    }

    /**
     * What the pointer is resting on that is worth a popup — a word, or a <b>problem</b> — or -1.
     *
     * <p><b>The past-the-end check is the whole difficulty.</b> {@code offsetAtLocal} clamps to the
     * nearest position by design — that is what makes clicking in the blank area right of a line put the
     * caret at its end — so without a horizontal bound every pixel to the right of a short line reports
     * that line's last token. The result is a documentation popup for {@code foo} while the pointer sits
     * in empty space two hundred pixels away, which reads as the popup being stuck rather than as a
     * hit-testing question.</p>
     *
     * <h3>A word is not the only thing worth hovering</h3>
     *
     * <p>Requiring one is right for <em>documentation</em> — you hover a name to be told what it is — and
     * it silently excluded the case this popup is most useful for. A problem lands wherever the compiler
     * puts it, and that is regularly not a name: a redundant {@code ;}, a stray brace, an operator. Those
     * had a squiggle, a Problems row and a lightbulb, and hovering them did nothing at all, because the
     * word lookup returned nothing and the request was never made.</p>
     *
     * <p>The returned offset is an <b>identity</b> as much as a position — the delay must not restart
     * while the pointer drifts across the same thing — so a problem answers with the start of its tracked
     * range, which is the exact analogue of a word's start and is stable across the whole mark.</p>
     */
    private int hoverAnchorAt(float localX, float localY) {
        if (editor.viewLineCount() <= 0 || editor.buffer().length() == 0) return -1;
        int offset = editor.offsetAtLocal(localX, localY);
        int viewLine = editor.viewLineOf(offset, LineProjection.Affinity.RIGHT);
        ProjectedLines.ModelPosition model = editor.modelAt(viewLine);
        LineProjection projection = editor.projectionAt(viewLine);
        float endX = editor.textOriginX() + editor.xOfView(viewLine, projection.viewLineEnd(model.viewLineInRow()))
                - finiteOrZero(editor.scrollLeft());
        if (localX > endX) return -1;
        return anchorFor(offset);
    }

    /** The start of the first tracked problem covering {@code offset}, or -1 when there is none. */
    private int problemStartAt(int offset) {
        List<Diagnostic> problems = editor.diagnosticsAt(offset);
        if (problems.isEmpty()) return -1;
        TrackedRange tracked = editor.trackedRangeFor(problems.get(0));
        // The tracked range is the live position; the offset under the pointer is the fallback for a
        // diagnostic handed in from outside the set, which trackedRangeFor documents as a real answer.
        return tracked != null && !tracked.isRemoved() ? tracked.from() : offset;
    }

    /**
     * Re-reads what the pointer is over. Called from the move listener rather than the ticker, because a
     * timer should measure how long the pointer has been <em>still</em> and only a move can restart that.
     */
    public void pointerMoved() {
        // Text sliding under a still pointer, as in a scroll, sends moves too: that isn't pointing at anything
        if (editor.pointerX() == pointedX && editor.pointerY() == pointedY) return;
        pointedX = editor.pointerX();
        pointedY = editor.pointerY();
        if (suppressed()) {
            cancel();
            return;
        }
        overWord(hoverAnchorAt(editor.pointerX(), editor.pointerY()));
    }

    /** No hover while a drag is editor.isSelecting(), while completion owns the caret, or when it is switched off. */
    private boolean suppressed() {
        return !enabled || editor.isSelecting() || editor.completionSession() != null;
    }

    private void overWord(int word) {
        // THE SAME WORD IS NOT A NEW HOVER. Resetting on every move event would mean the delay never
        // elapses while the pointer drifts a pixel at a time over a long identifier -- so the popup would
        // appear only if you held perfectly still, which reads as it working intermittently.
        if (word == wordUnderPointer) return;
        wordUnderPointer = word;
        rest.disconnect();
        if (word >= 0 && word != shownFor) rest = after(delaySeconds(), this::rested);
        if (shownFor < 0) return;
        if (word == shownFor) {
            grace.disconnect();
            leaving = false;
        } else if (!leaving) {
            // Once, on the way out: restarted at each word crossed, it would never run out
            leaving = true;
            grace = after(GRACE_SECONDS, this::graceOver);
        }
        // Nothing is hidden here: the box touches the token's line, and the way to it can cross other words and the
        // gaps between them. The grace is what that takes.
    }

    /**
     * Test seam: report the pointer as resting on whatever is at {@code offset}, or nowhere for -1.
     *
     * <p>Takes an <b>offset</b> rather than an anchor, so the "is this still the same thing" rule is the
     * real one — handing it an anchor directly would make two points inside one identifier look like two
     * different hovers and the test would pass against a broken timer. The geometry that normally
     * produces the offset is {@link #hoverAnchorAt}, which is covered from local coordinates.</p>
     *
     * <p>It resolves the anchor through {@link #anchorFor} rather than repeating the word lookup, which it
     * used to do. That copy is why a hover over a problem on punctuation went on failing in tests after
     * the real path had been fixed: the seam still believed only words could be hovered, so every test
     * driven through it agreed with the old rule.</p>
     */
    public void pointerForTest(int offset) {
        if (suppressed()) {
            cancel();
            return;
        }
        overWord(offset < 0 ? -1 : anchorFor(offset));
    }

    /** A card's start, a word start, else a problem's start, else -1 — the rule, with no geometry in front of it. */
    private int anchorFor(int offset) {
        HoverCards.Card card = editor.hoverCardAt(offset);
        if (card != null) return card.from();
        int[] word = WordOperations.wordAt(editor.buffer().document(), offset, editor.wordClassifier());
        if (word != null && word[1] > word[0]) return word[0];
        return problemStartAt(offset);
    }

    /**
     * The start of the word at a point in this element's own coordinates, or -1 for none — the real
     * geometry the hover path runs, exposed because "is the pointer over a token" is the half of it that
     * a timing test cannot reach and that silently answers yes for empty space.
     */
    public int hoverAnchorAtForTest(float localX, float localY) {
        return hoverAnchorAt(localX, localY);
    }

    public void cancel() {
        wordUnderPointer = -1;
        rest.disconnect();
        // Asked and nothing opened: coming back to that word asks again
        DocumentationPopup popup = editor.documentationPopup();
        if (popup == null || !popup.isOpen()) shownFor = -1;
    }

    /**
     * Hides only what HOVER opened.
     *
     * <p>A popup opened with {@code Ctrl+Q} is a deliberate request and must not be dismissed by the
     * pointer wandering off a word it was never anchored to — {@code shownFor} is what tells the two
     * apart. Escape and a press outside still close either, through the popover stacks.</p>
     */
    /** Forgets what hover opened, without touching a Ctrl+Q popup. */
    /** Whether the popup has been pinned by a press — see {@code DocumentationPopup.isPinned()}. */
    /** Where the text is scrolled to, each frame. Moving closes the box, since its word moved, unless it is pinned. */
    public void scrolledTo(float top, float left) {
        if (!warmed && enabled && editor.languageServices() != null) {
            warmed = true;
            after(WARM_AFTER_SECONDS, () -> editor.langFeatures().warmDocumentation());
        }
        boolean moved = !Float.isNaN(seenTop) && (top != seenTop || left != seenLeft);
        seenTop = top;
        seenLeft = left;
        if (!moved) return;
        cancel();
        if (!isPinned()) editor.closeQuickDocumentation();
    }

    private boolean isPinned() {
        DocumentationPopup popup = editor.documentationPopup();
        return popup != null && popup.isOpen() && popup.isPinned();
    }

    public void forget() {
        shownFor = -1;
        leaving = false;
        grace.disconnect();
    }

    public void hide() {
        if (shownFor < 0) return;
        shownFor = -1;
        leaving = false;
        grace.disconnect();
        if (editor.documentationPopup() != null && editor.documentationPopup().isOpen()) editor.documentationPopup().hide();
    }

    private float delaySeconds() {
        String value = editor.variable("--editor-hover-delay");
        if (value == null) return DEFAULT_DELAY_SECONDS;
        try {
            return TransitionSpec.parseTime(value.trim(), value) / 1e9f;
        } catch (IllegalArgumentException notATime) {
            return DEFAULT_DELAY_SECONDS;
        }
    }

    private Connection after(float seconds, Runnable run) {
        UIDocument document = editor.document();
        return document == null ? Connection.DISCONNECTED : document.scheduler().after(editor, seconds, run);
    }

    /** Whether the pointer is inside the box: the one state where nothing should be counted. */
    private boolean pointerInPopup() {
        return shownFor >= 0 && editor.documentationPopup() != null && editor.documentationPopup().isPointerOver();
    }

    /** The pointer rested on a word: asks for its documentation, unless the box holds the pointer or a pin. */
    private void rested() {
        // PINNED: a press on the box took it out of the hover's hands. There is ONE popup instance, so letting a new
        // word win would repopulate the pinned box with a different symbol and yank it to that word's anchor.
        if (!enabled || isPinned() || wordUnderPointer < 0 || wordUnderPointer == shownFor) return;
        if (pointerInPopup()) {
            rest = after(delaySeconds(), this::rested);
            return;
        }
        int word = wordUnderPointer;
        // CLEARED WHEN THE NEW LOOKUP FIRES, not when the pointer moved: the one moment the old box is genuinely
        // wrong, and what lets the pointer travel to the popup without destroying it on the way. Before the request,
        // so a word that resolves to nothing leaves an empty popup rather than the previous symbol's. @see Resolver
        hide();
        shownFor = word;
        leaving = false;
        // An answer that comes after the pointer has left is for nobody
        editor.langFeatures().showDocumentationAt(word, () -> shownFor == word);
    }

    /** Over no word for the grace: the box goes, unless it holds the pointer or a pin. */
    private void graceOver() {
        if (!enabled || isPinned() || !leaving) return;
        if (pointerInPopup()) {
            grace = after(GRACE_SECONDS, this::graceOver);
            return;
        }
        hide();
    }
}
