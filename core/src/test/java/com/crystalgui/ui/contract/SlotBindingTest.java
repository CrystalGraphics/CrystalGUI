package com.crystalgui.ui.contract;

import java.util.List;

import org.junit.Test;

import com.crystalgui.core.config.ConfigDescriptor;
import com.crystalgui.core.property.Property;
import com.crystalgui.core.undo.Edit;
import com.crystalgui.core.undo.UndoStack;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.config.ConfigControls;
import com.crystalgui.widget.config.ValueControl;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.Checkbox;
import com.crystalgui.widget.control.Slider;
import com.crystalgui.widget.control.Switch;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.text.UIText;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** One binding contract: a slot its widget declares, bound to a property, the one way for every control. */
public class SlotBindingTest extends UiDocumentTestBase {

    private <E extends UIElement> E shown(E element) {
        withDefaultStyles();
        viewport(400f, 300f);
        document.append(element);
        frame();
        return element;
    }

    @Test
    public void everyControlFollowsItsSlot() {
        Property<String> text = Property.of("a");
        Button button = shown(new Button());
        button.bind(Button.TEXT, text);
        Property<Boolean> on = Property.of(false);
        Checkbox checkbox = shown(new Checkbox());
        checkbox.bind(Checkbox.CHECKED, on);
        Switch toggle = shown(new Switch());
        toggle.bind(Switch.CHECKED, on);
        Property<Float> level = Property.of(0.25f);
        Slider slider = shown(new Slider());
        slider.bind(Slider.VALUE, level);
        TextField field = shown(new TextField());
        field.bind(TextField.VALUE, text);
        UIText label = shown(new UIText(""));
        label.bind(UIText.TEXT, text);

        text.set("b");
        on.set(true);
        level.set(0.75f);
        frame();
        assertEquals("b", button.getText());
        assertTrue(checkbox.isChecked());
        assertTrue(toggle.isChecked());
        assertEquals(0.75f, slider.getValue(), 1e-6f);
        assertEquals("b", field.getValue());
        assertEquals("b", label.getText());
    }

    @Test
    public void configControlsBindTheirValue() {
        Property<Double> number = Property.of(1d);
        Property<String> words = Property.of("x");
        Property<Boolean> flag = Property.of(false);
        Property<Integer> colour = Property.of(0xFF0000FF);
        Property<double[]> vector = Property.of(new double[] {1, 2, 3});
        List<ValueControl<?>> controls = List.of(
                ConfigControls.bound(ConfigDescriptor.number("n", "N"), number),
                ConfigControls.bound(ConfigDescriptor.text("t", "T"), words),
                ConfigControls.bound(ConfigDescriptor.bool("b", "B"), flag),
                ConfigControls.bound(ConfigDescriptor.color("c", "C"), colour),
                ConfigControls.bound(ConfigDescriptor.vector("v", "V", 3), vector));
        for (ValueControl<?> each : controls) shown(each);
        number.set(2d);
        words.set("y");
        flag.set(true);
        colour.set(0xFF00FF00);
        vector.set(new double[] {4, 5, 6});
        frame();
        assertEquals(2d, (Double) controls.get(0).getValue(), 0d);
        assertEquals("y", controls.get(1).getValue());
        assertEquals(Boolean.TRUE, controls.get(2).getValue());
        assertEquals(Integer.valueOf(0xFF00FF00), controls.get(3).getValue());
        assertArrayEquals(new double[] {4, 5, 6}, (double[]) controls.get(4).getValue(), 0d);
    }

    @Test
    public void twoWayWritesWhatTheUserDid() {
        Property<Boolean> on = Property.of(false);
        Checkbox checkbox = shown(new Checkbox());
        checkbox.bindBidirectional(Checkbox.CHECKED, on);
        checkbox.setChecked(true);
        assertTrue(on.get());

        Property<String> name = Property.of("");
        TextField field = shown(new TextField());
        field.bindBidirectional(TextField.VALUE, name);
        field.setText("Steve");
        field.commit();
        assertEquals("Steve", name.get());
    }

    @Test
    public void aSlotItsContractDoesNotDeclareIsRefused() {
        try {
            shown(new Button()).bind(Checkbox.CHECKED, Property.of(true));
        } catch (IllegalArgumentException expected) {
            return;
        }
        throw new AssertionError("a checkbox's slot bound on a button");
    }

    /** A drag along the track writes many values; the history holds one step for it. */
    @Test
    public void aSliderDragIsOneUndoStep() {
        UndoStack history = new UndoStack();
        float[] model = {0f};
        Property<Float> value = Property.derived(() -> model[0], v -> {
            history.push(new SetValue(model, model[0], v));
            model[0] = v;
        }).editedIn(history);
        Slider slider = shown(new Slider());
        slider.bindBidirectional(Slider.VALUE, value);
        Box box = slider.box();
        float y = box.y() + box.height() / 2f, left = box.x() + 2f, width = box.width() - 4f;

        press(left + width * 0.2f, y);
        frame();
        move(left + width * 0.5f, y);
        frame();
        move(left + width * 0.8f, y);
        frame();
        release(left + width * 0.8f, y);
        frame();

        assertTrue("the drag moved the model: " + model[0] + " over " + box, model[0] > 0.5f);
        assertEquals("one step for the whole drag", 1, history.undoDepth());
        assertTrue(history.undo());
        assertEquals("one undo puts it back", 0f, model[0], 0f);
        assertFalse(history.isMergeRunHeld());
    }

    @Test
    public void aRefusedEditMarksItsControlWithTheReason() {
        Property<String> name = Property.of("Alex").refusedBy(v -> v.isBlank() ? "A name is required" : null);
        TextField field = shown(new TextField());
        field.bindBidirectional(TextField.VALUE, name);
        field.setText("");
        field.commit();
        assertEquals("the property kept its value", "Alex", name.get());
        assertTrue(":invalid", field.isInvalid());
        assertEquals("A name is required", field.get(Attribute.INVALID));

        field.setText("Sam");
        field.commit();
        assertEquals("Sam", name.get());
        assertFalse("an accepted edit clears it", field.isInvalid());
    }

    private record SetValue(float[] model, float before, float after) implements Edit {
        @Override
        public void apply() {
            model[0] = after;
        }

        @Override
        public void undo() {
            model[0] = before;
        }

        @Override
        public Edit mergeWith(Edit next) {
            return next instanceof SetValue later && later.model == model ? new SetValue(model, before, later.after) : null;
        }
    }
}
