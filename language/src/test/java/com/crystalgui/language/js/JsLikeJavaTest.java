package com.crystalgui.language.js;

import com.crystalgui.language.engine.EngineHost;
import com.crystalgui.language.engine.EngineSource;
import com.crystalgui.language.engine.bridge.Analysis;
import com.crystalgui.language.java.JavaLanguage;
import com.crystalgui.text.lang.SymbolInfo;
import com.crystalgui.text.syntax.SyntaxToken;

import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/** The same program in both languages is coloured and documented the same. */
public class JsLikeJavaTest {

    private static final String SOURCE = """
            import java.util.Optional;
            import java.util.StringJoiner;

            /** Says hello. @param {number} times how often */
            function hello(times, name) {
                const hello = new StringJoiner(name);
                hello.add(String(times));
                return hello;
            }

            const TOP = Optional.of("a");
            const words = () => hello(1, "b");
            java.lang.StackWalker.getInstance().forEach(frame => frame.getMethodName());
            java.lang.String.valueOf(true);
            "a"; new java.lang.StringBuilder().append("b").insert(0, "c");
            """;

    @BeforeClass
    public static void openBothEngines() {
        Assume.assumeTrue(EngineHost.defaultSource() != EngineSource.NONE);
        Assume.assumeTrue(JavaLanguage.register(null, EngineHost.defaultSource()));
        Assume.assumeTrue(JsLanguage.register(null, EngineHost.defaultSource()));
    }

    private static Analysis analysis() {
        return JsLanguage.analyzer().analyze("Hello.js", SOURCE, 1L);
    }

    private static int at(String around, String word) {
        return SOURCE.indexOf(around) + around.indexOf(word);
    }

    private static List<String> captures(String around, String word) {
        int at = at(around, word);
        List<String> found = new ArrayList<>();
        for (SyntaxToken token : analysis().semanticTokens()) {
            if (token.start() == at && token.end() == at + word.length()) found.add(token.name());
        }
        return found;
    }

    @Test
    public void aConstInAFunctionIsALocalEvenWhenItHasTheFunctionsName() {
        assertEquals(List.of("function.method"), captures("hello(times", "hello"));
        assertEquals(List.of("variable"), captures("hello = new", "hello"));
        assertEquals(List.of("variable"), captures("hello.add", "hello"));
        assertEquals(List.of("constant"), captures("TOP = ", "TOP"));
    }

    @Test
    public void callsAreColouredAsJavasAre() {
        assertEquals("a function of the file's", List.of("function.static"), captures("hello(1", "hello"));
        assertEquals("a static method", List.of("function.static"), captures("of(\"a\")", "of"));
        assertEquals("a constructor", List.of("function.call"), captures("StringJoiner(name)", "StringJoiner"));
    }

    @Test
    public void aLambdasParameterIsWhatJavaPassesIt() {
        assertEquals(List.of("function.call"), captures("getMethodName()", "getMethodName"));
        SymbolInfo method = analysis().resolveAt(at("getMethodName()", "getMethodName") + 1);
        assertEquals("java.lang.StackWalker.StackFrame", method.container());
        assertEquals("frame: StackFrame", analysis().resolveAt(at("frame =>", "frame") + 1).signature().text());
    }

    @Test
    public void aCallIsToTheMethodThatTakesItsArguments() {
        assertEquals("java.lang.String", parameterOf("append(\"b\")", "append", 0));
        assertEquals("java.lang.String", parameterOf("insert(0", "insert", 1));
        assertEquals("boolean", parameterOf("valueOf(true)", "valueOf", 0));
    }

    private static String parameterOf(String around, String word, int index) {
        return analysis().resolveAt(at(around, word) + 1).parameters().get(index).qualifiedName();
    }

    @Test
    public void aParameterIsDocumentedByItsOwnTagAlone() {
        SymbolInfo times = analysis().resolveAt(at("times));", "times") + 1), name = analysis().resolveAt(at("name);", "name") + 1);
        assertEquals("times: number", times.signature().text());
        assertEquals("<p>how often</p>", times.documentation().strip());
        assertEquals("name", name.signature().text());
        assertNull("not its function's", name.documentation());
        assertNull(name.container());
    }
}
