package com.crystalgui.desktop.app;

import com.crystalgui.ui.dom.UIElement;

import javax.annotation.Nullable;

import java.util.function.Consumer;

import com.crystalgui.application.ApplicationFrame;
import com.crystalgui.application.FaultReport;
import com.crystalgui.application.Presentation;
import com.crystalgui.core.window.WindowState;
import com.crystalgui.desktop.window.LoadingMark;

/** An application shown in its main window: the {@link Presentation#WINDOW} host. */
final class WindowHost implements ApplicationFrame {

    private final AppWindow window;
    private final Consumer<FaultReport> fault;
    /** The loading view over its content, while one shows. */
    @Nullable
    private UIElement cover;
    /** Let go for another host: its destroy is not the application's quit. */
    private boolean released;

    WindowHost(AppWindow window, Runnable quit, Consumer<FaultReport> fault, Consumer<Boolean> visible) {
        this.window = window;
        this.fault = fault;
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
    void release() {
        released = true;
        if (!isClosed()) window.destroy();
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
            cover = LoadingMark.cover(window.frame().application());
            window.frame().content().append(cover);
        } else {
            if (cover.parent() != null) cover.parent().remove(cover);
            cover = null;
        }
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
