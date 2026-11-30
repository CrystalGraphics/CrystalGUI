package com.example.bank.ui;

import com.crystalgraphics.net.object.CgNetObject;
import com.crystalgui.application.AppContext;
import com.crystalgui.application.state.Replica;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.layout.Tab;
import com.crystalgui.widget.layout.TabView;
import com.example.bank.Bank;

/** The bank's first page: its two tabs, over the player's account. */
public final class BankPage extends UIElement {

    public BankPage(AppContext app) {
        addClass("page");
        Replica<CgNetObject> account = app.state(Bank.ACCOUNT);

        TabView tabs = new TabView();
        tabs.addClass("tabs");
        tabs.strip().addClass("tab-strip");     // names of our own, for bank.css
        tabs.bar().addClass("tab-scrollbar");
        tabs.panes().addClass("tab-panes");
        tabs.addTab(Text.of("bank.tab_bank")).content().append(new MoveGold(account));
        Tab history = tabs.addTab(Text.of("bank.tab_history"));
        history.addClass("history-tab");
        history.content().append(new History(app, account));
        append(tabs);
    }
}
