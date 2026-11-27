package com.crystalgui.application.state;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.crystalgraphics.serialization.CgCodecs;
import com.crystalgraphics.serialization.CgObjectCodec;
import com.crystalgui.application.Application;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.session.AppTestRig;
import com.crystalgui.ui.dom.UIElement;

/** A 10,000-row list on the server, scrolled on a client: only the window it shows crosses. */
public class RowWindowTest {

    public static final class Line {
        int index;
        String text = "";
        static final CgObjectCodec<Line> CODEC = CgCodecs.object(Line::new)
                .field("index", CgCodecs.INT, l -> l.index, (l, v) -> l.index = v)
                .field("text", CgCodecs.STRING, l -> l.text, (l, v) -> l.text = v).build();

        static Line of(int index) {
            Line l = new Line();
            l.index = index;
            l.text = "line " + index + " of a long log, long enough that ten thousand of them would show on the wire";
            return l;
        }
    }

    static final RowWindow<Line> LOG = RowWindow.of("test:rows/log", Line.CODEC, l -> l.index);
    static final List<Line> LINES = new ArrayList<>();
    static final ApplicationKind KIND = ApplicationKind.define("test:rows").perPlayer(LOG.type())
            .content(app -> new UIElement()).build();

    static {
        for (int i = 0; i < 10_000; i++) LINES.add(Line.of(i));
        KIND.onOpen(session -> LOG.serve(session, RowSource.of(LINES)));
    }

    private AppTestRig rig;

    @Before
    public void setUp() {
        rig = AppTestRig.of(1, KIND);
    }

    @After
    public void tearDown() {
        rig.close();
    }

    @Test
    public void aScrolledListSendsOnlyItsWindow() {
        KIND.open(rig.client(0).id()).show();
        rig.tick(6);
        Application app = rig.client(0).running(KIND).get(0);
        RowWindow.Rows<Line>[] rows = new RowWindow.Rows[1];
        rig.client(0).run(app, () -> rows[0] = LOG.rows(rig.client(0).context(app)));
        rig.tick(6);
        assertEquals("as long as the server's list", 10_000, rows[0].total());

        long before = rig.client(0).net().bytesReceived();
        rig.client(0).run(app, () -> rows[0].showing(5_000, 5_030));
        rig.tick(8);
        long window = rig.client(0).net().bytesReceived() - before;
        assertNotNull(rows[0].model().get(5_000));
        assertEquals(5_030, rows[0].model().get(5_030).index);
        assertNull("not asked for", rows[0].model().get(100));
        assertNull("not asked for", rows[0].model().get(9_000));
        long whole = 10_000L * Line.of(9_999).text.length();
        assertTrue("a window's bytes (" + window + "), not the list's (" + whole + ")", window < whole / 50);

        rig.client(0).run(app, () -> rows[0].showing(5_010, 5_040));
        rig.tick(8);
        assertEquals(5_040, rows[0].model().get(5_040).index);

        LINES.set(5_020, Line.of(5_020));
        LINES.get(5_020).text = "changed";
        rig.tick(4);
        assertEquals("a change in the window arrives", "changed", rows[0].model().get(5_020).text);
    }
}
