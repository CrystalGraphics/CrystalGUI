package com.crystalgui.widget.overlay;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import javax.annotation.Nullable;

import com.crystalgui.core.attribute.AttributeSet;
import com.crystalgui.style.StyleGroup;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.Checkbox;
import com.crystalgui.widget.scroll.ScrollerView;
import com.crystalgui.widget.text.UIText;

import dev.vfyjxf.taffy.style.FlexDirection;
import dev.vfyjxf.taffy.style.FlexWrap;
import dev.vfyjxf.taffy.style.TaffyDisplay;

/**
 * <b>Paste Attributes</b> — choose which of the copied properties actually land.
 *
 * <pre>{@code
 * PasteAttributesDialog.open(from, copied, target::pasteAttributes);
 * }</pre>
 *
 * <p>Premiere's and DaVinci Resolve's window, and Excel's Paste Special before both: a checkbox per
 * property under a heading its owner chose, with a master tick per group. Everything is on by default,
 * which is what all three do — the common case is "give this one the same treatment", and the boxes are
 * there for the times it is not.</p>
 *
 * <p><b>It lists only what was copied.</b> Resolve shows its whole catalogue and greys out what is absent;
 * here the set carries exactly the properties the source had. A window offering forty rows of which three
 * are live is a worse way to answer the same question.</p>
 *
 * <h3>Modeless</h3>
 *
 * <p>The choice is about two elements that are both on screen behind it. A modal blocks looking at either
 * one, which is the first thing anybody does when a checkbox list asks them a question about their own
 * document.</p>
 */
public final class PasteAttributesDialog {

    public static final String DIALOG_CLASS = "paste-attributes";

    /** The From/To block, one of its lines, and the two halves of a line. */
    public static final String HEADER_CLASS = "paste-header";

    public static final String LINE_CLASS = "paste-line";

    public static final String KEY_CLASS = "paste-key";

    public static final String VALUE_CLASS = "paste-value";

    /** The rule under the header, separating what is being pasted from what of it to take. */
    public static final String RULE_CLASS = "paste-rule";

    /** What scrolls: every group and its section, between the header and the buttons. */
    public static final String GROUPS_CLASS = "paste-groups";

    /** The boxed grid of properties under a heading. */
    public static final String SECTION_CLASS = "paste-section";

    /** A group's master tick, the row of properties under it, and one property. */
    public static final String GROUP_CLASS = "paste-group";

    public static final String ITEM_CLASS = "paste-item";

    /** The one checkbox that is not a property. */
    public static final String REMEMBER_CLASS = "paste-remember";

    /**
     * On a window whose biggest group holds fewer than {@link #COLUMNS} properties, so the sheet can
     * open it narrower.
     *
     * <p>The biggest group's size is the one thing about the width that only the window itself knows. It says how many columns are WANTED and
     * says nothing about what one is worth; the sheet owns every number. @see #chooseWidth</p>
     */
    public static final String NARROW_STATE = "narrow";

    public static final String ACTIONS_CLASS = "paste-actions";

    /** The two buttons, so they can be sized together and kept off the left of the row. */
    public static final String BUTTONS_CLASS = "paste-buttons";

    private PasteAttributesDialog() {
    }

    /**
     * Opens the window on the document {@code from} belongs to.
     *
     * @param onApply given the chosen subset, never the whole set unless everything is ticked
     * @return the window it opened, or null when there was nothing to ask about
     */
    @Nullable
    public static Dialog open(@Nullable UIElement from, AttributeSet copied, String target,
                              Consumer<AttributeSet> onApply) {
        return open(from, copied, target, onApply, chosen -> { });
    }

    /** As {@link #open(UIElement, AttributeSet, String, Consumer)}; {@code onRemember} hears a subset the user asked not to be asked about again. */
    @Nullable
    public static Dialog open(@Nullable UIElement from, AttributeSet copied, String target,
                              Consumer<AttributeSet> onApply, Consumer<AttributeSet> onRemember) {
        UIDocument window = from == null ? null : from.document();
        if (window == null || copied.isEmpty()) return null;

        Dialog dialog = new Dialog("Paste Attributes");
        dialog.addClass(DIALOG_CLASS);

        // FROM AND TO, both named. Resolve's header, and the reason for the second line is that a paste
        // acts on something the window is sitting over: saying only where it came from leaves the more
        // consequential half -- what is about to change -- to be inferred from what was selected.
        UIElement header = new UIElement();
        header.addClass(HEADER_CLASS);
        StyleGroup.defaultPipeline(header.getStyle().getLayoutGroup(),
                l -> l.display(TaffyDisplay.FLEX).flexDirection(FlexDirection.COLUMN));
        header.append(line("From", copied.source()), line("To", target));
        dialog.getContent().append(header);

        UIElement rule = new UIElement();
        rule.addClass(RULE_CLASS);
        dialog.getContent().append(rule);

        // THE GROUPS SCROLL, the header and the buttons do not. A composite property offers a section
        // per function now, so the number of sections is a property of what was copied rather than
        // something this window can size itself around -- an element with a transform, a gradient and a
        // border can fill a screen. Header and actions stay put because they are the two things you
        // navigate BY: what this is about, and the way out.
        ScrollerView groups = new ScrollerView();
        groups.addClass(GROUPS_CLASS);
        dialog.getContent().append(groups);

        // PAIRED, not two parallel lists. The boxes are built group by group while the entries arrive in
        // the order the carrier listed them, so an index into one is not an index into the other -- Apply
        // would tick the property that happened to share a position with the box.
        Map<Checkbox, AttributeSet.Entry> chosenBy = new LinkedHashMap<>();
        Map<Checkbox, List<Checkbox>> owned = new LinkedHashMap<>();

        for (String group : copied.groups()) {
            // THE HEADING SITS ABOVE THE BOX, not inside it. Resolve's arrangement, and it is the one that
            // survives a wrapped row: put the master tick in with its properties and it becomes the first
            // item of the grid, indistinguishable at a glance from the things it governs.
            Checkbox master = new Checkbox(group);
            master.addClass(GROUP_CLASS);
            groups.append(master);

            // THE SECTION IS THE GRID. A wrapped row three across, because a list running straight down
            // makes a window as tall as the source element has properties.
            UIElement section = new UIElement();
            section.addClass(SECTION_CLASS);
            StyleGroup.defaultPipeline(section.getStyle().getLayoutGroup(),
                    l -> l.display(TaffyDisplay.FLEX).flexDirection(FlexDirection.ROW).flexWrap(FlexWrap.WRAP));
            groups.append(section);

            List<Checkbox> members = new ArrayList<>();
            for (AttributeSet.Entry entry : copied.entries()) {
                if (!entry.slot().group().equals(group)) continue;
                // NOT TICKED. Everything ticked is "paste all of it unless you object", which is the
                // whole set on the target the moment somebody presses the default button -- and every
                // property they did not want has to be found and cleared first. Nothing ticked asks the
                // question the window is for: which of these. @see #followTheTicks
                Checkbox item = new Checkbox(entry.slot().label());
                item.addClass(ITEM_CLASS);
                chosenBy.put(item, entry);
                members.add(item);
                section.append(item);
            }
            owned.put(master, members);
        }

        wireGroups(owned);
        chooseWidth(dialog, owned);

        Checkbox remember = new Checkbox("Don't show until next copy");
        remember.addClass(REMEMBER_CLASS);

        // ONE ROW: the standing choice on the left, the two ways out on the right. Resolve's, and it is
        // also the only arrangement in which "Don't show until next copy" reads as belonging to Apply
        // rather than to the last group of checkboxes above it.
        UIElement actions = new UIElement();
        actions.addClass(ACTIONS_CLASS);
        StyleGroup.defaultPipeline(actions.getStyle().getLayoutGroup(),
                l -> l.display(TaffyDisplay.FLEX).flexDirection(FlexDirection.ROW));
        dialog.getContent().append(actions);
        actions.append(remember);

        UIElement buttons = new UIElement();
        buttons.addClass(BUTTONS_CLASS);
        StyleGroup.defaultPipeline(buttons.getStyle().getLayoutGroup(),
                l -> l.display(TaffyDisplay.FLEX).flexDirection(FlexDirection.ROW));
        actions.append(buttons);
        Button apply = new Button("Apply");
        Button cancel = new Button("Cancel");
        buttons.append(apply, cancel);

        // APPLY FOLLOWS THE TICKS, which nothing had to do while they all started on: a paste with
        // nothing chosen closes the window and changes nothing, and a button that silently does nothing
        // is worse than one that says it cannot. Attached per item rather than per group, because a
        // group's tick reaches its members through `setChecked` and every member announces.
        Runnable followTheTicks = () -> {
            boolean any = false;
            for (Checkbox item : chosenBy.keySet()) any |= item.isChecked();
            apply.setEnabled(any);
        };
        for (Checkbox item : chosenBy.keySet()) item.attachListener(ignored -> followTheTicks.run());
        followTheTicks.run();

        apply.onPressed.connect(() -> {
            Set<String> wanted = new HashSet<>();
            for (Map.Entry<Checkbox, AttributeSet.Entry> pair : chosenBy.entrySet()) {
                if (pair.getKey().isChecked()) wanted.add(pair.getValue().slot().id());
            }
            AttributeSet chosen = copied.keeping(slot -> wanted.contains(slot.id()));
            if (remember.isChecked()) onRemember.accept(chosen);
            dialog.close();
            if (!chosen.isEmpty()) onApply.accept(chosen);
        });
        cancel.onPressed.connect(dialog::close);

        window.addOverlay(dialog, from);
        dialog.removeWhenClosed();
        dialog.show();
        // AND THE FIRST TICK KEEPS THE FOCUS, which is Dialog's own behaviour -- its focusing steps take
        // the first focusable descendant. This used to be overridden onto Apply, because with every box
        // already ticked a stray Space cleared a whole group. Now Space ADDS one, which is what the
        // person came to do, so the override is not merely unnecessary: it would put the focus ring on a
        // button that starts disabled.
        return dialog;
    }

    /** One header line: a dimmed key and the name it is about. */
    /** The grid is three across at most. @see #NARROW_STATE */
    private static final int COLUMNS = 3;

    /**
     * Marks the window narrow when no group can fill a row.
     *
     * <p>The width is a starting size for a WRAP, so it has to be decided before anything is laid out
     * and cannot be read back off the boxes. What decides it is the biggest group: a copy holding one
     * group of two properties has nothing that would ever occupy a third column, and opening at the
     * three-column width leaves that column empty for the life of the window.</p>
     */
    private static void chooseWidth(Dialog dialog, Map<Checkbox, List<Checkbox>> owned) {
        int widest = 0;
        for (List<Checkbox> members : owned.values()) widest = Math.max(widest, members.size());
        if (widest < COLUMNS) dialog.setState(NARROW_STATE, true);
    }

    private static UIElement line(String key, String value) {
        UIElement row = new UIElement();
        row.addClass(LINE_CLASS);
        StyleGroup.defaultPipeline(row.getStyle().getLayoutGroup(),
                l -> l.display(TaffyDisplay.FLEX).flexDirection(FlexDirection.ROW));
        UIText label = new UIText(key);
        label.addClass(KEY_CLASS);
        UIText name = new UIText(value);
        name.addClass(VALUE_CLASS);
        row.append(label, name);
        return row;
    }

    /**
     * A master sets its own, and a member corrects its master.
     *
     * <p><b>Behind one guard, because {@code setChecked} announces.</b> Without it the two directions feed
     * each other: a master ticking its first member fires that member's listener, which recomputes the
     * master from a list only partly written, which fires the master's listener again. The visible result
     * was a group that set some of its boxes and not others, and a single member clearing the whole
     * group.</p>
     *
     * <p>Two directions are still wanted rather than one — a group tick left standing while its last
     * member is cleared says something untrue about what Apply will do.</p>
     */
    static void wireGroups(Map<Checkbox, List<Checkbox>> owned) {
        boolean[] settling = {false};
        for (Map.Entry<Checkbox, List<Checkbox>> group : owned.entrySet()) {
            Checkbox master = group.getKey();
            List<Checkbox> members = group.getValue();

            master.attachListener(value -> {
                if (settling[0]) return;
                settling[0] = true;
                try {
                    for (Checkbox item : members) item.setChecked(Boolean.TRUE.equals(value));
                } finally {
                    settling[0] = false;
                }
            });
            for (Checkbox item : members) {
                item.attachListener(ignored -> {
                    if (settling[0]) return;
                    settling[0] = true;
                    try {
                        boolean all = true;
                        for (Checkbox each : members) all &= each.isChecked();
                        master.setChecked(all);
                    } finally {
                        settling[0] = false;
                    }
                });
            }
        }
    }
}
