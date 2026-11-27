package com.crystalgui.application;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import javax.annotation.Nullable;

import org.junit.Assume;
import org.junit.Test;

import com.crystalgraphics.storage.config.CgLocalConfigStorage;
import com.crystalgui.core.notify.Notification;
import com.crystalgui.fs.Resource;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/** An application lives in its runtime, not on a desktop: it runs, stores, notifies and fails with none. */
public class RuntimeWithoutDesktopTest {

    private static final class Recorded implements ApplicationHost {
        final List<String> failures = new ArrayList<>();
        final List<Application> launched = new ArrayList<>();

        @Override
        public ApplicationDocument openDocument(ApplicationKind kind) {
            return null;
        }

        @Override
        public void launched(Application application, @Nullable ApplicationDocument document, Runnable quit) {
            launched.add(application);
        }

        @Override
        public void forgotten(Application application, @Nullable ApplicationDocument document) {
        }

        @Override
        public void couldntStart(ApplicationKind kind, FaultReport report) {
            failures.add(report.title());
        }

        @Override
        public void reportFailure(@Nullable ApplicationKind kind, String title, String message, @Nullable Throwable cause) {
            failures.add((kind == null ? "-" : kind.id()) + ": " + message);
        }

        @Override
        public void execute(Runnable work) {
            work.run();
        }
    }

    private static final class Pad implements Application {
        final AppContext context;

        Pad(AppContext context) {
            this.context = context;
            context.notifications().show(Notification.info("pad started"));
        }

        @Override
        public ApplicationKind kind() {
            return context.kind();
        }

        @Override
        public ApplicationWindow mainWindow() {
            return new ApplicationWindow() { };
        }

        @Override
        public boolean open(Resource resource) {
            return false;
        }

        @Override
        public void activate() {
        }

        @Override
        public void dispose() {
            context.runtime().applications().forget(this);
        }
    }

    @Test
    public void anApplicationRunsStoresNotifiesAndFailsWithNoDesktop() throws IOException {
        Path home = Files.createTempDirectory("runtime");
        ApplicationRuntime runtime = new ApplicationRuntime();
        Recorded host = new Recorded();
        runtime.useHost(host);
        runtime.useConfig(new CgLocalConfigStorage(home));
        ApplicationKind kind = ApplicationKind.of("test:pad", "Pad").standalone().launch(Pad::new);
        runtime.applications().install(kind);

        Application app = runtime.applications().launch(kind, null);

        assertNotNull("it launched", app);
        Pad pad = (Pad) app;
        assertSame(runtime, pad.context.runtime());
        Path corner = pad.context.storage().directory();
        assertTrue("its storage is its own corner under the runtime's: " + corner,
                corner.startsWith(home) && !corner.equals(home));
        assertEquals("its notice is in the runtime's history", 1, runtime.notifications().history().size());
        assertEquals(List.of(app), host.launched);

        runtime.reportFailure("test:pad", "Pad", "it broke", null);
        assertEquals(List.of("test:pad: it broke"), host.failures);

        app.dispose();
        assertTrue("gone from the list", runtime.applications().running().isEmpty());
    }

    /** The runtime's package names no desktop type, and an application's context names no desktop. */
    @Test
    public void theRuntimeNamesNoDesktop() throws IOException {
        String root = System.getProperty("cgui.test.repoRoot");
        Assume.assumeNotNull(root);
        Path runtime = Paths.get(root, "core", "src", "main", "java", "com", "crystalgui", "application");
        List<String> offences = new ArrayList<>();
        try (Stream<Path> files = Files.list(runtime)) {
            for (Path file : (Iterable<Path>) files::iterator) {
                String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
                if (text.contains("com.crystalgui.desktop")) offences.add(file.getFileName() + " names com.crystalgui.desktop");
                if (file.getFileName().toString().equals("AppContext.java") && text.matches("(?s).*\\bDesktop\\b.*")) {
                    offences.add("AppContext names Desktop");
                }
            }
        }
        assertTrue(String.join("\n", offences), offences.isEmpty());
    }
}
