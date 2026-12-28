package com.crystalgui.language.page;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;

import java.io.IOException;
import java.util.List;

import org.junit.After;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import com.crystalgraphics.net.CgServerMounts;
import com.crystalgui.app.bank.BankExample;
import com.crystalgui.application.Application;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.page.ApplicationFiles;
import com.crystalgui.application.page.ScriptCanvas;
import com.crystalgui.application.page.ScriptedPage;
import com.crystalgui.application.session.AppTestRig;
import com.crystalgui.core.notify.Notification;
import com.crystalgui.core.settings.UserSettings;
import com.crystalgui.language.java.JavaLanguage;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.text.UIText;

/**
 * The bank's scripts on a client with the language mod: its interest calculator in JavaScript and its chart in Java,
 * from the server's files; and the player's answer for the server deciding whether they run.
 */
public class BankScriptsTest {

    private static final int SETTLE = 30;
    private static final String CONSENT = ScriptedPage.CONSENT_PREFIX + BankExample.NAMESPACE;

    @Rule
    public final TemporaryFolder temp = new TemporaryFolder();

    private AppTestRig rig;

    @BeforeClass
    public static void engines() {
        assumeTrue("the Java engine", JavaLanguage.register());
    }

    @Before
    public void setUp() throws IOException {
        CgServerMounts.cacheIn(temp.newFolder("cache").toPath());
        ApplicationFiles.allowKinds();
        BankExample.register();
    }

    @After
    public void tearDown() {
        if (rig != null) rig.close();
        UserSettings.update(p -> p.with(CONSENT, null));
    }

    private Application open(BankExample.Account account, String page) {
        rig = AppTestRig.of(1);
        rig.tick(SETTLE);
        BankExample.APP.open(rig.client(0).id()).on(BankExample.ACCOUNT.over(account)).at(page).show();
        rig.tick(10);
        ApplicationKind kind = rig.client(0).runtime().applications().byId(BankExample.APP.id());
        assertNotNull(kind);
        List<Application> running = rig.client(0).running(kind);
        assertEquals(1, running.size());
        return running.get(0);
    }

    private static String text(UIDocument doc, String id) {
        return ((UIText) doc.getElementById(id)).getText();
    }

    private boolean noticed(String words) {
        for (Notification n : rig.client(0).notices()) if (n.getMessage().contains(words)) return true;
        return false;
    }

    @Test
    public void theInterestCalculatorRunsInJavaScript() {
        UserSettings.update(p -> p.with(CONSENT, "allow"));
        BankExample.Account account = new BankExample.Account();
        account.gold = 40;
        Application app = open(account, "");
        UIDocument doc = rig.client(0).documentOf(app);
        assertEquals("at the rate typed, from the balance", "Interest a year: 2 gold", text(doc, "interest"));
        rig.client(0).run(app, () -> ((TextField) doc.getElementById("rate")).setText("10"));
        rig.tick(2);
        assertEquals("as the rate changes, no round trip", "Interest a year: 4 gold", text(doc, "interest"));
        rig.client(0).run(app, () -> {
            ((TextField) doc.getElementById("amount")).setText("60");
            ((Button) doc.getElementById("deposit")).onPressed.emit();
        });
        rig.tick(8);
        assertEquals("as the balance changes", "Interest a year: 10 gold", text(doc, "interest"));
    }

    @Test
    public void theChartIsDrawnInJavaWhenItsDataChanges() {
        UserSettings.update(p -> p.with(CONSENT, "allow"));
        BankExample.Account account = new BankExample.Account();
        account.history.add("+50");
        account.history.add("-10");
        Application app = open(account, "history");
        UIDocument doc = rig.client(0).documentOf(app);
        ScriptCanvas chart = (ScriptCanvas) doc.getElementById("chart");
        assertEquals("its frame and a bar a line", 3, chart.shapeCount());
        account.history.add("+5");
        rig.tick(6);
        assertEquals("redrawn as the history grew", 4, chart.shapeCount());
    }

    @Test
    public void aPlayerWhoDeclinedSeesThePageWithoutItsScriptAndIsTold() {
        UserSettings.update(p -> p.with(CONSENT, "deny"));
        Application app = open(new BankExample.Account(), "");
        assertEquals("no script ran", "", text(rig.client(0).documentOf(app), "interest"));
        assertTrue(rig.client(0).notices().toString(), noticed("scripts are off"));
    }

    @Test
    public void theEnginesOwnNoticeAsksOnceAndAllowStartsTheScript() {
        Application app = open(new BankExample.Account(), "");
        UIDocument doc = rig.client(0).documentOf(app);
        assertEquals("not before the answer", "", text(doc, "interest"));
        Notification ask = null;
        for (Notification n : rig.client(0).notices()) if (n.getMessage().contains("wants to run scripts")) ask = n;
        assertNotNull(rig.client(0).notices().toString(), ask);
        Notification asked = ask;
        rig.client(0).run(app, () -> asked.actions().get(0).run().run());
        rig.tick(4);
        assertEquals("allow", UserSettings.current().raw(CONSENT));
        assertEquals("Interest a year: 0 gold", text(doc, "interest"));
    }
}
