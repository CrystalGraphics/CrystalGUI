package com.crystalgui.desktop;

import com.crystalgui.desktop.app.ClientRoot;
import com.crystalgui.desktop.launcher.Launcher;
import com.crystalgui.desktop.launcher.LauncherButton;
import com.crystalgui.desktop.window.WindowIcon;
import com.crystalgui.desktop.taskbar.WindowThumbnail;
import com.crystalgui.desktop.taskbar.WindowPreview;
import com.crystalgui.desktop.taskbar.WindowPreviewRow;
import com.crystalgui.desktop.window.LoadingMark;
import com.crystalgui.desktop.switcher.WindowSwitcher;
import com.crystalgui.desktop.window.WindowFrame;
import com.crystalgui.desktop.taskbar.Taskbar;
import com.crystalgui.ui.dom.KindInfo;
import com.crystalgui.ui.dom.NodeContract;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.NodeKinds;
import com.crystalgui.ui.dom.UIElementRegistry;

/**
 * <b>The desktop layer's kinds</b> — the compositor's own nodes.
 *
 * <p>Its own service rather than an entry in {@code Widgets}, because the point of
 * {@link NodeKinds} is that a LAYER speaks for itself: {@code widget} does not know what a window is,
 * and a registry importing both would be the upward reference {@code LayeringTest} refuses.</p>
 */
public final class DesktopKinds implements NodeKinds {

    // THE TAGS LIVE HERE, and each widget's NAME is one of them: a registry reading a widget's own constant would
    // initialise the widget, and a server that reads tags initialises no desktop.
    public static final Name WINDOW_ICON = Name.of("windowicon");
    public static final Name DESKTOP = Name.of("desktop");
    public static final Name TASKBAR = Name.of("taskbar");
    public static final Name LAUNCHER_BUTTON = Name.of("launcherbutton");
    public static final Name LAUNCHER = Name.of("launcher");
    public static final Name WINDOW = Name.of("window");
    public static final Name WINDOW_SWITCHER = Name.of("windowswitcher");
    public static final Name WINDOW_PREVIEW = Name.of("windowpreview");
    public static final Name WINDOW_THUMBNAIL = Name.of("windowthumbnail");
    public static final Name WINDOW_PREVIEW_ROW = Name.of("windowpreviewrow");
    public static final Name LOADING_MARK = Name.of("loadingmark");
    public static final Name CLIENT_ROOT = Name.of("clientroot");
    public static final Name CLIENT_PORTAL = Name.of("clientportal");

    /** {@code ServiceLoader} needs a public no-argument constructor. */
    public DesktopKinds() {
    }

    @Override
    public void register() {
        UIElementRegistry.register(WINDOW_ICON, WindowIcon::new, NodeContract.INERT, KindInfo.hidden());
        // THE THREE TAGS `desktop/desktop.css` NAMES. A widget's cascade identity is its tag, so an
        // unregistered one matches nothing at all -- the ToolWindowFrame lesson, which cost a whole
        // unstyled widget. `windowswitcher` and `windowpreview` are deliberately absent: no shipped rule
        // names either, and both are built by the compositor rather than decoded from a description.
        UIElementRegistry.register(DESKTOP, Desktop::new, NodeContract.INERT, KindInfo.hidden());
        UIElementRegistry.register(TASKBAR, Taskbar::new, NodeContract.INERT, KindInfo.hidden());
        // WHAT CAN RUN, beside the strip that shows what IS running. Hidden from the Library because
        // nobody places a launcher in a document; registered because `launcher` and `launcherbutton`
        // are what `desktop/desktop.css` sizes and colours them through.
        UIElementRegistry.register(LAUNCHER_BUTTON, LauncherButton::new, NodeContract.INERT, KindInfo.hidden());
        UIElementRegistry.register(LAUNCHER, Launcher::new, NodeContract.INERT, KindInfo.hidden());
        // A frame takes a title, so it has no no-argument factory: a description that named `window`
        // would have to carry one, and nothing describes a window over a wire today. Registered with a
        // factory that opens an untitled frame rather than left out, so the TAG exists for the cascade.
        UIElementRegistry.register(WINDOW, () -> new WindowFrame(""), NodeContract.INERT, KindInfo.hidden());
        // No shipped rule names these three -- their sheets key on classes -- and they are registered
        // regardless, because a concrete node declaring no kind inherits `crystalgui:element` and would
        // match every bare `element` rule there is. The switcher is built by the compositor and takes
        // one, so a decoded one has no desktop: it is inert rather than useless, which is what a
        // description of a switcher would mean anyway.
        UIElementRegistry.register(WINDOW_SWITCHER, () -> new WindowSwitcher(null), NodeContract.INERT, KindInfo.hidden());
        UIElementRegistry.register(WINDOW_PREVIEW, WindowPreview::new, NodeContract.INERT, KindInfo.hidden());
        UIElementRegistry.register(WINDOW_THUMBNAIL, WindowThumbnail::new, NodeContract.INERT, KindInfo.hidden());
        UIElementRegistry.register(WINDOW_PREVIEW_ROW, WindowPreviewRow::new, NodeContract.INERT, KindInfo.hidden());
        UIElementRegistry.register(LOADING_MARK, () -> new LoadingMark(null, null), NodeContract.INERT, KindInfo.hidden());
        // An application's own document and the window's view of it: built by AppWindows, never decoded
        UIElementRegistry.register(CLIENT_ROOT, ClientRoot::new, NodeContract.INERT, KindInfo.hidden());
        UIElementRegistry.registerTag(CLIENT_PORTAL, NodeContract.INERT);
        // A RESIZE HANDLE IS NOT A KIND. It is built by `Resizer.install` for a resizable node and never
        // decoded from a description, and no shipped rule names the tag -- the sheet keys on
        // `.__resizer-*__` classes. Registering one with a factory that throws is a registration whose
        // only effect is to fail the coverage walk that builds every kind.
    }
}
