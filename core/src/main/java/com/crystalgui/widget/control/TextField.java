package com.crystalgui.widget.control;

import com.crystalgraphics.api.text.CgDecorationStyle;
import java.util.Set;
import java.util.EnumSet;
import com.crystalgui.ui.service.TransferProvider;
import com.crystalgui.ui.service.TransferFiles;
import com.crystalgui.ui.service.TransferData;
import com.crystalgui.ui.event.DragEvent;
import com.crystalgui.ui.service.UiClipboard;
import com.crystalgui.ui.dom.UserSelects;
import com.crystalgui.style.property.visual.text.TextOverflow;
import com.crystalgui.style.property.visual.text.TextDecorationLine;
import com.crystalgui.style.ComputedStyle;
import com.crystalgui.style.HighlightStyle;
import com.crystalgraphics.api.text.CgTextDecoration;
import com.crystalgui.style.property.visual.UserSelect;
import com.crystalgui.style.property.visual.CaretAnimation;
import com.crystalgui.style.property.visual.CaretShape;
import com.crystalgui.style.StyleGroup;
import com.crystalgui.style.property.visual.FieldSizing;
import java.util.List;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.text.FontStyle;
import com.crystalgui.style.property.visual.text.FontWeight;
import com.crystalgraphics.api.text.CgStyleSpan;
import com.crystalgraphics.api.text.CgStyledText;
import com.crystalgraphics.api.text.CgFontVariantEmoji;
import com.crystalgui.style.sheet.FontPalettes;
import com.crystalgui.ui.box.SelectionPaint;
import com.crystalgui.ui.service.FrameScheduler;
import com.crystalgui.render.effect.CssEffects;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.widget.composite.emoji.EmojiShortcodeTyping;
import com.crystalgui.widget.composite.emoji.EmojiPicker;
import com.crystalgui.widget.composite.emoji.EmojiCommands;
import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgui.core.data.DataProvider;
import com.crystalgui.core.data.DataKey;
import com.crystalgui.ui.data.UiDataKeys;
import com.crystalgui.core.data.ClipboardActions;
import com.crystalgui.core.command.ClipboardCommands;
import com.crystalgui.core.command.Commands;
import com.crystalgui.widget.overlay.ContextMenu;
import com.crystalgui.text.Graphemes;
import com.crystalgui.ui.service.Input;
import com.crystalgraphics.api.font.CgFontFamily;
import com.crystalgraphics.api.font.CgFontMetrics;
import com.crystalgraphics.api.emoji.CgEmojiPacks;
import com.crystalgraphics.api.emoji.CgEmojiTokens;
import com.crystalgraphics.api.text.CgTextLayout;
import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgraphics.platform.input.CgModifiers;
import com.crystalgraphics.text.render.CgTextDraw;
import com.crystalgui.core.property.Property;
import com.crystalgui.core.signal.Connection;
import com.crystalgui.core.signal.Signal;
import com.crystalgui.render.CgUiPaintContext;
import com.crystalgui.render.text.ElementFont;
import com.crystalgui.render.text.CssTextStyle;
import com.crystalgui.style.PseudoClasses;
import com.crystalgui.style.property.visual.text.LineHeightValue;
import com.crystalgui.text.PageWords;
import com.crystalgui.ui.contract.Event;
import com.crystalgui.ui.contract.State;
import com.crystalgui.ui.contract.StateTypes;
import com.crystalgui.ui.contract.WidgetContract;
import com.crystalgui.ui.contract.WidgetContracts;
import com.crystalgui.core.undo.Edit;
import com.crystalgui.core.undo.UndoStack;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.event.CompositionEvent;
import com.crystalgui.ui.event.FocusEvent;
import com.crystalgui.ui.event.KeyboardEvent;
import com.crystalgui.ui.event.MouseEvent;
import com.crystalgui.ui.input.FocusPolicy;
import javax.annotation.Nullable;
import org.joml.Vector2f;
import org.joml.Vector3f;

import com.crystalgui.render.InkOverflow;
import com.crystalgui.ui.box.Box;
import dev.vfyjxf.taffy.geometry.FloatRect;
import com.crystalgui.ui.box.Measurable;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.service.Drag;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/**
 * A single-line editable text field.
 *
 * <h3>Two strings, not one</h3>
 * <p>{@link #getText()} is the raw box contents — whatever has been typed, valid or not.
 * {@link #getValue()} is the published value, and it is a bindable {@link Property}. They differ
 * while an edit is in flight, which is the whole point: you have to be able to type {@code "-"} on
 * the way to {@code "-5"} without {@code "-"} reaching whatever is bound to the field.</p>
 *
 * <p>When the raw text is published is governed by {@link UpdateMode}, which defaults to
 * {@link UpdateMode#ON_COMMIT} — Enter, blur, or an explicit {@link #commit()}.</p>
 *
 * <h3>Caret geometry</h3>
 * <p>Positions come from measuring <em>substrings</em> — {@code width(text.substring(0, i))} — not
 * from glyph or cluster data. That keeps every index in Java's own UTF-16 terms and avoids the
 * UTF-8 byte offsets {@code CgShapedRun.clusterIds()} would drag in. The widths for every caret
 * position are measured once per text change into {@link #prefixWidths}, so typing and clicking are
 * array lookups rather than re-shaping.</p>
 *
 * <p><b>Known approximation.</b> The width of a prefix is not exactly the pen position of that glyph
 * in the fully-shaped string: kerning across the caret, or a ligature spanning it, can differ
 * slightly, and for a cursive script like Arabic it would be plainly wrong. For the Latin UI text
 * this is built for it is invisible. A complex-script field is the point to switch to
 * {@code clusterIds()}.</p>
 *
 * <h3>Validation</h3>
 * <p>Two layers with different powers, each of which the caller and the {@link Mode} contribute to
 * independently:</p>
 * <ol>
 *   <li><b>Keystroke</b> — {@link #setCharFilter}/{@link #setCharPattern} reject a character
 *       outright, so it never enters the text at all.</li>
 *   <li><b>Whole text</b> — {@link #setPattern}/{@link #setTextValidator}, plus number parsing and
 *       {@link #setRange}, mark the content {@code :invalid} without blocking editing.</li>
 * </ol>
 * <p>The caller's constraints and the mode's are <b>AND-ed</b>, never substituted: a filter is a
 * restriction, and restrictions compose. So {@code setMode(INTEGER).setCharFilter(...)} cannot
 * accidentally reopen the field to letters. The cost is that a contradictory pair — say
 * {@code setMode(INTEGER).setPattern("[a-z]+")} — is simply unsatisfiable; a caller who wants
 * complete control uses {@link Mode#STRING}.</p>
 */
public class TextField extends UIElement implements Measurable, DataProvider {

    public static final Name NAME = Name.of("textfield");

    /** Right-click: the clipboard, then the emoji picker. */
    private static final ContextMenu MENU = ContextMenu.builder()
            .item(ClipboardCommands.CUT).item(ClipboardCommands.COPY).item(ClipboardCommands.PASTE)
            .separator()
            .item(EmojiCommands.EMOJI);

    /** On a field with {@link #setEmojiButton} on: its right padding holds the button. */
    public static final String EMOJI_BUTTON_STATE = "has-emoji-button";

    public static final State<TextField, Mode> MODE =
            State.of("mode", StateTypes.enumOf(Mode.class), TextField::getMode, TextField::setMode, Mode.STRING)
                    .describedAs("What the field accepts: any text, or a whole or decimal number.");

    public static final State<TextField, UpdateMode> UPDATE_MODE =
            State.of("updateMode", StateTypes.enumOf(UpdateMode.class),
                    TextField::getUpdateMode, TextField::setUpdateMode, UpdateMode.ON_COMMIT)
                    .describedAs("When a change counts: every keystroke, or only on Enter or leaving the field.");

    public static final State<TextField, String> PLACEHOLDER =
            State.<TextField, String>of("placeholder", StateTypes.STRING,
                            TextField::getPlaceholder, TextField::setPlaceholder, "")
                    .omittedWhen("")
                    .describedAs("The hint shown while the field is empty and focused.");

    public static final State<TextField, String> TEXT =
            State.<TextField, String>of("text", StateTypes.STRING,
                            TextField::getText, TextField::setText, "")
                    .omittedWhen("")
                    .describedAs("The text in the field.");

    /**
     * The value as PARSED by the mode, written and never read back.
     *
     * <p>Derived from {@link #TEXT}, so applying it would be applying the same thing twice -- the
     * hand-written pair wrote it and did not read it either, which is easy to mistake for an
     * oversight. It travels because a server reading a numeric field wants the number rather than the
     * string the user is halfway through typing.</p>
     */
    public static final State<TextField, String> VALUE =
            State.<TextField, String>of("value", StateTypes.STRING,
                            TextField::getValue, (field, ignored) -> { }, "")
                    .backedBy(field -> field.value)
                    .omittedWhen("")
                    .describedAs("The text as the mode reads it. Set Text instead: this one is only reported.");

    /** Every change to the text, valid or not: each keystroke, a paste, {@link #setText}. */
    public static final Event<TextField, String> TEXT_CHANGED = Event.<TextField, String>of("text", (field, sink) -> field.onTextChanged.connect(sink::accept));

    /**
     * The edit was MEANT -- Enter, or focus leaving the field.
     *
     * <p>The pair with {@link #TEXT_CHANGED}: a running view of an edit, and the edit the user means.</p>
     */
    public static final Event<TextField, String> COMMITTED = Event.<TextField, String>of("commit", (field, sink) -> field.onSubmit.connect(sink::accept));

    /** Mode first: it decides how the text is parsed, so text applied before it is parsed by the old one. */
    public static final WidgetContract<TextField> CONTRACT = WidgetContracts.register(
            WidgetContract.of(TextField.class, "textfield")
                    .state(MODE)
                    .state(UPDATE_MODE)
                    .state(PLACEHOLDER)
                    .state(TEXT)
                    .state(VALUE)
                    .event(TEXT_CHANGED)
                    .event(COMMITTED)
                    .primary(TEXT)
                    .build());

    /** What the content is expected to be. Drives parsing, the auto-constraints and {@code :invalid}. */
    public enum Mode {
        STRING,
        INTEGER,
        LONG,
        FLOAT,
        DOUBLE;

        public boolean isNumber() {
            return this != STRING;
        }
    }

    /** When edits are published to {@link #value}. */
    public enum UpdateMode {
        /** Every accepted keystroke that leaves the field valid updates the value. */
        IMMEDIATE,
        /** Only Enter, blur, or an explicit {@link #commit()} updates the value. The default. */
        ON_COMMIT
    }

    /**
     * The published value — bindable. <b>Not</b> the raw box contents; see {@link #getText()}.
     *
     * <p>Only ever assigned from {@link #commit()}, and only with an already-final string. Do not
     * normalise or clamp inside a {@code value.changed} listener: {@link Property#set} silently
     * drops a re-entrant {@code set} made from within its own emit, so such a listener would appear
     * to work and then quietly do nothing.</p>
     */
    public final Property<String> value = new Property<>("");

    /** Enter was pressed. Fires after the commit, carrying the committed value. */
    public final Signal.Value<String> onSubmit = new Signal.Value<>();

    /**
     * The box's text changed — every keystroke, paste and {@code setText}, carrying {@link #getText()}.
     *
     * <p>Whatever the {@link UpdateMode}, and never a commit: {@link #value} still moves only when the mode
     * says. For checking what is being typed without publishing it.</p>
     *
     * <pre>{@code
     * field.onTextChanged.connect(text -> field.setConflicting(siblingHas(text)));
     * }</pre>
     */
    public final Signal.Value<String> onTextChanged = new Signal.Value<>();

    /**
     * On the field while its text names something that already exists — a rename onto a sibling's name. Not
     * {@code :invalid}: the text is well-formed and still commits, which is what lets the owner offer a free
     * name instead. @see #setConflicting
     */
    public static final String CONFLICT_STATE = "conflict";

    /** Exactly what's in the box, valid or not. */
    private String text = "";
    private String placeholder = "";

    /** Caret and selection anchor, as UTF-16 indices into {@link #text}. Equal = no selection. */
    private int caret = 0;
    private int selectionAnchor = 0;

    /** Horizontal scroll, in logical px, keeping the caret in view on a too-long string. */
    private float displayOffset = 0f;

    /** Where an input method's run in progress starts in {@link #text}, or -1; and its length. */
    private int compositionStart = -1;
    /** What the user typed here, for {@code Mod+Z}. A value set or committed from outside forgets it. */
    private final UndoStack history = new UndoStack();
    private int compositionLength;

    /** The caret's line box as last painted, in this field's space: x, y, height. Null until then. */
    @Nullable
    private float[] paintedCaret;

    /** {@code prefixWidths[i]} = rendered width of {@code text.substring(0, i)}. */
    private float[] prefixWidths = {0f};
    private CgFontVariantEmoji measuredVariant;
    private String measuredText = null;
    private FontWeight measuredWeight;
    private float measuredSpacing, measuredWordSpacing;
    private FontStyle measuredSlant;
    private float measuredFontSize = -1f;
    /** The packs {@link #prefixWidths} were measured against: 0 where the text can hold no token. */
    private int measuredPacks;
    private final FrameScheduler.StoppingHook packWatch = (delta, self) -> { if (!watchPacks()) self.disconnect(); };

    private UpdateMode updateMode = UpdateMode.ON_COMMIT;
    /** Guards the two-way sync between {@link #value} and {@link #text} from feeding back on itself. */
    private boolean pushingToText = false;

    private Mode mode = Mode.STRING;
    private double min = -Double.MAX_VALUE;
    private double max = Double.MAX_VALUE;
    private double step = 1d;
    private boolean invalid = false;

    // Caller-supplied constraints. Null means "unset" — kept SEPARATE from the mode-derived ones
    // below so that setMode/setRange re-deriving theirs can never silently wipe the caller's.
    private Predicate<Character> userCharFilter = null;
    private Predicate<String> userTextValidator = null;
    private Pattern userCharPattern = null;
    private Pattern userPattern = null;
    /** HTML's {@code maxlength}. Negative means unlimited, which is the default. */
    private int maxLength = -1;
    /** Discord's {@code :sob:} shortcodes; null where {@link #setEmojiShortcodes} turned them off. */
    @Nullable
    private EmojiShortcodeTyping shortcodes = new EmojiShortcodeTyping(shortcodeHost());
    /** Built on first open. */
    @Nullable
    private EmojiPicker emojiPicker;
    private boolean emojiButton;

    // Derived from mode + range by applyModeConstraints(). Never written by a setter.
    private Predicate<Character> modeCharFilter = c -> true;
    private Pattern modePattern = null;

    /** Half-period. 0.53s is what Windows and Chrome use. */
    private static final float DEFAULT_BLINK_SECONDS = 0.53f;
    private float blinkSeconds = DEFAULT_BLINK_SECONDS;
    /** Flips the caret each half-period while it has focus; restarted, solid, by every caret move. */
    private Connection blinkTimer = Connection.DISCONNECTED;
    private boolean blinking;
    private boolean caretVisible = true;

    /** Its right-click menu names these, and Mod+E finds its picker through them. */
    @Override
    protected void registerCommands(Commands registry) {
        ClipboardCommands.register();
        EmojiCommands.register();
    }

    public TextField() {
        super(NAME);
        // As wide as its text, until a sheet says `field-sizing: fixed`
        StyleGroup.defaultPipeline(getStyle().getGeneralGroup(),
                g -> g.set(StylePropertyRegistry.FIELD_SIZING, FieldSizing.CONTENT));
        setFocusPolicy(FocusPolicy.CLICK);
        ContextMenu.attach(this, Commands.process(), pressed -> MENU);

        // An external change to the bound value has to reach the visible box. commit() sets
        // pushingToText around its own write so this doesn't fight it; the pattern (and the flag)
        // mirror ScrollerView.syncing.
        value.changed.connect((oldValue, newValue) -> {
            if (pushingToText) return;
            pushingToText = true;
            try {
                String next = newValue == null ? "" : newValue;
                writeRaw(next, next.length(), false);
            } finally {
                pushingToText = false;
            }
        });

        installDrops();
        this.events.getGroup(MouseEvent.Down.class).connect(event -> {
            if (!isEnabled()) return;
            if (shortcodes != null) shortcodes.hide();
            // A RIGHT PRESS KEEPS THE SELECTION, as a browser's does, so the menu it opens can copy it
            if (event.getButtonId() != CgMouseCodes.LEFT_BUTTON) return;
            float localX = lineXAt(event.getPosition().x(), event.getPosition().y());
            if (emojiButton && hasEmojiShortcodes() && onEmojiButton(localX)) {
                event.preventDefault();
                // A TOGGLE: open, a press on it closes, and light dismiss spares a picker opened by this same press
                if (emojiPicker().isOpen()) emojiPicker().hide();
                else emojiPicker().openPicker();
                return;
            }
            // A PRESS BACK IN THE FIELD CLOSES ITS PICKER: light dismiss spares the widget it was opened for
            if (emojiPicker != null && emojiPicker.isOpen()) emojiPicker.hide();
            int index = indexAt(localX);
            UserSelect select = UserSelects.editable(this);
            if (select == UserSelect.ALL) {
                selectAll();
                return;
            }
            // Still a caret to type at, with nothing for the pointer to select
            if (select == UserSelect.NONE) {
                moveCaret(index, false);
                return;
            }
            if (event.getDetail() >= 2) {
                selectWordAt(index);
                return;
            }
            moveCaret(index, CgModifiers.hasShift(currentModifiers()));

            // Drag-select. The press has already placed the caret, which becomes the anchor; every
            // drag update just re-runs click-to-caret with select=true so the selection grows from it.
            // Coordinates arrive already converted to this element's local space.
            var window = document();
            if (window == null) return;
            Drag.start(this,
                    event.getPosition().x(), event.getPosition().y(),
                    (mouseX, mouseY, startX, startY, dx, dy) -> moveCaret(indexAt(alongLine(mouseX, mouseY)), true));
        });

        this.events.getGroup(KeyboardEvent.Down.class).attachListener((el, event) -> {
            if (!isEnabled()) return;
            // Control keys first; anything they don't claim is treated as a typed character. Without
            // this second half the field is completely unwritable — handleKey returns false for every
            // printable key and nothing else was consuming the character.
            if (shortcodes != null && shortcodes.handle(event.getKeyCode())) {
                event.stopPropagation();
                return;
            }
            if (handleKey(event.getKeyCode(), event.getModifiers())) {
                if (shortcodes != null) shortcodes.refresh();
                event.stopPropagation();
                return;
            }
            // Ctrl-combos that reach here (Ctrl+S and friends) carry a control character, which
            // insertChar rejects anyway, but bailing early keeps them from being swallowed.
            if (CgModifiers.hasCtrl(event.getModifiers())) return;
            // ALT TOO, and for the same reason. Alt+W is a chord; typed into a field it inserted a "w" AND
            // consumed the event, so the keymap -- which resolves after dispatch and only if nothing
            // stopped it -- never saw the binding. Every Alt shortcut in the application was therefore dead
            // exactly where its own tooltip said to press it.
            if (CgModifiers.hasAlt(event.getModifiers())) return;
            char typed = event.getCharacter();
            if (typed != '\0' && !Character.isISOControl(typed)) {
                // A COMMIT: the run in progress gives way to the characters that finish it.
                dropCompositionRun();
                insertChar(typed);
                if (shortcodes != null) shortcodes.typed(typed);
                event.stopPropagation();
            }
        }, false, false);

        this.events.getGroup(CompositionEvent.class).attachListener((el, event) -> {
            if (!isEnabled()) return;
            compose(event.getText(), event.getCaret());
            event.stopPropagation();
        }, false, false);

        // Wheel-to-step, like a browser's number input. Gated on FOCUS so a wheel passing over a
        // field inside a scrolling list doesn't silently rewrite a value the user never touched —
        // the same reason browsers require focus for this.
        this.events.getGroup(MouseEvent.Scroll.class).connect(event -> {
            if (!isFocused()) return;
            // NEGATED on purpose. getScroll() uses the SCROLLING convention — positive means "further
            // down the document", so a wheel push away from you arrives negative. A value spinner uses
            // the opposite convention: wheel up means MORE. Passing the raw sign through here would
            // make the field count down when you scroll up.
            if (stepBy(-Math.round(event.getScroll()))) event.stopPropagation();
        });

        // The first widget in the codebase to listen to its own focus. On a CLICK the Focus event is
        // emitted BEFORE MouseEvent.Down, so caret-to-end lands first and click-to-caret then
        // overrides it: Tab arrives at the end, a click arrives where you clicked.
        this.events.getGroup(FocusEvent.Focus.class).attachListener((el, event) -> {
            moveCaret(text.length(), false);
            blinking = true;
            resetBlink();
        }, false, false);

        this.events.getGroup(FocusEvent.Blur.class).attachListener((el, event) -> {
            // NOTE: isFocused() is ALREADY false here — emitAndLoseFocus clears it before emitting.
            // Do not gate this on focus state.
            commit();
            blinking = false;
            resetBlink();
            if (shortcodes != null) shortcodes.hide();
        }, false, false);
    }

    /** Space and Enter must arrive as characters, not as a synthesized click. */
    @Override
    public boolean consumesTextInput() {
        return isEnabled();
    }

    /** Drives {@code :blank}, so a theme can style the placeholder without any engine support. */
    @Override
    public boolean isBlank() {
        return text.isEmpty();
    }

    /** Drives {@code :invalid}. */
    @Override
    public boolean isInvalid() {
        return invalid || super.isInvalid();
    }

    /** Every field checks what's typed into it, so it's always {@code :valid} or {@code :invalid}. */
    @Override
    public boolean checksInput() {
        return true;
    }

    /** {@code :read-write} while enabled, {@code :read-only} while disabled. */
    @Override
    public boolean isReadWrite() {
        return isEnabled();
    }

    /**
     * {@code :placeholder-shown}: empty, with a hint. True with or without focus, though the hint is only drawn while
     * focused unless {@link #setPlaceholderShownUnfocused}: style the drawn hint with
     * {@code textfield:placeholder-shown:focus}.
     */
    @Override
    public boolean isPlaceholderShown() {
        return text.isEmpty() && !placeholder.isEmpty();
    }

    // ── Value ───────────────────────────────────────────────────────────────

    /** Exactly what's in the box, including content that doesn't currently validate. */
    public String getText() {
        return text;
    }

    /** The published value — what a binding sees. Updated per {@link UpdateMode}. */
    public String getValue() {
        return value.get();
    }

    /**
     * Whether what is in the box differs from what was published: typed and not yet entered, or not yet
     * valid. A host pushing live values into the field leaves it alone while this holds.
     */
    public boolean hasPendingEdit() {
        return !text.equals(value.get());
    }

    /**
     * Programmatic, authoritative assignment: shows {@code newText} and publishes it if it validates.
     *
     * <p>Unlike {@link #commit()} this never clamps and never reverts — setting {@code "50"} on a
     * 0..10 field leaves {@code "50"} on screen and merely marks it {@code :invalid}. Rewriting what
     * a caller explicitly asked for would be a surprise; rewriting what a <em>user</em> typed, at the
     * moment they finish, is not.</p>
     */
    public TextField setText(String newText) {
        String next = newText == null ? "" : newText;
        if (!next.equals(text)) {
            // Caret to the END, as assigning to a browser input's .value does. Clamping the old
            // caret instead leaves it at 0 for the common set-then-type case, so the next keystroke
            // lands in front of the text you just installed.
            history.clear();
            writeRaw(next, next.length(), true);
        }
        publishIfValid();
        return this;
    }

    public String getPlaceholder() {
        return placeholder;
    }

    /** Half-strength, alpha kept — a hint should read as one without needing a colour of its own. */
    /** {@code ::placeholder}'s {@code color}, else the field's own at half strength. */
    private int placeholderColor(int own) {
        if (document() == null) return dim(own);
        return document().styles().highlightStyle(this, "placeholder").get(StylePropertyRegistry.COLOR, dim(own));
    }

    int selectionFill() {
        return SelectionPaint.background(this);
    }

    /** {@code ::selection}'s {@code color}, else {@code own}. */
    int selectionText(int own) {
        if (document() == null) return own;
        return document().styles().highlightStyle(this, "selection").get(StylePropertyRegistry.COLOR, own);
    }

    private static int dim(int argb) {
        int a = (argb >>> 24) & 0xFF;
        int r = ((argb >> 16) & 0xFF) / 2;
        int g = ((argb >> 8) & 0xFF) / 2;
        int b = (argb & 0xFF) / 2;
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public TextField setPlaceholder(String placeholder) {
        String next = placeholder == null ? "" : placeholder;
        if (next.equals(this.placeholder)) return this;
        this.placeholder = next;
        repaint();
        invalidateStateMatch(PseudoClasses.PLACEHOLDER_SHOWN);
        onStyleChanged();
        // Contracted state. Without this a server setting a placeholder after the window opened wrote
        // it into its own copy and nowhere else -- and an empty placeholder looks like a design choice.
        notifyStateChanged();
        return this;
    }

    /** Convenience over {@code value.changed}, matching every other widget's listener convention. */
    public TextField attachListener(Signal.Value.Listener<String> action) {
        value.changed.connect((oldValue, newValue) -> action.accept(newValue));
        return this;
    }

    public UpdateMode getUpdateMode() {
        return updateMode;
    }

    public TextField setUpdateMode(UpdateMode updateMode) {
        UpdateMode next = updateMode == null ? UpdateMode.ON_COMMIT : updateMode;
        if (next == this.updateMode) return this;
        this.updateMode = next;
        if (this.updateMode == UpdateMode.IMMEDIATE) publishIfValid();
        notifyStateChanged();
        return this;
    }

    /**
     * Publishes the current text, fixing it up first — this is the "user finished editing" path.
     *
     * <p>Out-of-range numbers are clamped and content that cannot be published at all reverts to the
     * last value, so the box never shows something that isn't the value. Both only ever happen here,
     * never mid-typing: clamping while someone types would fight them (deleting a digit from "10"
     * would snap it back).</p>
     *
     * @return whether the value actually changed
     */
    public boolean commit() {
        String candidate = text;
        if (!passesTextLayers(candidate)) {
            revertToValue();
            return false;
        }
        if (mode.isNumber()) {
            Double parsed = parseNumber(candidate);
            if (parsed == null) {          // "", a lone "-", "7x" — nothing publishable
                revertToValue();
                return false;
            }
            candidate = formatNumber(Math.max(min, Math.min(max, parsed)));
        }
        boolean published = publish(candidate);
        // Committed, the change is the document's to undo
        if (published) history.clear();
        if (!candidate.equals(text)) writeRaw(candidate, candidate.length(), false);
        else revalidate();
        return published;
    }

    /** The IMMEDIATE / setText path: publish when valid, otherwise leave the text alone. */
    private void publishIfValid() {
        if (!invalid) publish(text);
    }

    private boolean publish(String candidate) {
        if (candidate.equals(value.get())) return false;
        pushingToText = true;
        try {
            value.set(candidate);
        } finally {
            pushingToText = false;
        }
        return true;
    }

    private void revertToValue() {
        String published = value.get();
        history.clear();
        if (!published.equals(text)) writeRaw(published, published.length(), false);
        else revalidate();
    }

    /** Parsed value for a number field, or {@code fallback} if the published value doesn't parse. */
    public double getNumber(double fallback) {
        Double parsed = parseNumber(value.get());
        return parsed == null ? fallback : parsed;
    }

    // ── Constraints ─────────────────────────────────────────────────────────

    public Mode getMode() {
        return mode;
    }

    /** Also installs this mode's own keystroke filter and format pattern — see {@link Mode}. */
    public TextField setMode(Mode mode) {
        Mode next = mode == null ? Mode.STRING : mode;
        if (next == this.mode) return this;
        this.mode = next;
        applyModeConstraints();
        revalidate();
        // BEFORE the text, on the far side: the contract declares mode first, so a field arriving with
        // a new mode parses its text with that one rather than the old.
        notifyStateChanged();
        return this;
    }

    /** Rejects individual keystrokes — a rejected character never enters the text at all. */
    /**
     * Caps how many characters may be <em>entered</em>, HTML's {@code maxlength}. Negative is unlimited.
     *
     * <p><b>Entered, not held.</b> {@link #setText} is deliberately exempt, exactly as the web's
     * {@code maxlength} constrains typing and pasting but not assignment to {@code .value}. A widget
     * that formats its own field — a colour channel writing {@code "0.690"}, a spinner writing a
     * clamped bound — must be able to put back whatever it computed, and a limit that fought its owner
     * would truncate the very value it was trying to display.</p>
     *
     * <p>Applied at {@link #insert}, which is the single point both typing and pasting funnel through,
     * so a paste is truncated to fit rather than refused whole — the same as every browser.</p>
     */
    /**
     * Cuts an arriving string to what this field would have let a user type.
     *
     * <p>A client cannot type past {@code maxLength}, so a longer string did not come from typing. Cut
     * rather than refused: the truncation is a value the user COULD have produced, so the handler runs
     * and the model stays sane.</p>
     */
    String truncateToMaxLength(@Nullable String text) {
        if (text == null) return "";
        return maxLength >= 0 && text.length() > maxLength ? cut(text, maxLength) : text;
    }

    /** {@code s}'s first {@code length} chars, one fewer where that would split an emoji's surrogate pair. */
    private static String cut(String s, int length) {
        length = CgEmojiTokens.snap(s, length);
        return s.substring(0, length > 0 && Character.isHighSurrogate(s.charAt(length - 1)) ? length - 1 : length);
    }

    public TextField setMaxLength(int maxLength) {
        this.maxLength = maxLength;
        return this;
    }

    public int getMaxLength() {
        return maxLength;
    }

    public TextField setCharFilter(Predicate<Character> charFilter) {
        this.userCharFilter = charFilter;
        return this;
    }

    /** Keystroke filtering as a regex, full-matched against the single character. */
    public TextField setCharPattern(String regex) {
        this.userCharPattern = regex == null ? null : Pattern.compile(regex);
        return this;
    }

    /**
     * Marks the text as naming something that already exists — drawn by {@link #CONFLICT_STATE}.
     *
     * <pre>{@code
     * field.onTextChanged.connect(text -> field.setConflicting(siblingHas(text)));
     * }</pre>
     */
    public TextField setConflicting(boolean conflicting) {
        if (conflicting != hasState(CONFLICT_STATE)) {
            setState(CONFLICT_STATE, conflicting);
        }
        return this;
    }

    public boolean isConflicting() {
        return hasState(CONFLICT_STATE);
    }

    /** Marks the whole value invalid without preventing editing. */
    public TextField setTextValidator(Predicate<String> textValidator) {
        this.userTextValidator = textValidator;
        revalidate();
        return this;
    }

    /** Format checking as a regex, full-matched against the whole text. Marks {@code :invalid} only. */
    public TextField setPattern(String regex) {
        return setPattern(regex == null ? null : Pattern.compile(regex));
    }

    public TextField setPattern(Pattern pattern) {
        this.userPattern = pattern;
        revalidate();
        return this;
    }

    public Pattern getPattern() {
        return userPattern;
    }

    public double getStep() {
        return step;
    }

    /** How far one wheel notch moves a number field. Ignored by {@link Mode#STRING}. */
    public TextField setStep(double step) {
        this.step = Math.abs(step);
        return this;
    }

    /**
     * Nudges a number field by {@code notches * step}, clamped to the range.
     *
     * <p>Publishes straight away regardless of {@link UpdateMode}: a wheel notch is a complete
     * gesture, not a half-typed value, so there is nothing to wait for. Starts from the published
     * value when the box holds something unparseable, and from {@code 0} (or the nearest bound) when
     * there is nothing to start from at all — so the wheel works on an empty field.</p>
     *
     * @return whether anything moved
     */
    public boolean stepBy(int notches) {
        if (!isEnabled() || !mode.isNumber() || notches == 0 || step == 0d) return false;

        Double base = parseNumber(text);
        if (base == null) base = parseNumber(value.get());
        if (base == null) base = Math.max(min, Math.min(max, 0d));

        double next = Math.max(min, Math.min(max, base + notches * step));
        String formatted = formatNumber(next);
        if (formatted.equals(text)) return false;

        writeRaw(formatted, formatted.length(), true);
        return true;
    }

    /** Numeric bounds, clamped on {@link #commit()}. Only meaningful for a number {@link Mode}. */
    public TextField setRange(double min, double max) {
        this.min = Math.min(min, max);
        this.max = Math.max(min, max);
        applyModeConstraints();   // a non-negative range makes '-' unwelcome at the keystroke
        revalidate();
        return this;
    }

    /**
     * Derives this mode's constraints. Called from BOTH {@link #setMode} and {@link #setRange}, so
     * the two are order-independent.
     *
     * <p>The patterns are deliberately looser than "is a valid number": {@code "-"}, {@code "1."},
     * {@code "1e"} and {@code "1e-"} all match, because every one of them is a real intermediate
     * state on the way to a number and must stay typable. The strict judge is
     * {@link #parseNumber} plus the range, in {@link #revalidate}.</p>
     */
    private void applyModeConstraints() {
        switch (mode) {
            case INTEGER, LONG -> {
                modePattern = INTEGER_PATTERN;
                modeCharFilter = c -> Character.isDigit(c) || (c == '-' && min < 0);
            }
            case FLOAT, DOUBLE -> {
                modePattern = DECIMAL_PATTERN;
                // '+'/'-' stay allowed regardless of the range: they are also exponent signs, and
                // "1e-5" is positive.
                modeCharFilter = c -> Character.isDigit(c)
                        || c == '.' || c == 'e' || c == 'E' || c == '-' || c == '+';
            }
            default -> {
                modePattern = null;
                modeCharFilter = c -> true;
            }
        }
    }

    /** Keystroke test — the mode's filter AND the caller's, both of which may reject. */
    private boolean acceptsChar(char c) {
        if (!modeCharFilter.test(c)) return false;
        if (userCharPattern != null && !userCharPattern.matcher(String.valueOf(c)).matches()) return false;
        return userCharFilter == null || userCharFilter.test(c);
    }

    /** Whole-text test, excluding number parsing and range (which {@link #revalidate} adds). */
    private boolean passesTextLayers(String s) {
        if (modePattern != null && !modePattern.matcher(s).matches()) return false;
        if (userPattern != null && !userPattern.matcher(s).matches()) return false;
        return userTextValidator == null || userTextValidator.test(s);
    }

    /**
     * Recomputes {@code :invalid}. Deliberately does NOT publish and does NOT rewrite the text —
     * so reconfiguring the field (mode, range, pattern, validator) can never emit a value change as
     * a side effect of a call that was only ever about configuration.
     */
    private void revalidate() {
        boolean ok = passesTextLayers(text);
        if (ok && mode.isNumber()) {
            Double parsed = parseNumber(text);
            // Empty, or a lone "-"/"." on the way to a real number, is incomplete rather than wrong.
            ok = parsed != null && parsed >= min && parsed <= max;
        }
        this.invalid = !ok;
    }

    private Double parseNumber(String s) {
        if (s.isEmpty()) return null;
        try {
            return switch (mode) {
                case INTEGER -> (double) Integer.parseInt(s);
                case LONG -> (double) Long.parseLong(s);
                case FLOAT -> (double) Float.parseFloat(s);
                case DOUBLE -> Double.parseDouble(s);
                case STRING -> null;
            };
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String formatNumber(double v) {
        return switch (mode) {
            case INTEGER -> Integer.toString((int) v);
            case LONG -> Long.toString((long) v);
            case FLOAT -> Float.toString((float) v);
            case DOUBLE -> Double.toString(v);
            case STRING -> text;
        };
    }

    private static final Pattern INTEGER_PATTERN = Pattern.compile("-?\\d*");
    private static final Pattern DECIMAL_PATTERN = Pattern.compile("[-+]?\\d*\\.?\\d*(?:[eE][-+]?\\d*)?");

    // ── Caret / selection ───────────────────────────────────────────────────

    public int getCaret() {
        return caret;
    }

    public boolean hasSelection() {
        return caret != selectionAnchor;
    }

    /** Selects everything, as Ctrl+A does. The keyboard path existed; a programmatic one did not. */
    public TextField selectAll() {
        selectionAnchor = 0;
        caret = text.length();
        resetBlink();
        onStyleChanged();
        return this;
    }

    /**
     * Selects {@code [start, end)}, leaving the caret at {@code end}.
     *
     * <p>{@link #selectAll} is the special case, and the reason the general one is wanted is inline
     * rename: F2 selects a filename's <b>stem</b> and not its extension, because the extension is almost
     * never what is being changed and selecting it means the first keystroke destroys it. Every file
     * manager does this and none of them can with select-all alone.</p>
     *
     * <p>Clamped rather than refused. A caller computing an offset from a string — the last dot in a name
     * — is one rename away from an index past the end, and throwing there would take the widget down for
     * something with an obvious right answer.</p>
     */
    public TextField setSelection(int start, int end) {
        int limit = text.length();
        this.selectionAnchor = Math.max(0, Math.min(limit, start));
        this.caret = Math.max(0, Math.min(limit, end));
        resetBlink();
        onStyleChanged();
        return this;
    }

    /** Drops any selection, leaving the caret where it is. */
    public TextField clearSelection() {
        selectionAnchor = caret;
        repaint();
        onStyleChanged();
        return this;
    }

    public int getSelectionStart() {
        return Math.min(caret, selectionAnchor);
    }

    public int getSelectionEnd() {
        return Math.max(caret, selectionAnchor);
    }

    public String getSelectedText() {
        return text.substring(getSelectionStart(), getSelectionEnd());
    }

    /** Moves the caret, extending the selection when {@code select} — i.e. shift is held. */
    private void moveCaret(int index, boolean select) {
        this.caret = Math.max(0, Math.min(text.length(), index));
        if (!select) this.selectionAnchor = caret;
        resetBlink();
        onStyleChanged();
    }

    /**
     * Steps one caret position, by GRAPHEME ({@link Graphemes}): an emoji, a family of them joined by ZWJs or a letter
     * and its accent is crossed in a single press, never leaving the caret inside it.
     */
    private int step(int index, int direction) {
        if (direction < 0 && index <= 0) return 0;
        if (direction > 0 && index >= text.length()) return text.length();
        // A pack emoji's token is one character
        for (CgEmojiTokens.Token t : CgEmojiTokens.find(text)) {
            if (direction < 0 && index > t.start() && index <= t.end()) return t.start();
            if (direction > 0 && index >= t.start() && index < t.end()) return t.end();
        }
        return direction < 0 ? Graphemes.previous(text, index) : Graphemes.next(text, index);
    }

    private void selectWordAt(int index) {
        int from = 0, to = text.length();
        // A pack emoji is a word of its own
        CgEmojiTokens.Token inside = null;
        for (CgEmojiTokens.Token t : CgEmojiTokens.find(text)) {
            if (index >= t.start() && index < t.end()) {
                inside = t;
            } else if (t.end() <= index) {
                from = Math.max(from, t.end());
            } else {
                to = Math.min(to, t.start());
            }
        }
        int[] word = inside != null ? new int[] {inside.start(), inside.end()}
                : PageWords.wordAt(text.substring(from, to), index - from);
        int at = inside != null ? 0 : from;
        this.selectionAnchor = at + word[0];
        this.caret = at + word[1];
        resetBlink();
        onStyleChanged();
    }

    /**
     * Draws this field as it looks while typed into — caret, placeholder, focus styling — without taking focus: a
     * picture of one, for a Library card or a style guide.
     *
     * <pre>{@code
     * card.append(new TextField().setPlaceholder("Type here").presentFocused());
     * }</pre>
     *
     * <p>Only the appearance, and the caret holds still. Nothing is focused, so no key reaches the field.</p>
     */
    public TextField presentFocused() {
        presentedFocused = true;
        forceState(PseudoClasses.FOCUS, true);
        return this;
    }

    /** @see #presentFocused */
    private boolean presentedFocused;

    /** Whether the placeholder shows while blurred too. @see #setPlaceholderShownUnfocused */
    private boolean placeholderShownUnfocused;

    /**
     * Shows the placeholder whether or not the field has focus — for a form field whose placeholder is an example
     * of what goes in it. A search box keeps the default, where an unfocused placeholder reads as a query.
     */
    public TextField setPlaceholderShownUnfocused(boolean shown) {
        if (placeholderShownUnfocused == shown) return this;
        placeholderShownUnfocused = shown;
        repaint();
        return this;
    }

    /** Whether this paints as focused: really focused, or presented so. */
    private boolean drawsFocused() {
        return presentedFocused || isFocused();
    }

    /** The packs changed under the text shown: measure and paint it again. */
    private boolean watchPacks() {
        if (measuredPacks == 0) return false;
        if (CgEmojiPacks.generation() != measuredPacks) {
            measuredText = null;
            markTreeDirty();
            repaint();
        }
        return true;
    }

    // ── Blink ───────────────────────────────────────────────────────────────

    /** Whether the caret is in its visible half of the blink. The headless-testable surface. */
    public boolean isCaretVisible() {
        return caretVisible;
    }

    /** Blink half-period in seconds. {@code 0} keeps the caret solid — motion sensitivity. */
    public TextField setCaretBlinkSeconds(float seconds) {
        this.blinkSeconds = Math.max(0f, seconds);
        resetBlink();
        return this;
    }

    /** Restarts the blink solid. Called from every caret movement and every text write, as browsers
     * do — a caret that blinks out from under you while you type is maddening. */
    private void resetBlink() {
        // Every write and caret move ends here: see paintsDynamically
        repaint();
        caretVisible = true;
        // One timer, replaced: a refocus within one frame, as a search tree's rows do, must not blink twice as fast
        blinkTimer.disconnect();
        UIDocument window = document();
        if (blinking && blinkSeconds > 0f && window != null) {
            blinkTimer = window.scheduler().repeat(this, blinkSeconds, this::blink);
        }
    }

    /** A half-period is over. Owned by this node, so leaving the tree and being frozen both hold it. */
    private void blink() {
        boolean shown = !isFocused()
                || computedStyle().get(StylePropertyRegistry.CARET_ANIMATION) == CaretAnimation.MANUAL || !caretVisible;
        if (shown == caretVisible) return;
        caretVisible = shown;
        repaint();
    }

    // ── Editing ─────────────────────────────────────────────────────────────

    /** Types one character, honouring the keystroke filters and replacing any selection. */
    public void insertChar(char c) {
        if (!isEnabled() || c == '\0' || Character.isISOControl(c)) return;
        if (!acceptsChar(c)) return;
        insert(String.valueOf(c));
    }

    /**
     * Whether typing Discord's emoji shortcodes works here: {@code :so} lists matching emoji under the caret, and a typed
     * {@code :sob:} becomes 😭. On by default; a field with suggestions of its own turns it off.
     *
     * <pre>{@code
     * new TextField().setEmojiShortcodes(false);   // a search box, where :hover is a query
     * }</pre>
     */
    public TextField setEmojiShortcodes(boolean on) {
        if (!on && shortcodes != null) shortcodes.hide();
        shortcodes = on ? (shortcodes != null ? shortcodes : new EmojiShortcodeTyping(shortcodeHost())) : null;
        repaint();
        return this;
    }

    public boolean hasEmojiShortcodes() {
        return shortcodes != null;
    }

    /**
     * Shows a 😀 button inside the field's right edge that opens the emoji picker, as Discord's message box has. Off by
     * default: {@code Mod+E} and the right-click menu's Emoji… open the picker from any field. For a chat box:
     *
     * <pre>{@code
     * new TextField().setEmojiButton(true);
     * }</pre>
     *
     * <p>The button sits in the right padding, which {@link #EMOJI_BUTTON_STATE} widens; a field with emoji turned off
     * ({@link #setEmojiShortcodes}) shows none.</p>
     */
    public TextField setEmojiButton(boolean on) {
        emojiButton = on;
        repaint();
        setState(EMOJI_BUTTON_STATE, on);
        return this;
    }

    public boolean hasEmojiButton() {
        return emojiButton;
    }

    /** This field's emoji picker, built on first use: what {@code Mod+E}, Emoji… and the button open. */
    public EmojiPicker emojiPicker() {
        if (emojiPicker == null) emojiPicker = new EmojiPicker(shortcodeHost());
        return emojiPicker;
    }

    /** Whether {@code localX} is on the emoji button: the right padding, where it is drawn. */
    private boolean onEmojiButton(float localX) {
        Box box = box();
        return box != null && localX >= lineWidth(box) - box.alongLines(box.padding()).right;
    }

    @Override
    public Object getData(DataKey<?> key) {
        if (key == UiDataKeys.CLIPBOARD) return clipboardActions;
        if (key == UiDataKeys.EMOJI_PICKER) return isEnabled() && hasEmojiShortcodes() ? emojiPicker() : null;
        return null;
    }

    /** Cut, copy and paste, for the keys and the menu alike. Paste goes through the keystroke filters too. */
    private final ClipboardActions clipboardActions = new ClipboardActions() {
        @Override public boolean canCut() { return isEnabled() && hasSelection(); }
        @Override public void cut() {
            if (!hasSelection()) return;
            UiClipboard.process().cut(TextField.this, getSelectedText(), () -> deleteSelectionOr(0));
        }
        @Override public boolean canCopy() { return hasSelection(); }
        @Override public void copy() {
            if (hasSelection()) UiClipboard.process().copy(TextField.this, getSelectedText());
        }
        @Override public boolean canPaste() { return isEnabled(); }
        @Override public void paste() {
            UiClipboard.process().paste(TextField.this, pasted -> insert(accepted(pasted)));
        }
    };

    /** What of {@code text} this one-line field takes. */
    private String accepted(String text) {
        StringBuilder kept = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (!Character.isISOControl(c) && acceptsChar(c)) kept.append(c);
        }
        return kept.toString();
    }

    /** Takes dragged text, or a file's path, where the pointer is. */
    private void installDrops() {
        events.getGroup(DragEvent.Over.class).connect(event -> {
            boolean takes = takesDrop(event);
            setState(TransferProvider.DROP_STATE, takes);
            if (!takes) return;
            moveCaret(indexAt(lineXAt(event.getPosition().x(), event.getPosition().y())), false);
            event.preventDefault();
        });
        events.getGroup(DragEvent.Leave.class).connect(event -> {
            if (event.getTarget() == this) setState(TransferProvider.DROP_STATE, false);
        });
        events.getGroup(DragEvent.Drop.class).connect(event -> {
            setState(TransferProvider.DROP_STATE, false);
            if (event.isDefaultPrevented() || !takesDrop(event)) return;
            event.preventDefault();
            var window = document();
            if (window != null) window.focus().requestFocus(this);
            moveCaret(indexAt(lineXAt(event.getPosition().x(), event.getPosition().y())), false);
            UiClipboard.process().drop(this, event.getPayload(), dropped -> insert(accepted(dropped)));
        });
    }

    private boolean takesDrop(DragEvent event) {
        if (!isEnabled()) return false;
        Object payload = event.getPayload();
        String text = TransferData.find(payload, String.class);
        if (text != null) return !accepted(text).isEmpty();
        return TransferData.find(payload, TransferFiles.class) != null;
    }

    /** This field to its shortcodes: its text and caret, a selection stopping them, the list under the field. */
    private EmojiShortcodeTyping.Host shortcodeHost() {
        return new EmojiShortcodeTyping.Host() {
            @Override public UIElement element() { return TextField.this; }
            @Override public CharSequence text() { return text; }
            @Override public int caret() { return caret; }
            @Override public boolean typesShortcodes(int offset) { return !hasSelection(); }
            @Override public void replace(int start, int end, String emoji) {
                editText(text.substring(0, start) + emoji + text.substring(end), start + emoji.length());
            }
        };
    }

    public void insert(String s) {
        if (!isEnabled() || s.isEmpty()) return;
        int start = getSelectionStart(), end = getSelectionEnd();
        if (maxLength >= 0) {
            // Room is measured against what SURVIVES this edit, so replacing a selection can insert as
            // much as it removes — a full-field select-and-retype has to keep working at the cap, and
            // measuring against the current length instead would wedge the field permanently once full.
            int room = maxLength - (text.length() - (end - start));
            if (room <= 0) return;
            if (s.length() > room) s = cut(s, room);
            if (s.isEmpty()) return;
        }
        editText(text.substring(0, start) + s + text.substring(end), start + s.length());
    }

    /** Deletes the selection, or one code point in {@code direction} when there isn't one. */
    /**
     * The offset one word away from the caret, by {@link PageWords}: a web page's words, not the code editor's.
     */
    private int wordBoundary(int direction) {
        // A pack emoji is a word: taken whole from either side, and never stopped inside
        if (direction < 0 && tokenEndingAt(caret) >= 0) return tokenEndingAt(caret);
        CgEmojiTokens.Token next = direction > 0 && caret < text.length() ? CgEmojiTokens.at(text, caret) : null;
        if (next != null) return next.end();
        int found = direction < 0 ? PageWords.previous(text, caret) : PageWords.next(text, caret);
        CgEmojiTokens.Token inside = CgEmojiTokens.containing(text, found);
        return inside == null ? found : direction < 0 ? inside.start() : inside.end();
    }

    /** Where the token ending at {@code index} starts, or -1 where none ends there. */
    private int tokenEndingAt(int index) {
        for (CgEmojiTokens.Token t : CgEmojiTokens.find(text)) {
            if (t.end() == index) return t.start();
        }
        return -1;
    }

    /**
     * Ctrl+Backspace / Ctrl+Delete.
     *
     * <p>A selection wins: with something selected these delete <em>it</em> and nothing more, which is
     * what every editor does — extending the removal past a deliberate selection would be destroying
     * more than the user pointed at.</p>
     */
    private void deleteToWordBoundary(int direction) {
        if (!isEnabled()) return;
        if (hasSelection()) {
            deleteSelectionOr(0);
            return;
        }
        int to = wordBoundary(direction);
        if (to == caret) return;
        int start = Math.min(caret, to), end = Math.max(caret, to);
        editText(text.substring(0, start) + text.substring(end), start);
    }

    private void deleteSelectionOr(int direction) {
        if (!isEnabled()) return;
        int start = getSelectionStart(), end = getSelectionEnd();
        if (start == end) {
            // Backspace takes an emoji sequence's last emoji, and an accent before its letter: VS Code's rule
            if (direction < 0) start = tokenEndingAt(start) >= 0 ? tokenEndingAt(start) : Graphemes.leftDeleteOffset(text, start);
            else end = step(end, 1);
            if (start == end) return; // at the edge, nothing to remove
        }
        editText(text.substring(0, start) + text.substring(end), start);
    }

    /**
     * Shows an input method's run in progress in the field, underlined. Each update replaces the last;
     * the committed characters then arrive as typing, filtered as usual, and drop the run first. A
     * selection is replaced when a run starts; an empty run ends it.
     */
    private void compose(String run, int caretInRun) {
        if (compositionStart < 0 || compositionStart + compositionLength > text.length()) {
            if (run.isEmpty()) {
                compositionStart = -1;
                return;
            }
            int start = getSelectionStart();
            if (hasSelection()) editText(text.substring(0, start) + text.substring(getSelectionEnd()), start);
            compositionStart = caret;
            compositionLength = 0;
        }
        int start = compositionStart;
        editText(text.substring(0, start) + run + text.substring(start + compositionLength),
                start + Math.min(caretInRun, run.length()));
        compositionLength = run.length();
        if (run.isEmpty()) compositionStart = -1;
    }

    /** Removes a run still in progress, before the characters that commit it are typed. */
    private void dropCompositionRun() {
        if (compositionStart < 0) return;
        int start = compositionStart;
        int end = Math.min(text.length(), start + compositionLength);
        compositionStart = -1;
        writeRaw(text.substring(0, start) + text.substring(end), start, false);
    }

    /** The caret's line box in surface pixels, where an input method opens its candidate list. */
    @Nullable
    @Override
    public float[] textInputArea() {
        Box self = box();
        float[] local = paintedCaret;
        if (self == null || local == null) return null;
        Vector2f from = self.fromLines(local[0], local[1]), to = self.fromLines(local[0], local[1] + local[2]);
        Vector3f top = new Vector3f(from.x, from.y, 0f).mulPosition(self.localToWorld());
        Vector3f bottom = new Vector3f(to.x, to.y, 0f).mulPosition(self.localToWorld());
        return new float[] { Math.min(top.x, bottom.x), Math.min(top.y, bottom.y),
                Math.max(1f, Math.abs(bottom.x - top.x)), Math.max(1f, Math.abs(bottom.y - top.y)) };
    }

    /**
     * Empties the field as the user would, so Ctrl+Z brings the text back. {@code setText("")} forgets it.
     *
     * <pre>{@code
     * clearButton.onMouseDown.connect(event -> field.erase());
     * }</pre>
     */
    public TextField erase() {
        editText("", 0);
        return this;
    }

    /**
     * The path every USER edit takes — and the reason {@link UpdateMode#ON_COMMIT} works at all.
     *
     * <p>Editing must not go through {@link #setText}: that is the programmatic path and publishes
     * immediately, so routing keystrokes through it would make every keystroke a commit and
     * {@code ON_COMMIT} a no-op.</p>
     */
    private void editText(String next, int newCaret) {
        if (next.equals(text)) {
            moveCaret(newCaret, false);
            return;
        }
        // An input method's run is not the user's text until it lands. Ahead of the write, so a listener that
        // replaces the text forgets this step with the rest
        if (compositionStart < 0) {
            history.push(new Typed(text, selectionAnchor, caret, next, Math.max(0, Math.min(next.length(), newCaret))));
        }
        writeRaw(next, newCaret, updateMode == UpdateMode.IMMEDIATE);
    }

    /** One change the user made. */
    private final class Typed implements Edit {

        private final String before, after;
        private final int anchorBefore, caretBefore, caretAfter;

        Typed(String before, int anchorBefore, int caretBefore, String after, int caretAfter) {
            this.before = before;
            this.anchorBefore = anchorBefore;
            this.caretBefore = caretBefore;
            this.after = after;
            this.caretAfter = caretAfter;
        }

        @Override
        public void apply() {
            writeRaw(after, caretAfter, updateMode == UpdateMode.IMMEDIATE);
        }

        @Override
        public void undo() {
            writeRaw(before, caretBefore, updateMode == UpdateMode.IMMEDIATE);
            setSelection(anchorBefore, caretBefore);
        }

        @Override
        public String label() {
            return "typing";
        }

        /** Characters typed one after another are one step, up to the space that ends a word. */
        @Override
        @Nullable
        public Edit mergeWith(Edit next) {
            if (!(next instanceof Typed typed) || !typedOne() || !typed.typedOne() || typed.caretBefore != caretAfter
                    || !typed.before.equals(after)) return null;
            if (Character.isWhitespace(typed.after.charAt(typed.caretBefore))
                    && !Character.isWhitespace(after.charAt(caretAfter - 1))) return null;
            return new Typed(before, anchorBefore, caretBefore, typed.after, typed.caretAfter);
        }

        /** Whether it only added text at a bare caret: typing, and not a deletion or a replacement. */
        private boolean typedOne() {
            int added = after.length() - before.length();
            return anchorBefore == caretBefore && added > 0 && caretAfter == caretBefore + added;
        }
    }

    /**
     * Lowest level: swaps the text and caret and invalidates everything derived from them. With {@code publishes}, a
     * valid text is the value before {@link #onTextChanged} hears of it, so a listener reads both alike.
     */
    private void writeRaw(String next, int newCaret, boolean publishes) {
        this.text = next;
        this.caret = Math.max(0, Math.min(next.length(), newCaret));
        this.selectionAnchor = this.caret;
        this.measuredText = null;   // force a re-measure of prefixWidths
        resetBlink();
        onStyleChanged();
        // Its width is the text's
        if (computedStyle().get(StylePropertyRegistry.FIELD_SIZING) == FieldSizing.CONTENT) markTreeDirty();
        invalidateStyleMatch();     // :blank, :placeholder-shown, :valid and :invalid may have flipped
        notifyStateChanged();
        revalidate();
        if (publishes) publishIfValid();
        onTextChanged.emit(next);
    }

    private int currentModifiers() {
        return Input.modifiersNow();
    }

    /** The keys {@link #handleKey} consumes beyond typing and caret movement, which {@code KeyClaims} covers. */
    @Override
    public boolean claimsKey(int key, char typed, int modifiers) {
        if (shortcodes != null && shortcodes.claims(key)) return true;
        if (CgModifiers.hasCtrl(modifiers)) {
            if (key == CgKeyCodes.KEY_Z) return CgModifiers.hasShift(modifiers) ? history.canRedo() : history.canUndo();
            if (key == CgKeyCodes.KEY_Y) return history.canRedo();
            switch (key) {
                case CgKeyCodes.KEY_A, CgKeyCodes.KEY_C, CgKeyCodes.KEY_X, CgKeyCodes.KEY_V, CgKeyCodes.KEY_BACK,
                     CgKeyCodes.KEY_DELETE, CgKeyCodes.KEY_LEFT, CgKeyCodes.KEY_RIGHT -> {
                    return true;
                }
                default -> { }
            }
        }
        if (key == CgKeyCodes.KEY_ESCAPE && !text.equals(value.get())) return true;
        return super.claimsKey(key, typed, modifiers);
    }

    /** @return whether the key was consumed. */
    private boolean handleKey(int key, int modifiers) {
        boolean shift = CgModifiers.hasShift(modifiers);
        boolean ctrl = CgModifiers.hasCtrl(modifiers);

        if (ctrl) {
            switch (key) {
                case CgKeyCodes.KEY_A -> {
                    selectionAnchor = 0;
                    caret = text.length();
                    resetBlink();       // assigns caret directly, bypassing moveCaret
                    onStyleChanged();
                    return true;
                }
                case CgKeyCodes.KEY_C -> {
                    clipboardActions.copy();
                    return true;
                }
                case CgKeyCodes.KEY_X -> {
                    clipboardActions.cut();
                    return true;
                }
                // Unused when there is nothing to undo, so it reaches whatever else takes it
                case CgKeyCodes.KEY_Z -> {
                    return shift ? history.redo() : history.undo();
                }
                case CgKeyCodes.KEY_Y -> {
                    return history.redo();
                }
                case CgKeyCodes.KEY_V -> {
                    clipboardActions.paste();
                    return true;
                }
                // By a web page's words ({@link PageWords}); the code editor's are its own
                case CgKeyCodes.KEY_BACK -> {
                    deleteToWordBoundary(-1);
                    return true;
                }
                case CgKeyCodes.KEY_DELETE -> {
                    deleteToWordBoundary(1);
                    return true;
                }
                case CgKeyCodes.KEY_LEFT -> {
                    moveCaret(wordBoundary(-1), shift);
                    return true;
                }
                case CgKeyCodes.KEY_RIGHT -> {
                    moveCaret(wordBoundary(1), shift);
                    return true;
                }
                default -> { }
            }
        }

        switch (key) {
            // Unshifted, an arrow drops a selection to its end on that side
            case CgKeyCodes.KEY_LEFT ->
                    moveCaret(!shift && hasSelection() ? getSelectionStart() : step(caret, -1), shift);
            case CgKeyCodes.KEY_RIGHT ->
                    moveCaret(!shift && hasSelection() ? getSelectionEnd() : step(caret, 1), shift);
            case CgKeyCodes.KEY_HOME -> moveCaret(0, shift);
            case CgKeyCodes.KEY_END -> moveCaret(text.length(), shift);
            case CgKeyCodes.KEY_BACK -> deleteSelectionOr(-1);
            case CgKeyCodes.KEY_DELETE -> deleteSelectionOr(1);
            case CgKeyCodes.KEY_RETURN, CgKeyCodes.KEY_NUMPADENTER -> {
                commit();
                onSubmit.emit(value.get());
                // NOT consumed on purpose: consumesTextInput() already stops the activation bridge
                // from synthesizing a click here, so letting Enter bubble costs nothing and lets an
                // enclosing dialog do submit-on-Enter. The '\r' character is ISO-control, so the
                // fall-through to the typing path discards it.
                return false;
            }
            case CgKeyCodes.KEY_ESCAPE -> {
                // Abandon the edit. Consumed ONLY if there was something to abandon, so Escape still
                // closes an enclosing dialog when the field is untouched.
                if (text.equals(value.get())) return false;
                revertToValue();
                return true;
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    // ── Measurement ─────────────────────────────────────────────────────────

    /** The cascade's colour, stroke and shadows as a text style, rebuilt when they change. */
    private final CssTextStyle textStyle = new CssTextStyle();

    /** Style-driven, exactly as UIText resolves it — cached by (paths, size), so an unchanged
     * font-family/font-size returns the same instance. */
    private final ElementFont font = new ElementFont();

    private CgFontFamily resolveFamily() {
        return font.face(this);
    }

    /**
     * Rebuilds {@link #prefixWidths} when the text or size changed — one measurement per caret
     * position, done once, so interaction never re-shapes.
     */
    private void ensureMeasured() {
        // Same reasoning as UIText.recompute: measuring needs a font stack, which a detached tree
        // has no use for and a dedicated server does not have at all. prefixWidths keeps its
        // single-element default, so caretX/indexAt answer 0 rather than throwing.
        if (document() == null) return;

        float fontSize = getStyle().getGeneralGroup().fontSize();
        int packs = CgEmojiTokens.mayHold(text) ? CgEmojiPacks.generation() : 0;
        if (packs != 0) document().scheduler().everyIfAbsent(this, packWatch);
        CgFontVariantEmoji variant = getStyle().getGeneralGroup().fontVariantEmoji();
        FontWeight weight = getStyle().getGeneralGroup().fontWeight();
        FontStyle slant = getStyle().getGeneralGroup().fontStyle();
        if (text.equals(measuredText) && fontSize == measuredFontSize && packs == measuredPacks
                && variant == measuredVariant && weight.equals(measuredWeight) && slant.equals(measuredSlant)
                && computedStyle().get(StylePropertyRegistry.LETTER_SPACING) == measuredSpacing
                && computedStyle().get(StylePropertyRegistry.WORD_SPACING) == measuredWordSpacing) return;
        this.measuredWordSpacing = computedStyle().get(StylePropertyRegistry.WORD_SPACING);
        this.measuredSpacing = computedStyle().get(StylePropertyRegistry.LETTER_SPACING);
        this.measuredWeight = weight;
        this.measuredSlant = slant;
        this.measuredPacks = packs;
        this.measuredVariant = variant;

        float[] widths = new float[text.length() + 1];
        for (int i = 1; i <= text.length(); i++) {
            widths[i] = measure(text.substring(0, i), fontSize);
        }
        this.prefixWidths = widths;
        this.measuredText = text;
        this.measuredFontSize = fontSize;
    }

    private float measure(String s, float fontSize) {
        if (s.isEmpty()) return 0f;
        return laid(s, resolveFamily()).totalWidth();
    }

    /** {@code s} laid out with the field's weight, slant, palette and emoji presentation, kept by the layout cache. */
    private static Set<CgTextDecoration> decorations(Set<TextDecorationLine> lines) {
        Set<CgTextDecoration> out = EnumSet.noneOf(CgTextDecoration.class);
        for (TextDecorationLine line : lines) {
            out.add(switch (line) {
                case UNDERLINE, SPELLING_ERROR, GRAMMAR_ERROR -> CgTextDecoration.UNDERLINE;
                case LINE_THROUGH -> CgTextDecoration.STRIKETHROUGH;
                case OVERLINE -> CgTextDecoration.OVERLINE;
            });
        }
        return out;
    }

    /**
     * {@code text} cut to {@code room} and marked, where it is longer and {@code text-overflow} asks:
     * only while the box is not being typed in, when it scrolls instead, as a browser's does.
     */
    private String cutToFit(String text, CgFontFamily family, float room) {
        TextOverflow overflow = computedStyle().get(StylePropertyRegistry.TEXT_OVERFLOW);
        if (drawsFocused() || overflow == TextOverflow.CLIP) return text;
        int length = Math.min(text.length(), prefixWidths.length - 1);
        if (length != text.length() || prefixWidths[length] <= room) return text;
        String ellipsis = overflow != TextOverflow.ELLIPSIS ? overflow.marker()
                : family.getPrimarySource().canDisplayCodePoint(0x2026) ? "\u2026" : "...";
        float left = room - laid(ellipsis, family).totalWidth();
        while (length > 0 && prefixWidths[length] > left) length--;
        // Not between the two halves of one character
        if (length > 0 && Character.isHighSurrogate(text.charAt(length - 1))) length--;
        return text.substring(0, length) + ellipsis;
    }

    private CgTextLayout laid(String s, CgFontFamily family) {
        var general = getStyle().getGeneralGroup();
        FontWeight weight = general.fontWeight();
        FontStyle slant = general.fontStyle();
        // A box's own lines only: a browser's input takes no decoration from around it
        ComputedStyle computed = computedStyle();
        Set<TextDecorationLine> lines = computed.get(StylePropertyRegistry.TEXT_DECORATION_LINE);
        int lineColor = lines.contains(TextDecorationLine.SPELLING_ERROR) ? 0xFFFF3030
                : lines.contains(TextDecorationLine.GRAMMAR_ERROR) ? 0xFF2E9E3E
                : HighlightStyle.decorationArgb(computed.get(StylePropertyRegistry.TEXT_DECORATION_COLOR));
        boolean error = lines.contains(TextDecorationLine.SPELLING_ERROR) || lines.contains(TextDecorationLine.GRAMMAR_ERROR);
        var builder = weight.equals(FontWeight.NORMAL) && !slant.isSlanted() && lines.isEmpty()
                ? CgTextLayout.of(s, family)
                : CgTextLayout.of(new CgStyledText(s, List.of(new CgStyleSpan(0, s.length(), weight.value(),
                        slant.italic(), slant.angle(), decorations(lines), 0, null, 0f,
                        lineColor))),
                        font.group(this));
        if (!lines.isEmpty()) {
            builder.underlineThickness(computed.get(StylePropertyRegistry.TEXT_DECORATION_THICKNESS))
                    .decorationStyle(error ? CgDecorationStyle.WAVY : computed.get(StylePropertyRegistry.TEXT_DECORATION_STYLE))
                    .underlineOffset(computed.get(StylePropertyRegistry.TEXT_UNDERLINE_OFFSET));
        }
        return builder
                .letterSpacing(computedStyle().get(StylePropertyRegistry.LETTER_SPACING))
                .wordSpacing(computedStyle().get(StylePropertyRegistry.WORD_SPACING))
                .palette(FontPalettes.resolve(general.fontPalette(), general.fontFamily()))
                .variantEmoji(general.fontVariantEmoji())
                .build();
    }

    /** X of the caret at {@code index}, relative to the text's origin. */
    public float caretX(int index) {
        ensureMeasured();
        return prefixWidths[Math.max(0, Math.min(prefixWidths.length - 1, index))];
    }

    /**
     * Nearest caret index to a local x — click-to-caret.
     *
     * <p>Snaps to whichever boundary is closer, and only ever considers grapheme boundaries ({@link #step}), so a
     * click in the middle of an emoji, or of a family of them, lands on one side of it.</p>
     */
    public int indexAt(float localX) {
        ensureMeasured();
        // Must subtract the same nudge paintOverlay adds, or click-to-caret lands off by it.
        float target = localX - textOriginX() - alignShift()
                - getStyle().getGeneralGroup().textOffsetX().resolve(box() == null ? 0f : lineWidth(box()))
                + displayOffset;
        int best = 0;
        float bestDistance = Float.MAX_VALUE;
        for (int i = 0; i <= text.length(); i = (i >= text.length()) ? i + 1 : step(i, 1)) {
            if (i > text.length()) break;
            float distance = Math.abs(prefixWidths[i] - target);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = i;
            }
        }
        return best;
    }

    // A vertical field is one line turned: everything here is along that line and across it, as measure() is asked

    private static float lineWidth(Box box) {
        return box.writing() == null ? box.width() : box.height();
    }

    private static float lineRoom(Box box) {
        if (box.writing() == null) return box.contentBoxWidth();
        FloatRect border = box.alongLines(box.border()), padding = box.alongLines(box.padding());
        return Math.max(0f, box.height() - border.left - border.right - padding.left - padding.right);
    }

    private float alongLine(float x, float y) {
        Box self = box();
        return self == null || self.writing() == null ? x : self.inLines(x, y).x;
    }

    private float lineXAt(float screenX, float screenY) {
        Vector2f local = toLocal(screenX, screenY);
        return alongLine(local.x, local.y);
    }

    /**
     * Where the text starts, in this field's OWN space — the content box's left edge.
     *
     * <p>No {@code box().x()} term. The painter draws every box with the pose set from its own world
     * matrix, so paint coordinates start at this box's origin; and {@link #toLocal} answers in the
     * same space, which is what lets {@link #indexAt} compare a pointer against this directly. The
     * old engine's {@code screenToLocal} did not subtract the element's origin, so both halves
     * carried a {@code getX()} that cancelled out — and adding it back on one side only is the
     * off-by-a-position error that made a caret land somewhere plausible.</p>
     */
    private float textOriginX() {
        Box layout = box();
        if (layout == null) return 0f;
        return layout.alongLines(layout.border()).left + layout.alongLines(layout.padding()).left;
    }

    /** How far {@code text-align} moves what the field shows: nothing once it overflows, as a browser's input has it. */
    private float alignShift() {
        Box layout = box();
        float fraction = getStyle().getGeneralGroup().textAlign().leadingFraction();
        if (layout == null || fraction == 0f) return 0f;
        float shown = text.isEmpty() ? measure(placeholder, measuredFontSize) : caretX(text.length());
        return Math.max(0f, lineRoom(layout) - shown) * fraction;
    }

    /**
     * Scrolls horizontally so the caret stays inside the box on a string longer than the field.
     *
     * <h3>An unfocused field shows its START, never its tail</h3>
     * <p>{@link #setText} puts the caret at the end, as assigning to a browser input's {@code .value}
     * does — so without this an overlong string would arrive already scrolled to the right, and a field
     * showing {@code -0.6…} would instead show {@code …5005}: the least informative half of the number,
     * with the sign and the leading digits off the left edge. Browsers behave the same way, and the
     * reason is the same: scrolling to the caret is a service to someone <em>typing</em>, and there is no
     * caret to serve when the field is not focused.</p>
     *
     * <p>Cheap to get wrong in the other direction too — resetting on every call rather than only while
     * unfocused would drag the view back to the start on every keystroke.</p>
     */
    private void ensureCaretVisible() {
        // A DIVISOR, so max(1) and never 0 -- see Slider.travelLength.
        float inner = box() == null ? 1f : Math.max(1f, lineRoom(box()));
        displayOffset = scrollOffsetFor(drawsFocused(), caretX(caret), caretX(text.length()),
                inner, displayOffset);
    }

    /**
     * The rule behind {@link #ensureCaretVisible}, as a function so it can be pinned.
     *
     * <p>Split out because {@code ensureCaretVisible} runs only from {@code paintOverlay}, and painting
     * needs a GL context — so the decision itself was unreachable from any test that could run on a build
     * machine. The bug it now carries a guard for was invisible for exactly that reason: it only shows on
     * a string wider than its box, which no assertion was in a position to look at.</p>
     *
     * @param caretX      pen position of the caret, from the text's own origin
     * @param totalX      pen position of the end of the string
     * @param inner       usable width of the box
     * @param current     the offset in force now
     */
    static float scrollOffsetFor(boolean focused, float caretX, float totalX, float inner, float current) {
        if (!focused) return 0f;
        float offset = current;
        if (caretX - offset < 0f) offset = caretX;
        else if (caretX - offset > inner) offset = caretX - inner;
        // Don't strand the text scrolled past its end when it shrinks.
        return Math.max(0f, Math.min(offset, Math.max(0f, totalX - inner)));
    }

    // ── Measuring ───────────────────────────────────────────────────────────

    /**
     * <b>A widget that paints its own content must be {@link Measurable}, or it measures ZERO.</b>
     *
     * <p>A text field has no child nodes — it draws its glyphs itself — so nothing in the box tree has
     * anything to size it from, and it laid out {@code 215x0}: present, styled, and one pixel tall. A
     * click aimed at it therefore landed on whatever was BEHIND it, which for a {@code SearchField} is
     * the search field, which takes no focus — so the box could not be clicked into and could not be
     * typed in, while its border, its icon and its placeholder all drew correctly.</p>
     *
     * <p>The old engine never needed this: a Taffy leaf with no measure function fell back to whatever
     * the sheet said, and the sheets say a height for every field this ships. It is the widgets a
     * THEME sizes that break, and a theme that sizes nothing is the honest default.</p>
     *
     * <p>The height is the line box — the font's own ascender + descender + lineGap when
     * {@code line-height} is {@code normal}, exactly as {@link #paintDecoration} computes it, because a
     * field measured differently from how it paints crops its own text. The width is the TEXT's, which
     * is the max-content answer; a field is nearly always given a width by a rule or a flex basis, and
     * where it is not, sizing to its content is what an {@code <input>} does.</p>
     */
    @Override
    public Size measure(Constraints constraints) {
        var styleGen = getStyle().getGeneralGroup();
        float fontSize = styleGen.fontSize();
        var metrics = resolveFamily().getLayoutMetrics();
        float lineHeight = LineHeightValue.isNormal(styleGen.lineHeight())
                ? metrics.getLineHeight()
                : LineHeightValue.pixels(styleGen.lineHeight(), fontSize);

        if (constraints.hasKnownWidth()) return new Size(constraints.knownWidth(), lineHeight);
        // Fixed is the web's twenty characters, whatever is typed
        if (computedStyle().get(StylePropertyRegistry.FIELD_SIZING) == FieldSizing.FIXED) {
            return new Size(measure("0", fontSize) * 20f, lineHeight);
        }
        ensureMeasured();
        float textWidth = prefixWidths.length == 0 ? 0f : prefixWidths[prefixWidths.length - 1];
        return new Size(textWidth, lineHeight);
    }

    // ── Painting ────────────────────────────────────────────────────────────

    /** The stroke's reach and every outer {@code text-shadow}. @see CssEffects#inkOverflow */
    @Override
    public InkOverflow inkOverflow() {
        var styleGen = getStyle().getGeneralGroup();
        return CssEffects.inkOverflow(styleGen.textShadow(), CssEffects.outwardPx(styleGen));
    }

    /** What it draws changes only where it calls {@code repaint()}, so a window around an idle field keeps its picture. */
    @Override
    public boolean paintsDynamically() {
        return false;
    }

    @Override
    public void paintDecoration(CgUiPaintContext ctx, Box box) {
        super.paintDecoration(ctx, box);
        ensureMeasured();
        ensureCaretVisible();

        var styleGen = getStyle().getGeneralGroup();
        var layout = box();
        boolean turned = box.writing() != null;
        if (turned) {
            ctx.canvas().save();
            box.turn(ctx.canvas());
        }
        float length = lineWidth(box), across = turned ? box.width() : box.height();

        // `text-offset-*` applies to the text, the caret and the selection band together — they are
        // one visual unit, and nudging only the glyphs would leave the caret sitting beside them.
        // Not applied to the scissor below, which clips the field, not its contents.
        float offsetX = styleGen.textOffsetX().resolve(length);
        float offsetY = styleGen.textOffsetY().resolve(across);

        float originX = textOriginX() + alignShift() - displayOffset + offsetX;

        // The primary font's, which the line is placed by; the family's are the tallest of every font it lists.
        // Only painting reads them: a dedicated server runs the cascade with no fonts.
        CgFontMetrics metrics = resolveFamily().getPrimaryFont().getMetrics();

        // The caret and the selection band are sized to the INK box, not the line box. A line box also
        // carries lineGap — leading *between* lines — which neither a text cursor nor a selection has
        // any business drawing; including it left both hanging past the descender into the field
        // sprite's bottom bevel. Browsers size the caret this way.
        //
        // The selection uses it too, which is a correction: a browser's selection does span the full
        // line box, but only so consecutive lines leave no gap between them. TextField is single-line,
        // so that reason does not apply and the extra lineGap was simply 2px of overhang.
        //
        // Measured on Minecraft.otf at size 10: ascender 8 + descender 2 + lineGap 2 = a 12px line
        // box. So `line-height: normal` alone changes nothing for this font — dropping the lineGap is
        // what takes the caret and selection from 12px to 10px.
        float inkHeight = metrics.getAscender() + metrics.getDescender();
        // Capitals and digits are centred in the whole field (CSS's `text-box: trim-both cap alphabetic`). Centring
        // the line box leaves them high by half the font's line gap, and by however its ascender and descender differ.
        // Not the content box: padding often leaves it shorter than the text.
        float originY = (across + metrics.getCapHeight()) / 2f - metrics.getAscender() + offsetY;

        // Clip HORIZONTALLY ONLY. The point of the clip is to stop a long string spilling past the
        // field's sides; clipping vertically to the content box would slice the glyphs, because that
        // box is routinely shorter than the line height (a 14px field with 3px padding leaves 8px for
        // 10px text). The full element height is used instead.
        ctx.canvas().save().clip(textOriginX(), 0f,
                Math.max(0f, lineRoom(layout)),
                Math.max(0f, across));

        // Focused, not merely selected. A blurred field keeps its selection INDICES — browsers do too,
        // so refocusing restores the range — but painting it while something else has focus reads as a
        // second, live cursor. The Blur listener deliberately only commits and resets the blink; do not
        // reach for clearSelection() here, that would lose the range rather than just stop drawing it.
        if (drawsFocused() && hasSelection()) {
            float from = originX + prefixWidths[getSelectionStart()];
            float to = originX + prefixWidths[getSelectionEnd()];
            ctx.canvas().fill(from, originY, to - from, inkHeight, selectionFill());
        }

        // A PLACEHOLDER IS A HINT, AND ONLY WHILE YOU ARE TYPING INTO IT.
        //
        // Drawn in the text colour it is indistinguishable from content: two find boxes reading "Search"
        // and "Replace" look like a query somebody typed, and the bar looks busy when it is empty. It is
        // dimmed, and shown only while the field has focus — which is when "what goes here?" is a question
        // the reader is actually asking.
        boolean showingPlaceholder = text.isEmpty();
        // SKIP THE DRAW, NEVER THE METHOD. An early `return` here left the scissor this pass had pushed
        // un-popped -- "Unbalanced scissor stack after the main paint pass: depth 1, expected 0", and the
        // whole window flickering before it threw. Anything that decides not to paint has to fall through
        // to the same teardown as anything that does.
        String shown = showingPlaceholder && !drawsFocused() && !placeholderShownUnfocused ? "" : showingPlaceholder ? placeholder : text;
        if (!shown.isEmpty()) {
            // A draw that did not get the glyph tier it asked for is provisional, so come back for it
            // next frame. @see CgUiPaintContext#textDegradedDrawCount
            long degradedBefore = ctx.canvas().degradedDraws();
            CgFontFamily family = resolveFamily();
            if (!showingPlaceholder) shown = cutToFit(shown, family, lineRoom(layout));
            int shownColor = showingPlaceholder ? placeholderColor(styleGen.color()) : styleGen.color();
            CgTextDraw draw = ctx.canvas().textDraw()
                    .at(originX, originY)
                    .layout(laid(shown, family))
                    .family(family);
            // currentcolor follows what is drawn, so a placeholder outlines in its dimmed colour.
            textStyle.applyTo(draw, family, styleGen, computedStyle(), shownColor);
            draw.submit();
            // `::selection`'s colour: the line drawn again, cut to the selection, so nothing is shaped twice
            int selected = drawsFocused() && hasSelection() && !showingPlaceholder ? selectionText(shownColor)
                    : shownColor;
            if (selected != shownColor) {
                float from = originX + prefixWidths[getSelectionStart()];
                ctx.canvas().save().clip(from, 0f, originX + prefixWidths[getSelectionEnd()] - from, across);
                CgTextDraw again = ctx.canvas().textDraw().at(originX, originY).layout(laid(shown, family))
                        .family(family);
                textStyle.applyTo(again, family, styleGen, computedStyle(), selected);
                again.submit();
                ctx.canvas().restore();
            }
            if (ctx.canvas().degradedDraws() != degradedBefore) repaint();
        }

        // An input method's run in progress, underlined along the ink box's foot in the text colour.
        int runEnd = compositionStart + compositionLength;
        if (drawsFocused() && compositionStart >= 0 && compositionLength > 0 && runEnd < prefixWidths.length) {
            float from = originX + prefixWidths[compositionStart];
            ctx.canvas().fill(from, originY + inkHeight - 1f, originX + prefixWidths[runEnd] - from, 1f, styleGen.color());
        }
        paintedCaret = new float[] { originX + prefixWidths[Math.min(caret, prefixWidths.length - 1)], originY, inkHeight };

        // Caret only while focused, never alongside a selection, and only in the visible half of the
        // blink: blink() repaints at each flip.
        if (drawsFocused() && !hasSelection() && caretVisible) {
            float x = originX + prefixWidths[caret];
            // originY, not a re-centred value: the glyphs are drawn `.at(originY)` and CrystalGraphics
            // puts the baseline at originY + ascender, so [originY, originY + ascender + descender] is
            // exactly [baseline - ascender, baseline + descender] — the caret starts and ends where the
            // glyphs do, for any `line-height`.
            // `caret-color`, `currentcolor` unless set: a search box reds its query when nothing matches, and a
            // red caret would read as the caret being wrong.
            CaretShape shape = computedStyle().get(StylePropertyRegistry.CARET_SHAPE);
            if (shape == CaretShape.AUTO || shape == CaretShape.BAR) {
                ctx.canvas().fill(x, originY, styleGen.caretWidth(), inkHeight, styleGen.caretColor());
            } else {
                // Over the character at the caret, or half an em past the end
                float wide = caret + 1 < prefixWidths.length ? prefixWidths[caret + 1] - prefixWidths[caret]
                        : styleGen.fontSize() * 0.5f;
                if (shape == CaretShape.BLOCK) {
                    // Half as opaque, so the character under it still reads
                    int color = styleGen.caretColor();
                    ctx.canvas().fill(x, originY, wide, inkHeight, color & 0xFFFFFF | (color >>> 25) << 24);
                } else {
                    float thick = Math.max(1f, styleGen.caretWidth());
                    ctx.canvas().fill(x, originY + inkHeight - thick, wide, thick, styleGen.caretColor());
                }
            }
        }

        ctx.canvas().restore();

        // The emoji button, centred in the right padding: the field draws itself, so its button is drawn here too
        if (emojiButton && hasEmojiShortcodes()) {
            float right = box.alongLines(box.padding()).right;
            CgFontFamily family = resolveFamily();
            String face = "\uD83D\uDE00";
            float width = CgTextLayout.of(face, family).build().totalWidth();
            CgTextDraw button = ctx.canvas().textDraw()
                    .at(length - right + (right - width) / 2f, originY)
                    .text(face)
                    .family(family);
            textStyle.applyTo(button, family, styleGen, computedStyle(), styleGen.color());
            button.submit();
        }
        if (turned) ctx.canvas().restore();
    }
}
