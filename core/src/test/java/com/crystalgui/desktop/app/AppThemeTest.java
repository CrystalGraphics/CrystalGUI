package com.crystalgui.desktop.app;

import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgui.application.AppContext;
import com.crystalgui.application.Application;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.desktop.motion.WindowAnimator;
import com.crystalgui.desktop.window.WindowFrame;
import com.crystalgui.desktop.window.WindowChrome;
import com.crystalgui.fs.client.WorkspaceClient;
import com.crystalgui.style.sheet.StyleSheet;
import com.crystalgui.style.theme.TestThemes;
import com.crystalgui.style.theme.UiThemeManager;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.overlay.Popover;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/** An application's theme: what it shows, its popups and its frames, and nothing of the desktop's or another's. */
public class AppThemeTest extends UiDocumentTestBase {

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

    private static final class Pad implements Application {
        final AppContext context;
        final UIElement content = new UIElement().layout(l -> l.width(80f).height(60f));

        Pad(AppContext context) {
            this.context = context;
        }

        @Override
        public UIElement content() {
            return content;
        }
    }

    private final ApplicationKind themed = ApplicationKind.define("test:themed").title("Themed").multiInstance()
            .theme("t:light").window(w -> w.size(300, 200)).launch(Pad::new).build();
    private final ApplicationKind plain = ApplicationKind.define("test:plain").title("Plain").multiInstance()
            .window(w -> w.size(300, 200)).launch(Pad::new).build();
    private Desktop desktop;
    private boolean animationsWere;

    @Before
    public void arrange() throws IOException {
        animationsWere = WindowAnimator.isEnabled();
        WindowAnimator.setEnabled(false);
        TestThemes.publish(TestThemes.theme("t:dark", "dark", "theme { --c: #111111; }"),
                TestThemes.theme("t:light", "light", "theme { --c: #EEEEEE; }"),
                TestThemes.theme("t:other", "dark", "theme { --c: #333333; }"));
        UiThemeManager.getInstance().installInto(document.styles());
        desktop = Desktop.of(document);
        desktop.runtime().useStorage(Files.createTempDirectory("themed"));
        desktop.applications().install(themed);
        desktop.applications().install(plain);
        desktop.applicationHost().useDocuments(kind -> {
            UIDocument own = new UIDocument();
            UiThemeManager.getInstance().installInto(own.styles());
            own.styles().addStylesheet(StyleSheet.parse(ClientRoot.SHEET + PopupLayer.SHEET));
            own.useTopLayer(new PopupLayer());
            return new AppDocument(own, new Backend());
        });
    }

    @After
    public void restore() {
        WindowAnimator.setEnabled(animationsWere);
        UiThemeManager.getInstance().resetForTesting();
    }

    private Pad launch(ApplicationKind kind) {
        Pad launched = (Pad) desktop.applications().launch(kind, (WorkspaceClient) null);
        restyle(launched);
        return launched;
    }

    private void restyle(Pad... apps) {
        frame();
        for (Pad app : apps) {
            if (app.content.document() != null) app.content.document().frame(0f, 300f, 200f);
        }
    }

    private static List<AppWindow> windows(Pad app) {
        return AppWindows.of(app.context).all();
    }

    private static String themeOf(UIElement element) {
        return element.theme().id();
    }

    @Test
    public void everythingOfAThemedApplicationIsInItsThemeAndNothingElseIs() {
        Pad app = launch(themed);
        Pad beside = launch(plain);
        WindowFrame frame = windows(app).get(0).frame();

        assertEquals("t:light", themeOf(app.content));
        assertEquals("its window's frame, title bar and all", "t:light", themeOf(frame));
        for (UIElement part : frame.composedSubtree()) assertEquals(part.toString(), "t:light", themeOf(part));

        Popover popup = new Popover();
        popup.append(new UIElement());
        popup.showFor(app.content, null);
        restyle(app, beside);
        assertEquals("what it opens", "t:light", themeOf(popup));

        assertEquals("t:dark", themeOf(desktop));
        assertEquals("t:dark", themeOf(beside.content));
        assertEquals("t:dark", themeOf(windows(beside).get(0).frame()));
    }

    @Test
    public void itsThemeChangesWhileItRunsInEveryWindowItHas() {
        Pad app = launch(themed);
        AppWindow second = AppWindows.of(app.context).open(WindowSpec.titled("Second").content(new UIElement()));
        AppWindow own = AppWindows.of(app.context).open(WindowSpec.titled("Own").theme("t:dark").content(new UIElement()));
        restyle(app);
        assertEquals("t:light", themeOf(second.frame()));
        assertEquals("t:dark", themeOf(own.frame()));
        assertEquals("its content with its frame", "t:dark", themeOf(own.content()));

        app.context.setTheme("t:other");
        restyle(app);
        assertEquals("t:other", themeOf(app.content));
        assertEquals("t:other", themeOf(windows(app).get(0).frame()));
        assertEquals("t:other", themeOf(second.frame()));
        assertEquals("a window's own theme stays", "t:dark", themeOf(own.frame()));
        assertEquals("a window opened since", "t:other",
                AppWindows.of(app.context).open(WindowSpec.titled("Third")).frame().themeId());

        own.setTheme(null);
        second.setTheme("t:light");
        app.context.setTheme(null);
        restyle(app);
        assertEquals("none of its own: the player's", "t:dark", themeOf(app.content));
        assertNull(own.frame().themeId());
        assertEquals("t:light", themeOf(second.frame()));
        assertEquals("t:light", themeOf(second.content()));
    }

    /** As one does that saves the player's choice. */
    @Test
    public void aThemeSetWhileTheApplicationIsBuiltIsTheOneItOpensIn() {
        ApplicationKind saved = ApplicationKind.define("test:saved").title("Saved").theme("t:light")
                .window(w -> w.size(300, 200)).launch(context -> {
                    context.setTheme("t:other");
                    return new Pad(context);
                }).build();
        desktop.applications().install(saved);
        Pad app = launch(saved);
        assertEquals("t:other", app.context.theme());
        assertEquals("t:other", themeOf(app.content));
        assertEquals("t:other", windows(app).get(0).frame().themeId());
        windows(app).get(0).destroy();

        desktop.applicationHost().useDocuments(null);
        Pad inShell = launch(saved);
        assertEquals("with no document of its own", "t:other", themeOf(inShell.content));
    }

    /** A handle out of the list holds no document, and the bar in the caption is a client of its own. */
    @Test
    public void aWindowsOwnThemeIsItsCaptionsTooWhicheverHandleSetsIt() {
        Pad app = launch(themed);
        UIElement bar = new UIElement();
        AppWindow window = AppWindows.of(app.context).open(WindowSpec.titled("Bar").theme("t:dark"));
        window.setContent(new Chromed(bar));
        restyle(app);
        assertEquals("as it opens", "t:dark", themeOf(bar));

        AppWindow listed = windows(app).get(1);
        listed.setTheme("t:other");
        restyle(app);
        assertEquals("t:other", themeOf(bar));
        assertEquals("t:other", themeOf(window.content()));
        assertEquals("t:other", themeOf(window.frame()));

        app.context.setTheme("t:dark");
        restyle(app);
        assertEquals("its own stays", "t:other", themeOf(window.frame()));
        assertEquals("t:other", themeOf(bar));

        listed.setTheme(null);
        restyle(app);
        assertEquals("the application's as it is now", "t:dark", themeOf(window.frame()));
        assertEquals("t:dark", themeOf(bar));
        assertEquals("t:dark", themeOf(window.content()));
    }

    private static final class Chromed extends UIElement implements WindowChrome {
        private final UIElement bar;

        Chromed(UIElement bar) {
            this.bar = bar;
        }

        @Override
        public UIElement captionChrome() {
            return bar;
        }
    }

    @Test
    public void theLoadingWindowLooksLikeTheWindowThatReplacesIt() {
        assertEquals("t:light", desktop.openLoadingWindow(themed).themeId());
        assertNull(desktop.openLoadingWindow(plain).themeId());
    }

    @Test
    public void withoutADocumentOfItsOwnItsFramesHoldItsTheme() {
        desktop.applicationHost().useDocuments(null);
        Pad app = launch(themed);
        Pad beside = launch(plain);
        assertEquals("t:light", themeOf(app.content));
        assertEquals("t:dark", themeOf(beside.content));
        AppWindow owned = AppWindows.of(app.context).open(WindowSpec.titled("Owned").ownedBy(windows(app).get(0)));
        assertEquals("t:light", owned.frame().themeId());

        app.context.setTheme("t:other");
        restyle(app, beside);
        assertEquals("t:other", themeOf(app.content));
        assertEquals("t:other", themeOf(owned.frame()));
        assertEquals("t:dark", themeOf(beside.content));

        owned.setTheme("t:dark");
        app.context.setTheme("t:light");
        assertEquals("its own stays", "t:dark", owned.frame().themeId());
        owned.setTheme(null);
        assertEquals("the application's as it is now", "t:light", owned.frame().themeId());
    }
}
