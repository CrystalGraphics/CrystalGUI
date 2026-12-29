package com.crystalgui.desktop.app;

import static org.junit.Assert.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import com.crystalgraphics.net.CgInMemoryTransport;
import com.crystalgraphics.net.protocol.CgProtocolConnection;
import com.crystalgraphics.net.protocol.CgProtocols;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgraphics.serialization.CgPlainOps;
import com.crystalgraphics.storage.config.CgInMemoryConfigStorage;
import com.crystalgui.application.Application;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.desktop.motion.WindowAnimator;
import com.crystalgui.fs.client.WorkspaceClient;
import com.crystalgui.fs.project.ProjectRegistry;
import com.crystalgui.fs.project.WorkspaceProject;
import com.crystalgui.fs.provider.InMemoryFileSystem;
import com.crystalgui.fs.server.FileLane;
import com.crystalgui.fs.server.ProjectManager;
import com.crystalgui.fs.server.WorkspaceActor;
import com.crystalgui.fs.server.WorkspaceBinding;
import com.crystalgui.fs.server.WorkspacePermission;
import com.crystalgui.fs.server.WorkspaceService;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.testsupport.UiTestBase;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/**
 * An application lays out the same in a document of its own as in the desktop's window, so a rule that reaches it only
 * through {@code window} shows here.
 */
public class AppsInTheirOwnDocumentsTest extends UiTestBase {

    private static final int WIDTH = 1600;
    private static final int HEIGHT = 900;

    private boolean animationsWere;

    private static final class Backend implements AppDocument.Backend {
        @Override
        public boolean consumeMouseEvent(CgSystemInput.Mouse.Event event) {
            return true;
        }

        @Override
        public boolean consumeKeyboardEvent(CgSystemInput.Keyboard.Event event) {
            return true;
        }

        @Override
        public void close() {
        }
    }

    @Before
    public void arrange() {
        animationsWere = WindowAnimator.isEnabled();
        WindowAnimator.setEnabled(false);
    }

    @After
    public void restore() {
        WindowAnimator.setEnabled(animationsWere);
        CgProtocols.resetForTesting();
    }

    @Test
    public void everyApplicationLaysOutTheSame() throws IOException {
        List<String> differ = new ArrayList<>();
        List<ApplicationKind> kinds = new ArrayList<>(Desktop.of(shell()).applications().installed());
        for (ApplicationKind kind : kinds) {
            List<String> inWindow = layout(kind, false);
            List<String> alone = layout(kind, true);
            for (int i = 0; i < Math.max(inWindow.size(), alone.size()); i++) {
                String a = i < inWindow.size() ? inWindow.get(i) : "missing";
                String b = i < alone.size() ? alone.get(i) : "missing";
                if (!a.equals(b)) {
                    differ.add(kind.id() + ": in the window " + a + ", alone " + b);
                    break;
                }
            }
        }
        assertEquals("", String.join("\n", differ));
    }

    private static UIDocument shell() {
        UIDocument document = new UIDocument();
        document.styles().addStylesheet(StyleSheet.DEFAULT);
        return document;
    }

    /** Each box under the application's root, in tree order. */
    private static List<String> layout(ApplicationKind kind, boolean ownDocument) throws IOException {
        CgProtocols.resetForTesting();
        UIDocument document = shell();
        Desktop desktop = Desktop.of(document);
        desktop.runtime().useStorage(Files.createTempDirectory("apps"));
        List<UIDocument> own = new ArrayList<>();
        if (ownDocument) {
            desktop.applicationHost().useDocuments(each -> {
                UIDocument apart = shell();
                apart.styles().addStylesheet(StyleSheet.parse(ClientRoot.SHEET + PopupLayer.SHEET));
                apart.useTopLayer(new PopupLayer());
                own.add(apart);
                return new AppDocument(apart, new Backend());
            });
        }
        Application app = desktop.applications().launch(kind, workspace(), new CgInMemoryConfigStorage());
        List<String> out = new ArrayList<>();
        if (app == null) return out;
        for (int i = 0; i < 40; i++) {
            document.frame(0.05f, WIDTH, HEIGHT);
            // A client is sized as its portal paints, which nothing does here.
            for (UIElement each : document.composedSubtree()) {
                if (each instanceof ClientPortal portal && portal.box() != null) {
                    float width = portal.box().width(), height = portal.box().height();
                    ClientRoot client = portal.client();
                    portal.application().execute(() -> client.setClientSize(width, height));
                }
            }
            for (UIDocument apart : own) apart.frame(0.05f, WIDTH, HEIGHT);
        }
        UIElement root = app.content();
        for (UIElement each : root.composedSubtree()) {
            Box box = each.box();
            String name = each.tagName() + each.getClasses();
            if (box == null) out.add(name + " no box");
            // The root's own place is the host's to choose.
            else if (each == root) out.add(name + " " + Math.round(box.width()) + "x" + Math.round(box.height()));
            else {
                out.add(name + " " + Math.round(box.x()) + "," + Math.round(box.y()) + " "
                        + Math.round(box.width()) + "x" + Math.round(box.height()));
            }
        }
        // Some applications register a tick that the next launch of them would meet.
        desktop.applications().evict(app);
        return out;
    }

    private static WorkspaceClient workspace() {
        InMemoryFileSystem files = new InMemoryFileSystem().seed("scratch:Main.java", "class Main { }");
        WorkspaceService service = new WorkspaceService(new ProjectRegistry().register(() -> List.of(
                new WorkspaceProject("scratch", "Scratch", Paths.get("/srv/scratch")))), files, WorkspacePermission.ALLOW_ALL);
        CgInMemoryTransport<Object>[] link = CgInMemoryTransport.pair();
        CgProtocolConnection<Object> server = CgProtocols.open(link[0], CgPlainOps.INSTANCE, () -> { }, "host");
        CgProtocolConnection<Object> client = CgProtocols.open(link[1], CgPlainOps.INSTANCE, () -> { }, null);
        new WorkspaceBinding<>(service, new ProjectManager(service, FileLane.inline()), WorkspaceActor.LOCAL, "host", CgPlainOps.INSTANCE)
                .installOn(server);
        return WorkspaceClient.of(client);
    }
}
