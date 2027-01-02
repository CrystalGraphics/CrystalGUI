package com.crystalgui.desktop.app;

import com.crystalgui.ui.dom.UIElement;

import javax.annotation.Nullable;

import java.util.function.Consumer;
import java.util.List;
import java.util.Objects;

import com.crystalgui.application.ApplicationFrame;
import com.crystalgui.application.FaultReport;
import com.crystalgui.application.Presentation;
import com.crystalgui.core.window.WindowState;
import com.crystalgui.desktop.window.LoadingView;
import com.crystalgui.desktop.window.WindowFrame;

/** An application shown in its main window: the {@link Presentation#WINDOW} host. */
final class WindowHost implements ApplicationFrame {

    private final AppWindow window;
    private final Consumer<FaultReport> fault;
    /** The loading view over its content, while one shows. */
    @Nullable
    private LoadingView cover;
    /** The theme its windows were last put in: one in another has a theme of its own, and keeps it. */
    @Nullable
    private String theme;
    /** Let go for another host: its destroy is not the application's quit. */
    private boolean released;

    WindowHost(AppWindow window, Runnable quit, Consumer<FaultReport> fault, Consumer<Boolean> visible) {
        this.window = window;
        this.fault = fault;
        this.theme = window.frame().themeId();
        // MINIMISED OR PUT AWAY BY ITS X (hideOnClose) IS HIDDEN; restored is shown. Released, it is another host's.
        window.frame().onHidden.connect(() -> {
            if (!released) visible.accept(false);
        });
        window.frame().onShown.connect(ignored -> {
            if (!released) visible.accept(true);
        });
        // ITS MAIN WINDOW DESTROYED IS THE APPLICATION QUIT: every application gets this here, so none hooks its own.
        window.frame().onDestroyed.connect(() -> {
            if (!released) quit.run();
        });
    }

    AppWindow window() {
        return window;
    }

    /** Ends the window and keeps the application, which another host is about to show. */
    @Override
    public void leave() {
        released = true;
        if (!isClosed()) window.playOut();
    }

    @Override
    public Presentation presentation() {
        return Presentation.WINDOW;
    }

    @Override
    public void activate() {
        window.activate();
    }

    @Override
    public void close() {
        if (!isClosed()) window.destroy();
    }

    @Override
    public void hide() {
        if (!isClosed()) window.minimise();
    }

    @Override
    public void showLoading(boolean loading) {
        if (loading == (cover != null) || isClosed()) return;
        if (loading) {
            cover = LoadingView.cover(window.frame().application(), window.frame()::requestClose);
            window.frame().content().append(cover);
        } else {
            cover.leave();
            cover = null;
        }
    }

    @Override
    public void loading(String doing, float progress) {
        if (cover != null) cover.says(doing, progress);
    }

    @Override
    public void setTheme(@Nullable String id) {
        WindowFrame main = window.frame();
        for (WindowFrame each : main.desktop() == null ? List.of(main)
                : main.desktop().windowManager().registry().windows()) {
            if (DesktopApplicationHost.mainOf(each) == main && Objects.equals(each.themeId(), theme)) each.setTheme(id);
        }
        theme = id;
    }

    @Override
    public void showFault(FaultReport report) {
        fault.accept(report);
    }

    @Override
    @Nullable
    public UIElement overflowing() {
        return window.overflowing();
    }

    @Override
    public boolean isClosed() {
        return window.state() == WindowState.DESTROYED;
    }
}
