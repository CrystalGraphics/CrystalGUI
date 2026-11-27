package com.crystalgui.application;

/**
 * An application's main window, as the runtime knows it: something its host shows, of the host's own type. The runtime
 * never looks inside one; a host does.
 *
 * <pre>{@code
 * public ApplicationWindow mainWindow() {
 *     return main;      // the AppWindow this application opened first
 * }
 * }</pre>
 */
public interface ApplicationWindow {
}
