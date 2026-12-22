package com.crystalgui.harness.scene.rpg;

import java.util.List;
import java.util.Locale;

import org.joml.Vector3f;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.service.Drag;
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

    private final UIElement room;
    private final UIElement floor = new UIElement();
    private final AttributeChart chart;
    final SceneView view = new SceneView().samples(2);
    private float yaw = START_YAW;

    /** {@code room} is what the fighter stands in: its floor turns with the turntable. */
    FighterStage(SampleFighter fighter, UIElement room) {
        this.chart = new AttributeChart(fighter, "stage-radar");
        this.room = room;
        addClass("stage");
        floor.addClass("stage-floor");
        floor.append(new UIElement().addClass("stage-disc"), chart.next, chart.now);
        List<SampleFighter.Attribute> attributes = fighter.attributes;
        for (int i = 0; i < attributes.size(); i++) {
            SampleFighter.Attribute a = attributes.get(i);
            UIText label = new UIText(a.alias);
            label.addClass("stage-label").setVariable("--at", degrees(360f * i / attributes.size())).setVariable("--stat", StatusPage.hex(a.argb));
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
        whileConnected(() -> fighter.changed.connect(chart::refresh));
    }

    private void turn(float degrees) {
        yaw = degrees;
        view.camera().yaw().set((float) Math.toRadians(degrees));
        float turned = degrees - START_YAW + FLOOR_TURN;
        floor.setVariable("--turn", degrees(turned));
        room.setVariable("--room-turn", String.format(Locale.ROOT, "%.2f", turned));
    }

    /** Shows {@code attribute} with {@code amount} more; null for what the fighter has. */
    void preview(SampleFighter.Attribute attribute, int amount) {
        chart.preview(attribute, amount);
    }

    private static String degrees(float value) {
        return String.format(Locale.ROOT, "%.2fdeg", value);
    }
}
