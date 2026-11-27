package com.crystalgui.widget.surface.extension;

import java.util.function.Supplier;

import com.crystalgui.CrystalGuiPlugins;

import com.crystalgui.core.async.Contributions;
import com.crystalgui.core.async.Owner;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.List;

import javax.annotation.Nullable;

import com.crystalgui.core.CrystalGuiCore;
import com.crystalgui.core.dispose.Disposable;
import com.crystalgui.widget.surface.SurfaceContext;

/**
 * <b>Where every {@link SurfaceExtension} on the classpath is found</b> — process-wide, and read by each
 * surface as it is built.
 *
 * <p>You rarely call this directly: ship a services entry and your extension is discovered, and a
 * consumer names its id to enable it.</p>
 *
 * <pre>{@code
 * SurfaceExtensions.all();                        // everything this jar set offers
 * SurfaceExtensions.byId("crystalgui:select");
 * }</pre>
 *
 * <h3>Available is not enabled</h3>
 *
 * <p>{@link #activate(SurfaceContext, List)} takes the ids a consumer wants, so a graph and a builder on
 * one classpath enable different sets — which is what keeps the graph free of the builder's tools. A
 * null list means everything contributed, which is what a test or a bare surface means.</p>
 *
 * <h3>Nothing is fatal</h3>
 *
 * <p>An id nothing ships is a logged absence. An extension that throws while activating costs its own
 * feature and nothing else; the surface still opens.</p>
 */
public final class SurfaceExtensions {

    private SurfaceExtensions() {
    }

    private static final Contributions<SurfaceExtension> CONTRIBUTED =
            Contributions.of("surface-extensions", SurfaceExtension::id, Contributions.Conflict.FIRST_WINS);
    private static final Contributions.Index<Map<String, SurfaceExtension>> BY_ID = CONTRIBUTED.index(entries -> {
        Map<String, SurfaceExtension> byId = new HashMap<>();
        for (Contributions.Entry<SurfaceExtension> entry : entries) byId.put(entry.item().id(), entry.item());
        return byId;
    });

    private static boolean bootstrapped;

    /**
     * Adds an extension. Two claiming one id is a packaging mistake: the first stays, and the second is logged.
     *
     * @return a handle that withdraws it, so a mod that unloads takes its feature with it
     */
    public static Disposable contribute(SurfaceExtension extension) {
        if (extension == null) return () -> { };
        return CONTRIBUTED.add(Owner.PROCESS, extension);
    }

    /** Everything contributed, in contribution order — which is activation order. */
    public static List<SurfaceExtension> all() {
        bootstrap();
        return CONTRIBUTED.all();
    }

    /** The one contributed under {@code id}, or null. */
    @Nullable
    public static SurfaceExtension byId(String id) {
        bootstrap();
        return BY_ID.get().get(id);
    }

    /**
     * Finds every extension on the classpath. Idempotent, and called by every read.
     *
     * <p><b>Loaded with THIS class's loader, never the context one.</b> On 1.7.10 the context
     * classloader is whatever the host left there, and LaunchWrapper's is not the one that defined these
     * classes.</p>
     */
    public static synchronized void bootstrap() {
        if (bootstrapped) return;
        // Set before the loop: a service's constructor may legitimately read this, and re-entering
        // would run every service twice.
        bootstrapped = true;
        for (Supplier<? extends SurfaceExtension> extension : CrystalGuiPlugins.surfaceExtensions()) {
            try {
                contribute(extension.get());
            } catch (RuntimeException | LinkageError broken) {
                CrystalGuiCore.LOGGER.error("[cgui] a surface extension could not be made; its feature is absent "
                        + "on this host", broken);
            }
        }
    }

    /**
     * Activates the ones {@code wanted} names, in the order they were named.
     *
     * @param wanted the ids, or null for everything contributed
     * @return the handles, in activation order, for the caller to dispose
     */
    public static List<Disposable> activate(SurfaceContext surface, @Nullable List<String> wanted) {
        List<Disposable> active = new ArrayList<>();
        if (wanted == null) {
            for (SurfaceExtension extension : all()) {
                Disposable handle = activateOne(extension, surface);
                if (handle != null) active.add(handle);
            }
            return active;
        }
        for (String id : wanted) {
            SurfaceExtension extension = byId(id);
            if (extension == null) {
                CrystalGuiCore.LOGGER.info("[cgui] the surface extension '{}' is not present on this "
                        + "host; the surface opens without it", id);
                continue;
            }
            Disposable handle = activateOne(extension, surface);
            if (handle != null) active.add(handle);
        }
        return active;
    }

    @Nullable
    private static Disposable activateOne(SurfaceExtension extension, SurfaceContext surface) {
        try {
            return extension.activate(surface);
        } catch (RuntimeException failed) {
            CrystalGuiCore.LOGGER.error("[cgui] the surface extension '{}' failed to activate: {}",
                    extension.id(), failed.getMessage(), failed);
            return null;
        }
    }

    /** Empties the registry, bootstrap included. For tests that need isolation, never for production. */
    public static synchronized void resetForTesting() {
        CONTRIBUTED.clearForTesting();
        bootstrapped = false;
    }
}
