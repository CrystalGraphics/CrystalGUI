package com.crystalgui.style.animation;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.Test;

import com.crystalgraphics.easing.CgEasing;
import com.crystalgraphics.easing.CgEasings;

/**
 * {@link Keyframe#indexed()}, case for case with the Web Platform Tests' property-indexed keyframes
 * ({@code web-animations/resources/keyframe-tests.js}): a keyframe's offset is null where the web reports only a
 * computed one.
 */
public class PropertyIndexedKeyframesTest {

    private static void expect(List<Keyframe> frames, Object... rows) {
        List<String> want = new ArrayList<>(), got = new ArrayList<>();
        for (Object row : rows) want.add(String.valueOf(row));
        for (Keyframe each : frames) got.add(row(each.offset(), each.text(), each.easing(), each.composite()));
        assertEquals(want, got);
    }

    private static String row(Double offset, Map<String, String> values, CgEasing easing, Composite composite) {
        return offset + " " + values + (easing == null ? "" : " " + easing) + (composite == null ? "" : " " + composite);
    }

    private static String at(Double offset, Map<String, String> values) {
        return row(offset, values, null, null);
    }

    @Test
    public void oneProperty() {
        expect(Keyframe.indexed().values("left", "10px", "20px").build(),
                at(null, Map.of("left", "10px")), at(null, Map.of("left", "20px")));
    }

    @Test
    public void aShorthandAndItsLonghand() {
        List<Keyframe> frames = Keyframe.indexed().values("margin-top", "50px", "60px")
                .values("margin", "10px", "10px 20px 30px 40px").build();
        assertEquals(2, frames.size());
        assertEquals("50px", frames.get(0).text().get("margin-top"));
        assertEquals("10px 20px 30px 40px", frames.get(1).text().get("margin"));
    }

    @Test
    public void twoPropertiesWithDifferentCountsMergeWhereTheyMeet() {
        List<Keyframe> frames = Keyframe.indexed().values("left", "10px", "20px", "30px").values("top", "40px", "50px").build();
        assertEquals(3, frames.size());
        assertEquals("{left=10px, top=40px}", frames.get(0).text().toString());
        assertEquals("{left=20px}", frames.get(1).text().toString());
        assertEquals("{left=30px, top=50px}", frames.get(2).text().toString());
    }

    @Test
    public void oneValueIsTheEnd() {
        List<Keyframe> frames = Keyframe.indexed().values("left", "10px").build();
        assertEquals(1, frames.size());
        // Spaced alone, a single keyframe with no offset lands at 1
        assertNull(frames.get(0).offset());
    }

    @Test
    public void aCustomProperty() {
        expect(Keyframe.indexed().values("--custom", "1", "2").build(),
                at(null, Map.of("--custom", "1")), at(null, Map.of("--custom", "2")));
    }

    @Test
    public void offsets() {
        String[] three = {"10px", "20px", "30px"};
        // a single offset
        expect(Keyframe.indexed().values("left", three).offsets(0.5).build(),
                at(0.5, Map.of("left", "10px")), at(null, Map.of("left", "20px")), at(null, Map.of("left", "30px")));
        // an array of offsets
        expect(Keyframe.indexed().values("left", three).offsets(0.1, 0.25, 0.8).build(),
                at(0.1, Map.of("left", "10px")), at(0.25, Map.of("left", "20px")), at(0.8, Map.of("left", "30px")));
        // too short
        expect(Keyframe.indexed().values("left", three).offsets(0.0, 0.25).build(),
                at(0.0, Map.of("left", "10px")), at(0.25, Map.of("left", "20px")), at(null, Map.of("left", "30px")));
        // too long
        expect(Keyframe.indexed().values("left", three).offsets(0.0, 0.25, 0.5, 0.75, 1.0).build(),
                at(0.0, Map.of("left", "10px")), at(0.25, Map.of("left", "20px")), at(0.5, Map.of("left", "30px")));
        // empty
        expect(Keyframe.indexed().values("left", three).offsets().build(),
                at(null, Map.of("left", "10px")), at(null, Map.of("left", "20px")), at(null, Map.of("left", "30px")));
        // embedded, trailing, leading and adjacent nulls
        expect(Keyframe.indexed().values("left", three).offsets(0.0, null, 0.5).build(),
                at(0.0, Map.of("left", "10px")), at(null, Map.of("left", "20px")), at(0.5, Map.of("left", "30px")));
        expect(Keyframe.indexed().values("left", three).offsets(null, 0.25, null).build(),
                at(null, Map.of("left", "10px")), at(0.25, Map.of("left", "20px")), at(null, Map.of("left", "30px")));
        expect(Keyframe.indexed().values("left", three).offsets(null, null, 0.5).build(),
                at(null, Map.of("left", "10px")), at(null, Map.of("left", "20px")), at(0.5, Map.of("left", "30px")));
        // not ascending only past the keyframes it is given to
        expect(Keyframe.indexed().values("left", three).offsets(0.0, 0.2, 0.8, 0.6).build(),
                at(0.0, Map.of("left", "10px")), at(0.2, Map.of("left", "20px")), at(0.8, Map.of("left", "30px")));
    }

    @Test
    public void easings() {
        String[] three = {"10px", "20px", "30px"};
        CgEasing in = CgEasings.EASE_IN, out = CgEasings.EASE_OUT, inOut = CgEasings.EASE_IN_OUT;
        // none: the effect's own
        for (Keyframe each : Keyframe.indexed().values("left", three).build()) assertNull(each.easing());
        // one, repeated
        for (Keyframe each : Keyframe.indexed().values("left", three).easings(in).build()) assertEquals(in, each.easing());
        // one each
        List<Keyframe> each = Keyframe.indexed().values("left", three).easings(in, out, inOut).build();
        assertEquals(List.of(in, out, inOut), List.of(each.get(0).easing(), each.get(1).easing(), each.get(2).easing()));
        // too short: repeated from the first
        List<Keyframe> shortList = Keyframe.indexed().values("left", three).easings(in, out).build();
        assertEquals(List.of(in, out, in), List.of(shortList.get(0).easing(), shortList.get(1).easing(), shortList.get(2).easing()));
        // too long: the rest dropped
        List<Keyframe> longList = Keyframe.indexed().values("left", three).easings(in, out, inOut, in).build();
        assertEquals(List.of(in, out, inOut), List.of(longList.get(0).easing(), longList.get(1).easing(), longList.get(2).easing()));
    }

    @Test
    public void composites() {
        List<Keyframe> one = Keyframe.indexed().values("left", "10px", "20px", "30px").composites(Composite.ADD).build();
        for (Keyframe each : one) assertEquals(Composite.ADD, each.composite());
        List<Keyframe> each = Keyframe.indexed().values("left", "10px", "20px", "30px")
                .composites(Composite.ADD, Composite.REPLACE, Composite.ACCUMULATE).build();
        assertEquals(List.of(Composite.ADD, Composite.REPLACE, Composite.ACCUMULATE),
                List.of(each.get(0).composite(), each.get(1).composite(), each.get(2).composite()));
        List<Keyframe> five = Keyframe.indexed().values("left", "10px", "20px", "30px", "40px", "50px")
                .composites(Composite.ADD, Composite.REPLACE).build();
        assertEquals(List.of(Composite.ADD, Composite.REPLACE, Composite.ADD, Composite.REPLACE, Composite.ADD),
                five.stream().map(Keyframe::composite).toList());
        List<Keyframe> two = Keyframe.indexed().values("left", "10px", "20px")
                .composites(Composite.ADD, Composite.REPLACE, Composite.ACCUMULATE).build();
        assertEquals(List.of(Composite.ADD, Composite.REPLACE), two.stream().map(Keyframe::composite).toList());
    }

    @Test
    public void theyPlayAsTheSameKeyframesWrittenOneByOne() {
        KeyframeEffect effect = new KeyframeEffect(null, Keyframe.indexed().values("opacity", "0", "0.5", "1").build(),
                EffectTiming.of(100));
        // As written, each offset left to be spaced; compiled, spaced at 0, 0.5 and 1
        assertEquals(3, effect.keyframes().size());
        assertEquals(0.5, effect.compiled().frames().get(1).offset(), 0);
    }
}
