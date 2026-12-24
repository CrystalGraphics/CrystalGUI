package com.example.mymod;

import com.crystalgui.application.ApplicationKind;

public final class Order {

    public static final ApplicationKind APP = ApplicationKind.define("mymod:order")
            .title("Your order")
            .window(w -> w.size(460, 560))
            .sheet("mymod:order")        // assets/mymod/ui/styles/order.css
            .routes(r -> r.page("main", app -> new OrderPage()))
            .start("main")
            .build();

    private Order() {
    }
}
