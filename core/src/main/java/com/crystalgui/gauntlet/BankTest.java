package com.crystalgui.gauntlet;

import java.util.List;
import java.util.UUID;

import javax.annotation.Nullable;

import com.crystalgraphics.gauntlet.CgGauntletController;
import com.crystalgraphics.gauntlet.CgGauntletState;
import com.crystalgraphics.platform.CgPlatform;
import com.crystalgraphics.platform.world.CgPlayers;
import com.crystalgraphics.platform.world.CgWorldStimulus;
import com.crystalgui.app.bank.BankExample;
import com.crystalgui.application.AppContext;
import com.crystalgui.application.Application;
import com.crystalgui.application.ApplicationDocument;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.ApplicationRuntime;
import com.crystalgui.application.Presentation;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.desktop.window.WindowFrame;
import com.crystalgui.screen.CgUiScreen;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.TextField;
import com.crystalgui.widget.text.UIText;

/**
 * The bank, an application only the server has, opened by {@code /cgui open} on a client that builds it from the
 * server's files: in a desktop window wearing the host's mark, a deposit through its document, its second page, Back
 * and Forward, then as a game screen.
 */
public final class BankTest extends CgGauntletController {

    public static final String ID = "crystalgui:bank";
    private static final float SETTLE = 3f, WAIT = 8f;
    private static final int AMOUNT = 25;

    private enum Phase { WORLD, DESKTOP, OPENED, DEPOSITED, HISTORY, BACK, FORWARD, SCREEN, CLOSED, DONE }

    private Phase phase = Phase.WORLD;
    private float clock, since;
    private int before;

    @Override
    protected int timeoutSeconds() {
        return 120;
    }

    @Override
    protected void onStateChange(CgGauntletState from, CgGauntletState to) {
        if (to.equals(CgGauntletState.TITLE)) enterWorld();
    }

    private void next(Phase to) {
        phase = to;
        since = clock;
    }

    @Override
    protected void onTick(float seconds) {
        clock += seconds;
        if (!state().equals(CgGauntletState.IN_WORLD)) return;
        CgWorldStimulus stimulus = CgPlatform.get(CgWorldStimulus.SERVICE);
        float in = clock - since;
        switch (phase) {
            case WORLD -> {
                if (since == 0) {
                    stimulus.keepRunning();
                    since = clock;
                    return;
                }
                if (in < SETTLE) return;
                CgUiScreen.open();
                next(Phase.DESKTOP);
            }
            case DESKTOP -> {
                if (!CgUiScreen.isOpen() || in < 1f) return;
                UUID me = CgPlayers.idOf(CgPlayers.local());
                before = me == null ? 0 : BankExample.account(me).gold;
                stimulus.command("cgui open me " + BankExample.APP.id());
                next(Phase.OPENED);
            }
            case OPENED -> {
                String balance = text("balance");
                boolean up = balance != null && window() != null && arrived();
                if (!up && in < WAIT) return;
                ApplicationKind kind = kind();
                check("bank.from-the-servers-files", kind != null && kind != BankExample.APP
                        && BankExample.NAMESPACE.equals(kind.fromServer()), "the client's kind " + kind);
                check("bank.in-a-window", window() != null, "no window of the bank");
                check("bank.wears-the-mark", hasClass(window(), WindowFrame.SERVER_MARK_CLASS), "no server mark in its caption");
                check("bank.state-arrived", arrived(), "the account never reached the client");
                check("bank.balance-bound", ("Balance: " + before + " gold").equals(balance), "the balance reads " + balance);
                onPage(() -> {
                    ((TextField) element("amount")).setText(String.valueOf(AMOUNT));
                    ((Button) element("deposit")).onPressed.emit();
                });
                next(Phase.DEPOSITED);
            }
            case DEPOSITED -> {
                String expected = "Balance: " + (before + AMOUNT) + " gold";
                if (!expected.equals(text("balance")) && in < WAIT) return;
                check("bank.deposit-reached-the-server", expected.equals(text("balance")), "the balance reads " + text("balance"));
                onPage(((Button) element("history-button")).onPressed::emit);
                next(Phase.HISTORY);
            }
            case HISTORY -> {
                if (text("count") == null && in < WAIT) return;
                check("bank.second-page", text("count") != null && text("count").endsWith("entries"), "its count reads " + text("count"));
                onPage(() -> context().nav().back());
                next(Phase.BACK);
            }
            case BACK -> {
                if (text("balance") == null && in < WAIT) return;
                check("bank.back", text("balance") != null && text("count") == null, "back did not show the first page");
                onPage(() -> context().nav().forward());
                next(Phase.FORWARD);
            }
            case FORWARD -> {
                if (text("count") == null && in < WAIT) return;
                check("bank.forward", text("count") != null, "forward did not show the history");
                Application app = application();
                Desktop desktop = CgUiScreen.desktop();
                if (app != null && desktop != null) CgUiScreen.run(() -> desktop.applicationHost().present(app, Presentation.SCREEN));
                next(Phase.SCREEN);
            }
            case SCREEN -> {
                boolean shown = window() == null && text("count") != null;
                if (!shown && in < WAIT) return;
                check("bank.as-a-screen", shown, "the window " + (window() == null ? "gone" : "still up")
                        + ", the page " + (text("count") == null ? "lost" : "kept"));
                Application app = application();
                ApplicationRuntime runtime = ApplicationRuntime.client();
                if (app != null && runtime != null) CgUiScreen.run(() -> runtime.host().close(app));
                next(Phase.CLOSED);
            }
            case CLOSED -> {
                if (application() != null && in < WAIT) return;
                check("bank.closed", application() == null, "the bank is still running");
                next(Phase.DONE);
                endTest();
            }
            default -> { }
        }
    }

    @Nullable
    private static ApplicationKind kind() {
        ApplicationRuntime runtime = ApplicationRuntime.client();
        return runtime == null ? null : runtime.applications().byId(BankExample.APP.id());
    }

    @Nullable
    private static Application application() {
        ApplicationRuntime runtime = ApplicationRuntime.client();
        ApplicationKind kind = kind();
        if (runtime == null || kind == null) return null;
        List<Application> running = runtime.applications().running(kind);
        return running.isEmpty() ? null : running.get(0);
    }

    /** Whether the bank's account has reached the client: before it, the page shows fallbacks and sends nothing. */
    private static boolean arrived() {
        AppContext context = context();
        ApplicationKind kind = kind();
        return context != null && kind != null && !kind.states().isEmpty() && context.state(kind.states().get(0)).present().get();
    }

    @Nullable
    private static AppContext context() {
        Application app = application();
        ApplicationRuntime runtime = ApplicationRuntime.client();
        return app == null || runtime == null ? null : runtime.applications().contextOf(app);
    }

    /** Runs {@code work} on the bank's document's thread, as a player's input runs. */
    private static void onPage(Runnable work) {
        Application app = application();
        ApplicationRuntime runtime = ApplicationRuntime.client();
        ApplicationDocument document = app == null || runtime == null ? null : runtime.applications().documentOf(app);
        if (document != null) document.run(work);
    }

    @Nullable
    private static UIElement element(String id) {
        Application app = application();
        ApplicationRuntime runtime = ApplicationRuntime.client();
        ApplicationDocument document = app == null || runtime == null ? null : runtime.applications().documentOf(app);
        UIDocument doc = document == null ? null : document.document();
        return doc == null ? null : doc.getElementById(id);
    }

    @Nullable
    private static String text(String id) {
        return element(id) instanceof UIText t ? t.getText() : null;
    }

    private static boolean hasClass(@Nullable UIElement in, String cls) {
        if (in == null) return false;
        if (in.hasClass(cls)) return true;
        for (UIElement child : in.children()) if (hasClass(child, cls)) return true;
        return false;
    }

    @Nullable
    private static WindowFrame window() {
        Desktop desktop = CgUiScreen.desktop();
        ApplicationKind kind = kind();
        if (desktop == null || kind == null) return null;
        for (WindowFrame window : desktop.windowManager().registry().windows()) {
            if (window.isApplicationMain() && window.application() == kind) return window;
        }
        return null;
    }
}
