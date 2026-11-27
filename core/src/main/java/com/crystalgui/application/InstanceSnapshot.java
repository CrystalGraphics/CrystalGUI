package com.crystalgui.application;

import javax.annotation.Nullable;

import com.google.gson.JsonElement;

import com.crystalgraphics.serialization.CgStateMap;
import com.crystalgraphics.serialization.format.CgJsonOps;

/**
 * An instance written down: its own part ({@link Application#save}), its navigator's stack, and each page's part with
 * its widgets' by id. Written by an eviction and by a session's save; read when the instance is built again. On the
 * application's thread.
 */
final class InstanceSnapshot {

    private InstanceSnapshot() {
    }

    static String write(Application application, @Nullable AppContext context) {
        CgStateMap<JsonElement> out = new CgStateMap<>(CgJsonOps.INSTANCE);
        CgStateMap<JsonElement> own = new CgStateMap<>(CgJsonOps.INSTANCE);
        application.save(own);
        if (!own.isEmpty()) out.putRaw("app", own.encode());
        if (context != null && context.kind().routes() != null) {
            CgStateMap<JsonElement> nav = new CgStateMap<>(CgJsonOps.INSTANCE);
            context.nav().save(nav);
            out.putRaw("nav", nav.encode());
        }
        return CgJsonOps.toText(out.encode());
    }

    static void read(Application application, @Nullable AppContext context, String text) {
        CgStateMap<JsonElement> in = new CgStateMap<>(CgJsonOps.INSTANCE, CgJsonOps.fromText(text));
        JsonElement nav = in.getRaw("nav");
        if (nav != null && context != null && context.kind().routes() != null) {
            context.nav().restore(new CgStateMap<>(CgJsonOps.INSTANCE, nav));
        }
        JsonElement own = in.getRaw("app");
        if (own != null) application.restore(new CgStateMap<>(CgJsonOps.INSTANCE, own));
    }
}
