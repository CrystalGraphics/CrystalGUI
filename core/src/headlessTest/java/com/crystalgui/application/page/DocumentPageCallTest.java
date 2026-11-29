package com.crystalgui.application.page;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import com.crystalgraphics.util.io.CgIO;
import com.crystalgraphics.net.CgMessage;
import com.crystalgraphics.net.CgServerMounts;
import com.crystalgraphics.net.object.CgAnchor;
import com.crystalgraphics.net.object.CgNetCall;
import com.crystalgraphics.net.object.CgNetField;
import com.crystalgraphics.net.object.CgNetObject;
import com.crystalgraphics.net.object.CgNetType;
import com.crystalgraphics.serialization.CgCodecs;
import com.crystalgraphics.serialization.CgObjectCodec;
import com.crystalgui.application.Application;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.session.AppTestRig;
import com.crystalgui.application.state.StateKey;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.text.UIText;

/** A document's {@code call}: its answer, its refusal, and the control it holds while the server decides. */
public class DocumentPageCallTest {

    private static final String NAMESPACE = "cguicalls";

    public static final class Coin {
        public String metal = "gold";
        public int worth;
        public static final CgObjectCodec<Coin> CODEC = CgCodecs.fieldsOf(Coin.class).build();

        public Coin() {
        }

        Coin(int worth) {
            this.worth = worth;
        }
    }

    private static final CgNetField<List<Coin>> COINS =
            CgNetField.of("coins", CgCodecs.listOf(Coin.CODEC)).fallback(new ArrayList<>());
    private static final CgNetCall<Integer, Coin> MINT = CgNetCall.of("mint", CgCodecs.INT, Coin.CODEC);
    private static final CgNetType<CgNetObject> MINTER = CgNetType.define(NAMESPACE + ":minter").fields(COINS)
            .calls(MINT).watched().build();

    /** Objects from a field and from a call's answer, read by their fields. */
    private static final String OBJECTS = """
            { "cgui": 2, "root": { "kind": "element", "children": [
              { "kind": "text", "id": "minted", "bind": { "text": "made == null ? 'none' : made.metal + ' ' + string(made.worth)" } },
              { "kind": "button", "id": "mint", "on": { "activate": "call('mint', 7, 'made')" } },
              { "kind": "element", "id": "rows", "each": "coin in coins", "children": [
                { "kind": "button", "bind": { "text": "coin.metal + ' ' + string(coin.worth)" },
                  "on": { "activate": "push('coin', {'worth': coin.worth})" } } ] }
            ] } }
            """;

    public static final class Purse {
        public int gold = 100;
        public static final CgObjectCodec<Purse> CODEC = CgCodecs.fieldsOf(Purse.class).build();
    }

    /** A message of its namespace: the client has the mod, so the server sends it none of these files. */
    private static final CgMessage<Integer> INSTALLED = CgMessage.both(NAMESPACE + ":installed", CgCodecs.INT);

    private static final CgNetCall<Integer, Integer> SPEND = CgNetCall.of("spend", CgCodecs.INT, CgCodecs.INT);
    private static final CgNetType<Purse> PURSE = CgNetType.define(NAMESPACE + ":purse", Purse.CODEC).calls(SPEND).build();

    private static final String PAGE = """
            { "cgui": 2, "root": { "kind": "element", "children": [
              { "kind": "textfield", "id": "amount", "state": { "text": "10" } },
              { "kind": "text", "id": "spent", "bind": { "text": "spending == null ? 'nothing yet' : string(spending)" } },
              { "kind": "text", "id": "said", "bind": { "text": "refused == null ? 'no refusal' : refused" } },
              { "kind": "button", "id": "spend", "bind": { "disabled": "size(amount.value) == 0" },
                "on": { "activate": "call('spend', int(amount.value), 'spending', 'refused')" } }
            ] } }
            """;

    /** No refusal named: what a document could always do. */
    private static final String PLAIN = """
            { "cgui": 2, "root": { "kind": "element", "children": [
              { "kind": "textfield", "id": "amount", "state": { "text": "10" } },
              { "kind": "text", "id": "spent", "bind": { "text": "spending == null ? 'nothing yet' : string(spending)" } },
              { "kind": "button", "id": "spend", "bind": { "disabled": "size(amount.value) == 0" },
                "on": { "activate": "call('spend', int(amount.value), 'spending')" } }
            ] } }
            """;

    /** A whole number's text, read as it is typed. */
    private static final String TYPED = """
            { "cgui": 2, "root": { "kind": "element", "children": [
              { "kind": "textfield", "id": "amount", "state": { "mode": "INTEGER", "text": "10" } },
              { "kind": "text", "id": "spent", "bind": { "text": "size(amount.text) == 0 ? 'empty' : amount.text" } },
              { "kind": "button", "id": "spend", "bind": { "disabled": "size(amount.text) == 0" } }
            ] } }
            """;

    @Rule
    public final TemporaryFolder temp = new TemporaryFolder();

    private AppTestRig rig;

    @Before
    public void setUp() throws IOException {
        Path folder = temp.newFolder(NAMESPACE).toPath();
        Files.createDirectories(folder.resolve("ui"));
        Files.writeString(folder.resolve("ui/main.cgui"), PAGE);
        Files.writeString(folder.resolve("ui/plain.cgui"), PLAIN);
        Files.writeString(folder.resolve("ui/typed.cgui"), TYPED);
        Files.writeString(folder.resolve("ui/objects.cgui"), OBJECTS);
        Files.writeString(folder.resolve("ui/coin.cgui"),
                "{ \"cgui\": 2, \"root\": { \"kind\": \"text\", \"id\": \"one\", \"bind\": { \"text\": \"string(worth)\" } } }");
        Files.writeString(folder.resolve("ui/scene.cgui"), """
                { "cgui": 2, "root": { "kind": "sceneview", "id": "pile",
                  "state": { "structure": "crystalgui:gallery_tower" }, "bind": { "layers": "gold / 10" } } }
                """);
        CgIO.mount(NAMESPACE, folder);
    }

    @After
    public void tearDown() {
        if (rig != null) rig.close();
        CgServerMounts.withdraw(NAMESPACE);
        CgIO.unmount(NAMESPACE);
    }

    private static ApplicationKind kind(String id, String page) {
        return ApplicationKind.define(NAMESPACE + ":" + id).state(StateKey.of(PURSE))
                .routes(r -> r.page("main", NAMESPACE + ":ui/" + page)).start("main")
                .server(app -> PURSE.onCall(SPEND, (purse, player, amount, reply) -> {
                    if (amount > purse.gold) {
                        reply.fail("cguicalls.too_much");
                        return;
                    }
                    purse.gold -= amount;
                    reply.ok(amount);
                })).build();
    }

    private UIDocument open(ApplicationKind kind) {
        rig = AppTestRig.of(1, kind);
        rig.tick(10);
        kind.open(rig.client(0).id()).on(PURSE.over(new Purse())).show();
        rig.tick(8);
        return rig.client(0).documentOf(app(kind));
    }

    private Application app(ApplicationKind kind) {
        return rig.client(0).running(kind).get(0);
    }

    private static UIElement byId(UIDocument doc, String id) {
        UIElement found = doc.getElementById(id);
        assertNotNull("#" + id, found);
        return found;
    }

    private static String text(UIDocument doc, String id) {
        return ((UIText) byId(doc, id)).getText();
    }

    @Test
    public void aValueReadBeforeAnythingSetsItIsNullAndFollowedOnceItIsSet() {
        ApplicationKind kind = kind("unset", "plain");
        UIDocument doc = open(kind);
        assertEquals("nothing yet", text(doc, "spent"));
        rig.client(0).run(app(kind), ((Button) byId(doc, "spend")).onPressed::emit);
        rig.tick(8);
        assertEquals("10", text(doc, "spent"));
    }

    @Test
    public void aRefusalAndAnAnswerReachThePagesOwnValues() {
        ApplicationKind kind = kind("replies", "main");
        UIDocument doc = open(kind);
        assertEquals("a value nothing has set reads null", "nothing yet", text(doc, "spent"));
        assertEquals("no refusal", text(doc, "said"));
        Button spend = (Button) byId(doc, "spend");

        rig.client(0).run(app(kind), () -> {
            ((TextField) byId(doc, "amount")).setText("500");
            spend.onPressed.emit();
        });
        rig.tick(8);
        assertEquals("cguicalls.too_much", text(doc, "said"));

        rig.client(0).run(app(kind), () -> {
            ((TextField) byId(doc, "amount")).setText("30");
            spend.onPressed.emit();
        });
        rig.tick(8);
        assertEquals("30", text(doc, "spent"));
        assertEquals("the earlier refusal is gone", "no refusal", text(doc, "said"));
    }

    @Test
    public void aControlKeepsItsOwnDisabledRuleOnceItsCallIsAnswered() {
        ApplicationKind kind = kind("rule", "plain");
        UIDocument doc = open(kind);
        Button spend = (Button) byId(doc, "spend");
        rig.client(0).run(app(kind), () -> {
            spend.onPressed.emit();
            assertFalse("held while the server decides", spend.isEnabled());
            ((TextField) byId(doc, "amount")).setText("");
        });
        rig.tick(8);
        assertFalse("its amount is empty, so it stays disabled", spend.isEnabled());
        rig.client(0).run(app(kind), () -> ((TextField) byId(doc, "amount")).setText("5"));
        rig.tick(2);
        assertTrue(spend.isEnabled());
    }

    @Test
    public void aControlIsHeldUntilTheAnswerThoughItsRuleRunsMeanwhile() {
        ApplicationKind kind = kind("held", "plain");
        UIDocument doc = open(kind);
        Button spend = (Button) byId(doc, "spend");
        rig.client(0).run(app(kind), () -> {
            spend.onPressed.emit();
            ((TextField) byId(doc, "amount")).setText("");
            ((TextField) byId(doc, "amount")).setText("20");
            assertFalse("its rule ran again and the answer has not come", spend.isEnabled());
        });
        rig.tick(8);
        assertTrue(spend.isEnabled());
    }

    @Test
    public void aBindingFollowsANumberFieldsTextThoughItIsNoNumberYet() {
        ApplicationKind kind = kind("typed", "typed");
        UIDocument doc = open(kind);
        TextField amount = (TextField) byId(doc, "amount");
        assertEquals("10", text(doc, "spent"));
        rig.client(0).run(app(kind), () -> amount.setText(""));
        rig.tick(2);
        assertEquals("the number it last held", "10", amount.getValue());
        assertEquals("empty", text(doc, "spent"));
        assertFalse(byId(doc, "spend").isEnabled());
        rig.client(0).run(app(kind), () -> amount.setText("12345678901"));
        rig.tick(2);
        assertEquals("too big for a whole number", "12345678901", text(doc, "spent"));
        assertTrue(byId(doc, "spend").isEnabled());
    }

    @Test
    public void aDocumentReadsAnObjectsFieldsFromAListAndFromAnAnswer() {
        ApplicationKind kind = ApplicationKind.define(NAMESPACE + ":objects").state(StateKey.of(MINTER))
                .routes(r -> r.page("main", NAMESPACE + ":ui/objects").page("coin", NAMESPACE + ":ui/coin")).start("main")
                .server(app -> MINTER.onCall(MINT, (minter, player, worth, reply) -> {
                    List<Coin> coins = new ArrayList<>(minter.get(COINS));
                    coins.add(0, new Coin(worth));
                    minter.set(COINS, coins);
                    reply.ok(new Coin(worth));
                })).build();
        rig = AppTestRig.of(1, kind);
        rig.tick(10);
        CgNetObject minter = MINTER.spawn(CgAnchor.global()).start();
        minter.set(COINS, List.of(new Coin(3)));
        kind.open(rig.client(0).id()).on(minter).show();
        rig.tick(8);
        Application app = app(kind);
        UIDocument doc = rig.client(0).documentOf(app);
        UIElement rows = byId(doc, "rows");
        assertEquals("gold 3", ((Button) rows.children().get(0)).getText());

        rig.client(0).run(app, ((Button) byId(doc, "mint")).onPressed::emit);
        rig.tick(8);
        assertEquals("gold 7", text(doc, "minted"));
        assertEquals("the new one first", "gold 7", ((Button) rows.children().get(0)).getText());
        assertEquals("gold 3", ((Button) rows.children().get(1)).getText());

        rig.client(0).run(app, ((Button) rows.children().get(1)).onPressed::emit);
        rig.tick(2);
        assertEquals("a row's value, given to the page it opens", "3", text(doc, "one"));
        minter.despawn();
    }

    @Test
    public void aSceneInADocumentLoadsWhereThereAreNoPocketLevels() {
        assertNotNull("a dedicated server checks the document as it builds the kind", kind("scene", "scene"));
    }
}
