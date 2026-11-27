package com.crystalgui.screen;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiConsumer;

import com.crystalgui.application.ApplicationFrame;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.application.Presentation;
import com.crystalgui.desktop.DesktopWindowMount;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.dom.UIElement;

/**
 * Where the windows a server asks to show as screens ({@code Presentation.SCREEN}) go: a screen of the shell with no
 * application, its content what the mount builds there, as an application's screen shows its own.
 *
 * <ul>
 *   <li>The screen has a kind's defaults: dimmed, Escape closes, the game paused.</li>
 *   <li>Closed by the player or replaced by another screen, it reports back; closed by the server, it does not.</li>
 *   <li>A close that arrives before the screen has been built stops the build.</li>
 * </ul>
 */
final class ServerScreens implements DesktopWindowMount.Screens {

    @Override
    public Shown show(String name, BiConsumer<UIDocument, UIElement> build, Runnable closedByUser) {
        // Whoever ends it first reports it or not: the server's close must never come back as the player's.
        AtomicBoolean ended = new AtomicBoolean();
        AtomicReference<ApplicationFrame> shown = new AtomicReference<>();
        ApplicationKind kind = ApplicationKind.define("server:" + name).title(name).presents(Presentation.SCREEN).build();
        CgUiScreen.execute(() -> {
            if (ended.get()) return;
            UIElement content = new UIElement();
            build.accept(CgUiScreen.shellDocument(), content);
            shown.set(ApplicationScreen.show(null, kind, null, content, Presentation.SCREEN, () -> {
                if (ended.compareAndSet(false, true)) closedByUser.run();
            }, visible -> { }, () -> { }));
        });
        return () -> {
            if (!ended.compareAndSet(false, true)) return;
            ApplicationFrame frame = shown.get();
            if (frame != null) frame.close();
        };
    }
}
