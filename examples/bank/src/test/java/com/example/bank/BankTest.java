package com.example.bank;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import com.crystalgraphics.mc.item.CgItemStack;
import com.crystalgraphics.net.object.CgNetCall;
import com.crystalgraphics.net.object.CgNetObject;
import com.crystalgraphics.platform.CgPlatform;
import com.crystalgraphics.platform.service.CgI18n;
import com.crystalgui.application.Application;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.ApplicationRuntime;
import com.crystalgui.application.session.AppTestRig;
import com.crystalgui.application.state.Replica;
import com.crystalgui.application.state.StateKey;
import com.crystalgui.style.sheet.StyleSheetRegistry;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.game.ItemView;
import com.crystalgui.widget.layout.TabView;
import com.crystalgui.widget.scene.SceneView;
import com.crystalgui.widget.text.UIText;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;

/** The bank as a player and a server run it: what its page says, and what its server allows, keeps and saves. */
public class BankTest {

    private static final String HINT = "Withdraw moves it to your wallet. Deposit moves it to the bank.";

    @Rule
    public final TemporaryFolder temp = new TemporaryFolder();

    private AppTestRig rig;

    /** The game's translations, from the bank's own English file. */
    @Before
    public void setUp() throws IOException {
        Map<String, String> english = new HashMap<>();
        try (Reader file = new InputStreamReader(BankTest.class.getResourceAsStream("/assets/bank/lang/en_us.json"),
                StandardCharsets.UTF_8)) {
            for (Map.Entry<String, JsonElement> e : new JsonParser().parse(file).getAsJsonObject().entrySet()) {
                english.put(e.getKey(), e.getValue().getAsString());
            }
        }
        CgPlatform.provide(CgI18n.HOST, new CgI18n.Host() {
            @Override
            public String translate(String key) {
                return english.get(key);
            }

            @Override
            public String language() {
                return "en_us";
            }
        });
    }

    @After
    public void tearDown() {
        if (rig != null) rig.close();
        CgPlatform.provide(CgI18n.HOST, CgI18n.Host.NONE);
    }

    private void start(int clients) {
        rig = AppTestRig.of(clients, Bank.APP);
        rig.tick(10);
    }

    /** {@code client} asks to open the bank, as its key does. */
    private UIDocument open(int client) {
        rig.client(client).open(Bank.APP, "");
        rig.tick(8);
        assertEquals("opened", 1, rig.client(client).running(Bank.APP).size());
        return rig.client(client).documentOf(app(client));
    }

    private Application app(int client) {
        return rig.client(client).running(Bank.APP).get(0);
    }

    private CgNetObject account(int client) {
        return Bank.ACCOUNT.of(rig.client(client).id());
    }

    private static UIElement byId(UIDocument doc, String id) {
        UIElement found = doc.getElementById(id);
        assertNotNull("#" + id, found);
        return found;
    }

    private static String text(UIDocument doc, String id) {
        return ((UIText) byId(doc, id)).getText();
    }

    private static Button button(UIDocument doc, String id) {
        return (Button) byId(doc, id);
    }

    private void type(int client, String amount) {
        UIDocument doc = rig.client(client).documentOf(app(client));
        rig.client(client).run(app(client), () -> ((TextField) byId(doc, "amount")).setText(amount));
        rig.tick(1);
    }

    private void press(int client, String id) {
        UIDocument doc = rig.client(client).documentOf(app(client));
        rig.client(client).run(app(client), button(doc, id).onPressed::emit);
    }

    /** The page's message: {@code yes} or {@code no} for the server's answer, else {@code hint}; and what it says. */
    private static String said(UIDocument doc) {
        UIElement message = byId(doc, "message");
        assertFalse("one or the other", message.hasClass("yes") && message.hasClass("no"));
        return (message.hasClass("yes") ? "yes: " : message.hasClass("no") ? "no: " : "hint: ") + text(doc, "message");
    }

    /** What the page in front says is in the wallet and in the bank. */
    private static void holds(UIDocument doc, String wallet, String bank) {
        List<String> places = new ArrayList<>();
        for (UIElement place : doc.getElementsByClassName("place")) places.addAll(texts(place));
        assertEquals(List.of("Your wallet", wallet, "In the bank", bank), places);
    }

    @Test
    public void itMovesGoldBothWaysAndSaysSo() {
        start(1);
        UIDocument doc = open(0);
        holds(doc, "100", "0");
        assertEquals("hint: " + HINT, said(doc));
        assertEquals("10", ((TextField) byId(doc, "amount")).getText());
        assertTrue(button(doc, "deposit").isEnabled());
        assertTrue("the server decides, not the button", button(doc, "withdraw").isEnabled());

        type(0, "30");
        press(0, "deposit");
        rig.tick(8);
        holds(doc, "70", "30");
        assertEquals("yes: Deposited 30 gold in the bank.", said(doc));
        assertEquals("what was typed stays", "30", ((TextField) byId(doc, "amount")).getText());

        type(0, "5");
        assertEquals("typing again clears the answer", "hint: " + HINT, said(doc));
        press(0, "withdraw");
        rig.tick(8);
        holds(doc, "75", "25");
        assertEquals("yes: Withdrew 5 gold to your wallet.", said(doc));
    }

    @Test
    public void theServerRefusesWhatIsNotThereAndThePageSaysWhy() {
        start(1);
        UIDocument doc = open(0);
        type(0, "101");
        press(0, "deposit");
        rig.tick(8);
        assertEquals("no: There isn't that much gold in your wallet.", said(doc));
        type(0, "1");
        press(0, "withdraw");
        rig.tick(8);
        assertEquals("no: There isn't that much gold in the bank.", said(doc));
        type(0, "0");
        press(0, "deposit");
        rig.tick(8);
        assertEquals("no: Choose at least 1 gold.", said(doc));
        holds(doc, "100", "0");

        type(0, "100");
        press(0, "deposit");
        rig.tick(8);
        assertEquals("exactly all of it", "yes: Deposited 100 gold in the bank.", said(doc));
        holds(doc, "0", "100");
    }

    /** What a changed client could send, past every check its page makes. */
    @Test
    public void theServerChecksWhatAClientSendsWithoutThePage() {
        start(1);
        open(0);
        for (CgNetCall<Integer, Integer> call : List.of(Bank.DEPOSIT, Bank.WITHDRAW)) {
            for (int amount : new int[] {0, -1, -100, Integer.MIN_VALUE, 101, Integer.MAX_VALUE}) {
                Replica<CgNetObject> account = rig.client(0).state(app(0), StateKey.of(Bank.ACCOUNT));
                List<String> refused = new ArrayList<>();
                rig.client(0).run(app(0), () -> account.call(call, amount).reply().onError(error -> refused.add(error.code())));
                rig.tick(8);
                assertEquals(call.name() + " " + amount, 1, refused.size());
            }
        }
        assertEquals(100, account(0).getInt(Bank.WALLET));
        assertEquals(0, account(0).getInt(Bank.BANKED));
        assertTrue("nothing moved, so nothing to remember", account(0).get(Bank.HISTORY).isEmpty());
    }

    @Test
    public void bothButtonsWaitForTheServer() {
        start(1);
        UIDocument doc = open(0);
        rig.latencyTicks(5);
        press(0, "deposit");
        rig.tick(1);
        assertEquals("hint: Asking the server…", said(doc));
        assertFalse(button(doc, "deposit").isEnabled());
        assertFalse(button(doc, "withdraw").isEnabled());
        type(0, "20");
        assertEquals("still asking, though the amount changed", "hint: Asking the server…", said(doc));
        assertFalse(button(doc, "deposit").isEnabled());
        rig.tick(30);
        assertEquals("the amount that moved, not the one typed since", "yes: Deposited 10 gold in the bank.", said(doc));
        assertTrue(button(doc, "deposit").isEnabled());
        assertTrue(button(doc, "withdraw").isEnabled());
        holds(doc, "90", "10");
    }

    @Test
    public void anAmountThatCannotBeSentSaysWhy() {
        start(1);
        UIDocument doc = open(0);
        String[][] cases = {{"", "Type how much gold to move."}, {"-5", "Use a whole number, like 10."},
                {"1234567890", "That number is too big."}};
        for (String[] c : cases) {
            type(0, c[0]);
            assertEquals("hint: " + c[1], said(doc));
            assertFalse("'" + c[0] + "'", button(doc, "deposit").isEnabled());
            assertFalse("'" + c[0] + "'", button(doc, "withdraw").isEnabled());
        }
        type(0, "999999999");
        assertTrue(button(doc, "deposit").isEnabled());
        press(0, "deposit");
        rig.tick(8);
        assertEquals("no: There isn't that much gold in your wallet.", said(doc));
    }

    @Test
    public void historyIsNewestFirstAndEachOneHasAPage() {
        start(1);
        UIDocument doc = open(0);
        TabView tabs = (TabView) doc.getElementsByClassName("tabs").get(0);
        rig.client(0).run(app(0), () -> tabs.selectIndex(1));
        rig.tick(2);
        assertTrue("empty, and it says so", byId(doc, "nothing").isDisplayed());

        type(0, "50");
        press(0, "deposit");
        rig.tick(8);
        type(0, "10");
        press(0, "withdraw");
        rig.tick(8);
        List<UIElement> entries = doc.getElementsByClassName("entry");
        assertFalse(byId(doc, "nothing").isDisplayed());
        assertEquals(2, entries.size());
        assertEquals(List.of("Withdrawal", "To your wallet", "10"), texts(entries.get(0)));
        assertEquals(List.of("Deposit", "To the bank", "50"), texts(entries.get(1)));

        Button row = (Button) entries.get(1);
        rig.client(0).run(app(0), () -> {
            doc.focus().requestFocus(row);
            row.onPressed.emit();
        });
        rig.tick(2);
        assertEquals(List.of("Deposited in the bank", "50"), texts(doc.getElementsByClassName("moved").get(0)));
        holds(doc, "50", "50");         // as it was afterwards, not now

        press(0, "back");
        rig.tick(2);
        holds(doc, "60", "40");
        assertEquals("still on History", 1, tabs.getSelectedIndex());
        assertSame("the row it came from", row, doc.focus().focused());
    }

    /** What {@code node} shows, in order. */
    private static List<String> texts(UIElement node) {
        List<String> out = new ArrayList<>();
        for (UIElement child : node.children()) {
            if (child instanceof UIText t) out.add(t.getText());
            else out.addAll(texts(child));
        }
        return out;
    }

    @Test
    public void historyKeepsTheLatestFifty() {
        start(1);
        open(0);
        for (int i = 0; i < Bank.HISTORY_LIMIT + 3; i++) {
            type(0, "1");
            press(0, i % 2 == 0 ? "deposit" : "withdraw");
            rig.tick(6);
        }
        List<Transaction> history = account(0).get(Bank.HISTORY);
        assertEquals(Bank.HISTORY_LIMIT, history.size());
        assertEquals("the last one, first", "deposit", history.get(0).kind);
    }

    @Test
    public void withoutBlocksAGoldBlockTakesThePilesPlace() {
        assertFalse("no game runs here, as on 1.7.10", SceneView.showsBlocks());
        start(1);
        UIDocument doc = open(0);
        UIElement vault = doc.getElementsByClassName("vault").get(0);
        assertEquals(1, vault.children().size());
        assertTrue(vault.children().get(0) instanceof ItemView);
    }

    /** As a desktop starts: nothing here installs the bank, so its plug-in has to. */
    @Test
    public void theLauncherListsIt() {
        assertTrue(new ApplicationRuntime().applications().listed().contains(Bank.APP));
    }

    @Test
    public void itsStylesheetIsLoadedForItsJavaPages() {
        start(1);
        UIDocument doc = open(0);
        assertTrue(doc.styles().hasStylesheet(StyleSheetRegistry.of("bank:bank"), null));
    }

    @Test
    public void itsIconIsMinecraftsGoldBlock() {
        CgItemStack icon = ApplicationKind.itemIcon(Bank.APP.icon());
        assertNotNull(icon);
        assertEquals("minecraft:gold_block", icon.item());
        assertNull("an SVG's name is no item", ApplicationKind.itemIcon("bank:bank"));
    }

    @Test
    public void eachPlayerHasTheirOwnAccount() {
        start(2);
        UIDocument first = open(0), second = open(1);
        type(0, "40");
        press(0, "deposit");
        rig.tick(8);
        holds(first, "60", "40");
        holds(second, "100", "0");
        assertEquals(0, account(1).getInt(Bank.BANKED));
    }

    @Test
    public void anAccountIsThereAfterTheServerRestarts() throws IOException {
        start(1);
        rig.net().saveTo(temp.newFolder("world").toPath());
        UUID player = rig.client(0).id();
        open(0);
        type(0, "25");
        press(0, "deposit");
        rig.tick(8);
        assertEquals(25, account(0).getInt(Bank.BANKED));

        rig.net().restart();
        rig.tick(20);
        CgNetObject kept = Bank.ACCOUNT.of(player);
        assertEquals(75, kept.getInt(Bank.WALLET));
        assertEquals(25, kept.getInt(Bank.BANKED));
        List<Transaction> history = kept.get(Bank.HISTORY);
        assertEquals(1, history.size());
        assertEquals("deposit", history.get(0).kind);
        assertEquals(25, history.get(0).amount);
        assertEquals(75, history.get(0).wallet);
        assertEquals(25, history.get(0).banked);
    }
}
