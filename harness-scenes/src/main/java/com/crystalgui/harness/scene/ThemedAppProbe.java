package com.crystalgui.harness.scene;

import com.crystalgui.application.AppContext;
import com.crystalgui.application.Application;
import com.crystalgui.application.ApplicationKind;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.desktop.app.DesktopApplicationHost;
import com.crystalgui.style.StyleGroup;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.Checkbox;
import com.crystalgui.widget.overlay.Dialog;
import com.crystalgui.widget.overlay.Menu;
import com.crystalgui.widget.overlay.Tooltip;
import com.crystalgui.widget.text.UIText;
import org.jetbrains.annotations.Nullable;

/**
 * {@code -Dcrystalgui.harness.desktop.themed=true}: the same small application twice, side by side, once in Crystal
 * Light and once in the player's theme. Captures them, then each popup of the light one, then that one put in the
 * player's theme while it runs: {@code themed}, {@code themed-menu}, {@code themed-tooltip}, {@code themed-dialog} and
 * {@code themed-off}. Then the run ends.
 *
 * <p>Only the light one's frame, content and popups may be light. The other application, the taskbar and the desktop
 * stay as they are.</p>
 */
final class ThemedAppProbe {

    private static final int STEP = 60;

    private static final ApplicationKind LIGHT = kind("harness:themed", "Crystal Light").theme("crystalgui:crystal-light")
            .build();
    private static final ApplicationKind PLAIN = kind("harness:plain", "The player's theme").build();

    private static ApplicationKind.Builder kind(String id, String title) {
        return ApplicationKind.define(id).title(title).icon("crystalgui:symbols/package").window(w -> w.size(420, 360))
                .launch(Pad::new);
    }

    /** Its view, and what it opens. Its document's thread. */
    private static final class Pad implements Application {
        private final AppContext context;
        private final UIElement view = new UIElement();
        private final Button button = new Button("A button");
        private final Menu menu = new Menu();
        private final Dialog dialog = new Dialog("A dialog");
        private final Tooltip tooltip;

        Pad(AppContext context) {
            this.context = context;
            StyleGroup.inlinePipeline(view.getStyle().getLayoutGroup(), l -> l.paddingAll(16).gapAll(10));
            view.append(new UIText("Some text"));
            view.append(button);
            view.append(new Checkbox("A checkbox"));
            menu.addItem("First");
            menu.addItem("Second");
            dialog.getContent().append(new UIText("Its own window frame, title bar and popups follow it."));
            view.append(dialog);
            tooltip = Tooltip.attach(button, "A tooltip");
        }

        @Override
        public UIElement content() {
            return view;
        }

        void step(int step) {
            switch (step) {
                case 1 -> menu.showFor(button, button);
                case 2 -> {
                    menu.hide();
                    tooltip.showFor(button);
                }
                case 3 -> {
                    tooltip.hide();
                    dialog.show();
                }
                case 4 -> {
                    dialog.close();
                    context.setTheme(null);
                }
                default -> {
                }
            }
        }
    }

    private static final String[] CAPTURES = {"themed", "themed-menu", "themed-tooltip", "themed-dialog", "themed-off"};

    private final Desktop desktop;
    private Pad light;
    private int frame;

    ThemedAppProbe(Desktop desktop) {
        this.desktop = desktop;
        desktop.applications().install(LIGHT);
        desktop.applications().install(PLAIN);
    }

    /** One frame, on the desktop's thread: what to capture after it, or null. */
    @Nullable
    String frame() {
        int at = frame++;
        if (at == 0) {
            place(desktop.applications().launch(PLAIN, null), 540);
            light = (Pad) desktop.applications().launch(LIGHT, null);
            place(light, 60);
        }
        int step = at / STEP;
        if (step >= CAPTURES.length) return null;
        Pad app = light;
        if (at % STEP == 0 && step > 0) desktop.applications().documentOf(app).execute(() -> app.step(step));
        return at % STEP == STEP - 10 ? CAPTURES[step] : null;
    }

    boolean done() {
        return frame > STEP * CAPTURES.length;
    }

    private static void place(Application app, float left) {
        DesktopApplicationHost.mainOf(app).moveTo(left, 80f).resizeTo(420f, 360f);
    }
}
