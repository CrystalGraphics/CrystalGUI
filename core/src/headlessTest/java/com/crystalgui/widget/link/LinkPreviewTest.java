package com.crystalgui.widget.link;

import com.crystalgui.markdown.MarkdownHtml;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class LinkPreviewTest {

    @Test
    public void theIconIsTheSmallestOfSixtyFourAndOverElseTheLargest() {
        String head = "";
        for (int size : new int[] {32, 144, 96, 48}) {
            head += "<link rel=\"icon\" href=\"/" + size + ".png\" sizes=\"" + size + "x" + size + "\">";
        }
        assertEquals("https://example.com/96.png", LinkPreview.page(head, "https://example.com/").icon());
        assertEquals("https://example.com/48.png",
                LinkPreview.page(head.replace("144x144", "16x16").replace("96x96", "16x16"), "https://example.com/").icon());
    }

    @Test
    public void aYouTubeVideoIsKnownFromItsAddress() {
        for (String address : new String[] {"https://youtu.be/pLBX9vdrtn4?si=x", "https://www.youtube.com/watch?list=a&v=pLBX9vdrtn4&t=3"}) {
            LinkPreview quick = LinkPreview.youtube(address);
            assertEquals("https://i.ytimg.com/vi/pLBX9vdrtn4/maxresdefault.jpg", quick.picture());
            assertEquals("Name", quick.withOembed("{\"title\":\"Name\",\"thumbnail_url\":\"small\"}").title());
        }
        assertEquals(LinkPreview.EMPTY, LinkPreview.youtube("https://www.youtube.com/shorts/pLBX9vdrtn4"));
        assertEquals(LinkPreview.EMPTY, LinkPreview.youtube("https://example.com/watch?v=pLBX9vdrtn4"));
    }

    @Test
    public void theIconIsTheSitesBestElseItsFavicon() {
        String head = "<link rel=\"shortcut icon\" href=\"/a.ico\"><link rel=\"mask-icon\" href=\"/m.png\">"
                + "<link rel=\"icon\" href=\"/v.svg\"><link rel=\"apple-touch-icon\" href=\"t.png\">";
        assertEquals("https://example.com/v.svg", LinkPreview.page(head, "https://example.com/a/b").icon());
        assertEquals("https://example.com/favicon.ico", LinkPreview.page("", "https://example.com/a/b").icon());
        assertEquals("https://example.com/a/t.png",
                LinkPreview.page(head.replace("/v.svg", "/i.ico"), "https://example.com/a/b").icon());
    }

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
    public void anXPostIsReadFromItsService() {
        assertEquals("https://api.fxtwitter.com/a_b/status/20", LinkPreview.postSource("https://x.com/a_b/status/20?s=1"));
        assertEquals("", LinkPreview.postSource("https://x.com/a_b"));
        assertEquals("", LinkPreview.postSource("https://example.com/x.com/a/status/20"));
        LinkPreview post = LinkPreview.post("{\"tweet\": {\"text\": \"hi\", \"author\": {\"name\": \"Tri\", \"screen_name\": \"t\"},"
                + "\"media\": {\"all\": [{\"type\": \"video\", \"thumbnail_url\": \"https://a/b.jpg\", \"width\": 9, \"height\": 16}]}}}");
        assertEquals("Tri (@t)", post.title());
        assertEquals("https://a/b.jpg", post.picture());
        assertTrue(post.video() && post.tall() && !post.small());
        assertEquals(LinkPreview.EMPTY, LinkPreview.post("{\"code\": 404}"));
    }

    @Test
    public void aPostsVideoIsItsBestModestFile() {
        String formats = "{\"container\": \"m3u8\", \"url\": \"l\"},"
                + "{\"container\": \"mp4\", \"bitrate\": 10368000, \"url\": \"big\"},"
                + "{\"container\": \"mp4\", \"bitrate\": 632000, \"url\": \"small\"},"
                + "{\"container\": \"mp4\", \"bitrate\": 2176000, \"url\": \"fair\"}";
        assertEquals("fair", post("video", formats).film());
        assertEquals("big", post("video", "{\"container\": \"mp4\", \"bitrate\": 9000000, \"url\": \"big\"}").film());
        assertEquals("own", post("gif", "").film());
        assertTrue(post("gif", "").loops() && !post("video", formats).loops());
        assertEquals("", post("photo", "").film());
    }

    private static LinkPreview post(String type, String formats) {
        return LinkPreview.post("{\"tweet\": {\"author\": {}, \"media\": {\"all\": [{\"type\": \"" + type
                + "\", \"url\": \"own\", \"formats\": [" + formats + "]}]}}}");
    }

    @Test
    public void aVideoFileIsPlayedAndAWebPlayerIsNot() {
        assertTrue(LinkPreview.isFile("https://a.org/b/Clip.MP4?x=1"));
        assertFalse(LinkPreview.isFile("https://a.mov/watch") || LinkPreview.isFile("https://a.org/w?f=b.mp4"));
        assertTrue(LinkPreview.isImage("https://a.org/cat.GIF?w=1"));
        assertFalse(LinkPreview.isImage("https://a.org/cat.gif.html"));
        assertEquals("https://a.org/cat.gif", LinkPreview.image("https://a.org/cat.gif").picture());
        assertEquals("Clip.webm", LinkPreview.file("https://a.org/Clip.webm#t=3").title());
        assertEquals("https://a.org/c.mp4", film("<meta property=\"og:video\" content=\"/c.mp4\">"));
        assertEquals("https://a.org/v/7", film("<meta property=\"og:video:url\" content=\"/v/7\">"
                + "<meta property=\"og:video:type\" content=\"video/mp4\">"));
        assertEquals("", film("<meta property=\"og:video:url\" content=\"https://youtube.com/embed/x\">"
                + "<meta property=\"og:video:type\" content=\"text/html\">"));
        assertEquals("https://a.org/d.m3u8", film("<script type=\"application/ld+json\">{\"@graph\":[{\"@type\":"
                + "\"VideoObject\",\"contentUrl\":\"https://a.org/d.m3u8\"}]}</script>"));
    }

    private static String film(String html) {
        return LinkPreview.page(html, "https://a.org/page").film();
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
