package com.crystalgui.conformance;

import com.crystalgui.html.element.HtmlTag;
import com.crystalgui.html.parser.HtmlParser;
import com.crystalgui.html.element.HtmlHost;
import com.crystalgui.html.view.HtmlView;
import com.crystalgui.core.data.Transform2D;
import com.crystalgui.style.property.visual.UserSelect;
import com.crystalgui.style.property.layout.LayoutProperties;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.TextPlace;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.ui.dom.UserSelects;
import com.crystalgui.ui.service.TextSelection;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.vfyjxf.taffy.style.TaffyDisplay;
import org.joml.Vector2f;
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
 * A point is a letter in both, or a fraction of an element's box for empty space, so no pixel of either layout is in it.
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
                    return chrome.equals(here) ? null : "copied " + quote(here) + " not " + quote(chrome);
                });
            }
            document.removeAll();
        }
        score.hold();
    }

    /** Each piece of HTML selected whole, against what Chrome copies of it. */
    @Test
    public void copying() throws IOException {
        Score score = new Score("copy");
        JsonObject recording;
        try (InputStream in = Recording.stream("copy.json")) {
            recording = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
        for (JsonElement each : recording.getAsJsonArray("cases")) {
            JsonArray one = each.getAsJsonArray();
            String html = one.get(1).getAsString(), chrome = one.get(2).getAsString();
            score.check("getter-tests", one.get(0).getAsString() + " " + quote(html), () -> {
                show("<!DOCTYPE html><body>" + html);
                document.selection().selectAll(document);
                String here = document.selection().text();
                document.selection().clear();
                document.removeAll();
                return chrome.equals(here) ? null : "copied " + quote(here) + " not " + quote(chrome);
            });
        }
        score.hold();
    }

    private static String quote(String text) {
        return '"' + text.replace("\n", "\\n").replace("\t", "\\t").replace(' ', '·') + '"';
    }

    /** The recorded presses and moves, made of the document's selection. */
    private String copied(JsonArray does, List<Letter> letters, List<Integer> before) {
        TextSelection selection = document.selection();
        selection.clear();
        boolean dragging = false;
        for (JsonElement each : does) {
            JsonArray step = each.getAsJsonArray();
            String what = step.get(0).getAsString();
            if (what.equals("key")) {
                key(selection, step.get(1).getAsString(), step.get(2).getAsString());
                continue;
            }
            if (what.equals("release")) {
                dragging = false;
                continue;
            }
            UIElement on;
            TextPlace place;
            int clicks;
            if (step.get(1).getAsJsonPrimitive().isString()) {
                UIElement element = element(step.get(1).getAsString());
                Vector2f point = Transform2D.apply(element.box().localToWorld(),
                        element.box().width() * step.get(2).getAsFloat(), element.box().height() * step.get(3).getAsFloat());
                on = document.box().hitTest(point.x(), point.y()).node();
                place = selection.placeAt(document, point.x(), point.y());
                clicks = step.size() > 4 ? step.get(4).getAsInt() : 1;
            } else {
                Letter at = letters.get(before.get(step.get(1).getAsInt()) + step.get(2).getAsInt());
                on = at.node();
                // The press is on a letter's left, which on a right-to-left one is after it
                place = TextPlace.of(at.node(), at.offset() + (rightToLeft(at) ? 1 : 0));
                clicks = step.size() > 3 ? step.get(3).getAsInt() : 1;
            }
            if (!what.equals("move")) {
                dragging = UserSelects.used(on) != UserSelect.NONE && place != null
                        && selection.begin(on, place, clicks, what.equals("shift"), false);
            } else if (dragging && place != null) selection.extend(place);
        }
        return selection.text();
    }

    private void key(TextSelection selection, String key, String held) {
        boolean ctrl = held.startsWith("ctrl");
        if (key.equals("a")) {
            selection.selectPage();
            return;
        }
        boolean forward = key.equals("ArrowRight") || key.equals("ArrowDown") || key.equals("End");
        TextSelection.Granularity by = switch (key) {
            case "ArrowLeft", "ArrowRight" -> ctrl ? TextSelection.Granularity.WORD : TextSelection.Granularity.CHARACTER;
            case "ArrowUp", "ArrowDown" -> ctrl ? TextSelection.Granularity.PARAGRAPH : TextSelection.Granularity.LINE;
            default -> ctrl ? TextSelection.Granularity.DOCUMENT : TextSelection.Granularity.LINE_BOUNDARY;
        };
        // Each key lands before the next is pressed
        document.update(800, 2000);
        selection.modify(forward, by);
    }

    /** What {@code \s} is to the script, a no-break space among it. */
    private static boolean space(int c) {
        return Character.isWhitespace(c) || Character.isSpaceChar(c);
    }

    private static boolean rightToLeft(Letter at) {
        byte way = Character.getDirectionality(((TextPlace.Text) at.node()).readText().charAt(at.offset()));
        return way == Character.DIRECTIONALITY_RIGHT_TO_LEFT || way == Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC;
    }

    /** By id as {@code #name}, or the first of a tag. */
    private UIElement element(String selector) {
        for (UIElement each : document.composedSubtree()) {
            if (selector.startsWith("#") ? selector.substring(1).equals(each.id())
                    : each instanceof HtmlTag html && html.html().tag().equals(selector)) return each;
        }
        throw new AssertionError("no " + selector);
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
