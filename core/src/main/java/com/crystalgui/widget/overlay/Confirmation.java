package com.crystalgui.widget.overlay;

import com.crystalgui.ui.dom.UIDocument;
import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgui.ui.event.KeyboardEvent;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.Checkbox;
import com.crystalgui.widget.text.UIText;

import javax.annotation.Nullable;
import java.util.function.Predicate;

/**
 * A question before an action: a card with no title bar, saying what is about to happen, then Cancel and the answers.
 *
 * <pre>{@code
 * new Confirmation("Delete 'a.java'?")
 *         .detail("You can undo this with Ctrl+Z.")
 *         .delete("Delete", this::deleteFile)
 *         .open(row);
 * }</pre>
 *
 * <p>With something of your own above the question, a checkbox and two answers:</p>
 *
 * <pre>{@code
 * Checkbox keep = new Checkbox("Don't ask again");
 * new Confirmation("Open Project")
 *         .header(projectHeader)                       // drawn in place of the title
 *         .message("Where would you like to open this project?")
 *         .option(keep)                                // read keep.isChecked() in an answer
 *         .answer("New Window", this::openBeside)
 *         .primary("This Window", this::openHere)
 *         .open(host);
 * }</pre>
 *
 * <p>With content of your own, such as a list to tick, in a card sized by its class:</p>
 *
 * <pre>{@code
 * Confirmation asked = new Confirmation("Export").styled("export-card").body(list).primary("Export", this::export);
 * asked.primaryButton().setEnabled(false);   // until something is ticked
 * asked.open(from);
 * }</pre>
 *
 * <ul>
 *   <li>An {@link #option} stands at the left of the answers' row.</li>
 *   <li>It can be dragged from anywhere but its buttons and checkbox.</li>
 *   <li>Cancel is always there, before the answers. Escape cancels too.</li>
 *   <li>The last {@link #primary} or {@link #delete} answer has focus, so Enter takes it; Cancel has it where
 *       there is none or that answer is disabled. Left and Right move between the answers.</li>
 *   <li>An answer runs after the card has closed. {@link #open} does nothing from an element out of any
 *       document.</li>
 * </ul>
 */
public final class Confirmation {

    /** On the dialog, for a sheet. */
    public static final String CLASS = "confirmation";

    public static final String TITLE_CLASS = "confirmation-title";
    /** On the {@link #icon} beside the title. */
    public static final String ICON_CLASS = "confirmation-icon";
    public static final String DETAIL_CLASS = "confirmation-detail";
    public static final String MESSAGE_CLASS = "confirmation-message";
    public static final String LOCATION_CLASS = "confirmation-location";
    public static final String ACTIONS_CLASS = "confirmation-actions";
    public static final String CANCEL_CLASS = "confirmation-cancel";
    /** On the {@link #delete} answer, which the sheet marks with the delete icon. */
    public static final String DELETE_CLASS = "confirmation-delete";
    /** {@code :state(has-option)} on a dialog with an {@link #option}, which the sheet makes wider. */
    public static final String HAS_OPTION_STATE = "has-option";
    /** {@code :state(primary)} on the answer the sheet fills with the accent. */
    public static final String PRIMARY_STATE = "primary";

    private final Dialog dialog;
    private final UIElement actions = new UIElement();
    private final Button cancel = new Button("Cancel");
    private boolean answered;
    private final String title;
    @Nullable
    private UIElement header;
    @Nullable
    private UIElement icon;
    @Nullable
    private String detail, message, location, wholeLocation;
    @Nullable
    private Checkbox option;
    @Nullable
    private Button focused;
    @Nullable
    private TextField field;
    @Nullable
    private UIElement body, under;
    private Predicate<String> accepts = typed -> !typed.isBlank();
    private boolean modeless;
    /** The primary answer, which Enter in the {@link #field} gives. */
    @Nullable
    private Button expected;
    private Runnable expectedRun = () -> { };

    /** @param title what is asked, and the dialog's name. */
    public Confirmation(String title) {
        this.title = title;
        this.dialog = new Dialog(title);
        dialog.addClass(CLASS);
        dialog.dragFromAnywhere();
        actions.addClass(ACTIONS_CLASS);
        cancel.addClass(CANCEL_CLASS);
        cancel.onPressed.connect(dialog::close);
        actions.append(cancel);
    }

    /** Draws {@code header} at the top in place of the title, such as the thing asked about with its picture. */
    public Confirmation header(UIElement header) {
        this.header = header;
        return this;
    }

    /**
     * A picture of what is asked about, beside the title and the detail.
     *
     * <pre>{@code
     * new Confirmation("Delete map.png?").icon(new UIImage(file)).delete("Delete", this::delete).open(row);
     * }</pre>
     */
    public Confirmation icon(UIElement icon) {
        this.icon = icon;
        return this;
    }

    /**
     * Where the thing asked about is, on one line under the title. {@code shown} may leave folders out; {@code whole}
     * is then its tooltip.
     *
     * <pre>{@code
     * new Confirmation("Delete directory \"ui\"?").location("app/src/\u2026/gui", "app/src/main/java/com/x/gui");
     * }</pre>
     */
    public Confirmation location(String shown, String whole) {
        this.location = shown;
        this.wholeLocation = whole;
        return this;
    }

    /** A smaller line under the title: what the answer costs, or how to take it back. */
    public Confirmation detail(String detail) {
        this.detail = detail;
        return this;
    }

    /** The question in full, for a card whose title is its {@link #header}. */
    public Confirmation message(String message) {
        this.message = message;
        return this;
    }

    /** A choice beside the answer, such as "Don't ask again". Read it inside the answer. */
    public Confirmation option(Checkbox option) {
        this.option = option;
        return this;
    }

    /**
     * What the quiet answer says, and what runs when it is the answer: its button, Escape or the close button.
     *
     * <pre>{@code
     * new Confirmation("Rename File").message("Rename to \"a (2).md\"?")
     *         .cancel("No", this::leaveIt).primary("Yes", this::rename).open(row);
     * }</pre>
     */
    public Confirmation cancel(String label, Runnable run) {
        cancel.setText(label);
        dialog.onClosed.connect(() -> {
            if (answered) return;
            answered = true;
            run.run();
        });
        return this;
    }

    /**
     * A line to type, under the question. It opens focused with its text selected, Enter in it gives the
     * {@link #primary} answer and Escape cancels; that answer is disabled while the line is blank.
     *
     * <pre>{@code
     * TextField name = new TextField();
     * name.setText("notes.txt");
     * new Confirmation("Rename File").field(name).primary("Rename", () -> rename(name.getText().trim())).open(row);
     * }</pre>
     */
    public Confirmation field(TextField field) {
        this.field = field;
        return this;
    }

    /**
     * Which lines the {@link #field} takes: the {@link #primary} answer is disabled, and Enter does nothing, while this
     * says no. A blank line is never taken.
     *
     * <pre>{@code
     * new Confirmation("New File").field(name).accepting(typed -> !taken(typed)).primary("Create", this::create);
     * }</pre>
     */
    public Confirmation accepting(Predicate<String> lines) {
        this.accepts = typed -> !typed.isBlank() && lines.test(typed);
        return this;
    }

    /** Content of your own under the {@link #field}, such as what is wrong with the line typed. */
    public Confirmation under(UIElement under) {
        this.under = under;
        return this;
    }

    /** Content of your own, between the words and the answers. The card is not dragged from inside its controls. */
    public Confirmation body(UIElement body) {
        this.body = body;
        return this;
    }

    /** A class on the dialog, for a sheet to size or lay out this card. */
    public Confirmation styled(String cssClass) {
        dialog.addClass(cssClass);
        return this;
    }

    /**
     * Leaves the page behind it usable, for a question about something still being looked at. It takes focus as any
     * dialog does, on its first control.
     */
    public Confirmation modeless() {
        this.modeless = true;
        return this;
    }

    /**
     * The last {@link #primary} answer's button, to disable while it cannot be given.
     *
     * @throws IllegalStateException before {@link #primary}
     */
    public Button primaryButton() {
        if (expected == null) throw new IllegalStateException("no primary answer yet");
        return expected;
    }

    /** A plain answer. */
    public Confirmation answer(String label, Runnable run) {
        add(label, run);
        return this;
    }

    /** The answer expected, filled with the accent. */
    public Confirmation primary(String label, Runnable run) {
        Button button = add(label, run);
        button.setState(PRIMARY_STATE, true);
        focused = button;
        expected = button;
        expectedRun = run;
        return this;
    }

    /** An answer that deletes something: red, with the delete icon. */
    public Confirmation delete(String label, Runnable run) {
        Button button = add(label, run);
        button.addClass(DELETE_CLASS);
        button.setPreIcon(new UIElement());
        focused = button;
        return this;
    }

    private Button add(String label, Runnable run) {
        Button button = new Button(label);
        button.onPressed.connect(() -> {
            answered = true;
            dialog.close();
            run.run();
        });
        actions.append(button);
        return button;
    }

    /**
     * Shows it over the window {@code from} is in, modal unless {@link #modeless}. Once only.
     *
     * @return the dialog shown, or null where {@code from} is in no document
     */
    @Nullable
    public Dialog open(@Nullable UIElement from) {
        UIDocument window = from == null ? null : from.document();
        if (window == null) return null;
        UIElement content = dialog.getContent();
        UIElement words = content;
        if (icon != null) {
            UIElement subject = new UIElement();
            subject.addClass("confirmation-subject");
            words = new UIElement();
            words.addClass("confirmation-subject-words");
            // In a box of its own: an icon's glyph is its background, which the tile would replace
            UIElement tile = new UIElement();
            tile.addClass(ICON_CLASS);
            tile.append(icon);
            subject.append(tile);
            subject.append(words);
            content.append(subject);
        }
        if (header != null) words.append(header);
        else words.append(text(title, TITLE_CLASS));
        if (location != null) {
            UIText where = text(location, LOCATION_CLASS);
            if (!location.equals(wholeLocation)) Tooltip.attach(where, wholeLocation);
            words.append(where);
        }
        if (detail != null) words.append(text(detail, DETAIL_CLASS));
        if (message != null) content.append(text(message, MESSAGE_CLASS));
        if (option != null) {
            actions.insertAt(0, option);
            dialog.setState(HAS_OPTION_STATE, true);
        }
        if (body != null) content.append(body);
        if (field != null) content.append(field);
        if (under != null) content.append(under);
        content.append(actions);

        // The document hosts it, not the row it was raised over, which would hear its presses
        dialog.setTheme(Tooltip.themeAround(from));
        window.addOverlay(dialog, null);
        dialog.removeWhenClosed();
        if (modeless) {
            dialog.show();
            return dialog;
        }
        dialog.showModal();
        // After showModal, whose focusing steps run inside it
        if (field != null) {
            typeInto(field, window);
        } else {
            window.focus().requestFocus(focused != null && focused.isEnabled() ? focused : cancel);
        }
        return dialog;
    }

    private void typeInto(TextField field, UIDocument window) {
        Button answer = expected;
        if (answer != null) {
            answer.setEnabled(accepts.test(field.getText()));
            field.onTextChanged.connect(typed -> answer.setEnabled(accepts.test(typed)));
        }
        // Ahead of the field, which keeps Escape to undo what was typed
        dialog.events.getGroup(KeyboardEvent.Down.class).attachListener((element, event) -> {
            if (window.focus().focused() != field) return;
            if (event.getKeyCode() == CgKeyCodes.KEY_ESCAPE) {
                dialog.close();
            } else if (event.getKeyCode() == CgKeyCodes.KEY_RETURN && answer != null) {
                if (accepts.test(field.getText())) {
                    answered = true;
                    dialog.close();
                    expectedRun.run();
                }
            } else {
                return;
            }
            event.stopPropagation();
        }, true, false);
        window.focus().requestFocus(field);
        field.selectAll();
    }

    private static UIText text(String words, String cssClass) {
        UIText text = new UIText(words);
        text.addClass(cssClass);
        return text;
    }
}
