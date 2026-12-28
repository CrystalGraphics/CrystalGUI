package com.crystalgui.language.js.rhino.resolve;

import com.crystalgui.text.lang.TypeRef;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Set;

/** How well a Java method takes the arguments a script calls it with, for choosing one of several of the same name. */
final class JsOverloads {

    private static final Set<String> NUMBERS = Set.of("byte", "short", "int", "long", "float", "double", "java.lang.Byte",
            "java.lang.Short", "java.lang.Integer", "java.lang.Long", "java.lang.Float", "java.lang.Double", "java.lang.Number");
    private static final Set<String> STRINGS = Set.of("java.lang.String", "java.lang.CharSequence", "char", "java.lang.Character");
    private static final Set<String> BOOLEANS = Set.of("boolean", "java.lang.Boolean");

    private JsOverloads() {
    }

    /** Higher is better. An argument of unknown type, null, suits anything. */
    static int fit(List<TypeRef> parameters, List<TypeRef> arguments) {
        int fit = parameters.size() == arguments.size() ? 0 : -100 * Math.abs(parameters.size() - arguments.size());
        for (int i = 0; i < Math.min(parameters.size(), arguments.size()); i++) {
            fit += fit(parameters.get(i).qualifiedName(), arguments.get(i));
        }
        return fit;
    }

    private static int fit(@Nullable String parameter, @Nullable TypeRef argument) {
        if (parameter == null || argument == null) return 0;
        String java = JsTypeRef.javaNameOf(argument);
        if (java != null) {
            boolean type = argument instanceof JsTypeRef && ((JsTypeRef) argument).isStaticSide();
            String given = type ? "java.lang.Class" : java;
            if (given.equals(erased(parameter))) return 3;
            return isValue(parameter) || type ? -10 : 0;
        }
        String is = argument.qualifiedName();
        if (JsTypeRef.STRING.equals(is)) return of(STRINGS, parameter);
        if (JsTypeRef.NUMBER.equals(is)) return of(NUMBERS, parameter);
        if (JsTypeRef.BOOLEAN.equals(is)) return of(BOOLEANS, parameter);
        if (JsTypeRef.FUNCTION.equals(is)) return isValue(parameter) || "java.lang.Class".equals(erased(parameter)) ? -10 : 1;
        return 0;
    }

    private static int of(Set<String> wanted, String parameter) {
        if (wanted.contains(parameter)) return 3;
        return "java.lang.Object".equals(parameter) ? 1 : -10;
    }

    /** A number, a string or a boolean, which nothing else becomes. */
    private static boolean isValue(String parameter) {
        return NUMBERS.contains(parameter) || STRINGS.contains(parameter) || BOOLEANS.contains(parameter);
    }

    private static String erased(String name) {
        int generic = name.indexOf('<');
        return generic < 0 ? name : name.substring(0, generic);
    }
}
