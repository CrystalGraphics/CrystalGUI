package com.crystalgui.app.inspector;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import com.crystalgraphics.net.CgServerMounts;
import com.crystalgui.app.bank.BankExample;
import com.crystalgui.application.Application;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.page.ApplicationFiles;
import com.crystalgui.application.session.AppTestRig;
import com.crystalgui.application.state.Replica;
import com.crystalgui.core.dispose.Disposable;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.TextField;

/** The inspector over a bank from the server's files: its state, what it asked, and the refusal with its reason. */
public class AppInspectorTest {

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
    }

    private Application bank;
    private UIDocument doc;

    private void press(String button, String amount) {
        rig.client(0).run(bank, () -> {
            ((TextField) doc.getElementById("amount")).setText(amount);
            ((Button) doc.getElementById(button)).onPressed.emit();
        });
        rig.tick(8);
    }

    @Test
    public void aRefusedDepositShowsWithItsReasonAndItsBytesASecond() {
        rig = AppTestRig.of(1);
        rig.tick(30);
        BankExample.Account account = new BankExample.Account();
        account.gold = 10;
        account.carried = 5;
        BankExample.APP.open(rig.client(0).id()).on(BankExample.ACCOUNT.over(account)).show();
        rig.tick(8);
        ApplicationKind kind = rig.client(0).runtime().applications().byId(BankExample.APP.id());
        bank = rig.client(0).running(kind).get(0);
        doc = rig.client(0).documentOf(bank);
        Map<String, Long> bytes = new HashMap<>();

        // CLOSED, IT COSTS NOTHING: a refusal is counted, and no request is kept
        press("deposit", "500");
        Replica.Inspection closed = AppInspector.snapshot(rig.client(0).runtime(), bytes, 1f).get(0).states().get(0).now();
        assertEquals(1, closed.refused());
        assertEquals("nothing kept while no inspector is open", List.of(), closed.recent());

        Disposable open = Replica.inspecting();
        try {
            press("deposit", "500");
            account.gold = 40;                                  // the server's state moving while it runs
            rig.tick(8);
            List<AppInspector.App> apps = AppInspector.snapshot(rig.client(0).runtime(), bytes, 1f);

            assertEquals(1, apps.size());
            assertEquals(BankExample.APP.id(), apps.get(0).kind());
            AppInspector.State shown = apps.get(0).states().get(0);
            Replica.Inspection state = shown.now();
            assertTrue(state.present());
            assertEquals("the server's gold", 40, state.fields().get("gold"));
            assertTrue("its pages read it", state.bound() > 0);
            assertEquals(2, state.asked());
            assertEquals(2, state.refused());
            Replica.Request last = state.recent().get(state.recent().size() - 1);
            assertEquals("deposit", last.name());
            assertEquals("refused: " + BankExample.NAMESPACE + ".not_carrying", last.outcome());
            assertTrue("bytes a second, from the change since the last look", shown.bytesPerSecond() > 0);
            assertTrue("its declarations listed, with what the server dropped and counted of each",
                    state.declared().stream().anyMatch(c -> c.name().equals("deposit")));

            // the view: a tree whose new application and replica open on their first look
            InspectorView view = new InspectorView(rig.client(0).context(bank));
            view.show(apps);
            assertTrue(view.tree.isExpanded(new InspectorView.Node(BankExample.APP.id(), "")));
            assertTrue(view.tree.isExpanded(new InspectorView.Node(BankExample.APP.id() + "/" + state.key(), "")));
        } finally {
            open.dispose();
        }
    }
}
