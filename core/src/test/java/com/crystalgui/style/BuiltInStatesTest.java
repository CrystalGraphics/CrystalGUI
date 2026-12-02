package com.crystalgui.style;

import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.config.control.TextControl;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.display.ProgressBar;
import com.crystalgui.widget.overlay.Dialog;
import com.crystalgui.widget.overlay.Dropdown;
import com.crystalgui.widget.overlay.Popover;
import com.crystalgui.widget.texteditor.TextEditor;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Each built-in state on its real control, changed by the call that really changes it, and read through a rule. */
public class BuiltInStatesTest extends UiDocumentTestBase {

    private static final int GREEN = 0xFF008000;

    private UIElement root;

    @Before
    public void build() {
        root = new UIElement().layout(l -> l.width(400).height(300));
        document.append(root);
    }

    private void sheet(String css) {
        document.styles().addStylesheet(StyleSheet.parse(css));
    }

    private static UIElement partNamed(UIElement host, String part) {
        for (UIElement each : host.composedSubtree()) {
            if (part.equals(each.partName())) return each;
        }
        throw new AssertionError("no part " + part);
    }

    private static boolean green(UIElement element) {
        return element.computedStyle().get(StylePropertyRegistry.BACKGROUND_COLOR) == GREEN;
    }

    @Test
    public void readWriteFollowsWhatThePlayerCanTypeInto() {
        sheet(":read-write { background-color: #008000; }");
        TextField field = new TextField();
        TextEditor editor = new TextEditor();
        UIElement panel = new UIElement();
        root.append(field, editor, panel);
        frame();
        assertTrue(green(field));
        assertTrue(green(editor));
        assertFalse("a panel is read-only", green(panel));

        field.setEnabled(false);
        editor.setReadOnly(true);
        frame();
        assertFalse("a disabled field", green(field));
        assertFalse("a read-only editor", green(editor));

        editor.setReadOnly(false);
        frame();
        assertTrue(green(editor));
    }

    @Test
    public void readOnlyIsEveryOtherElement() {
        sheet(":read-only { background-color: #008000; }");
        TextEditor editor = new TextEditor();
        UIElement panel = new UIElement();
        root.append(editor, panel);
        frame();
        assertTrue("panels and text too, as in the HTML spec", green(panel));
        assertFalse(green(editor));
        editor.setReadOnly(true);
        frame();
        assertTrue(green(editor));
    }

    @Test
    public void placeholderShownIsAnEmptyFieldWithAHint() {
        sheet("textfield:placeholder-shown { background-color: #008000; }");
        TextField field = new TextField();
        root.append(field);
        frame();
        assertFalse("no hint", green(field));

        field.setPlaceholder("Search");
        frame();
        assertTrue("without focus too", green(field));

        field.setText("wolf");
        frame();
        assertFalse(green(field));
        field.setText("");
        frame();
        assertTrue(green(field));
    }

    @Test
    public void indeterminateFollowsTheBarsMode() {
        sheet("progressbar:indeterminate::part(fill) { background-color: #008000; }");
        ProgressBar bar = new ProgressBar();
        root.append(bar);
        frame();
        UIElement fill = partNamed(bar, ProgressBar.FILL_PART);
        assertTrue("a new bar has no progress yet", green(fill));

        bar.setFraction(0.5f);
        frame();
        assertFalse(green(fill));
        document.styles().resetRematchCountForTesting();
        bar.setFraction(0.6f);
        frame();
        assertFalse(green(fill));
        assertEquals("progress alone re-matches nothing", 0, document.styles().rematchCountForTesting());
        bar.setFraction(-1f);
        frame();
        assertTrue(green(fill));
        assertFalse("the class is gone", bar.hasClass("__indeterminate__"));
    }

    @Test
    public void validIsOnlyForElementsThatCheckWhatsEntered() {
        sheet(":valid { background-color: #008000; }");
        TextField field = new TextField().setPattern("[0-9]*");
        TextControl control = new TextControl();
        UIElement panel = new UIElement();
        root.append(field, control, panel);
        frame();
        assertTrue(green(field));
        assertTrue(green(control));
        assertFalse("plain elements are neither, as in browsers", green(panel));

        field.setText("wolf");
        frame();
        assertFalse("now :invalid", green(field));
    }

    @Test
    public void modalIsADialogOpenedWithShowModal() {
        sheet("dialog:modal { background-color: #008000; } dialog:modal .note { background-color: #008000; }");
        Dialog dialog = new Dialog("Panel");
        UIElement note = new UIElement().addClass("note");
        dialog.getContent().append(note);
        root.append(dialog);
        frame();
        dialog.show();
        frame();
        assertFalse("modeless", green(dialog));
        dialog.close();
        frame();

        dialog.showModal();
        frame();
        assertTrue(green(dialog));
        assertTrue("and what's inside it", green(note));
        dialog.close();
        frame();
        assertFalse(green(dialog));
        assertFalse(green(note));
    }

    @Test
    public void popoverOpenStartsOnItsFirstFrameWithABox() {
        sheet(":popover-open { background-color: #008000; } :popover-open > .item { background-color: #008000; }");
        Popover popover = new Popover();
        UIElement item = new UIElement().addClass("item");
        popover.append(item);
        root.append(popover);
        frame();

        popover.showFor(root, null);
        assertTrue(popover.isOpen());
        document.calculateStyle(0f);
        assertFalse("held off until it has a box, so its fade in plays", green(popover));
        assertFalse(":open too", PseudoClasses.OPEN.applies(popover));
        frame();
        frame();
        assertTrue(green(popover));
        assertTrue("and what's inside it", green(item));
        assertTrue(":open reads the same on a popover", PseudoClasses.OPEN.applies(popover));

        popover.hide();
        frame();
        assertFalse(green(popover));
        assertFalse(green(item));
    }

    @Test
    public void aPopoverShownInlineIsOpenAtOnce() {
        sheet(":popover-open { background-color: #008000; }");
        Popover preview = new Popover();
        root.append(preview.presentInline());
        frame();
        assertTrue(green(preview));
        assertFalse("for logic it isn't open", preview.isOpen());
    }

    @Test
    public void aPlayersForcedStateSurvivesAPopoversReveal() {
        Popover popover = new Popover();
        popover.append(new UIElement());
        root.append(popover);
        frame();
        popover.forceState(PseudoClasses.OPEN, false);
        popover.showFor(root, null);
        frame();
        frame();
        assertFalse("a devtools force wins over the reveal", PseudoClasses.OPEN.applies(popover));
        assertTrue(PseudoClasses.POPOVER_OPEN.applies(popover));
    }

    @Test
    public void aStateWorksAfterPart() {
        sheet("dropdown::part(menu):popover-open { background-color: #008000; }");
        Dropdown dropdown = new Dropdown().addOptions("Wolf", "Fox");
        root.append(dropdown);
        frame();
        dropdown.getMenu().showFor(dropdown, dropdown);
        frame();
        frame();
        assertTrue(green(dropdown.getMenu()));
        assertEquals("opening leaves it in the dropdown's shadow tree", dropdown, dropdown.getMenu().shadowHost());
    }

    @Test
    public void aDialogStaysOpenToOpen() {
        Dialog dialog = new Dialog("Panel");
        root.append(dialog);
        frame();
        dialog.show();
        frame();
        assertTrue(":open still chooses an open dialog", PseudoClasses.OPEN.applies(dialog));
        assertFalse("and :popover-open doesn't", PseudoClasses.POPOVER_OPEN.applies(dialog));
        assertEquals(false, PseudoClasses.MODAL.applies(dialog));
    }
}
