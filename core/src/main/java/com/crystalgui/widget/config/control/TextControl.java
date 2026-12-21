package com.crystalgui.widget.config.control;

import com.crystalgui.widget.config.ConfigControlContracts;
import com.crystalgui.ui.contract.WidgetContract;
import com.crystalgui.ui.contract.StateTypes;
import com.crystalgui.ui.contract.Event;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.core.config.ConfigDescriptor;
import com.crystalgui.widget.config.ValueControl;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.Supplier;

import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.input.DragScrub;
import com.crystalgui.ui.service.Drag;
import com.crystalgui.ui.event.KeyboardEvent;
import com.crystalgui.widget.overlay.Popover;
import com.crystalgui.widget.overlay.SuggestionList;
import com.crystalgui.widget.text.UIText;

/**
 * Free text, optionally constrained.
 *
 * <p>Unity reference: the {@code Reference} row in
 * {@code docs/research/unity-inspector/01-inspector-property.png}, and Swizzle's mask in
 * {@code docs/research/unity-nodes/08-validated-text.png}.</p>
 *
 * <h3>A rejected keystroke is not an erased one</h3>
 * <p>When a {@link ConfigDescriptor#validator()} refuses the text, this control declines to
 * <em>commit</em> and leaves what was typed on screen. It does not rewrite the field. Swizzle's mask is
 * the case that proves it: every prefix of a valid mask is itself valid, but reaching {@code "xy"} from
 * {@code "zw"} passes through states that are not — and a control that erased them would make the mask
 * uneditable except by deleting it entirely.</p>
 *
 * <p><b>With {@link ConfigDescriptor#suggestions()}</b> it offers values under the field as it is typed in — by
 * prefix, then containing what was typed — and the arrows, Enter and Escape drive the list while the caret stays
 * in the field. Any text is still accepted. Opening the field lists everything, so the offer can be browsed.</p>
 *
 * <p>The invalid state is CSS's to show, through {@code :invalid} — which is a pseudo-class this engine
 * already resolves from {@code isInvalid()}, so a theme styles it without any Java saying what invalid
 * looks like.</p>
 */
public class TextControl extends ValueControl<String> {

    public static final Name NAME = Name.of("textcontrol");

    /** The no-argument constructor the registry's factory needs, over a NEUTRAL
     * descriptor -- an unlabelled control of this kind, which is a real thing rather than a
     * placeholder. Nothing decodes one: the kit is {@code localOnly}, and the registration
     * exists so a theme can address {@code textcontrol } by tag. */
    public TextControl() {
        this(ConfigDescriptor.text("", ""), "");
    }

    /** Debounced, and committed on blur or Enter. */
    public static final Event<TextControl, String> CHANGED =
            ConfigControlContracts.changed();

    public static final WidgetContract<TextControl> CONTRACT = ConfigControlContracts.register(
            TextControl.class, "textcontrol", StateTypes.STRING, "", CHANGED);


    private final TextField field = new TextField();

    private boolean invalid;

    /** The arrow inside a field that suggests: what says there is a list, and a press opens it. */
    public static final String SUGGEST_ARROW_CLASS = "__suggest-arrow__";

    /** On the divider between two suggestion groups. */
    public static final String SUGGESTION_SEPARATOR_CLASS = SuggestionList.SEPARATOR_CLASS;

    /** Built only for a field that suggests. */
    @Nullable
    private final SuggestionList<String> suggestions;

    /**
     * The label beside the field scrubs the number it holds — {@code 72px}, {@code 1.5}, {@code 50%} — keeping the
     * unit, and does nothing while it holds a keyword like {@code auto}. What a CSS length is: a number or a word, and
     * only the number moves. @see Drag#scrub
     */
    @Override
    public boolean adoptLabel(UIElement label) {
        scrubHandle = label;
        showScrubbable();
        DragScrub.Quantity[] pressed = new DragScrub.Quantity[1];
        Drag.scrub(label, field, new DragScrub.Target() {
            @Override
            public boolean scrubbable() {
                pressed[0] = isEnabled() ? DragScrub.quantity(field.getText()) : null;
                return pressed[0] != null;
            }

            @Override
            public double start() {
                return pressed[0].value();
            }

            @Override
            public DragScrub.Spec spec() {
                return pressed[0].spec();
            }

            @Override
            public void apply(double value) {
                String text = pressed[0].written(value);
                setValue(text);
                commit(text);
            }

            @Override
            public void began() {
                addClass(NumberControl.SCRUBBING_CLASS);
                beginInteraction();
            }

            @Override
            public void ended() {
                removeClass(NumberControl.SCRUBBING_CLASS);
                endInteraction();
            }
        });
        return true;
    }

    /** The label that scrubs this field, once {@link #adoptLabel} was offered one. */
    @Nullable
    private UIElement scrubHandle;

    /** The scrub cursor while the field holds a number, and not over a keyword or a name it cannot move. */
    private void showScrubbable() {
        if (scrubHandle != null) {
            scrubHandle.toggleClass(NumberControl.SCRUB_HANDLE_CLASS, DragScrub.quantity(field.getText()) != null);
        }
    }

    public TextControl(ConfigDescriptor descriptor, String defaultValue) {
        super(NAME, descriptor, defaultValue);
        addClass("__text__");
        append(field);
        field.setText(defaultValue == null ? "" : defaultValue);
        if (descriptor.commitsWhileTyping()) field.setUpdateMode(TextField.UpdateMode.IMMEDIATE);
        if (descriptor.placeholder() != null) field.setPlaceholder(descriptor.placeholder()).setPlaceholderShownUnfocused(true);

        field.attachListener(text -> {
            // ASKED OF THE DESCRIPTOR NOW, never a copy: a refill hands this control the next subject's. @see #adopt
            Predicate<String> validator = descriptor().validator();
            boolean ok = validator == null || validator.test(text);
            if (ok != !invalid) {
                invalid = !ok;
                // The pseudo-class is re-evaluated on demand, not observed — without this the ring
                // never appears and the rule in the sheet looks like it does nothing.
                invalidateStyleMatch();
            }
            if (ok) commit(text);
            showScrubbable();
        });

        if (descriptor.suggestions() == null) {
            suggestions = null;
            return;
        }
        // THE CHIP PROMPT'S LIST, and its look: one way to be offered names in the kit. @see ClassChips
        // AUTO, LIGHT-DISMISSED: a press on something that takes no focus never blurs the field, so closing on
        // blur alone left the list open. The field is its invoker, so a press on the field keeps it.
        // NO FOCUS RESTORE: the list never takes focus, so closing it on blur handed focus straight back to the
        // field, whose focus reopened the list -- the first click away did nothing.
        Popover popover = new Popover().restoresFocus(false);
        popover.setMode(Popover.Mode.AUTO);
        popover.addClass(ClassChips.SUGGESTIONS_CLASS);
        append(popover);
        suggestions = new SuggestionList<String>(field, popover, name -> {
            UIText row = new UIText(name);
            row.addClass(ClassChips.SUGGESTION_CLASS);
            return row;
        }, this::accept);
        addClass("__suggests__");
        UIElement arrow = new UIElement();
        arrow.addClass(SUGGEST_ARROW_CLASS);
        arrow.setHitTest(true);
        arrow.onMouseDown.attachListener((element, event) -> {
            event.preventDefault();
            event.stopPropagation();
            if (suggestions.isOpen()) {
                suggestions.hide();
                return;
            }
            UIDocument window = document();
            if (window != null) window.focus().requestPointerFocus(field);
            refreshSuggestions("");
        }, false, true);
        append(arrow);
        field.setUpdateMode(TextField.UpdateMode.IMMEDIATE);
        field.setEmojiShortcodes(false);   // its own list takes the field's keys
        field.onFocus.attachListener((element, event) -> refreshSuggestions(""), false, true);
        field.onBlur.attachListener((element, event) -> suggestions.hide(), false, true);
        field.claimKeys((key, typed, modifiers) -> suggestions.claims(key));
        field.onKeyDown.attachListener((element, event) -> {
            if (suggestions.handle(event.getKeyCode())) {
                event.stopPropagation();
                event.preventDefault();
            } else if (event instanceof KeyboardEvent.Down down && isTyping(down.getKeyCode())) {
                // Filtered AFTER the keystroke lands, which the field's own listener does this same frame.
                field.document().scheduler().afterLayout(this, (delta, self) -> {
                    if (field.isFocused()) refreshSuggestions(field.getText());
                    { self.disconnect(); return; }
                });
            }
        }, false, true);
    }

    private static boolean isTyping(int key) {
        return key != CgKeyCodes.KEY_UP && key != CgKeyCodes.KEY_DOWN && key != CgKeyCodes.KEY_ESCAPE
                && key != CgKeyCodes.KEY_RETURN && key != CgKeyCodes.KEY_TAB;
    }

    /** Takes a suggestion as the value, as typing it and pressing Enter would. */
    private void accept(String suggestion) {
        field.setText(suggestion);
        commit(suggestion);
        if (suggestions != null) suggestions.hide();
    }

    /**
     * What is offered for {@code typed}, group by group: everything for nothing typed, else by prefix and then
     * containing it. A group nothing in matches is empty.
     */
    public List<List<String>> suggestionsFor(String typed) {
        List<List<String>> out = new ArrayList<>();
        Supplier<? extends List<? extends Collection<String>>> source = descriptor().suggestions();
        if (source == null) return out;
        String query = typed.trim().toLowerCase(Locale.ROOT);
        Set<String> seen = new HashSet<>();
        for (Collection<String> group : source.get()) {
            List<String> prefix = new ArrayList<>();
            List<String> contains = new ArrayList<>();
            for (String name : group) {
                if (!seen.add(name)) continue;
                String folded = name.toLowerCase(Locale.ROOT);
                if (query.isEmpty() || folded.startsWith(query)) prefix.add(name);
                else if (folded.contains(query)) contains.add(name);
            }
            prefix.addAll(contains);
            out.add(prefix);
        }
        return out;
    }

    private void refreshSuggestions(String typed) {
        if (suggestions != null) suggestions.showGroups(suggestionsFor(typed));
    }

    /** The list under a field that suggests, or null for one that does not. */
    @Nullable
    public Popover suggestionList() {
        return suggestions == null ? null : suggestions.popover();
    }

    public TextField field() {
        return field;
    }

    /** Text typed and not yet landed. */
    @Override
    public boolean isEditing() {
        return field.hasPendingEdit();
    }

    @Override
    public boolean isInvalid() {
        return invalid || super.isInvalid();
    }

    /** It checks every value typed into it, so it's always {@code :valid} or {@code :invalid}. */
    @Override
    public boolean checksInput() {
        return true;
    }

    @Override
    protected void writeToWidgets(@Nullable String value) {
        field.setText(value == null ? "" : value);
        showScrubbable();
        if (invalid) {
            invalid = false;
            invalidateStyleMatch();
        }
    }
}
