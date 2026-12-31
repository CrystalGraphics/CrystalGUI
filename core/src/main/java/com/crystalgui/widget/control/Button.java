package com.crystalgui.widget.control;

import com.crystalgraphics.media.audio.CgSounds;
import com.crystalgraphics.platform.input.CgMouseCodes;
import com.crystalgui.core.signal.Signal;
import com.crystalgui.style.StyleGroup;
import com.crystalgui.widget.text.UIText;
import com.crystalgui.ui.contract.Event;
import com.crystalgui.ui.contract.State;
import com.crystalgui.ui.contract.StateTypes;
import com.crystalgui.ui.contract.WidgetContract;
import com.crystalgui.ui.contract.WidgetContracts;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.ShadowRoot;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.event.MouseEvent;
import com.crystalgui.ui.event.PropagationPhase;
import com.crystalgui.ui.input.FocusPolicy;
import dev.vfyjxf.taffy.style.FlexDirection;
import javax.annotation.Nullable;
import com.crystalgui.ui.dom.UISlot;

/**
 * A labelled, activatable control — the first widget on the new engine, and the shape every other
 * port follows ({@code dev-docs/CGUI_ENGINE_PORTING.md}).
 *
 * <h3>Its parts are a SHADOW TREE, not internal children</h3>
 *
 * <p>The old engine hid a composite's structure behind four separate mechanisms —
 * {@code markAsInternal()}, {@code addInternalChild()}, a class per
 * part, and {@code acceptsPublicChildren()} returning false so {@code addChild} threw. Every one of
 * them was a convention the cascade could not see, which is why {@code .content} was claimed by
 * three unrelated widgets and a descendant selector reached all of them.</p>
 *
 * <p>All four collapse into one thing here: the parts live in a {@link ShadowRoot}, so a light child
 * a caller adds cannot collide with them, an outer rule cannot match one at all, and each is
 * styleable from outside <b>only</b> through the {@code part} name this class chose to expose —
 * {@code button::part(label)}, never {@code button .label}.</p>
 *
 * <h3>Everything else about it is unchanged, deliberately</h3>
 *
 * <p>{@link #onPressed}, {@link #setText}, {@link #setPreIcon}, {@link #getPreIcon} and the contract
 * are the same names with the same meanings, because the port is of the ENGINE seam and not of the
 * widget's contract — which is what lets a caller compile against either and a reviewer read one
 * widget at a time.</p>
 */
public class Button extends UIElement {

    public static final Name NAME = Name.of("button");

    public static final State<Button, String> TEXT =
            State.<Button, String>of("text", StateTypes.STRING, Button::getText, Button::setText, "")
                    .omittedWhen("")
                    .describedAs("The label on the button.");

    /** The user pressed it. The one gesture; anything else asks for its own event. */
    public static final Event<Button, Void> ACTIVATE =
            Event.signal("activate", (button, sink) -> button.onPressed.connect(sink));

    /**
     * <b>Registered by {@link com.crystalgui.widget.Widgets}, not by a static block here.</b>
     *
     * <p>A widget registering itself from its own initialiser is registered only once something has
     * loaded the class, so the registry's contents become a function of what a given JVM happened to
     * touch — the old {@code ElementRegistry}'s javadoc calls that "actively wrong for a serialized
     * one", and this class had it for exactly one commit. The kind is declared by the LAYER, which
     * the registry discovers as a {@link com.crystalgui.ui.dom.NodeKinds} service.</p>
     */
    public static final WidgetContract<Button> CONTRACT = WidgetContracts.register(
            WidgetContract.of(Button.class, "button")
                    .state(TEXT)
                    .event(ACTIVATE)
                    .build());

    // ── The parts, after the identity ────────────────────────────────────────
    //
    // The declaration order is the reading order: WHAT this kind is (its name), then WHAT IT SAYS
    // (its state and its events, which is the whole of its contract with a peer), then the pieces it
    // is built out of. A reader arriving at a widget wants the first two; the part names matter only
    // once they are reading the constructor or writing a rule.

    /**
     * On a button that has TEXT in it, and absent from an icon-only one.
     *
     * <p>A sheet cannot ask whether a label is empty, and the difference matters: a labelled button is a
     * control you read and click, while an icon-only one is chrome — a panel's hide mark, an activity
     * bar's stripe, a tab's close. Styling the first as an outlined control and leaving the second bare
     * is one rule with this class and an ever-growing list of chrome containers without it, which is the
     * kind of list that goes stale the first time somebody adds a chrome button.</p>
     */
    public static final String LABELLED_STATE = "labelled";

    /** The label's part name. {@code button::part(label)} in a sheet. */
    public static final String LABEL_PART = "label";
    /** The icon slot before the label. */
    public static final String PRE_ICON_PART = "pre-icon";
    /** The icon slot after the label. */
    public static final String POST_ICON_PART = "post-icon";
    /** What {@link #setUnderlay} was given — drawn behind the label. */
    public static final String UNDERLAY_PART = "underlay";
    /** The corner mark saying a press opens a menu. {@code button::part(dropdown-gutter)}. @see #setDropdownMark */
    public static final String DROPDOWN_MARK_PART = "dropdown-gutter";

    /** The slot what is appended to a button shows through: {@code button::part(button-content)}. */
    public static final String CONTENT_PART = "button-content";
    /** On a button showing the dropdown mark, for a sheet that styles such a button apart. */
    public static final String DROPDOWN_MARK_STATE = "dropdown-mark";


    public final Signal.Action onPressed = new Signal.Action();

    private final ShadowRoot shadow;
    private final UIText label;
    @Nullable
    private UIElement preIcon;
    @Nullable
    private UIElement postIcon;
    @Nullable
    private UIElement underlay;
    @Nullable
    private UIElement dropdownMark;

    /**
     * The no-argument constructor the registry's factory needs.
     *
     * <p>{@code UIElementRegistry.register} takes a {@code Supplier<? extends UIElement>}, so a widget whose
     * only constructor takes its text does not compile as {@code Button::new} — and the codec has
     * nothing to build the node with when a description arrives. The old {@code ElementRegistry}
     * wanted the same thing.</p>
     */
    public Button() {
        this("");
    }

    public Button(@Nullable String text) {
        this(NAME, text);
    }

    /**
     * For a subclass that is its own KIND — {@code Dropdown}, {@code MenuItem}.
     *
     * <p>Without it a subclass inherits {@code button} as its tag, and the old engine's row records
     * exactly what that costs: {@code tagName()} was an exact-class lookup there, so an unregistered
     * subclass matched <b>none</b> of its supertype's rules and {@code ToolWindowFrame} came out with
     * no background, no border and both its titles drawn at once — which reads as the widget not
     * having been BUILT rather than not being styled. The mirror case is this one:
     * {@code Dropdown extends Button} and deliberately does not answer {@code button}, because a
     * dropdown taking a button's whole look is wrong.</p>
     *
     * <p>A subclass that DOES want everything the supertype has plus a modifier passes
     * {@code Button.NAME} and adds a class.</p>
     */
    protected Button(Name name, @Nullable String text) {
        super(name);
        // DEFAULT origin -- the lowest priority there is, so any stylesheet rule targeting `button`
        // or a class still wins without needing !important. The engine may not write at IMPORTANT
        // at all now (EngineBoundaryTest reads the constant pool for it), and this never needed to.
        StyleGroup.defaultPipeline(getStyle().getLayoutGroup(), l -> l.flexDirection(FlexDirection.ROW));

        // CLICK, not FOCUSABLE -- clicking a button focuses it, exactly as clicking a `<button>` does
        // on the web. CLICK is a superset: it keeps tab traversal and programmatic focus and adds
        // pointer focus. It was FOCUSABLE only because a ring on every click looks terrible, and
        // until :focus-visible existed there was no way to have click-focus without one. Keeping
        // FOCUSABLE would mean clicking a button leaves focus wherever it was -- so Space would then
        // activate some OTHER widget, which is the surprising behaviour, not the ring.
        setFocusPolicy(FocusPolicy.CLICK);

        this.shadow = attachShadow();
        this.label = new UIText(text == null ? "" : text);
        markLabelled(text);
        // The label is in its shadow tree, but its words are the button's contents
        setHasText(label.hasContents());
        label.text.changed.connect((from, to) -> setHasText(to != null && !to.isEmpty()));
        label.set(Attribute.PART, LABEL_PART);
        label.setHitTest(false);
        shadow.append(label);

        // A SLOT, so a button can take light children at all.
        //
        // Without one, anything appended to a Button is in the light tree and in no COMPOSED tree: no
        // box, no paint, no promotion, and nothing reporting a problem. That is not hypothetical --
        // `Dropdown` keeps its Menu on itself, and with the menu forced into the shadow tree instead
        // every `menuitem` rule became an outer rule that could not reach the rows inside it, so a
        // dropdown's items had no padding and no focus bar while an ordinary menu's did.
        //
        // LAST in the shadow tree, after both icon slots, so a caller's content cannot come between a
        // button's own parts. Web-faithful too: a `<button>` takes children.
        UISlot content = new UISlot();
        content.set(Attribute.PART, CONTENT_PART);
        shadow.append(content);

        attachDefaultListener(onMouseUp, (node, event) -> {
            // THE LEFT BUTTON ACTIVATES, and no other one does.
            //
            // This checked no button at all, so a button was pressed by a right-click and a
            // middle-click as well -- which no toolkit does, and which nothing noticed until
            // something put a context menu on a button: right-clicking a taskbar entry opened its
            // menu AND activated the window underneath, so the menu appeared over a window that had
            // just minimised itself.
            //
            // Keyboard activation is unaffected: Space and Enter synthesize this pair with button 0,
            // so they are left presses by construction -- which is the whole reason the input service
            // fakes a click rather than calling into Button.
            UIDocument document = document();
            // Pressed on the slot, which fills the middle, and released on the rim: still one click
            if (event.isWasPressTarget() || document != null && document.input().pressBeganIn(content)
                    && !document.input().releaseEndedDrag()) press(event);
        });
        // Between what a caller put inside, or on what lets the pointer through, the slot is what's hit
        content.onMouseUp.connect(event -> {
            UIDocument document = document();
            if (event.getTarget() == content && document != null && document.input().pressBeganIn(this)
                    && !document.input().releaseEndedDrag()) press(event);
        });
        // A press on what a caller put inside, such as an icon, is the button's too
        onMouseUp.connect(event -> {
            if (event.getPhase() == PropagationPhase.BUBBLE && !event.isDefaultPrevented() && isOnPlainContents(event)) press(event);
        });
    }

    private void press(MouseEvent.Up event) {
        if (event.getButtonId() != CgMouseCodes.LEFT_BUTTON || !isEnabled()) return;
        CgSounds.play2D("button_click");
        onPressed.emit();
    }

    /**
     * Whether a click landed on something appended to this button that takes no press of its own. What can have focus does,
     * such as another button or a menu, and a part's press reaches here as this button's own, which isn't it either. Nor does
     * an open popup that hangs off this: it is drawn over the page, and its empty parts are its own.
     */
    private boolean isOnPlainContents(MouseEvent.Up event) {
        UIDocument document = document();
        if (document == null || !document.input().pressBeganIn(this) || document.input().releaseEndedDrag()) return false;
        UIElement at = event.getTarget() instanceof UIElement element ? element : null;
        if (at == this) return false;
        for (; at != null && at != this; at = at.composedParent()) {
            if (at.focusPolicy().isFocusable() || document.isPromoted(at)) return false;
        }
        return at == this;
    }

    public String getText() {
        return label.text();
    }

    public Button setText(String value) {
        label.setText(value);
        markLabelled(value);
        return this;
    }

    /** @see #LABELLED_STATE */
    private void markLabelled(@Nullable String text) {
        if (text == null || text.isEmpty()) setState(LABELLED_STATE, false);
        else setState(LABELLED_STATE, true);
    }

    /** The label node, for a subclass that needs to style or measure it. */
    protected final UIText label() {
        return label;
    }

    /** This button's shadow tree, for a subclass adding parts of its own. */
    protected final ShadowRoot shadow() {
        return shadow;
    }

    /**
     * The icon shown before the label, or null when there is none.
     *
     * <p>Exists so a caller can <b>update the slot in place</b> rather than replacing it.
     * {@link #setPreIcon} detaches the old node and inserts a new one, which is a structural change —
     * and a button whose icon tracks something live (a file's type, a connection's state) would then
     * rebuild the node under the pointer on every refresh, the failure the table header and the file
     * tree both paid for. With a getter the refresh is a style write on a node that never moves.</p>
     */
    @Nullable
    public UIElement getPreIcon() {
        return preIcon;
    }

    /** The icon shown after the label, or null. See {@link #getPreIcon}. */
    @Nullable
    public UIElement getPostIcon() {
        return postIcon;
    }

    /** Sets (or clears, passing {@code null}) the icon shown before the label. */
    public Button setPreIcon(@Nullable UIElement icon) {
        if (preIcon != null) shadow.remove(preIcon);
        preIcon = icon;
        if (preIcon != null) {
            preIcon.setHitTest(false);
            preIcon.set(Attribute.PART, PRE_ICON_PART);
            shadow.insertAt(0, preIcon);
        }
        return this;
    }

    /** Sets (or clears, passing {@code null}) the icon shown after the label. */
    public Button setPostIcon(@Nullable UIElement icon) {
        if (postIcon != null) shadow.remove(postIcon);
        postIcon = icon;
        if (postIcon != null) {
            postIcon.setHitTest(false);
            postIcon.set(Attribute.PART, POST_ICON_PART);
            shadow.append(postIcon);
        }
        return this;
    }

    /** What is drawn behind the label, or null. See {@link #setUnderlay}. */
    @Nullable
    public UIElement getUnderlay() {
        return underlay;
    }

    /**
     * Sets (or clears, passing {@code null}) a node drawn <b>behind</b> the label — a progress fill.
     *
     * <p>The third slot, and the only one that is not in the row: a taskbar entry reporting a download
     * fills from the left as Windows' does, which is a box <em>under</em> the content rather than
     * beside it. As a flex item it would take a share of the row and shove the label sideways as the
     * job ran. So the sheet positions it absolutely and the slot exists to give it something to be
     * absolute against — {@code left: 0} means the nearest positioned ancestor, so a fill parented
     * anywhere else is measured from the wrong box.</p>
     *
     * <p>Inserted at index 0 and unhittable: painter's order puts it under everything added after it,
     * and a hittable fill would swallow the press meant for the button it is inside.</p>
     */
    public Button setUnderlay(@Nullable UIElement fill) {
        if (underlay != null) shadow.remove(underlay);
        underlay = fill;
        if (underlay != null) {
            underlay.setHitTest(false);
            underlay.set(Attribute.PART, UNDERLAY_PART);
            shadow.insertAt(0, underlay);
        }
        return this;
    }

    /**
     * Shows or hides IntelliJ's dropdown gutter — the small corner triangle saying a press opens a menu rather
     * than acting.
     *
     * <pre>{@code
     * Button eye = new Button("");
     * eye.setDropdownMark(true);                  // drawn by button::part(dropdown-gutter) in the UA sheet
     * eye.onPressed.connect(() -> menu.showFor(eye, eye));
     * }</pre>
     *
     * <p>A part the sheet draws over the button's box, as the rail's unread dot is: unhittable, out of flow,
     * in the button's own {@code color}. It says a menu opens and opens none — the press is the caller's.</p>
     */
    public Button setDropdownMark(boolean shown) {
        if (shown == (dropdownMark != null)) return this;
        if (shown) {
            dropdownMark = new UIElement();
            dropdownMark.setHitTest(false);
            dropdownMark.set(Attribute.PART, DROPDOWN_MARK_PART);
            shadow.append(dropdownMark);
            setState(DROPDOWN_MARK_STATE, true);
        } else {
            shadow.remove(dropdownMark);
            dropdownMark = null;
            setState(DROPDOWN_MARK_STATE, false);
        }
        return this;
    }

    public boolean hasDropdownMark() {
        return dropdownMark != null;
    }

    public Button attachListener(Runnable action) {
        onPressed.connect(action);
        return this;
    }
}
