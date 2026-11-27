package com.crystalgui.application.page;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import com.crystalgraphics.net.CgNetwork;
import com.crystalgraphics.net.CgServerMounts;
import com.crystalgraphics.platform.CgPlatform;
import com.crystalgraphics.platform.service.CgI18n;
import com.crystalgui.app.bank.BankExample;
import com.crystalgui.application.Application;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.session.AppTestRig;
import com.crystalgui.application.session.OpenCommand;
import com.crystalgui.core.property.Property;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.text.UIText;

/** An application only the server has, opened from its files on a client without its mod, and its pages live. */
public class DocumentPageTest {

    /** Ticks for the mount's hello, index and bodies. */
    private static final int SETTLE = 30;

    @Rule
    public final TemporaryFolder temp = new TemporaryFolder();

    private AppTestRig rig;

    @Before
    public void setUp() throws IOException {
        CgServerMounts.cacheIn(temp.newFolder("cache").toPath());
        ApplicationFiles.allowKinds();
        BankExample.register();
    }

    @After
    public void tearDown() {
        if (rig != null) rig.close();
        CgPlatform.provide(CgI18n.HOST, CgI18n.Host.NONE);
    }

    private void start(int clients) {
        rig = AppTestRig.of(clients);
        rig.tick(SETTLE);
    }

    /** A client whose player reads {@code language}, and which has no text of its own. */
    private static void language(String language) {
        CgPlatform.provide(CgI18n.HOST, new CgI18n.Host() {
            @Override
            public String translate(String key) {
                return null;
            }

            @Override
            public String language() {
                return language;
            }
        });
    }

    @Nullable
    private Application bank(int client) {
        List<Application> running = rig.client(client).running(clientKind());
        return running.isEmpty() ? null : running.get(0);
    }

    private ApplicationKind clientKind() {
        ApplicationKind kind = rig.client(0).runtime().applications().byId(BankExample.APP.id());
        assertNotNull("the bank was built from the server's files", kind);
        return kind;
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
    public void theKindComesFromTheServersFiles() {
        start(1);
        ApplicationKind kind = clientKind();
        assertTrue("not the server's own object", kind != BankExample.APP);
        assertEquals(BankExample.NAMESPACE, kind.fromServer());
        assertTrue("offered: the launcher lists it", rig.client(0).runtime().applications().listed().contains(kind));
        assertEquals(List.of(BankExample.NAMESPACE + ":bank"), kind.sheets());
    }

    @Test
    public void bindingsActionsAndRowsRunOverTheState() {
        start(1);
        BankExample.Account account = new BankExample.Account();
        BankExample.APP.open(rig.client(0).id()).on(BankExample.ACCOUNT.over(account)).show();
        rig.tick(6);
        List<Application> running = rig.client(0).running(clientKind());
        assertEquals(1, running.size());
        Application app = running.get(0);
        UIDocument doc = rig.client(0).documentOf(app);
        rig.tick(2);
        assertEquals("Balance: 0 gold", text(doc, "balance"));
        assertEquals("Carried: 100 gold", text(doc, "wallet"));
        Button deposit = (Button) byId(doc, "deposit");
        assertEquals("a text slot's @key, translated", "Deposit", deposit.getText());
        assertTrue(deposit.isEnabled());
        assertFalse("nothing to withdraw", byId(doc, "withdraw").isEnabled());

        TextField amount = (TextField) byId(doc, "amount");
        TextField field = amount;
        rig.client(0).run(app, () -> {
            field.setText("30");
            deposit.onPressed.emit();
        });
        rig.tick(6);
        assertEquals("the command reached the server", 30, account.gold);
        assertEquals(70, account.carried);
        assertEquals("the binding followed the state", "Balance: 30 gold", text(doc, "balance"));
        assertTrue(byId(doc, "withdraw").isEnabled());

        rig.client(0).run(app, () -> field.setText("500"));
        rig.tick(1);
        assertFalse("a binding over a widget's value", deposit.isEnabled());

        rig.client(0).run(app, ((Button) byId(doc, "history-button")).onPressed::emit);
        rig.tick(2);
        assertEquals("1 entries", text(doc, "count"));
        UIElement lines = byId(doc, "lines");
        assertEquals("one row a line", 1, lines.children().size());
        assertEquals("+30", ((UIText) lines.children().get(0)).getText());

        account.history.add("-5");
        rig.tick(4);
        assertEquals("a row added as the list grew", 2, lines.children().size());
        assertEquals("2 entries", text(doc, "count"));
        assertEquals(0, DocumentPage.refused());
    }

    @Test
    public void aGermanClientReadsItInGermanAndAnUnknownLanguageInEnglish() {
        language("de_de");
        start(1);
        BankExample.APP.open(rig.client(0).id()).on(BankExample.ACCOUNT.over(new BankExample.Account())).show();
        rig.tick(8);
        UIDocument doc = rig.client(0).documentOf(bank(0));
        assertEquals("Guthaben: 0 Gold", text(doc, "balance"));
        assertEquals("Einzahlen", ((Button) byId(doc, "deposit")).getText());
        rig.close();

        language("xx_yy");
        start(1);
        BankExample.APP.open(rig.client(0).id()).on(BankExample.ACCOUNT.over(new BankExample.Account())).show();
        rig.tick(8);
        assertEquals("Balance: 0 gold", text(rig.client(0).documentOf(bank(0)), "balance"));
    }

    @Test
    public void theCommandOpensItAtAPageForAPermittedSenderAlone() {
        start(2);
        UUID alex = rig.client(0).id(), sam = rig.client(1).id();
        String alexName = CgNetwork.peer(alex).name();
        assertNotNull("sam is no operator", OpenCommand.open(sam, alexName, BankExample.APP.id(), ""));
        rig.tick(8);
        assertNull("nothing opened for alex", bank(0));

        BankExample.account(alex).history.add("+7");
        assertNull("the console may", OpenCommand.open(null, alexName, BankExample.APP.id(), "history"));
        rig.tick(8);
        Application opened = bank(0);
        assertNotNull(opened);
        assertEquals("at its history, over alex's account", "1 entries", text(rig.client(0).documentOf(opened), "count"));

        assertNull("a player for themselves", OpenCommand.open(sam, "me", BankExample.APP.id(), ""));
        rig.tick(8);
        assertNotNull(bank(1));
        assertNotNull(OpenCommand.open(null, alexName, "cguibank:nothing", ""));
    }

    @Test
    public void aFixtureStandsInForTheServer() {
        start(1);
        Application app = BankExample.openFixture(rig.client(0).runtime().applications(), rig.client(0).runtime().workspace());
        assertNotNull(app);
        rig.tick(2);
        UIDocument doc = rig.client(0).documentOf(app);
        assertEquals("Balance: 40 gold", text(doc, "balance"));
        assertEquals("Carried: 60 gold", text(doc, "wallet"));
    }

    @Test
    public void aDisconnectEndsItAndTakesItsKindAway() {
        start(1);
        BankExample.APP.open(rig.client(0).id()).on(BankExample.ACCOUNT.over(new BankExample.Account())).show();
        rig.tick(8);
        ApplicationKind kind = clientKind();
        Application app = bank(0);
        assertNotNull(app);
        rig.client(0).hide(app);
        rig.tick(2);
        rig.client(0).net().disconnect();
        rig.tick(4);
        assertTrue("the hidden instance ended", rig.client(0).running(kind).isEmpty());
        assertNull("its kind gone with the server's files", rig.client(0).runtime().applications().byId(BankExample.APP.id()));
    }

    @Test
    public void aSavedDocumentRedrawsTheOpenPageKeepingWhatWasTyped() throws IOException {
        System.setProperty(DocumentPage.LIVE_RELOAD, "true");
        Path file = ApplicationFiles.sourceOf(BankExample.NAMESPACE).resolve("ui/bank.cgui");
        String before = Files.readString(file);
        try {
            start(1);
            BankExample.APP.open(rig.client(0).id()).on(BankExample.ACCOUNT.over(new BankExample.Account())).show();
            rig.tick(8);
            Application app = bank(0);
            UIDocument doc = rig.client(0).documentOf(app);
            rig.client(0).run(app, () -> ((TextField) byId(doc, "amount")).setText("77"));
            Files.writeString(file, before.replace("\"@cguibank.deposit\"", "\"Put in\""));
            rig.tick(45);
            assertEquals("the new document", "Put in", ((Button) byId(doc, "deposit")).getText());
            assertEquals("what was typed, kept", "77", ((TextField) byId(doc, "amount")).getText());
            assertEquals("still bound", "Balance: 0 gold", text(doc, "balance"));
            assertEquals("the same instance", app, bank(0));
        } finally {
            Files.writeString(file, before);
            System.clearProperty(DocumentPage.LIVE_RELOAD);
        }
    }

    /** The bank's view written in Java, on a client that has it: over the same account, by the same server code. */
    static final ApplicationKind CODED = ApplicationKind.define("cguitest:coded_bank").state(BankExample.ACCOUNT_KEY)
            .content(app -> {
                UIText balance = new UIText("");
                balance.setId("balance");
                Property<Integer> gold = app.state(BankExample.ACCOUNT_KEY).value(account -> account.gold);
                balance.setText("Balance: " + gold.get() + " gold");
                gold.changed.connect((was, now) -> balance.setText("Balance: " + now + " gold"));
                return balance;
            }).build();

    @Test
    public void theSameServerCodeDrivesACodedViewBesideTheDocuments() {
        rig = AppTestRig.of(2, CODED);
        rig.tick(SETTLE);
        BankExample.Account account = new BankExample.Account();
        var object = BankExample.ACCOUNT.over(account);
        BankExample.APP.open(rig.client(0).id()).on(object).show();
        CODED.open(rig.client(1).id()).on(object).show();
        rig.tick(8);
        Application documents = bank(0), coded = rig.client(1).running(CODED).get(0);
        rig.client(0).run(documents, () -> {
            ((TextField) byId(rig.client(0).documentOf(documents), "amount")).setText("15");
            ((Button) byId(rig.client(0).documentOf(documents), "deposit")).onPressed.emit();
        });
        rig.tick(8);
        assertEquals(15, account.gold);
        assertEquals("Balance: 15 gold", text(rig.client(0).documentOf(documents), "balance"));
        assertEquals("the coded view, the same state", "Balance: 15 gold", text(rig.client(1).documentOf(coded), "balance"));
    }

    @Test
    public void aServerWhoseDocumentNamesAKeyItsTypeLacksStopsNamingTheFileAndTheNode() throws IOException {
        Path folder = temp.newFolder("cguibroken").toPath();
        Files.createDirectories(folder.resolve("ui"));
        Files.writeString(folder.resolve("ui/main.cgui"),
                "{ \"cgui\": 2, \"root\": { \"kind\": \"text\", \"id\": \"shown\", \"bind\": { \"text\": \"silver\" } } }");
        ApplicationFiles.source("cguibroken", folder);
        try {
            ApplicationKind.define("cguibroken:app").state(BankExample.ACCOUNT_KEY)
                    .routes(r -> r.page("main", "cguibroken:ui/main")).start("main").build();
            throw new AssertionError("built");
        } catch (IllegalStateException refused) {
            assertTrue(refused.getMessage(), refused.getMessage().contains("cguibroken:ui/main: #shown: bind.text reads 'silver'"));
        } finally {
            CgServerMounts.withdraw("cguibroken");
        }
    }

    @Test
    public void theValidatorNamesWhatADocumentGetsWrong() {
        Map<String, String> files = new HashMap<>();
        files.put("ui/broken.cgui", """
                { "cgui": 2, "root": { "kind": "element", "children": [
                  { "kind": "text", "id": "a", "bind": { "text": "golde", "colour": "1" } },
                  { "kind": "button", "id": "b", "on": { "activate": "send('rob', 1); push('nowhere'); launch()" } },
                  { "kind": "button", "id": "c", "on": { "hover": "back()" } },
                  { "kind": "text", "id": "gold" }
                ] } }
                """);
        ApplicationKind kind = ApplicationKind.define("cguitest:broken").state(BankExample.ACCOUNT_KEY)
                .fromServer("cguitest").routes(r -> r.page("main", "cguitest:ui/broken")).start("main").build();
        List<String> problems = PageValidator.check(kind, files::get);
        String all = String.join("\n", problems);
        assertTrue(all, all.contains("#a: bind.text reads 'golde', which nothing names"));
        assertTrue(all, all.contains("#a: bind.colour is no slot of crystalgui:text"));
        assertTrue(all, all.contains("#b: on.activate sends 'rob', which no state's type has"));
        assertTrue(all, all.contains("#b: on.activate goes to 'nowhere', which is no page"));
        assertTrue(all, all.contains("#b: on.activate runs launch(), which is no action"));
        assertTrue(all, all.contains("#c: on.hover is no event of crystalgui:button"));
        assertTrue(all, all.contains("#gold hides the state's gold"));
        assertEquals(all, 7, problems.size());
    }
}
