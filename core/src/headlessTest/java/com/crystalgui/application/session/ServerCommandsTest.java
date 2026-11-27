package com.crystalgui.application.session;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.io.IOException;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import com.crystalgraphics.net.CgServerMounts;
import com.crystalgui.app.bank.BankExample;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.page.ApplicationFiles;
import com.crystalgui.core.command.Command;
import com.crystalgui.core.command.CommandContext;

/**
 * A server's command, arriving with its files on clients without its mod: listed, enabled by its permission, run by
 * the server, and refused for a player without it, even one whose client asks anyway.
 */
public class ServerCommandsTest {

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
    }

    private BankExample.Account accountOf(int client) {
        BankExample.Account account = BankExample.account(rig.client(client).id());
        account.gold = 100;
        return account;
    }

    @Test
    public void itArrivesWithItsMountAndIsEnabledByItsPermission() {
        rig = AppTestRig.of(1);
        rig.tick(SETTLE);
        Command command = rig.client(0).runtime().commands().get(BankExample.INTEREST);
        assertNotNull("listed from the server's files", command);
        assertFalse("not an operator: disabled", command.isEnabled(CommandContext.of(null)));

        rig.client(0).net().operator(true);
        rig.tick(SETTLE);
        assertTrue("an operator: enabled", command.isEnabled(CommandContext.of(null)));

        BankExample.Account account = accountOf(0);
        assertTrue(rig.client(0).runtime().commands().run(BankExample.INTEREST));
        rig.tick(6);
        assertEquals("the server ran it", 110, account.gold);
    }

    @Test
    public void anotherPlayerIsRefusedByTheServer() {
        rig = AppTestRig.of(2);
        rig.client(0).net().operator(true);
        rig.tick(SETTLE);
        BankExample.Account account = accountOf(1);
        ApplicationKind bank = rig.client(1).runtime().applications().byId(BankExample.APP.id());
        assertNotNull(bank);

        // a client that skips its greyed-out control: the server decides
        String[] refusal = {null};
        rig.client(1).sessions().run(bank, BankExample.INTEREST).onError(e -> refusal[0] = e.code());
        rig.tick(6);
        assertEquals(ClientSessions.NOT_PERMITTED, refusal[0]);
        assertEquals("nothing paid", 100, account.gold);

        boolean[] ran = {false};
        rig.client(0).sessions().run(rig.client(0).runtime().applications().byId(BankExample.APP.id()), BankExample.INTEREST)
                .then(ok -> ran[0] = ok);
        rig.tick(6);
        assertTrue("an operator's runs", ran[0]);
        assertEquals(110, account.gold);
    }
}
