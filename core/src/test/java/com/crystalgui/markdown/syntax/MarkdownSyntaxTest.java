package com.crystalgui.markdown.syntax;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.crystalgui.text.Change;
import com.crystalgui.text.syntax.CodeAreas;
import com.crystalgui.text.syntax.SyntaxToken;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Which names IntelliJ gives each piece of a Markdown text. */
public class MarkdownSyntaxTest {

    /** The names over {@code piece}, the outermost first, without what they share. */
    private static String at(String text, String piece) {
        MarkdownSyntax read = MarkdownSyntax.read(text, null);
        int from = text.indexOf(piece), to = from + piece.length();
        assertTrue(piece + " is there", from >= 0);
        List<String> names = new ArrayList<>();
        for (SyntaxToken each : read.tokens()) {
            if (each.start() <= from && each.end() >= to) names.add(each.name().replace("markdown.", ""));
            else assertTrue(each + " cuts " + piece, each.end() <= from || each.start() >= to || each.start() >= from && each.end() <= to);
        }
        return String.join(" ", names);
    }

    @Test
    public void aMarkHasOnlyItsOwnAndWordsHaveAllTheyAreIn() {
        String text = "## A **bold *both*** [link `code`](a/b.md \"why\") ##\n";
        assertEquals("marker", at(text, "##"));
        assertEquals("heading.2", at(text, " A "));
        assertEquals("marker", at(text, "**"));
        assertEquals("heading.2 strong", at(text, "bold"));
        assertEquals("heading.2 strong emphasis", at(text, "both"));
        assertEquals("heading.2 link.text", at(text, "[link "));
        assertEquals("heading.2 link.text code.span", at(text, "code"));
        assertEquals("heading.2 link.address", at(text, "a/b.md"));
        assertEquals("heading.2 link.title", at(text, "\"why\""));
        assertEquals("a # closes only where it stands alone", "heading.1", at("# About C#", "About C#"));
        assertEquals("marker", at("Title\n===\n", "==="));
        assertEquals("heading.1", at("Title\n===\n", "Title"));
    }

    @Test
    public void linksOfEveryKind() {
        String text = "[full][it], [short], ![pic](x.png), <https://a.io/>, www.b.io and [^1]\n\n[it]: http://c.io 'T'\n\n[^1]: Said *so*.\n";
        assertEquals("link.text", at(text, "[full]"));
        assertEquals("link.label", at(text, "[it]"));
        assertEquals("one with no address too", "link.label", at(text, "[short]"));
        assertEquals("", at(text, "!"));
        assertEquals("link.text", at(text, "[pic]"));
        assertEquals("", at(text, "<"));
        assertEquals("link.bare", at(text, "https://a.io/"));
        assertEquals("link.bare", at(text, "www.b.io"));
        assertEquals("link.label", at(text, "[^1]"));
        assertEquals("link.address", at(text, "http://c.io"));
        assertEquals("link.title", at(text, "'T'"));
        assertEquals("footnote", at(text, "Said "));
        assertEquals("footnote emphasis", at(text, "so"));
    }

    @Test
    public void blocksAndWhatIsInThem() {
        String text = "- [x] one\n10. two\n\n> [!NOTE]\n> quoted\n\n| a | b |\n|---|---|\n| c | d |\n\n---\n\n    indented\n";
        assertEquals("marker.list", at(text, "-"));
        assertEquals("", at(text, "[x]"));
        assertEquals("marker.list", at(text, "10."));
        assertEquals("marker.quote", at(text, ">"));
        assertEquals("alert.note", at(text, "[!NOTE]"));
        assertEquals("", at(text, "quoted"));
        assertEquals("marker", at(text, "|---|---|"));
        assertEquals("", at(text, " a "));
        assertEquals("code.block", at(text, "indented"));
        List<CodeAreas.Area> areas = MarkdownSyntax.read(text, null).areas();
        assertEquals(1, areas.size());
        assertEquals("> [!NOTE]\n> quoted", text.substring(areas.get(0).from(), areas.get(0).to()));
    }

    /** A fence in a quote in a list: its code is coloured as its language, past what each of its lines starts with. */
    @Test
    public void fencedCodeIsItsLanguages() {
        String text = "- a\n\n  > ```java\n  > int five = 5; /* a\n  >   b */\n  > ```\n";
        assertEquals("language", at(text, "java"));
        assertEquals("marker", at(text, "```"));
        MarkdownSyntax read = MarkdownSyntax.read(text, null);
        List<String> code = new ArrayList<>();
        for (SyntaxToken each : read.tokens()) {
            if (!each.name().startsWith("markdown.")) code.add(each.name() + "=" + text.substring(each.start(), each.end()));
        }
        assertTrue(code.toString(), code.stream().anyMatch(each -> each.endsWith("=int")));
        assertTrue(code.toString(), code.stream().anyMatch(each -> each.endsWith("=5")));
        assertTrue(code.toString(), code.contains("comment=/* a") && code.contains("comment=  b */"));
        assertEquals("```java", text.substring(read.areas().get(1).from()).split("\n")[0]);
        assertEquals("code.fence", at("```nothing\nplain\n```", "plain"));
        assertEquals("one never closed", "code.fence", at("~~~\nplain", "plain"));
    }

    @Test
    public void whatFolds() {
        String text = "# One\n\npara\ngoes on\n\n## Two\n\n- a\n  - b\n  - c\n\n# Three\n\n```\nx\n```\n";
        List<String> folds = new ArrayList<>();
        for (int[] each : MarkdownSyntax.read(text, null).folds()) folds.add(Arrays.toString(each));
        assertTrue(folds.toString(), folds.containsAll(List.of("[0, 9]", "[2, 3]", "[5, 9]", "[7, 9]", "[11, 15]", "[13, 15]")));
    }

    @Test
    public void frontMatterIsNotMarkdown() {
        String text = "---\ntitle: *not*\n---\n\n*word*\n";
        assertEquals("marker.list", at(text, "---"));
        assertEquals("", at(text, "*not*"));
        assertEquals("emphasis", at(text, "word"));
    }

    /** Until the next reading, the colours stay on their words. */
    @Test
    public void typingMovesTheColours() {
        String text = "**bold** and `code`";
        MarkdownSyntax read = MarkdownSyntax.read(text, null);
        MarkdownSyntax moved = read.moved(new Change(4, 4, "er"));
        String after = "**boerld** and `code`";
        List<String> pieces = new ArrayList<>();
        for (SyntaxToken each : moved.tokens()) pieces.add(after.substring(each.start(), each.end()));
        assertTrue(pieces.toString(), pieces.contains("boerld") && pieces.contains("code"));
        assertNull("what is read next says the same", MarkdownSyntax.read(after, moved).differsFrom(moved));
        assertNotNull(MarkdownSyntax.read("plain", null).differsFrom(moved));
    }

    @Test
    public void aTableOfContentsFolds() {
        List<String> folds = new ArrayList<>();
        for (int[] each : MarkdownSyntax.read("words\n\n<!-- TOC -->\n* [One](#one)\n<!-- TOC -->\n\nmore\n", null).folds()) folds.add(Arrays.toString(each));
        assertTrue(folds.toString(), folds.contains("[2, 4]"));
    }
}
