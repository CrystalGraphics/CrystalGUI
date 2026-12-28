package com.crystalgui.conformance;

import com.crystalgui.html.element.HtmlTag;
import com.crystalgui.style.property.visual.UserSelect;
import com.crystalgui.html.parser.HtmlParser;
import com.crystalgui.html.element.HtmlHost;
import com.crystalgui.html.view.HtmlView;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.TextPlace;
import com.crystalgui.ui.dom.TextReader;
import com.crystalgui.ui.dom.UIElement;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.vfyjxf.taffy.style.TaffyDisplay;
import org.junit.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The drags {@code tools/conformance/selection.py} makes in Chrome, made here, and what each copies held to Chrome's.
 * A point is a letter in both, so no pixel of either layout is in it.
 */
public class TextSelectionConformanceTest extends UiDocumentTestBase {

    /** Before the letter at {@code offset} of {@code node}. */
    private record Letter(UIElement node, int offset) {
    }

    @Test
    public void selection() throws IOException {
        Score score = new Score("selection");
        JsonObject recording;
        try (InputStream in = Recording.stream("selection.json")) {
            recording = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
        for (Map.Entry<String, JsonElement> each : recording.entrySet()) {
            if (!each.getValue().isJsonObject()) continue;
            JsonObject page = each.getValue().getAsJsonObject();
            List<Letter> letters = show(page.get("html").getAsString());
            List<Integer> before = new ArrayList<>();
            int total = 0;
            for (JsonElement text : page.getAsJsonArray("texts")) {
                before.add(total);
                total += (int) text.getAsString().chars().filter(c -> !space(c)).count();
            }
            int counted = total;
            score.check(each.getKey(), "the page's letters", () -> letters.size() == counted ? null
                    : letters.size() + " letters here, " + counted + " in Chrome");
            for (JsonElement one : page.getAsJsonArray("cases")) {
                JsonArray does = one.getAsJsonArray().get(0).getAsJsonArray();
                String chrome = one.getAsJsonArray().get(1).getAsString();
                score.check(each.getKey(), does.toString(), () -> {
                    String here = copied(does, letters, before);
                    return chrome.equals(here) ? null : here == null ? "not played yet" : "copied " + quote(here) + " not " + quote(chrome);
                });
            }
            document.removeAll();
        }
        score.hold();
    }

    private static String quote(String text) {
        return '"' + text.replace("\n", "\\n").replace("\t", "\\t").replace(' ', '·') + '"';
    }

    /** A plain drag, with a Shift press after it or not; null for what takes the selection service. */
    private static String copied(JsonArray does, List<Letter> letters, List<Integer> before) {
        Letter anchor = null, focus = null;
        for (JsonElement each : does) {
            JsonArray step = each.getAsJsonArray();
            String what = step.get(0).getAsString();
            if (what.equals("release")) continue;
            if (step.size() > 3) return null;
            Letter at = letters.get(before.get(step.get(1).getAsInt()) + step.get(2).getAsInt());
            // A press on a link drags the link, one on unselectable text starts nothing, and all-or-nothing text is
            // taken whole: the service's to do
            UserSelect select = UserSelect.used(at.node());
            if (select == UserSelect.ALL || !what.equals("move") && (select == UserSelect.NONE || inLink(at.node()))) return null;
            // The press is on a letter's left, which on a right-to-left one is after it
            if (rightToLeft(at)) at = new Letter(at.node(), at.offset() + 1);
            if (what.equals("press")) anchor = at;
            focus = at;
        }
        TextPlace a = TextPlace.of(anchor.node(), anchor.offset()), b = TextPlace.of(focus.node(), focus.offset());
        return a.compareTo(b) <= 0 ? TextReader.read(a, b) : TextReader.read(b, a);
    }

    /** What {@code \s} is to the script, a no-break space among it. */
    private static boolean space(int c) {
        return Character.isWhitespace(c) || Character.isSpaceChar(c);
    }

    private static boolean rightToLeft(Letter at) {
        byte way = Character.getDirectionality(((TextPlace.Text) at.node()).readText().charAt(at.offset()));
        return way == Character.DIRECTIONALITY_RIGHT_TO_LEFT || way == Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC;
    }

    private static boolean inLink(UIElement node) {
        for (UIElement at = node; at != null; at = at.composedParent()) {
            if (at instanceof HtmlTag html && html.html().tag().equals("a")) return true;
        }
        return false;
    }

    private List<Letter> show(String html) {
        HtmlView view = new HtmlView(HtmlHost.NONE);
        view.show(HtmlParser.document(html));
        document.append(view);
        document.update(800, 2000);
        List<Letter> out = new ArrayList<>();
        letters(view, out);
        return out;
    }

    private static void letters(UIElement node, List<Letter> out) {
        if (node.computedStyle().get(LayoutProperties.DISPLAY) == TaffyDisplay.NONE || node.generatedFor() != null) return;
        String tag = node instanceof HtmlTag html ? html.html().tag() : "";
        if (tag.equals("button") || tag.equals("input") || tag.equals("textarea")) return;
        if (node instanceof TextPlace.Text text) {
            String read = text.readText();
            for (int i = 0; i < read.length(); i++) {
                if (!space(read.charAt(i))) out.add(new Letter(node, i));
            }
            return;
        }
        for (UIElement child : node.composedChildren()) letters(child, out);
    }
}
