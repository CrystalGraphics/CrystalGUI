package com.crystalgui.application;

import com.crystalgraphics.storage.config.CgInMemoryConfigStorage;

/** A context for a test outside this package that builds what takes one, such as a {@code Navigator}, and runs no application. */
public final class TestAppContexts {

    private TestAppContexts() {
    }

    public static AppContext of(ApplicationKind kind) {
        return new AppContext(kind, new ApplicationRuntime(), new CgInMemoryConfigStorage(), null, null);
    }
}
