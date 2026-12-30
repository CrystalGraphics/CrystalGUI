package com.crystalgui.widget.link;

import com.crystalgui.markdown.MarkdownHtml;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class LinkPreviewTest {

    @Test
    public void readsOpenGraphThenAddsWhatOnlyOembedSays() {
        LinkPreview page = LinkPreview.page("""
                <head><title>Finally, wife. - YouTube</title>
                <meta property="og:title" content="Finally, wife.">
                <meta property="og:site_name" content="YouTube">
                <meta property="og:image" content="/thumb.jpg">
                <meta property="og:type" content="video.other">
                <link rel="alternate" type="application/json+oembed" href="/oembed?format=json"></head>
                """, "https://www.youtube.com/watch?v=x");
        assertEquals("Finally, wife.", page.title());
        assertEquals("https://www.youtube.com/thumb.jpg", page.picture());
        assertEquals("https://www.youtube.com/oembed?format=json", page.oembed());
        assertTrue(page.video());

        LinkPreview named = page.withOembed("{\"author_name\": \"BiggZim Ch.\", \"title\": \"Finally, wife.\"}");
        assertEquals("BiggZim Ch.", named.author());
        assertEquals("YouTube", named.site());
        assertEquals(page.picture(), named.picture());
    }

    @Test
    public void aSummaryPageWantsASmallPicture() {
        LinkPreview page = LinkPreview.page("""
                <meta property="og:description" content="Streams live.">
                <meta property="og:image" content="/a.jpeg"><meta name="twitter:card" content="summary">
                """, "https://www.twitch.tv/x");
        assertEquals("Streams live.", page.description());
        assertTrue(page.small());
    }

    @Test
    public void anEmbedIsItsPage() {
        assertEquals("https://www.youtube.com/watch?v=abc", LinkPreview.pageOf("https://www.youtube.com/embed/abc?si=1"));
        assertEquals("https://vimeo.com/12", LinkPreview.pageOf("https://player.vimeo.com/video/12"));
        assertEquals("https://www.twitch.tv/videos/34", LinkPreview.pageOf("https://player.twitch.tv/?video=v34&parent=x"));
        assertEquals("https://example.com/embed/abc", LinkPreview.pageOf("https://example.com/embed/abc"));
    }

    @Test
    public void onlyABareAddressOnItsOwnLineGetsACard() {
        for (String bare : new String[] {"https://youtu.be/a_b_c?t=1&x=2", "https://example.com/watch   ",
                "text\n\n  https://example.com\n\nmore", "www.example.com"}) {
            assertTrue(bare, MarkdownHtml.withLinkCards(bare).markup().contains("<linkcard"));
        }
        for (String plain : new String[] {"<https://example.com>", "[https://example.com](https://example.com)",
                "see https://example.com", "- https://example.com\n- https://example.org", "a@example.com"}) {
            assertFalse(plain, MarkdownHtml.withLinkCards(plain).markup().contains("<linkcard"));
        }
        assertFalse(MarkdownHtml.of("https://example.com").markup().contains("<linkcard"));
    }

    @Test
    public void markdownKeepsAnEmbedOfAWebPageAndNoOtherFrame() {
        String embed = "<iframe width=\"2036\" src=\"https://www.youtube.com/embed/abc\" title=\"A, B.\"\n"
                + "allow=\"autoplay; web-share\" allowfullscreen></iframe>";
        assertTrue(MarkdownHtml.of(embed).markup().contains("<iframe"));
        for (String other : new String[] {"<iframe src=\"page.html\"></iframe>", "<iframe src=\"https://x.org\">\n\nrest"}) {
            assertFalse(other, MarkdownHtml.of(other).markup().contains("<iframe"));
        }
    }

    @Test
    public void aPageThatSaysNothingKeepsItsTitleAndABadDocumentChangesNothing() {
        LinkPreview page = LinkPreview.page("<title> Plain </title>", "https://example.com/");
        assertEquals("Plain", page.title());
        assertEquals("", page.picture());
        assertEquals(page, page.withOembed("<html>not json"));
    }
}
