package com.example.ordersteps;

import com.crystalgui.CrystalGuiPlugin;
import com.crystalgui.app.frameprofiler.AnimationsTab;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.ui.dom.UIElement;

/** The lesson's page with the Frame Profiler's Animations tab beside it, listing what the page plays. */
public final class OrderSteps implements CrystalGuiPlugin {

    @Override
    public void register(Registrar add) {
        add.application(ApplicationKind.define("ordersteps:tab")
                .title("Your order")
                .window(w -> w.size(900, 560))
                .sheet("ordersteps:tab")
                .routes(r -> r.page("main", app -> both()))
                .start("main")
                .build());
    }

    private static UIElement both() {
        UIElement both = new UIElement();
        both.addClass("both");
        UIElement page = new UIElement();
        page.addClass("beside");
        page.append(new OrderPage());
        both.append(page, new AnimationsTab());
        return both;
    }
}
