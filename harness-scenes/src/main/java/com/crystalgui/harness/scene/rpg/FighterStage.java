package com.crystalgui.harness.scene.rpg;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.joml.Vector3f;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.service.Drag;
import com.crystalgui.widget.composite.RadarChart;
import com.crystalgui.widget.scene.SceneView;
import com.crystalgui.widget.text.UIText;

/**
 * The fighter, standing on their own attributes: the radar lies on the floor under them, and turns with them as the
 * player drags. {@link #preview} lays what an attribute would become under what it is.
 */
final class FighterStage extends UIElement {

    private static final float FOV = 24f, DISTANCE = 6f, PITCH = 7f, START_YAW = -22f, DEGREES_PER_UNIT = 0.35f;
    /** The floor's own turn, half a sixth: no attribute lies straight behind the fighter. */
    private static final float FLOOR_TURN = 30f;

    private final SampleFighter fighter;
    private final UIElement room;
    private final UIElement floor = new UIElement();
    private final RadarChart now = radar("stage-radar"), next = radar("stage-radar-next");
    final SceneView view = new SceneView().samples(2);
    private float yaw = START_YAW;

    /** {@code room} is what the fighter stands in: its floor turns with the turntable. */
    FighterStage(SampleFighter fighter, UIElement room) {
        this.fighter = fighter;
        this.room = room;
        addClass("stage");
        floor.addClass("stage-floor");
        floor.append(new UIElement().addClass("stage-disc"), next, now);
        List<SampleFighter.Attribute> attributes = fighter.attributes;
        for (int i = 0; i < attributes.size(); i++) {
            UIText label = new UIText(attributes.get(i).alias);
            label.addClass("stage-label").setVariable("--at", degrees(360f * i / attributes.size()));
            floor.append(label);
        }
        view.addClass("stage-view");
        view.camera().fov().set(FOV);
        view.camera().distance().set(DISTANCE);
        view.camera().pitch().set((float) Math.toRadians(PITCH));
        view.camera().target().set(new Vector3f(0f, StandInFighter.HEIGHT / 2f, 0f));
        UIElement hand = new UIElement().addClass("stage-hand");
        hand.onMouseDown.attachListener((element, event) -> {
            float from = yaw;
            Drag.start(hand, event.getPosition().x(), event.getPosition().y(),
                    (x, y, startX, startY, dx, dy) -> turn(from - (x - startX) * DEGREES_PER_UNIT));
        }, false, true);
        append(floor, view, hand);
        turn(START_YAW);
        refresh();
        whileConnected(() -> fighter.changed.connect(this::refresh));
    }

    private void turn(float degrees) {
        yaw = degrees;
        view.camera().yaw().set((float) Math.toRadians(degrees));
        float turned = degrees - START_YAW + FLOOR_TURN;
        floor.setVariable("--turn", degrees(turned));
        room.setVariable("--room-turn", String.format(Locale.ROOT, "%.2f", turned));
    }

    private void refresh() {
        now.setAxes(axes(null, 0));
        next.setAxes(axes(null, 0));
    }

    /** Shows {@code attribute} with {@code amount} more; null for what the fighter has. */
    void preview(SampleFighter.Attribute attribute, int amount) {
        next.setAxes(axes(attribute, amount));
    }

    private List<RadarChart.Axis> axes(SampleFighter.Attribute raised, int amount) {
        List<RadarChart.Axis> axes = new ArrayList<>();
        for (SampleFighter.Attribute a : fighter.attributes) {
            int value = a == raised ? a.value + amount : a.value;
            axes.add(new RadarChart.Axis(a.alias, value, a.argb));
        }
        return axes;
    }

    private static RadarChart radar(String name) {
        RadarChart radar = new RadarChart();
        radar.addClass(name);
        return radar.setMax(SampleFighter.CAP).setRings(4)
                .setAxisGradient(RadarChart.AxisGradient.BETWEEN_AXES_TOWARD_CENTRE);
    }

    private static String degrees(float value) {
        return String.format(Locale.ROOT, "%.2fdeg", value);
    }
}
