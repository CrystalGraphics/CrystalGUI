package com.crystalgui.style;

import com.crystalgui.style.animation.AnimationTimeline;
import com.crystalgui.style.animation.AnimationRange;
import com.crystalgui.style.animation.AnimationPhase;
import com.crystalgui.style.property.StyleProperty;
import java.util.Collection;
import java.util.Set;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import javax.annotation.Nullable;

/**
 * What the cascade asks of the thing it styles — and nothing else.
 *
 * <p>The style engine was written against {@code UIElement} and named it in seven files and
 * fifty-four places (plan/engine-core.md D5.2). Read one at a time, those places ask for exactly this: an
 * identity for the rule index and the selectors, a parent for combinators and another for
 * inheritance, nine state predicates for the pseudo-classes, a shadow host and a part name for
 * {@code ::part()}, the candidate store, and three callbacks. So this is the seam, and the cascade —
 * properties, values, selectors, sheets, slots, the two winner maps, transitions, highlights — is
 * <b>shared</b> between the old engine and the new node tree rather than forked: a cascade bug is
 * fixed once.</p>
 *
 * <p>The method names are {@code UIElement}'s where it already had one, so the old engine implements
 * most of this by already existing; the node tree adds a handful of one-line adapters. The two
 * parents are different on purpose: {@link #getParent()} is the light parent, which is what a
 * descendant combinator walks (a rule outside a shadow tree cannot reach in); {@link #inheritsFrom()}
 * is the composed parent, which is what an inherited property comes from (a value set on the host
 * reaches its parts, as on the web — spike S2's finding).</p>
 */
public interface Styleable extends StyleScope {

    // ── Identity ─────────────────────────────────────────────────────────────

    /** The id, or {@code ""}. */
    String getId();

    Collection<String> getClasses();

    boolean hasClass(String className);

    /** One of its CSS animations started, began another iteration or ended. */
    /** Some {@code ::highlight()} style of its own is another one, though no value of the element's is. */
    default void highlightStylesChanged() {
    }

    /** The custom properties it sees are others, which what reads them in paint has no computed value to learn by. */
    default void variablesChanged() {
    }

    /** Its {@code ::before} or {@code ::after} style is another one: whoever draws them lays itself out again. */
    default void generatedContentChanged() {
    }

    /**
     * Whether a {@code ::before} or {@code ::after} here gets an element of its own, which takes every property. Where
     * it doesn't, the owner draws the content in its own text, so only what can't move that text applies.
     */
    default boolean generatesBoxes() {
        return false;
    }

    /** The element this is the {@code ::before} or {@code ::after} box of, or null. */
    @Nullable
    default Styleable generatedFor() {
        return null;
    }

    /** Which of them it is, or null. */
    @Nullable
    default String generatedName() {
        return null;
    }

    /** Whether a pseudo-element written {@code name} chooses this generated element. */
    default boolean isPseudo(String name) {
        return name.equals(generatedName());
    }

    /** Whether it has carousel controls to bring up to date. */
    default boolean hasScrollControls() {
        return false;
    }

    /** Its {@code ::scroll-button()}s, {@code scroll-marker-group} or {@code scroll-target-group} may be others. */
    default void scrollControlsChanged() {
    }

    default boolean isTargetCurrent() {
        return false;
    }

    default boolean isTargetBefore() {
        return false;
    }

    default boolean isTargetAfter() {
        return false;
    }

    /** The nearest {@code container-type} ancestor, of that name unless it is empty; null for none. */
    @Nullable
    default Styleable containerAbove(String name) {
        return null;
    }

    /** The nearest {@code container-type: scroll-state} ancestor, of that name unless it is empty; null for none. */
    @Nullable
    default Styleable scrollStateContainerAbove(String name) {
        return null;
    }

    /** Whether {@code scroll-state(feature: value)} holds of it. */
    default boolean scrollStateHolds(String feature, String value) {
        return false;
    }

    /** Every answer {@code scroll-state()} can have for it, as bits: it changes when a container must be matched again. */
    default long scrollStateSignature() {
        return 0L;
    }

    /** The content width and height it was last laid out at, {@code NaN} where it has no box. */
    default float[] contentSize() {
        return new float[] {Float.NaN, Float.NaN};
    }

    /** Whether the {@code timeline-trigger} {@code name} is active, given whether it was: -1 where there is none. */
    default int triggerState(String name, boolean wasActive) {
        return -1;
    }

    /**
     * How far along {@code range} of a scroll or view timeline this element is: 0 at its start, 1 at its end, outside
     * that before or after it; NaN where there is no such timeline.
     */
    /** The scroll offsets a view timeline's cover range starts and ends at, in CSS pixels; null without a box or scroller. */
    @Nullable
    default double[] viewOffsets(AnimationTimeline timeline) {
        return null;
    }

    default double edgeProgress(AnimationTimeline timeline, AnimationRange range, AnimationRange.Edge edge) {
        return Double.NaN;
    }

    /** Whether a compositor can move this element's own picture: it has a box, and no backdrop drawn in place. */
    default boolean canPlayOnCompositor() {
        return false;
    }

    /** Whether it has been laid out: a box to play on, or none yet because it joined since the last layout. */
    default boolean laidOut() {
        return true;
    }

    /** A compositor started or stopped playing an animation on it: its picture is recorded again, once. */
    default void compositorChanged() {
    }

    default double timelineProgress(AnimationTimeline timeline, AnimationRange range) {
        return Double.NaN;
    }

    /** Marks everything inside it to be matched again. False where it has left the document. */
    default boolean markContents(StyleEngine engine) {
        return false;
    }

    /** Numbers this element and everything in it, in tree order, its {@code ::before} and {@code ::after} first. */
    default void treeOrder(java.util.Map<Object, Integer> into) {
        into.put(this, into.size());
    }

    default void animationEvent(String name, AnimationPhase phase, double elapsedTime) {
    }

    default void transitionEvent(String property, com.crystalgui.style.transition.TransitionPhase phase, double elapsedTime) {
    }

    /**
     * Attribute {@code name}'s value as an {@code [name=value]} selector reads it, or null for one there is none of: a
     * string as it is, an enum hyphenated, anything else its {@code toString()}.
     */
    @Nullable
    default String attributeText(String name) {
        return null;
    }

    /**
     * What {@code [name]} asks. An element of the engine has one that is set to something, as its attributes always
     * have a value.
     */
    default boolean hasAttribute(String name) {
        String value = attributeText(name);
        return value != null && !value.isEmpty() && !value.equals("false");
    }

    /**
     * Whether the sheets outside this element's shadow tree style it too, which they otherwise never do: an
     * {@code svg}'s {@code use} copy is the case. Combinators still stop at the shadow root.
     */
    default boolean takesOuterRules() {
        return false;
    }

    /**
     * Whether this is only ever copied and never shown itself, as what is in an svg's {@code defs} is: a variable it
     * has no value for is one its copies set, so nothing is said of it.
     */
    default boolean isTemplate() {
        return false;
    }

    /** Which starting values it was told to take, for it and what is inside it. */
    default CssDefaults cssDefaults() {
        return CssDefaults.INHERITED;
    }

    /**
     * Whether this is a widget the built-in styles name, where they can reach it: its parts take the web's starting
     * values, as its rules there are written for them.
     *
     * @see com.crystalgui.ui.dom.UIElement#webDefaultsFor()
     */
    default boolean reachedByItsWidgetRules() {
        return false;
    }

    /**
     * Whether it goes by the name its built-in rules are written for, wherever it is. In a shadow tree, those rules
     * reach it only on the web's starting values, as a browser's own sheet does.
     */
    default boolean namedByItsWidgetRules() {
        return false;
    }

    /** It and everything in it, down the composed tree. */
    default Iterable<? extends Styleable> composedSubtree() {
        return Collections.singletonList(this);
    }

    /**
     * The element whose values it takes in place of the one above it: what opened it, for a popup appended somewhere
     * else. Null for the one above.
     */
    @Nullable
    default Styleable defaultsSource() {
        return null;
    }

    /** Whether it is a piece of a widget: in its shadow tree. */
    default boolean isPart() {
        return false;
    }

    /** The language here, a BCP 47 tag, or empty: what {@code :lang()} asks. */
    default String contentLanguage() {
        return "";
    }

    /**
     * Whether this is words of the element it is in and not an element of its own, as a page's text is: no rule chooses
     * it, nothing counts it, and it takes everything from the element above.
     */
    default boolean isTextNode() {
        return false;
    }

    /** The type a selector's type component matches against. */
    String tagName();

    /** Whether a type selector written as {@code identity} matches this. The node tree accepts more than one spelling. */
    default boolean matchesType(String identity) {
        return tagName().equals(identity);
    }

    /** The keys the rule index is asked under for this type. */
    default Collection<String> typeKeys() {
        return List.of(tagName());
    }

    // ── Tree ─────────────────────────────────────────────────────────────────

    /** The parent a descendant or child combinator walks to. Null at a root — a document, a shadow root. */
    @Nullable
    Styleable getParent();

    /**
     * The elements with the same parent as this, in order, with this one among them; only this one, for one with no
     * parent. The same list each time until it changes, as a matcher keeps what it counts by it.
     */
    List<? extends Styleable> siblings();

    /** Whether it has any elements, or text of its own: not {@code :empty}. What its shadow tree holds does not count. */
    boolean hasContents();

    /**
     * Whether its lengths scale with the page's zoom. False for the document's own chrome, which keeps the device's
     * scale at every zoom as a browser's scrollbars do: its effective zoom starts from {@link StyleEngine#deviceScale}.
     */
    default boolean followsPageZoom() {
        return true;
    }

    /** The parent an inherited property is taken from. The composed parent on the node tree. */
    @Nullable
    default Styleable inheritsFrom() {
        return getParent();
    }

    /** Each element that {@link #inheritsFrom()} this one, but a frozen one: it is styled when it thaws. */
    default void forEachInheritor(Consumer<? super Styleable> each) {
    }

    /** The id of the theme set on this element itself, for it and everything that inherits from it; null for none. */
    @Nullable
    default String themeId() {
        return null;
    }

    /** The host of the shadow tree this is inside, or null when it is not inside one. */
    @Nullable
    Styleable shadowHost();

    /** Its children, as CSS counts them: what {@code :has()} searches. */
    List<? extends Styleable> styledChildren();

    /** The top of its own shadow tree, as CSS counts it; empty when it hosts none. {@code :host:has()} searches it. */
    List<? extends Styleable> shadowChildren();

    /** This element's own shadow tree, as what a sheet is installed for, or null when it hosts none. */
    @Nullable
    StyleScope ownShadow();

    /**
     * The slot this is in, in its parent's shadow tree, or null. As last assigned, and never assigned here: a worker
     * asks.
     */
    @Nullable
    Styleable slottedInto();

    /** This element's {@code ::part()} name when it is a part of its host's shadow tree, else null. */
    @Nullable
    String partName();

    /** The element this is the {@code ::backdrop} of, or null. */
    @Nullable
    default Styleable backdropOf() {
        return null;
    }

    /** {@code :has-slotted}: a slot with something assigned to it. */
    default boolean hasSlotted() {
        return false;
    }

    /**
     * Whether this is open: a dialog or popover showing, a find bar or menu bar opened. False by default.
     *
     * <p>{@code :open} reads {@link #matchesOpen()}, which is this unless the element shows its open look later.</p>
     */
    default boolean isOpen() {
        return false;
    }

    /**
     * What {@code :open} reads: {@link #isOpen()}, unless the element shows its open look later than it opens.
     *
     * <pre>{@code
     * popover.show();       // isOpen() is true now, and matchesOpen() from its first frame with a box,
     *                       // so a sheet's fade in starts from the closed look
     * }</pre>
     *
     * <p>A pseudo-class rather than a class, because an outer sheet can read it after {@code ::part()}: a dropdown's
     * menu is {@code dropdown::part(menu):open}.</p>
     */
    default boolean matchesOpen() {
        return isOpen();
    }

    /** It was matched and styled again, so what it counts may be another number. */
    default void restyled() {
    }

    /**
     * Whether {@code content-visibility: auto} leaves this element out now, as something far from the view: the cascade
     * passes it by, and it is matched whole when it comes back.
     */
    default boolean leavesOutStyle() {
        return false;
    }

    /** {@code :root}: the top of a tree, a document or a detached element's root. */
    default boolean isRoot() {
        return getParent() == null;
    }

    // ── State, for the pseudo-classes ────────────────────────────────────────

    /**
     * A pseudo-state this element has been FORCED into, or null to use the real one.
     *
     * <p>What a devtools {@code :hov} panel writes: a rule can be made to apply with no pointer, no
     * focus and nothing pressed, so a hover state can be read at leisure instead of chased. Null is the
     * ordinary answer and means "ask the getter" — it is not the same as {@code FALSE}, which forces the
     * state OFF against a real pointer.</p>
     *
     * <p>Default null, so a {@link Styleable} that is not an element needs no opinion.</p>
     */
    @Nullable
    default Boolean forcedState(PseudoClasses pseudo) {
        return null;
    }

    /** The element's own states, which {@code :state()} reads. Replaced when one changes, never written into. */
    default Set<String> customStates() {
        return Collections.emptySet();
    }

    boolean isEnabled();

    boolean isChecked();

    boolean isBlank();

    /** Hidden behind something in a 3D view ({@code :occluded}): a scene marker's own. */
    default boolean isOccluded() {
        return false;
    }

    boolean isInvalid();

    /**
     * {@code :read-write}: the player can type into this. {@code :read-only} is every element where it's false.
     *
     * <pre>{@code
     * textfield:read-write { border-color: var(--accent); }
     * texteditor:read-only { background: var(--panel-dim); }   // panels and text are :read-only too
     * }</pre>
     */
    default boolean isReadWrite() {
        return false;
    }

    /** {@code :placeholder-shown}: no value, and a hint to show in its place. */
    default boolean isPlaceholderShown() {
        return false;
    }

    /** {@code :indeterminate}: a progress bar that doesn't know how far along it is. */
    default boolean isIndeterminate() {
        return false;
    }

    /**
     * Whether this checks what's entered into it, so that it's either {@code :valid} or {@code :invalid}. A plain
     * element is neither, as in browsers.
     */
    default boolean checksInput() {
        return false;
    }

    /** {@code :modal}: a dialog opened with {@code showModal()}. */
    default boolean isModal() {
        return false;
    }

    /** {@code :popover-open}: a popover showing, from its first frame with a box. See {@link #matchesOpen()}. */
    default boolean isPopoverOpen() {
        return false;
    }

    boolean isHovered();

    boolean isPressed();

    boolean isFocused();

    boolean isFocusVisible();

    boolean isFocusWithin();

    /**
     * The {@code inert} ATTRIBUTE on this node alone — not the full predicate, which also asks whether
     * a modal is open over this node's scope.
     *
     * <p>Here rather than only on a node because the two engines' sessions both refuse a report from an
     * inert element, and {@code Styleable} is the seam they share. @see com.crystalgui.ui.dom.UIElement</p>
     */
    boolean isInertAttribute();

    /**
     * Whether this node takes text — a field, an editor, anything with a caret.
     *
     * <p>Not a style question, and here for the same reason as {@link #isInertAttribute()}: a client
     * session must not apply a delta over what somebody is typing, and that check has to work on both
     * engines. It is also what stops the keyboard-activation bridge turning a space into a click.</p>
     */
    boolean consumesTextInput();

    // ── The store and the engine ─────────────────────────────────────────────

    /** The candidate store — every value ever set, at every origin, and the two winner maps. */
    ElementStyle getStyle();

    /** The engine styling the tree this is in, or null while it is in none. */
    @Nullable
    StyleEngine styleEngine();

    // ── Callbacks the cascade makes ──────────────────────────────────────────

    /** Computed values changed. */
    void onStyleChanged();

    /** Its theme went from a dark one to a light one, or back, so an icon with two drawings shows the other. */
    default void onThemeLightChanged() {
    }

    /** A layout-affecting value changed; whatever lays this out has to run again. */
    void markTreeDirty();

    /**
     * One property's real value changed. The old engine runs the property's listeners here (which is
     * how its layout properties reach the layout engine); the node tree records it for the box tree.
     */
    void computedChanged(StyleProperty<?> property, @Nullable Object oldValue, @Nullable Object newValue);
}
