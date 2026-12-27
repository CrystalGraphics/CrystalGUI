package com.crystalgui.html.parser;

import com.crystalgui.html.tree.HtmlAttribute;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** html5lib-tests' {@code tokenizer}: every tag, comment, doctype and character reference, whole and broken. */
public class HtmlTokenizerTest {

    private static final Pattern ESCAPE = Pattern.compile("\\\\u([0-9a-fA-F]{4})");

    private static String unescaped(String text, boolean twice) {
        if (!twice) return text;
        Matcher found = ESCAPE.matcher(text);
        StringBuilder out = new StringBuilder();
        int from = 0;
        while (found.find()) {
            out.append(text, from, found.start()).append((char) Integer.parseInt(found.group(1), 16));
            from = found.end();
        }
        return out.append(text.substring(from)).toString();
    }

    private static String id(JsonElement value) {
        return value.isJsonNull() ? "-" : "'" + value.getAsString() + "'";
    }

    private static String expected(JsonArray output, boolean twice) {
        StringBuilder out = new StringBuilder();
        StringBuilder text = new StringBuilder();
        for (JsonElement each : output) {
            if (!each.isJsonArray()) continue;
            JsonArray token = each.getAsJsonArray();
            String kind = token.get(0).getAsString();
            if (kind.equals("Character")) {
                text.append(unescaped(token.get(1).getAsString(), twice));
                continue;
            }
            flush(text, out);
            switch (kind) {
                case "DOCTYPE" -> out.append("doctype ").append(token.get(1).isJsonNull() ? "" : unescaped(token.get(1).getAsString(), twice)).append(' ')
                        .append(id(token.get(2))).append(' ').append(id(token.get(3))).append(token.get(4).getAsBoolean() ? "" : " quirks").append('\n');
                case "StartTag" -> {
                    Map<String, String> attributes = new TreeMap<>();
                    for (Map.Entry<String, JsonElement> a : token.get(2).getAsJsonObject().entrySet()) {
                        attributes.put(unescaped(a.getKey(), twice), unescaped(a.getValue().getAsString(), twice));
                    }
                    out.append('<').append(unescaped(token.get(1).getAsString(), twice)).append(attributes).append(token.size() > 3 ? "/>" : ">").append('\n');
                }
                case "EndTag" -> out.append("</").append(unescaped(token.get(1).getAsString(), twice)).append(">\n");
                case "ProcessingInstruction" -> out.append("<?").append(token.get(1).getAsString()).append(' ').append(token.get(2).getAsString()).append(">\n");
                case "Comment" -> out.append("<!--").append(unescaped(token.get(1).getAsString(), twice)).append("-->\n");
                default -> out.append(token).append('\n');
            }
        }
        flush(text, out);
        return out.toString();
    }

    private static void flush(StringBuilder text, StringBuilder out) {
        if (text.length() > 0) out.append('"').append(text).append("\"\n");
        text.setLength(0);
    }

    private static String made(String input, String state, String last) {
        HtmlTokenizer tokens = new HtmlTokenizer(input);
        switch (state) {
            case "RCDATA state" -> tokens.read(HtmlTokenizer.Mode.RCDATA, last);
            case "RAWTEXT state" -> tokens.read(HtmlTokenizer.Mode.RAWTEXT, last);
            case "Script data state" -> tokens.read(HtmlTokenizer.Mode.SCRIPT, last);
            case "PLAINTEXT state" -> tokens.read(HtmlTokenizer.Mode.PLAINTEXT, last);
            case "CDATA section state" -> tokens.read(HtmlTokenizer.Mode.CDATA, null);
            default -> {
            }
        }
        StringBuilder out = new StringBuilder(), text = new StringBuilder();
        while (true) {
            HtmlToken token = tokens.next();
            if (token.type == HtmlToken.Type.TEXT) {
                text.append(token.data);
                continue;
            }
            flush(text, out);
            switch (token.type) {
                case EOF -> {
                    return out.toString();
                }
                case DOCTYPE -> out.append("doctype ").append(token.name).append(' ').append(token.publicId == null ? "-" : "'" + token.publicId + "'").append(' ')
                        .append(token.systemId == null ? "-" : "'" + token.systemId + "'").append(token.forceQuirks ? " quirks" : "").append('\n');
                case START -> {
                    Map<String, String> attributes = new TreeMap<>();
                    for (HtmlAttribute each : token.attributes) attributes.put(each.name(), each.value());
                    out.append('<').append(token.name).append(attributes).append(token.selfClosing ? "/>" : ">").append('\n');
                }
                case END -> out.append("</").append(token.name).append(">\n");
                case COMMENT -> out.append("<!--").append(token.data).append("-->\n");
                case INSTRUCTION -> out.append("<?").append(token.name).append(' ').append(token.data).append(">\n");
                default -> {
                }
            }
        }
    }

    @Test
    public void everyTextIsCutAsItShouldBe() throws IOException {
        int run = 0;
        List<String> wrong = new ArrayList<>();
        for (Map.Entry<String, String> file : Html5libTests.files("tokenizer").entrySet()) {
            JsonObject root = new JsonParser().parse(file.getValue()).getAsJsonObject();
            if (!root.has("tests")) continue;
            for (JsonElement each : root.getAsJsonArray("tests")) {
                JsonObject test = each.getAsJsonObject();
                boolean twice = test.has("doubleEscaped") && test.get("doubleEscaped").getAsBoolean();
                String input = unescaped(test.get("input").getAsString(), twice), expected = expected(test.getAsJsonArray("output"), twice);
                List<String> states = new ArrayList<>();
                if (test.has("initialStates")) for (JsonElement state : test.getAsJsonArray("initialStates")) states.add(state.getAsString());
                else states.add("Data state");
                for (String state : states) {
                    run++;
                    String made;
                    try {
                        made = made(input, state, test.has("lastStartTag") ? test.get("lastStartTag").getAsString() : null);
                    } catch (RuntimeException e) {
                        made = e + " at " + e.getStackTrace()[0];
                    }
                    if (!made.equals(expected)) {
                        wrong.add(file.getKey() + "  " + state + "  " + test.get("description").getAsString() + "  " + input + "\nexpected\n" + expected + "made\n" + made);
                    }
                }
            }
        }
        assertTrue("the tests are here", run > 6000);
        assertEquals(wrong.size() + " of " + run + ":\n\n" + String.join("\n", wrong.subList(0, Math.min(Integer.getInteger("html.shown", 12), wrong.size()))), 0, wrong.size());
    }
}
