package com.crystalgui.language.page;

import static org.junit.Assert.assertEquals;
import static org.junit.Assume.assumeNotNull;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.Test;

import com.crystalgui.application.page.script.PageScripts;
import com.crystalgui.application.page.script.api.Canvas;
import com.crystalgui.application.page.script.api.PaintWorklet;
import com.crystalgui.application.page.script.api.Page;

/** {@code page.registerPaint} from JavaScript: what a script's painter asks for and draws. */
public class ScriptPaintJsTest {

    @Test
    public void aScriptsPainterNamesItsInputsAndDrawsOnTheCanvas() {
        String[] name = new String[1];
        PaintWorklet[] registered = new PaintWorklet[1];
        Page page = (Page) Proxy.newProxyInstance(Page.class.getClassLoader(), new Class<?>[] {Page.class}, (proxy, method, a) -> {
            if (method.getName().equals("registerPaint")) {
                name[0] = (String) a[0];
                registered[0] = (PaintWorklet) a[1];
            }
            return null;
        });
        PageScripts scripts = new LanguagePageScripts();
        try {
            scripts.load("test:stripes.js", "js", "page.registerPaint('stripes', {"
                    + " inputProperties: ['--stripe'], inputArguments: ['<length>'],"
                    + " paint: function (c, properties, args) {"
                    + "   c.rect(0, 0, parseFloat(args[0]), c.height(), 0xFFFFD45A);"
                    + "   c.rect(1, 1, 1, 1, properties['--stripe'] == 'wide' ? 0xFF00FF00 : 0xFFFF0000);"
                    + " } });", page);
        } catch (PageScripts.Refused engineMissing) {
            assumeNotNull((Object) null);
        }
        assertEquals("stripes", name[0]);
        assertEquals(List.of("--stripe"), registered[0].inputProperties());
        assertEquals(List.of("<length>"), registered[0].inputArguments());

        List<String> drawn = new ArrayList<>();
        Canvas canvas = (Canvas) Proxy.newProxyInstance(Canvas.class.getClassLoader(), new Class<?>[] {Canvas.class}, (proxy, method, a) -> {
            if (method.getName().equals("height")) return 30.0;
            if (method.getName().equals("rect")) drawn.add(a[2] + "x" + a[3] + ":" + Integer.toHexString((Integer) a[4]));
            return null;
        });
        registered[0].paint(canvas, Map.of("--stripe", "wide"), List.of("8px"));
        assertEquals(List.of("8.0x30.0:ffffd45a", "1.0x1.0:ff00ff00"), drawn);
    }
}
