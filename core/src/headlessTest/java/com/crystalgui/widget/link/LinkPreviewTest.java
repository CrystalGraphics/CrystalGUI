package com.crystalgui.widget.link;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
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
    public void aPageThatSaysNothingKeepsItsTitleAndABadDocumentChangesNothing() {
        LinkPreview page = LinkPreview.page("<title> Plain </title>", "https://example.com/");
        assertEquals("Plain", page.title());
        assertEquals("", page.picture());
        assertEquals(page, page.withOembed("<html>not json"));
    }
}
