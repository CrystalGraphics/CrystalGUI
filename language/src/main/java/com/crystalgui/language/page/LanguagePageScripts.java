package com.crystalgui.language.page;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import com.crystalgui.application.page.script.PageScripts;
import com.crystalgui.application.page.script.api.Callback;
import com.crystalgui.application.page.script.api.Canvas;
import com.crystalgui.application.page.script.api.Page;
import com.crystalgui.application.page.script.api.PaintWorklet;
import com.crystalgui.application.page.script.api.Painter;
import com.crystalgui.language.engine.EngineHost;
import com.crystalgui.language.engine.bridge.PageScriptEngine;
import com.crystalgui.language.java.page.JavaPageScripts;
import com.crystalgui.language.js.JsLanguage;

/**
 * The language mod's page scripts: JavaScript through the band's Rhino, Java through the band's ECJ. What
 * {@code PageScripts.forExtension} finds on a client that has the language mod.
 *
 * <ul>
 *   <li>JavaScript sees the page as {@code page.*}: the same names as {@link Page}, arguments and answers as plain
 *       values, a script function wherever {@code Page} takes a {@link Callback} or a {@link Painter}.</li>
 *   <li>Java sees {@link Page} itself, as {@code JavaPageScripts} describes.</li>
 * </ul>
 */
public final class LanguagePageScripts implements PageScripts {

    private static final String RHINO = "com.crystalgui.language.js.rhino.page.RhinoPageScripts";

    @Nullable
    private PageScriptEngine js;

    /** Public no-argument: found by {@code ServiceLoader}. */
    public LanguagePageScripts() {
    }

    @Override
    public boolean runs(String extension) {
        return extension.equals("js") || extension.equals("java");
    }

    @Override
    public Loaded load(String asset, String extension, String source, Page page) {
        if (extension.equals("java")) return JavaPageScripts.load(asset, source, page);
        PageScriptEngine engine = engine();
        Js loaded = new Js();
        try {
            loaded.instance = engine.load(asset, source, Map.of("page", facade(page, loaded)), PageScriptEngine.Budget.DEFAULT);
        } catch (PageScriptEngine.Refused refused) {
            throw new Refused(refused.getMessage());
        } catch (PageScriptEngine.Stopped stopped) {
            throw new Stopped(stopped.getMessage());
        } catch (PageScriptEngine.Failed failed) {
            throw new Failed(failed.getMessage());
        }
        return loaded;
    }

    private synchronized PageScriptEngine engine() {
        if (js != null) return js;
        EngineHost host = EngineHost.shared(JsLanguage.defaultSource());
        if (host == null) throw new Refused("the JavaScript engine is not on this client");
        js = host.adapter(RHINO, PageScriptEngine.class);
        return js;
    }

    /** A started JavaScript page script. */
    private static final class Js implements Loaded {
        PageScriptEngine.Instance instance;

        @Override
        public void invoke(Callback handler, @Nullable Object value) {
            try {
                handler.run(value);
            } catch (PageScriptEngine.Stopped stopped) {
                throw new Stopped(stopped.getMessage());
            } catch (PageScriptEngine.Failed failed) {
                throw new Failed(failed.getMessage());
            }
        }

        @Override
        public boolean stopped() {
            return instance != null && instance.stopped();
        }

        /** A script function as a handler: called through its instance, under its budget. */
        Callback callback(Object handle) {
            return value -> instance.call(handle, new Object[] {value});
        }

        /** A script's {@code { inputProperties, inputArguments, paint }}, which the engine hands over as a map. */
        PaintWorklet worklet(Object spec) {
            Map<String, Object> fields = map(spec);
            if (fields == null || fields.get("paint") == null) throw new IllegalArgumentException("registerPaint needs { paint: function }");
            List<String> properties = names(fields.get("inputProperties"));
            List<String> arguments = names(fields.get("inputArguments"));
            Object paint = fields.get("paint");
            return new PaintWorklet() {
                @Override
                public List<String> inputProperties() {
                    return properties;
                }

                @Override
                public List<String> inputArguments() {
                    return arguments;
                }

                @Override
                public void paint(Canvas canvas, Map<String, String> read, List<String> args) {
                    instance.call(paint, new Object[] {canvasFacade(canvas), new HashMap<String, Object>(read), new ArrayList<Object>(args)});
                }
            };
        }

        Painter painter(Object handle) {
            return canvas -> instance.call(handle, new Object[] {canvasFacade(canvas)});
        }
    }

    // ── The facade, as plain functions ──────────────────────────────────────────────────────────

    private static Map<String, Object> facade(Page page, Js js) {
        Map<String, Object> f = new HashMap<>();
        f.put("slot", fn(a -> page.slot(str(a, 0), str(a, 1))));
        f.put("set", fn(a -> {
            page.set(str(a, 0), str(a, 1), at(a, 2));
            return null;
        }));
        f.put("state", fn(a -> page.state(str(a, 0))));
        f.put("number", fn(a -> page.number(str(a, 0))));
        f.put("local", fn(a -> {
            if (a.length < 2) return page.local(str(a, 0));
            page.local(str(a, 0), a[1]);
            return null;
        }));
        f.put("on", fn(a -> {
            page.on(str(a, 0), str(a, 1), js.callback(at(a, 2)));
            return null;
        }));
        f.put("watch", fn(a -> {
            page.watch(str(a, 0), js.callback(at(a, 1)));
            return null;
        }));
        f.put("send", fn(a -> {
            page.send(str(a, 0), at(a, 1));
            return null;
        }));
        f.put("call", fn(a -> {
            page.call(str(a, 0), at(a, 1), js.callback(at(a, 2)));
            return null;
        }));
        f.put("push", fn(a -> {
            page.push(str(a, 0), map(at(a, 1)));
            return null;
        }));
        f.put("back", fn(a -> {
            page.back();
            return null;
        }));
        f.put("forward", fn(a -> {
            page.forward();
            return null;
        }));
        f.put("after", fn(a -> {
            page.after(integer(a, 0), js.callback(at(a, 1)));
            return null;
        }));
        f.put("every", fn(a -> {
            page.every(integer(a, 0), js.callback(at(a, 1)));
            return null;
        }));
        f.put("draw", fn(a -> {
            page.draw(str(a, 0), js.painter(at(a, 1)));
            return null;
        }));
        f.put("registerPaint", fn(a -> {
            page.registerPaint(str(a, 0), js.worklet(at(a, 1)));
            return null;
        }));
        f.put("t", fn(a -> page.t(str(a, 0), new ArrayList<>(Arrays.asList(a).subList(Math.min(1, a.length), a.length)))));
        f.put("sound", fn(a -> {
            page.sound(str(a, 0));
            return null;
        }));
        f.put("log", fn(a -> {
            page.log(at(a, 0));
            return null;
        }));
        return f;
    }

    static Map<String, Object> canvasFacade(Canvas c) {
        Map<String, Object> f = new HashMap<>();
        f.put("width", fn(a -> c.width()));
        f.put("height", fn(a -> c.height()));
        f.put("rect", fn(a -> {
            c.rect(num(a, 0), num(a, 1), num(a, 2), num(a, 3), argb(a, 4));
            return null;
        }));
        f.put("roundRect", fn(a -> {
            c.roundRect(num(a, 0), num(a, 1), num(a, 2), num(a, 3), num(a, 4), argb(a, 5));
            return null;
        }));
        f.put("line", fn(a -> {
            c.line(num(a, 0), num(a, 1), num(a, 2), num(a, 3), num(a, 4), argb(a, 5));
            return null;
        }));
        f.put("circle", fn(a -> {
            c.circle(num(a, 0), num(a, 1), num(a, 2), argb(a, 3));
            return null;
        }));
        f.put("text", fn(a -> {
            c.text(num(a, 0), num(a, 1), str(a, 2), argb(a, 3));
            return null;
        }));
        return f;
    }

    private static PageScriptEngine.HostFunction fn(PageScriptEngine.HostFunction f) {
        return f;
    }

    @Nullable
    private static Object at(Object[] a, int i) {
        return i < a.length ? a[i] : null;
    }

    private static String str(Object[] a, int i) {
        Object v = at(a, i);
        if (v == null) throw new IllegalArgumentException("argument " + (i + 1) + " is missing");
        return String.valueOf(v);
    }

    private static double num(Object[] a, int i) {
        return at(a, i) instanceof Number n ? n.doubleValue() : 0;
    }

    private static int integer(Object[] a, int i) {
        return (int) num(a, i);
    }

    // 0xFFRRGGBB read as a double from JavaScript: its low 32 bits
    private static int argb(Object[] a, int i) {
        return (int) (long) num(a, i);
    }

    private static List<String> names(@Nullable Object v) {
        List<String> out = new ArrayList<>();
        if (v instanceof Iterable<?> each) for (Object one : each) out.add(String.valueOf(one));
        else if (v instanceof Object[] each) for (Object one : each) out.add(String.valueOf(one));
        return out;
    }

    @SuppressWarnings("unchecked")
    @Nullable
    private static Map<String, Object> map(@Nullable Object v) {
        return v instanceof Map<?, ?> m ? (Map<String, Object>) m : null;
    }

}
