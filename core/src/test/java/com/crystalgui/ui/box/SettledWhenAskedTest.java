package com.crystalgui.ui.box;

import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import org.joml.Matrix4f;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertTrue;

/** A box moved only when it is looked at is where one moved with its host is: the same page, scrolled, and read both ways. */
public class SettledWhenAskedTest extends UiDocumentTestBase {

    private static final int W = 400, H = 300;

    private static final String CSS = """
            .port { overflow: scroll; width: 300px; height: 200px; position: relative; }
            .port * { display: block; padding: 1px; }
            .k0 { position: relative; top: 3px; }
            .k1 { transform: rotate(10deg); }
            .k2 { position: sticky; top: 4px; }
            .k3 { position: fixed; left: 5px; top: 6px; }
            .k4 { overflow: scroll; height: 40px; }
            .k5 { zoom: 1.5; }
            .k6 { filter: blur(2px); }
            """;

    private static UIElement page(Random random, List<UIElement> all, int depth) {
        UIElement box = new UIElement();
        all.add(box);
        int kind = random.nextInt(12);
        box.addClass("k" + kind);
        if (depth < 5) for (int i = 0, n = 1 + random.nextInt(3); i < n; i++) box.append(page(random, all, depth + 1));
        else box.layout(l -> l.width(30).height(17));
        return box;
    }

    @Test
    public void everyBoxIsWhereTheWholeWalkHasIt() {
        document.styles().addStylesheet(StyleSheet.parse(CSS, "settled"));
        int owed = 0;
        for (int seed = 0; seed < 25; seed++) {
            Random random = new Random(seed);
            List<UIElement> all = new ArrayList<>();
            UIElement port = new UIElement();
            port.addClass("port");
            for (int i = 0; i < 6; i++) port.append(page(random, all, 0));
            document.append(port);
            document.update(W, H);
            for (int step = 0; step < 90; step++) {
                UIElement some = all.get(random.nextInt(all.size()));
                int what = random.nextInt(6);
                if (what < 4) port.box().setScroll(0f, random.nextInt(300));
                else if (what == 4) some.box().setScroll(0f, random.nextInt(20));
                else some.repaint();
                document.boxes().composeIfDirty();
                for (UIElement each : all) if (each.box().host().owes) owed++;
                // A few are looked at now, and the rest only at times
                for (int i = 0; i < 5; i++) all.get(random.nextInt(all.size())).box().inkX0();
                if (step % 6 != 5) continue;
                float[][] asked = new float[all.size()][];
                for (int i = 0; i < asked.length; i++) asked[i] = where(all.get(i).box());
                document.boxes().lazy = false;
                document.boxes().transformsChanged();
                document.boxes().composeIfDirty();
                document.boxes().lazy = true;
                for (int i = 0; i < asked.length; i++) {
                    assertArrayEquals(seed + "/" + step + "/" + i + " " + all.get(i).getClasses(), where(all.get(i).box()), asked[i], 0.01f);
                }
            }
            document.remove(port);
        }
        assertTrue("many were left behind and caught up: " + owed, owed > 10_000);
    }

    private static float[] where(Box box) {
        Matrix4f m = box.localToWorld(), back = box.worldToLocal();
        return new float[] {m.m00(), m.m01(), m.m10(), m.m11(), m.m30(), m.m31(), back.m30(), back.m31(),
                box.inkX0(), box.inkY0(), box.inkX1(), box.inkY1(), box.sourceX0, box.sourceY0, box.sourceX1, box.sourceY1};
    }
}
