package com.crystalgui.application.nav;

import java.util.ArrayList;
import java.util.List;

import com.google.gson.JsonElement;

import com.crystalgraphics.serialization.CgStateMap;
import com.crystalgraphics.serialization.format.CgJsonOps;
import com.crystalgui.ui.contract.ViewState;
import com.crystalgui.ui.contract.WidgetContracts;
import com.crystalgui.ui.dom.UIElement;

/** One page's part of a snapshot: the page's own ({@link Page#save}), and each widget with an id, by its id. */
final class PageState {

    private PageState() {
    }

    static CgStateMap<JsonElement> save(UIElement page) {
        CgStateMap<JsonElement> out = new CgStateMap<>(CgJsonOps.INSTANCE);
        if (page instanceof Page hooks) {
            CgStateMap<JsonElement> own = new CgStateMap<>(CgJsonOps.INSTANCE);
            hooks.save(own);
            if (!own.isEmpty()) out.putRaw("page", own.encode());
        }
        CgStateMap<JsonElement> widgets = new CgStateMap<>(CgJsonOps.INSTANCE);
        for (UIElement each : withIds(page)) {
            CgStateMap<JsonElement> one = new CgStateMap<>(CgJsonOps.INSTANCE);
            WidgetContracts.writeState(each, one);
            if (each instanceof ViewState view) view.saveView(one);
            if (!one.isEmpty()) widgets.putRaw(each.id(), one.encode());
        }
        if (!widgets.isEmpty()) out.putRaw("widgets", widgets.encode());
        return out;
    }

    static void restore(UIElement page, CgStateMap<JsonElement> in) {
        JsonElement own = in.getRaw("page");
        if (own != null && page instanceof Page hooks) hooks.restore(new CgStateMap<>(CgJsonOps.INSTANCE, own));
        JsonElement widgets = in.getRaw("widgets");
        if (widgets == null) return;
        CgStateMap<JsonElement> byId = new CgStateMap<>(CgJsonOps.INSTANCE, widgets);
        for (UIElement each : withIds(page)) {
            JsonElement saved = byId.getRaw(each.id());
            if (saved == null) continue;
            CgStateMap<JsonElement> one = new CgStateMap<>(CgJsonOps.INSTANCE, saved);
            WidgetContracts.readState(each, one);
            if (each instanceof ViewState view) view.restoreView(one);
        }
    }

    private static List<UIElement> withIds(UIElement root) {
        List<UIElement> out = new ArrayList<>();
        collect(root, out);
        return out;
    }

    private static void collect(UIElement at, List<UIElement> out) {
        String id = at.id();
        if (id != null && !id.isEmpty()) out.add(at);
        for (UIElement child : at.children()) collect(child, out);
    }
}
