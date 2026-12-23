package com.example.wolfquest;

import com.crystalgui.application.ApplicationKind;

public final class OrderTracker {

    public static final ApplicationKind APP = ApplicationKind.define("wolfquest:order")
            .title("Your order")
            .window(w -> w.size(760, 460))
            .sheet("wolfquest:order")        // this connects your CSS file
            .routes(r -> r.page("main", app -> new OrderPage()))
            .start("main")
            .build();

    private OrderTracker() {
    }
}
