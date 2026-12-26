package com.crystalgui.harness.scene.rpg;

import java.util.ArrayList;
import java.util.List;

import com.crystalgui.widget.composite.RadarChart;

/**
 * The fighter's attributes as two charts, one on the other: {@link #now} is what they have, and {@link #next} under it
 * is what raising one would make. Append {@code next} first.
 */
final class AttributeChart {

    private final SampleFighter fighter;
    final RadarChart now, next;

    /** The charts take the classes {@code name} and {@code name-next}. */
    AttributeChart(SampleFighter fighter, String name) {
        this.fighter = fighter;
        this.now = chart(name);
        this.next = chart(name + "-next");
        refresh();
    }

    void refresh() {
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

    private static RadarChart chart(String name) {
        RadarChart radar = new RadarChart();
        radar.addClass(name);
        return radar.setMax(SampleFighter.CAP).setRings(4)
                .setAxisGradient(RadarChart.AxisGradient.BETWEEN_AXES_TOWARD_CENTRE);
    }
}
