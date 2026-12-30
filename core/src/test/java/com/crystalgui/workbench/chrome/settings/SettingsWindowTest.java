package com.crystalgui.workbench.chrome.settings;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import org.junit.Test;

import com.crystalgraphics.platform.input.CgKeyCodes;
import com.crystalgraphics.platform.input.CgSystemInput;
import com.crystalgui.core.settings.Settings;
import com.crystalgui.desktop.Desktop;
import com.crystalgui.desktop.app.AppWindow;
import com.crystalgui.desktop.app.AppWindows;
import com.crystalgui.desktop.app.FloatSpace;
import com.crystalgui.desktop.app.WindowSpec;
import com.crystalgui.desktop.window.WindowBounds;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.workbench.WorkbenchSettings;

/** Settings is a window of its own over the editor's, with its pages in it. */
public class SettingsWindowTest extends UiDocumentTestBase {

    @Override
    protected boolean fixtureBoxes() {
        return false;
    }

    @Test
    public void itIsAWindowTheEditorOwns() {
        WorkbenchSettings.declare();
        withDefaultStyles();
        viewport(1920, 1080);
        frame();
        Desktop desktop = Desktop.of(document);
        AppWindow editor = AppWindows.openOnDesktop(desktop, null,
                WindowSpec.titled("Editor").size(1400, 800).at(200, 100).content(new UIElement()));
        settle();
        FloatSpace floats = FloatSpace.onDesktop(desktop, null, editor);

        SettingsWindow settings = new SettingsWindow(new Settings());
        settings.show(floats, null);
        settle();
        AppWindow window = settings.window();
        WindowBounds bounds = window.bounds(0, 0);
        assertSame(editor.frame(), window.frame().ownerWindow());
        assertEquals(SettingsWindow.WIDTH, bounds.width(), 0.5f);
        assertEquals(SettingsWindow.HEIGHT, bounds.height(), 0.5f);
        assertEquals("in the middle of the editor", 900f, bounds.left() + bounds.width() / 2f, 1f);
        assertEquals("filled by its pages", bounds.width(), settings.navigator().box().width(), 4f);
        assertFalse("its first page has settings", settings.shownSettings().isEmpty());

        settings.show(floats, WorkbenchSettings.EDITOR_TABS_PAGE);
        settle();
        assertEquals("shown again, the same window comes forward", window, settings.window());

        document.input().consumeKeyboardEvent(new CgSystemInput.Keyboard.Event('\0', CgKeyCodes.KEY_ESCAPE, true, false, 1L));
        settle();
        assertNull("Escape closes it", settings.window());
    }

    private void settle() {
        for (int i = 0; i < 40; i++) frame();
    }
}
