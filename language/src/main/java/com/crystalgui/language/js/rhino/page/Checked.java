package com.crystalgui.language.js.rhino.page;

import org.mozilla.javascript.BaseFunction;
import org.mozilla.javascript.Callable;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.Function;
import org.mozilla.javascript.Scriptable;
import org.mozilla.javascript.ScriptableObject;
import org.mozilla.javascript.Symbol;
import org.mozilla.javascript.SymbolKey;

/**
 * The built-ins that make a large string or walk a long array in one native step, replaced by checked ones: a
 * native loop runs no instruction, so the budget never sees it, and a single call can fill the heap or hold the
 * thread for minutes. Each check refuses before the native work starts, with an error the script can catch.
 *
 * <ul>
 *   <li>Every {@code Array.prototype} method, by name and by {@code Symbol.iterator}: its {@code this} at most
 *       {@link RhinoPageScripts#MAX_ITEMS} long, and {@code join}'s answer at most {@link RhinoPageScripts#MAX_STRING}.
 *       Implicit conversion ({@code arr + ""}) reaches {@code toString} through the property, so it is checked too.</li>
 *   <li>{@code String.prototype}'s growing methods ({@code repeat}, {@code padStart}, {@code padEnd},
 *       {@code concat}, {@code replace}, {@code replaceAll}), and every method on a string already over the cap.</li>
 *   <li>{@code Function.prototype.apply}, {@code Reflect.apply} and {@code Reflect.construct}: their argument list;
 *       {@code Array.from}; {@code JSON.stringify}: the value's size before it is written.</li>
 * </ul>
 */
final class Checked {

    private Checked() {
    }

    static void install(Context cx, ScriptableObject scope) {
        Scriptable array = prototypeOf(scope, "Array");
        if (array != null) {
            for (Object id : ((ScriptableObject) array).getAllIds()) {
                if (!(id instanceof String name) || name.equals("constructor")) continue;
                wrap(scope, array, name, (self, args) -> {
                    long length = lengthOf(self);
                    if (length > RhinoPageScripts.MAX_ITEMS) refuse("an array of " + length + " items is over the cap");
                    if (name.equals("join") || name.equals("toString") || name.equals("toLocaleString")) {
                        String separator = name.equals("join") && args.length > 0 && !(args[0] instanceof org.mozilla.javascript.Undefined)
                                ? Context.toString(args[0]) : ",";
                        long size = (long) separator.length() * Math.max(0, length - 1);
                        for (long i = 0; i < length && size <= RhinoPageScripts.MAX_STRING; i++) {
                            Object item = ScriptableObject.getProperty(self, (int) i);
                            if (item instanceof CharSequence s) size += s.length();
                        }
                        if (size > RhinoPageScripts.MAX_STRING) refuse("joining it makes a string over the cap");
                    }
                });
            }
            wrapSymbol(scope, array, SymbolKey.ITERATOR, (self, args) -> {
                if (lengthOf(self) > RhinoPageScripts.MAX_ITEMS) refuse("an array over the cap");
            });
            Scriptable ctor = constructor(scope, "Array");
            if (ctor != null) wrap(scope, ctor, "from", (self, args) -> {
                if (args.length > 0 && args[0] instanceof Scriptable like && lengthOf(like) > RhinoPageScripts.MAX_ITEMS) {
                    refuse("Array.from over the cap");
                }
            });
        }
        Scriptable string = prototypeOf(scope, "String");
        if (string != null) {
            for (Object id : ((ScriptableObject) string).getAllIds()) {
                if (!(id instanceof String name) || name.equals("constructor")) continue;
                wrap(scope, string, name, (self, args) -> {
                    long length = stringLength(self);
                    if (length > RhinoPageScripts.MAX_STRING) refuse("a string over the cap");
                    long made = switch (name) {
                        case "repeat" -> length * (args.length > 0 ? (long) Math.max(0, Context.toNumber(args[0])) : 0);
                        case "padStart", "padEnd" -> args.length > 0 ? (long) Context.toNumber(args[0]) : 0;
                        case "concat" -> {
                            long sum = length;
                            for (Object a : args) sum += a instanceof CharSequence s ? s.length() : 16;
                            yield sum;
                        }
                        case "replace", "replaceAll" -> args.length > 1 && args[1] instanceof CharSequence with
                                ? length + (length + 1) * with.length() : length;
                        default -> 0;
                    };
                    if (made > RhinoPageScripts.MAX_STRING) refuse(name + " makes a string over the cap");
                });
            }
        }
        Scriptable function = prototypeOf(scope, "Function");
        if (function != null) wrap(scope, function, "apply", (self, args) -> {
            if (args.length > 1 && args[1] instanceof Scriptable list && lengthOf(list) > RhinoPageScripts.MAX_ITEMS) {
                refuse("apply with over the cap of arguments");
            }
        });
        Object reflect = ScriptableObject.getProperty(scope, "Reflect");
        if (reflect instanceof Scriptable r) {
            for (String name : new String[] {"apply", "construct"}) {
                int at = name.equals("apply") ? 2 : 1;
                wrap(scope, r, name, (self, args) -> {
                    if (args.length > at && args[at] instanceof Scriptable list && lengthOf(list) > RhinoPageScripts.MAX_ITEMS) {
                        refuse("Reflect." + name + " with over the cap of arguments");
                    }
                });
            }
        }
        Object json = ScriptableObject.getProperty(scope, "JSON");
        if (json instanceof Scriptable j) wrap(scope, j, "stringify", (self, args) -> {
            if (args.length > 0) size(args[0], 0, new long[1]);
        });
    }

    /** What a check does before the original runs. */
    private interface Check {
        void before(Scriptable self, Object[] args);
    }

    private static void wrap(ScriptableObject scope, Scriptable owner, String name, Check check) {
        Object original = ScriptableObject.getProperty(owner, name);
        if (!(original instanceof Callable callable)) return;
        ScriptableObject.defineProperty((ScriptableObject) owner, name, guarded(scope, name, callable, check), ScriptableObject.DONTENUM);
    }

    private static void wrapSymbol(ScriptableObject scope, Scriptable owner, Symbol key, Check check) {
        Object original = ((ScriptableObject) owner).get(key, owner);
        if (!(original instanceof Callable callable)) return;
        ((ScriptableObject) owner).defineProperty(key, guarded(scope, "[Symbol.iterator]", callable, check), ScriptableObject.DONTENUM);
    }

    private static BaseFunction guarded(ScriptableObject scope, String name, Callable original, Check check) {
        int arity = original instanceof Function f && f instanceof BaseFunction b ? b.getArity() : 0;
        return new BaseFunction(scope, ScriptableObject.getFunctionPrototype(scope)) {
            @Override
            public Object call(Context cx, Scriptable callScope, Scriptable thisObj, Object[] args) {
                check.before(thisObj, args);
                return original.call(cx, callScope, thisObj, args);
            }

            @Override
            public String getFunctionName() {
                return name;
            }

            @Override
            public int getArity() {
                return arity;
            }

            @Override
            public int getLength() {
                return arity;
            }
        };
    }

    private static Scriptable prototypeOf(ScriptableObject scope, String name) {
        Scriptable ctor = constructor(scope, name);
        if (ctor == null) return null;
        Object proto = ScriptableObject.getProperty(ctor, "prototype");
        return proto instanceof Scriptable s ? s : null;
    }

    private static Scriptable constructor(ScriptableObject scope, String name) {
        Object ctor = ScriptableObject.getProperty(scope, name);
        return ctor instanceof Scriptable s ? s : null;
    }

    private static long lengthOf(Scriptable self) {
        if (self == null) return 0;
        Object length = ScriptableObject.getProperty(self, "length");
        if (length instanceof Number n) return (long) Math.min(Long.MAX_VALUE, Math.max(0, n.doubleValue()));
        return 0;
    }

    private static long stringLength(Object self) {
        if (self instanceof CharSequence s) return s.length();
        if (self instanceof Scriptable o && "String".equals(o.getClassName())) {
            Object length = ScriptableObject.getProperty(o, "length");
            return length instanceof Number n ? (long) n.doubleValue() : 0;
        }
        return 0;
    }

    // a value's size as JSON would write it, refused over the caps before a char is written
    private static void size(Object value, int depth, long[] items) {
        if (depth > 64) refuse("JSON.stringify of a value nested over 64 deep");
        if (++items[0] > RhinoPageScripts.MAX_ITEMS) refuse("JSON.stringify of a value of over the cap of items");
        if (value instanceof CharSequence s) {
            items[0] += s.length() / 16;
            if (s.length() > RhinoPageScripts.MAX_STRING) refuse("JSON.stringify of a string over the cap");
            return;
        }
        if (!(value instanceof Scriptable o) || o instanceof Callable) return;
        long length = lengthOf(o);
        if (length > RhinoPageScripts.MAX_ITEMS) refuse("JSON.stringify of an array over the cap");
        for (Object id : o.getIds()) {
            Object v = id instanceof Integer i ? o.get(i, o) : o.get(String.valueOf(id), o);
            size(v, depth + 1, items);
        }
    }

    private static void refuse(String why) {
        throw Context.reportRuntimeError(why);
    }
}
