package com.crystalgui.language.grammar;

import com.crystalgui.text.Rope;
import com.crystalgui.text.syntax.LanguageRegistry;
import com.crystalgui.text.syntax.SyntaxToken;
import com.crystalgui.text.syntax.SyntaxTokenizer;
import org.junit.Assume;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Every grammar this module ships parses its language and produces the captures a scheme styles.
 *
 * <p>Deliberately shallow per language and broad across them: the deep assertions live beside the
 * feature they pin (predicates, precedence, numeric forms), while this is the one that fails when a jar
 * is vendored without its query, a query without its jar, or a registration without either.</p>
 */
public class EveryShippedGrammarTest {

    private void assumeNativeAvailable() {
        try {
            TreeSitterTokenizer.java().close();
        } catch (Throwable nativeUnavailable) {
            Assume.assumeNoException(nativeUnavailable);
        }
    }

    private Set<String> captures(SyntaxTokenizer tokenizer, String source) {
        Set<String> names = new HashSet<>();
        List<SyntaxToken> tokens = tokenizer.tokenize(Rope.of(source), 0, source.length());
        for (SyntaxToken token : tokens) names.add(token.name());
        return names;
    }

    @Test
    public void cssParsesAndCaptures() {
        assumeNativeAvailable();
        TreeSitterTokenizer tokenizer = Grammar.CSS.newTokenizer(null);
        Set<String> names = captures(tokenizer, ".panel > a:hover { color: #FF0000; margin: 4px; }\n");
        assertFalse("the CSS grammar produced nothing", names.isEmpty());
        assertTrue("expected a property capture, got " + names,
                names.contains("property.name") || names.contains("attribute"));
        tokenizer.close();
    }

    /** A selector, a property and a value each have a capture of their own, and an element keeps its own beside a part. */
    @Test
    public void cssTellsItsSelectorsPropertiesAndValuesApart() {
        assumeNativeAvailable();
        String source = "#card .label, slider::part(thumb), switch:checked { position: absolute; margin: -3.5px var(--gap);\n"
                + "  --size: 74%; background: radial-gradient(circle, #1d6076, red) !important; content: \"hi\" \"\\2022\"; }\n"
                + "@media screen and (min-width: 40em) { a[href=x] { top: 0; } }\n"
                + "@keyframes year { from { left: 0; } }\n";
        TreeSitterTokenizer tokenizer = Grammar.CSS.newTokenizer(null);
        try {
            List<SyntaxToken> tokens = tokenizer.tokenize(Rope.of(source), 0, source.length());
            String[][] wanted = {
                    {"#", "selector.mark"}, {"card", "selector"}, {"label", "selector"}, {"slider", "selector.tag"}, {"::", "selector.mark"}, {"part", "selector.pseudo"},
                    {"thumb", "selector.part"}, {"switch", "selector.tag"}, {"checked", "selector.pseudo"},
                    {"position", "property.name"}, {"absolute", "value"}, {"3.5", "value.number"}, {"px", "value.unit"}, {"--gap", "value.variable"},
                    {"--size", "property.name"}, {"74", "value.number"}, {"%", "value.unit"}, {"radial-gradient", "value.function"}, {"circle", "value"},
                    {"#1d6076", "value.color"}, {"red", "value"}, {"!important", "value.important"}, {"\"hi\"", "string.value"}, {"\\2022", "string.escape.value"},
                    {"@media", "atrule"}, {"screen", "value"}, {"and", "atrule.operator"},
                    {"@keyframes", "atrule"}, {"year", "value.variable"}, {"from", "atrule"}, {"min-width", "property.name"}, {"40", "value.number"}, {"em", "value.unit"},
                    {"href", "tag.attribute"}, {"[", "punctuation.bracket"}, {"{", "punctuation.bracket"}, {";", "punctuation.delimiter"}};
            Set<String> ranges = new HashSet<>();
            for (SyntaxToken token : tokens) {
                assertTrue("one answer for " + token, ranges.add(token.start() + ".." + token.end()));
            }
            for (String[] each : wanted) {
                int from = source.indexOf(each[0]);
                for (int at = from; at < from + each[0].length(); at++) {
                    String last = null;
                    for (SyntaxToken token : tokens) if (token.start() <= at && at < token.end()) last = token.name();
                    assertEquals(each[0] + " at its character " + (at - from), each[1], last);
                }
            }
        } finally {
            tokenizer.close();
        }
    }

    /** A tag, an attribute and its value have the same captures in XML, SVG and HTML, quotes and entities included. */
    @Test
    public void markupTellsItsTagsAttributesAndValuesApart() {
        assumeNativeAvailable();
        String body = "<card id=\"one\" data-x='a &amp; b'>Text &lt; more<br/></card>\n";
        String[][] shared = {
                {"<card", "tag.mark"}, {"card", "tag"}, {"id", "tag.attribute"}, {"=", "tag.mark"}, {"\"one\"", "string.attribute"},
                {"data-x", "tag.attribute"}, {"&lt;", "tag.entity"}, {"/>", "tag.mark"}, {"</", "tag.mark"}};
        assertCaptures(Grammar.HTML, body, shared);
        assertCaptures(Grammar.XML, body, shared);
        assertCaptures(Grammar.XML, "<?xml version=\"1.0\"?>\n<!DOCTYPE note SYSTEM \"a.dtd\">\n<note/>\n", new String[][] {
                {"xml", "tag"}, {"version", "tag.attribute"}, {"\"1.0\"", "string.attribute"}, {"DOCTYPE", "tag.declaration"},
                {"note", "tag.entity"}, {"\"a.dtd\"", "string.attribute"}});
    }

    /** An SVG's styles and scripts are coloured as their own files are, bare or in a CDATA section, and no other text is. */
    @Test
    public void anSvgsStyleAndScriptAreCssAndJavaScript() {
        assumeNativeAvailable();
        assertCaptures(Grammar.XML, "<svg><title>top: 1</title>\n<style>\n  @media print { .sky > a[href] { left: 0 } }\n  #sun { fill: #f80; }\n</style>\n"
                + "<style><![CDATA[ .moon { right: 0; } ]]></style>\n<script>const a = 1;</script></svg>\n", new String[][] {
                {"top", "markup"}, {"@media", "atrule"}, {"sky", "selector"}, {"href", "tag.attribute"}, {"left", "property.name"},
                {"sun", "selector"}, {"#f80", "value.color"}, {"moon", "selector"}, {"right", "property.name"}, {"const", "keyword"}});
    }

    /** Each text's first appearance is drawn as its capture; for {@code <card}, only the bracket. */
    private static void assertCaptures(Grammar grammar, String source, String[][] wanted) {
        TreeSitterTokenizer tokenizer = grammar.newTokenizer(null);
        try {
            List<SyntaxToken> tokens = tokenizer.tokenize(Rope.of(source), 0, source.length());
            for (String[] each : wanted) {
                int from = source.indexOf(each[0]);
                int to = from + (each[0].equals("<card") ? 1 : each[0].length());
                for (int at = from; at < to; at++) {
                    String last = null;
                    for (SyntaxToken token : tokens) if (token.start() <= at && at < token.end()) last = token.name();
                    assertEquals(grammar + ": " + each[0] + " at its character " + (at - from), each[1], last);
                }
            }
        } finally {
            tokenizer.close();
        }
    }

    /** Reading its query again leaves a file coloured as it was, and has its editor ask for every token. */
    @Test
    public void aSavedQueryHasItsOpenFilesAskAgain() {
        assumeNativeAvailable();
        String source = "a { top: 0; }\n";
        for (Grammar grammar : new Grammar[] {Grammar.CSS, Grammar.HTML, Grammar.JAVA}) {
            TreeSitterTokenizer tokenizer = grammar.newTokenizer(null);
            int[] asked = {0};
            tokenizer.setInvalidationListener((from, to) -> asked[0]++);
            List<SyntaxToken> before = tokenizer.tokenize(Rope.of(source), 0, source.length());
            tokenizer.reloadHighlights("css");
            assertEquals(grammar + " is or embeds CSS", grammar == Grammar.JAVA ? 0 : 1, asked[0]);
            assertEquals(before, tokenizer.tokenize(Rope.of(source), 0, source.length()));
            tokenizer.close();
        }
    }

    @Test
    public void javascriptParsesAndCaptures() {
        assumeNativeAvailable();
        TreeSitterTokenizer tokenizer = Grammar.JAVASCRIPT.newTokenizer(null);
        Set<String> names = captures(tokenizer,
                "const x = 1;\nfunction go(a) { return `hi ${a}`; }\nclass K {}\n");
        assertFalse("the JavaScript grammar produced nothing", names.isEmpty());
        assertTrue("expected a keyword capture, got " + names,
                names.stream().anyMatch(n -> n.startsWith("keyword")));
        assertTrue("expected a string capture, got " + names,
                names.stream().anyMatch(n -> n.startsWith("string")));
        tokenizer.close();
    }

    @Test
    public void htmlParsesAndCaptures() {
        assumeNativeAvailable();
        TreeSitterTokenizer tokenizer = Grammar.HTML.newTokenizer(null);
        Set<String> names = captures(tokenizer,
                "<div class=\"a\"><p>text</p><!-- note --></div>\n");
        assertFalse("the HTML grammar produced nothing", names.isEmpty());
        assertTrue("expected a tag capture, got " + names,
                names.stream().anyMatch(n -> n.startsWith("tag")));
        tokenizer.close();
    }

    @Test
    public void glslParsesAndCaptures() {
        assumeNativeAvailable();
        TreeSitterTokenizer tokenizer = Grammar.GLSL.newTokenizer(null);
        Set<String> names = captures(tokenizer,
                "#version 330 core\n"
                        + "uniform mat4 u_mvp;\n"
                        + "in vec3 a_pos;\n"
                        + "out vec2 v_uv;\n"
                        + "void main() {\n"
                        + "    v_uv = a_pos.xy * 0.5 + 0.5;\n"
                        + "    gl_Position = u_mvp * vec4(a_pos, 1.0);\n"
                        + "}\n");
        assertFalse("the GLSL grammar produced nothing", names.isEmpty());
        assertTrue("expected a type capture, got " + names,
                names.stream().anyMatch(n -> n.startsWith("type")));
        // The dialect fold: this grammar says @delimiter where every other one says
        // @punctuation.delimiter, and a scheme must not have to know that.
        assertFalse("@delimiter should have been normalized away, got " + names,
                names.contains("delimiter"));
        tokenizer.close();
    }

    /**
     * <b>GLSL separates a declaration from a call, and names its {@code gl_} builtins.</b>
     *
     * <p>Two defects with one shape: the grammar captures both halves of each pair under a single name,
     * and the scheme then has to pick a side. Its query says {@code @function} for both
     * {@code (function_declarator declarator:)} and {@code (call_expression function:)}, and it guards
     * the {@code gl_} builtins with {@code #lua-match?} — a predicate form the lift did not handle, so
     * that pattern stayed inert and every builtin rendered as an ordinary variable.</p>
     *
     * <p>The Lua half is the one worth a test rather than a glance: {@code ^gl_} happens to mean the same
     * thing in Lua and in Java regex, which is exactly why translating it blind is dangerous — {@code %d}
     * would not have been.</p>
     */
    @Test
    public void glslSeparatesDeclarationsFromCallsAndNamesItsBuiltins() {
        assumeNativeAvailable();
        TreeSitterTokenizer tokenizer = Grammar.GLSL.newTokenizer(null);
        String source = "float saturate(float x) { return clamp(x, 0.0, 1.0); }\n"
                + "void main() { gl_FragDepth = gl_FragCoord.z; }\n";

        List<SyntaxToken> tokens = tokenizer.tokenize(Rope.of(source), 0, source.length());
        String saturate = lastNameOf(source, tokens, "saturate");
        String clamp = lastNameOf(source, tokens, "clamp");
        String builtin = lastNameOf(source, tokens, "gl_FragDepth");

        assertTrue("a declaration should be function.method, was " + saturate,
                saturate.equals("function.method"));
        assertTrue("a call should be function.call, was " + clamp, clamp.equals("function.call"));
        assertTrue("gl_ builtins need the #lua-match? predicate lifted, was " + builtin,
                builtin.equals("variable.builtin"));
        tokenizer.close();
    }

    /**
     * <b>A builtin type is a reserved word; a declared one is a name.</b>
     *
     * <p>The C-family query captures {@code (primitive_type)} and {@code (type_identifier)} under one
     * name, where Java's distinguishes them — so a scheme that colours {@code int} as a keyword left
     * {@code void} and {@code float} at the default foreground, and the two languages disagreed about a
     * decision the scheme is supposed to own.</p>
     *
     * <p>Also pinned here: {@code layout} and {@code uniform} are keywords, not types. They arrive as
     * {@code @type.qualifier}, whose dotted fallback is {@code type} — and with types at the default
     * foreground that fallback silently erased every storage qualifier in a shader. A reminder that the
     * fallback is a guess, and worth a test wherever it guesses wrong.</p>
     */
    @Test
    public void glslBuiltinTypesAndQualifiersAreNotPlainTypes() {
        assumeNativeAvailable();
        TreeSitterTokenizer tokenizer = Grammar.GLSL.newTokenizer(null);
        String source = "struct Surface { float roughness; };\n"
                + "layout(location = 0) uniform sampler2D u_albedo;\n"
                + "void main() { Surface s; }\n";

        List<SyntaxToken> tokens = tokenizer.tokenize(Rope.of(source), 0, source.length());
        assertTrue("void is a builtin type, was " + lastNameOf(source, tokens, "void"),
                lastNameOf(source, tokens, "void").equals("type.builtin"));
        assertTrue("float too, was " + lastNameOf(source, tokens, "float"),
                lastNameOf(source, tokens, "float").equals("type.builtin"));
        assertTrue("a declared type stays a plain type, was " + lastNameOf(source, tokens, "Surface"),
                lastNameOf(source, tokens, "Surface").equals("type"));
        assertTrue("layout is a qualifier, was " + lastNameOf(source, tokens, "layout"),
                lastNameOf(source, tokens, "layout").equals("type.qualifier"));
        assertTrue("and so is uniform, was " + lastNameOf(source, tokens, "uniform"),
                lastNameOf(source, tokens, "uniform").equals("type.qualifier"));
        tokenizer.close();
    }

    /**
     * <b>SCREAMING_CASE means a constant in GLSL too.</b>
     *
     * <p>Java's query tests for it and the C-family's does not, so the identical naming convention got two
     * answers depending on which grammar author happened to write the rule — {@code MAX_RETRIES} purple in
     * one file and {@code MAX_LIGHTS} plain in the next. Which of the two is right is a decision the scheme
     * owns, so the rule is added rather than left to the grammar.</p>
     */
    @Test
    public void glslScreamingCaseIsAConstant() {
        assumeNativeAvailable();
        TreeSitterTokenizer tokenizer = Grammar.GLSL.newTokenizer(null);
        String source = "#define MAX_STEPS 64\n"
                + "const float PI = 3.14159;\n"
                + "const int MAX_LIGHTS = 8;\n"
                + "void go() { float radiance = PI; }\n";

        List<SyntaxToken> tokens = tokenizer.tokenize(Rope.of(source), 0, source.length());
        assertTrue("PI, was " + lastNameOf(source, tokens, "PI"),
                lastNameOf(source, tokens, "PI").equals("constant"));
        assertTrue("MAX_LIGHTS, was " + lastNameOf(source, tokens, "MAX_LIGHTS"),
                lastNameOf(source, tokens, "MAX_LIGHTS").equals("constant"));
        assertTrue("an object-like #define is covered by the same rule, was "
                        + lastNameOf(source, tokens, "MAX_STEPS"),
                lastNameOf(source, tokens, "MAX_STEPS").equals("constant"));
        // The predicate is the only thing separating these; without it every identifier is a constant.
        assertTrue("an ordinary local must not be, was " + lastNameOf(source, tokens, "radiance"),
                lastNameOf(source, tokens, "radiance").equals("variable"));
        tokenizer.close();
    }

    /**
     * <b>The parts of a preprocessor line that the grammar actually parses.</b>
     *
     * <p>A directive's shape is a tree and its payload is one opaque token, so this is a boundary rather
     * than a gap: the macro's parameters, the extension's name and its behaviour are real nodes and are
     * captured, while anything inside a {@code preproc_arg} — {@code 330 core}, {@code 64},
     * {@code clamp(x, 0.0, 1.0)} — is a single undifferentiated token with no number node to colour.</p>
     *
     * <p>Asserted so the boundary is visible in a test rather than rediscovered from a screenshot. Also
     * guards the {@code @constant} lift: these additions had to avoid naming {@code @constant} a second
     * time, because the predicate is only lifted when every use of a name is guarded, and a stray use
     * would silently switch SCREAMING_CASE colouring back off.</p>
     */
    @Test
    public void glslColoursThePartsOfADirectiveThatAreParsed() {
        assumeNativeAvailable();
        TreeSitterTokenizer tokenizer = Grammar.GLSL.newTokenizer(null);
        String source = "#version 330 core\n"
                + "#define SATURATE(x) clamp(x, 0.0, 1.0)\n"
                + "#extension GL_ARB_gpu_shader5 : enable\n"
                + "const int MAX_LIGHTS = 8;\n";

        List<SyntaxToken> tokens = tokenizer.tokenize(Rope.of(source), 0, source.length());
        assertTrue("a macro parameter is a real node, was " + lastNameOf(source, tokens, "x"),
                lastNameOf(source, tokens, "x").equals("variable.parameter"));
        assertTrue("so is the extension name, was "
                        + lastNameOf(source, tokens, "GL_ARB_gpu_shader5"),
                lastNameOf(source, tokens, "GL_ARB_gpu_shader5").equals("attribute"));
        assertTrue("and its behaviour, was " + lastNameOf(source, tokens, "enable"),
                lastNameOf(source, tokens, "enable").equals("keyword"));

        // The additions must not have disturbed the lift they sit beside.
        assertTrue("SCREAMING_CASE must still be a constant, was "
                        + lastNameOf(source, tokens, "MAX_LIGHTS"),
                lastNameOf(source, tokens, "MAX_LIGHTS").equals("constant"));

        // The boundary itself: a preproc_arg has no interior to colour.
        assertTrue("330 is inside an opaque preproc_arg and stays uncaptured",
                lastNameOf(source, tokens, "330").isEmpty());
        tokenizer.close();
    }

    /** The last capture emitted for a piece of text — the one that wins under last-write-wins. */
    private String lastNameOf(String source, List<SyntaxToken> tokens, String text) {
        String last = "";
        for (SyntaxToken token : tokens) {
            if (source.substring(token.start(), token.end()).equals(text)) last = token.name();
        }
        return last;
    }

    /**
     * <b>{@code <style>} is CSS and {@code <script>} is JavaScript.</b>
     *
     * <p>An HTML file is mostly not markup, so colouring those bodies as markup text is not "incomplete",
     * it asserts something false about them. The injected tokens are added after the host's, so they win
     * on the shared last-write-wins rule — the host captures the body as raw text and the injected grammar
     * gives the more specific answer.</p>
     *
     * <p>The offsets are the part that fails invisibly: the fragment is tokenized standalone, so every
     * token has to be rebased onto the host document. Without the shift the colours land at the top of the
     * file, which looks like injection working and offsets being random. Asserted by checking the captured
     * TEXT rather than that some token exists.</p>
     */
    @Test
    public void htmlInjectsCssAndJavaScript() {
        assumeNativeAvailable();
        TreeSitterTokenizer tokenizer = Grammar.HTML.newTokenizer(null);
        String source = "<html>\n"
                + "<style>\n"
                + "  .panel { color: #FF0000; }\n"
                + "</style>\n"
                + "<script>\n"
                + "  const answer = 42;\n"
                + "</script>\n"
                + "</html>\n";

        List<SyntaxToken> tokens = tokenizer.tokenize(Rope.of(source), 0, source.length());
        boolean sawCssProperty = false;
        boolean sawJsKeyword = false;
        boolean sawJsNumber = false;
        for (SyntaxToken token : tokens) {
            String text = source.substring(token.start(), token.end());
            if (text.equals("color") && token.name().startsWith("property")) sawCssProperty = true;
            if (text.equals("const") && token.name().startsWith("keyword")) sawJsKeyword = true;
            if (text.equals("42") && token.name().equals("number")) sawJsNumber = true;
        }

        assertTrue("the <style> body should be tokenized as CSS", sawCssProperty);
        assertTrue("the <script> body should be tokenized as JavaScript", sawJsKeyword);
        assertTrue("and its offsets rebased onto the host document", sawJsNumber);
        tokenizer.close();
    }

    @Test
    public void xmlParsesAndCaptures() {
        assumeNativeAvailable();
        TreeSitterTokenizer tokenizer = Grammar.XML.newTokenizer(null);
        Set<String> names = captures(tokenizer,
                "<?xml version=\"1.0\" encoding=\"utf-8\"?>\n"
                        + "<!-- a note -->\n"
                        + "<root xmlns:x=\"urn:x\" id=\"1\">\n"
                        + "  <x:child attr=\"v\">text</x:child>\n"
                        + "  <![CDATA[ raw < & > ]]>\n"
                        + "</root>\n");
        assertFalse("the XML grammar produced nothing", names.isEmpty());
        assertTrue("expected a tag capture, got " + names,
                names.stream().anyMatch(n -> n.startsWith("tag")));
        assertTrue("expected a comment capture, got " + names,
                names.stream().anyMatch(n -> n.startsWith("comment")));
        assertTrue("expected element text as markup, got " + names,
                names.stream().anyMatch(n -> n.startsWith("markup")));
        tokenizer.close();
    }

    /**
     * <b>Registration is the half that fails silently.</b> A grammar can load perfectly and still never
     * reach an editor, which is exactly how the harness spent a whole session on the word-list lexer while
     * the real parser sat unused on the classpath.
     */
    @Test
    public void registrationPutsEachGrammarInFrontOfTheLexer() {
        assumeNativeAvailable();
        TreeSitterLanguages.register(null);
        for (String fileName : List.of("A.java", "a.css", "a.js", "a.html", "a.glsl", "a.frag", "a.xml", "a.svg")) {
            SyntaxTokenizer tokenizer = LanguageRegistry.forFileName(fileName).newTokenizer();
            assertTrue(fileName + " still resolves to " + tokenizer.getClass().getSimpleName(),
                    tokenizer instanceof TreeSitterTokenizer);
            tokenizer.close();
        }
    }

    /**
     * <b>Every row registers, and the loop that reads them cannot skip one.</b>
     *
     * <p>The test above names eight files by hand, which is what it should do — it asserts the outcome a
     * user sees. This asserts the other thing: that the table and the registration stay in step without
     * anybody remembering to extend a literal list. A seventh grammar added as a row is covered here on
     * the commit that adds it, and covered above only if somebody also edits the list.</p>
     */
    @Test
    public void everyRowInTheTableRegistersEveryExtensionItClaims() {
        assumeNativeAvailable();
        TreeSitterLanguages.register(null);

        List<String> offences = new ArrayList<>();
        for (Grammar grammar : Grammar.values()) {
            for (String extension : grammar.extensions()) {
                LanguageRegistry.Entry entry = LanguageRegistry.forFileName("file." + extension);
                SyntaxTokenizer tokenizer = entry.newTokenizer();
                if (!(tokenizer instanceof TreeSitterTokenizer)) {
                    offences.add(grammar + " claims ." + extension + " and it resolves to "
                            + tokenizer.getClass().getSimpleName());
                }
                if (entry.language() != grammar.language()) {
                    offences.add(grammar + "'s ." + extension + " resolves to language "
                            + entry.language().name() + ", not " + grammar.language().name());
                }
                tokenizer.close();
            }
        }
        assertTrue(String.join("\n", offences), offences.isEmpty());
    }

    /**
     * No two rows claim the same extension.
     *
     * <p>Registration replaces, so a collision is silent: the later row wins and the earlier one's
     * language is simply never reachable through that extension. GLSL and XML nearly collided over
     * {@code .shader} while the table was being written, which is what this is here for.</p>
     */
    @Test
    public void noTwoGrammarsClaimTheSameExtension() {
        Map<String, Grammar> claimed = new HashMap<>();
        List<String> offences = new ArrayList<>();
        for (Grammar grammar : Grammar.values()) {
            for (String extension : grammar.extensions()) {
                Grammar previous = claimed.put(extension, grammar);
                if (previous != null) {
                    offences.add("." + extension + " is claimed by both " + previous + " and " + grammar);
                }
            }
        }
        assertTrue(String.join("\n", offences), offences.isEmpty());
    }

    /** An injecting grammar names only languages we actually ship, or its bodies silently stay plain. */
    @Test
    public void everyInjectedLanguageIsAGrammarWeShip() {
        for (Grammar grammar : Grammar.values()) {
            if (!grammar.hasInjections()) continue;
            assertFalse(grammar + " declares injections and resolves none of them -- the names in its row "
                            + "do not match any grammar's directory",
                    grammar.injectedGrammars().isEmpty());
        }
    }
}
