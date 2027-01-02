package com.crystalgui.application.session;

import com.crystalgraphics.world.placement.CgPlacement;
import java.util.ArrayList;
import java.util.List;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.crystalgraphics.job.reply.CgReply;
import com.crystalgraphics.net.object.CgNetObject;
import com.crystalgraphics.net.object.CgNetType;
import com.crystalgraphics.serialization.CgCodecs;
import com.crystalgraphics.serialization.CgObjectCodec;
import com.crystalgui.application.Application;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.ApplicationView;
import com.crystalgui.application.state.Replica;
import com.crystalgui.application.state.StateKey;
import com.crystalgui.core.notify.Notification;
import com.crystalgui.ui.dom.UIElement;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** An application opened by the server for a player: its state, its life, its by-name channel. Over {@link AppTestRig}. */
public class AppSessionTest {

    public static class Stock {
        public int count = 3;
        public String name = "Capsule";
        public static final CgObjectCodec<Stock> CODEC = CgCodecs.fieldsOf(Stock.class).build();
    }

    public static class Choice {
        public int offer;
        public static final CgObjectCodec<Choice> CODEC = CgCodecs.fieldsOf(Choice.class).build();
    }

    static final CgNetType<Stock> STOCK = CgNetType.define("test:session/stock", Stock.CODEC).build();
    static final CgNetType<Choice> CHOICE = CgNetType.define("test:session/choice", Choice.CODEC).build();
    static final StateKey<Stock> STOCK_KEY = StateKey.of(STOCK);

    static final ApplicationKind SHOP = ApplicationKind.define("test:shop").multiInstance().state(STOCK)
            .content(app -> new UIElement()).build();
    static final ApplicationKind TRADER = ApplicationKind.define("test:trader").multiInstance().state(STOCK).perPlayer(CHOICE)
            .content(app -> new UIElement()).build();
    /** Installed on no client. */
    static final ApplicationKind ELSEWHERE = ApplicationKind.define("test:elsewhere").state(STOCK)
            .content(app -> new UIElement()).build();

    private AppTestRig rig;

    @Before
    public void setUp() {
        rig = AppTestRig.of(2, SHOP, TRADER);
    }

    @After
    public void tearDown() {
        rig.close();
    }

    private Application only(int client, ApplicationKind kind) {
        List<Application> running = rig.client(client).running(kind);
        assertEquals("running " + kind.id(), 1, running.size());
        return running.get(0);
    }

    @Test
    public void aPanelTheServerOpensSaysWhereItStands() {
        CgNetObject obj = STOCK.over(new Stock()).watch(rig.client(0).id());
        CgPlacement wall = new CgPlacement(1, 2, 3, 90, 0, 4, 2.25f);
        SHOP.open(rig.client(0).id()).on(obj).inWorld(wall, 960).show();
        rig.tick(4);
        only(0, SHOP);
        assertEquals(wall, rig.client(0).standing(SHOP));
        // Opened again somewhere else: the running one moves
        SHOP.open(rig.client(0).id()).on(obj).inWorld(wall.moved(2, 0, 0), 960).show();
        rig.tick(4);
        assertEquals(wall.moved(2, 0, 0), rig.client(0).standing(SHOP));
    }

    @Test
    public void theStateBeforeItsApplication() {
        Stock stock = new Stock();
        CgNetObject obj = STOCK.over(stock).watch(rig.client(0).id());
        rig.tick(3);
        AppSession session = SHOP.open(rig.client(0).id()).on(obj).show();
        rig.tick(4);
        Application app = only(0, SHOP);
        Replica<Stock> replica = rig.client(0).state(app, STOCK_KEY);
        assertTrue(replica.present().get());
        assertEquals(3, (int) replica.value(s -> s.count).get());
        assertTrue(session.isOpen());
    }

    @Test
    public void theApplicationBeforeItsState() {
        Stock stock = new Stock();
        CgNetObject obj = STOCK.over(stock).watch(rig.client(1).id());   // kept by another viewer, held back from this one
        SHOP.open(rig.client(0).id()).on(obj).show();
        obj.unwatch(rig.client(0).id());
        rig.tick(4);
        Application app = only(0, SHOP);
        assertTrue("no loading view while its state is out", rig.client(0).loading(app));
        assertFalse(rig.client(0).state(app, STOCK_KEY).present().get());

        obj.watch(rig.client(0).id());
        rig.tick(4);
        assertTrue(rig.client(0).state(app, STOCK_KEY).present().get());
        assertFalse(rig.client(0).loading(app));
    }

    @Test
    public void aSecondViewerOfOneObject() {
        Stock stock = new Stock();
        CgNetObject obj = STOCK.over(stock);
        AppSession first = SHOP.open(rig.client(0).id()).on(obj).show();
        SHOP.open(rig.client(1).id()).on(obj).show();
        rig.tick(4);
        Replica<Stock> second = rig.client(1).state(only(1, SHOP), STOCK_KEY);
        first.close(CloseReason.SERVER);
        stock.count = 9;
        rig.tick(4);
        assertTrue(rig.client(0).running(SHOP).isEmpty());
        assertEquals("the other viewer lost it with the first", 9, (int) second.value(s -> s.count).get());
    }

    @Test
    public void notValidClosesBothSides() {
        boolean[] valid = {true};
        AppSession session = SHOP.open(rig.client(0).id()).on(STOCK_KEY, new Stock()).stillValid(() -> valid[0]).show();
        rig.tick(4);
        only(0, SHOP);
        valid[0] = false;
        rig.tick(4);
        assertEquals(CloseReason.NOT_VALID, session.closedAs());
        assertEquals(CloseReason.NOT_VALID, rig.client(0).sessions().endedAs(session.id()));
        assertTrue(rig.client(0).running(SHOP).isEmpty());
    }

    @Test
    public void aDisconnectEndsItAsConnectionLost() {
        AppSession session = SHOP.open(rig.client(0).id()).on(STOCK_KEY, new Stock()).show();
        rig.tick(4);
        rig.client(0).net().disconnect();
        rig.tick(4);
        assertEquals(CloseReason.CONNECTION_LOST, session.closedAs());
    }

    @Test
    public void aHiddenInstanceCostsNoBytesAndAShowCatchesUp() {
        Stock stock = new Stock();
        SHOP.open(rig.client(0).id()).on(STOCK_KEY, stock).show();
        rig.tick(4);
        Application app = only(0, SHOP);
        Replica<Stock> replica = rig.client(0).state(app, STOCK_KEY);
        rig.client(0).hide(app);
        rig.tick(4);
        long quiet = measure(() -> { });
        long changing = measure(() -> stock.count++);
        assertTrue("a change sent to a hidden instance: " + changing + " B over " + quiet + " B quiet", changing <= quiet);
        assertNotSame(stock.count, replica.value(s -> s.count).get());

        rig.client(0).show(app);
        rig.tick(4);
        assertEquals("a show did not catch up", stock.count, (int) replica.value(s -> s.count).get());
    }

    private long measure(Runnable eachTick) {
        long before = rig.client(0).net().bytesReceived();
        for (int i = 0; i < 20; i++) {
            eachTick.run();
            rig.tick(1);
        }
        return rig.client(0).net().bytesReceived() - before;
    }

    @Test
    public void aClientThatCannotShowTheKindIsAnsweredUnsupportedAtOnce() {
        long before = ServerSessions.UNSUPPORTED.get();
        AppSession session = ELSEWHERE.open(rig.client(0).id()).on(STOCK_KEY, new Stock()).show();
        rig.tick(3);
        assertEquals(CloseReason.UNSUPPORTED, session.closedAs());
        assertEquals(1, rig.client(0).sessions().unsupported());
        assertEquals(before + 1, ServerSessions.UNSUPPORTED.get());
        assertFalse(ELSEWHERE.availableTo(rig.client(0).id()));
        assertEquals("a second open was sent", CloseReason.UNSUPPORTED,
                ELSEWHERE.open(rig.client(0).id()).on(STOCK_KEY, new Stock()).show().closedAs());
    }

    @Test
    public void aRefusedOpenReachesItsCallerWithItsReason() {
        SHOP.onAsk(ask -> ask.refuse("test.shop.closed"));
        CgReply<ApplicationView> asked = rig.client(0).open(SHOP, "");
        rig.tick(4);
        String[] why = {null};
        asked.onError(error -> why[0] = error.code() + " " + error.detail());
        assertEquals("REFUSED test.shop.closed", why[0]);
        assertTrue(rig.client(0).running(SHOP).isEmpty());
    }

    @Test
    public void aByNameCallIsAnsweredAndAnUnhandledOneRefused() {
        SHOP.onCall("shop/count", (session, payload, reply) ->
                reply.ok(out -> out.putInt("count", session.state(STOCK_KEY).count + payload.getInt("plus", 0))));
        SHOP.open(rig.client(0).id()).on(STOCK_KEY, new Stock()).show();
        rig.tick(4);
        Application app = only(0, SHOP);
        int[] count = {-1};
        rig.client(0).context(app).call("shop/count", p -> p.putInt("plus", 2)).then(r -> count[0] = r.getInt("count", -2));
        String[] refused = {null};
        rig.client(0).context(app).call("shop/nothing", p -> { }).onError(e -> refused[0] = e.code());
        rig.tick(4);
        assertEquals(5, count[0]);
        assertEquals(ClientSessions.UNHANDLED, refused[0]);
    }

    @Test
    public void aNoticeServerToClientIsHeardByName() {
        AppSession session = SHOP.open(rig.client(0).id()).on(STOCK_KEY, new Stock()).show();
        rig.tick(4);
        List<Integer> heard = new ArrayList<>();
        rig.client(0).context(only(0, SHOP)).onNotify("shop/restocked", p -> heard.add(p.getInt("items", 0)));
        session.notify("shop/restocked", p -> p.putInt("items", 12));
        rig.tick(4);
        assertEquals(List.of(12), heard);
    }

    @Test
    public void aNoticeToAPlayerWithItClosedOpensItAtItsRouteThroughOnAsk() {
        List<String> routes = new ArrayList<>();
        SHOP.onAsk(ask -> {
            routes.add(ask.route());
            ask.open().on(STOCK_KEY, new Stock()).show();
        });
        SHOP.notifyUser(rig.client(0).id(), Notification.Severity.INFO, "test.shop.restocked").at("restock");
        rig.tick(4);
        List<Notification> notices = rig.client(0).notices();
        assertEquals(1, notices.size());
        notices.get(0).actions().get(0).run().run();
        rig.tick(6);
        assertEquals(List.of("restock"), routes);
        only(0, SHOP);
    }

    @Test
    public void anOpenWhoseStateNeverArrivesShowsTheErrorAndClosesClean() {
        rig.client(0).sessions().notArrivedTicks(10);
        CgNetObject obj = STOCK.over(new Stock()).watch(rig.client(1).id());
        AppSession session = SHOP.open(rig.client(0).id()).on(obj).show();
        obj.unwatch(rig.client(0).id());
        rig.tick(20);
        assertFalse(rig.client(0).failures().isEmpty());
        assertTrue(rig.client(0).running(SHOP).isEmpty());
        assertEquals(CloseReason.NOT_ARRIVED, session.closedAs());
    }

    @Test
    public void aPerPlayerObjectIsItsPlayersAlone() {
        Stock stock = new Stock();
        AppSession a = TRADER.open(rig.client(0).id()).on(STOCK_KEY, stock).show();
        AppSession b = TRADER.open(rig.client(1).id()).on(STOCK_KEY, stock).show();
        rig.tick(4);
        assertNotNull(a.state(CHOICE));
        assertNotSame(a.state(CHOICE), b.state(CHOICE));
        int theirs = a.object(StateKey.of(CHOICE)).id();
        assertNotNull(rig.client(0).net().find(theirs));
        assertNull("another player sees it", rig.client(1).net().find(theirs));
        assertTrue(rig.client(0).state(only(0, TRADER), StateKey.of(CHOICE)).present().get());
    }
}
