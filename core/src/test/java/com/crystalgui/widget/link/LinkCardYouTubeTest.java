package com.crystalgui.widget.link;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.crystalgraphics.media.youtube.CgYouTube;
import com.crystalgraphics.variable.CgVar;
import com.crystalgraphics.variable.CgVars;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.UIElement;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

/** Without yt-dlp, playing a YouTube card says how to get it. The command is never copied here. */
public class LinkCardYouTubeTest extends UiDocumentTestBase {

    private CgVar.Text program;

    @Before
    public void withoutYtDlp() {
        CgYouTube.installed();   // registers the variable
        program = (CgVar.Text) CgVars.get("crystalgraphics.media.youtube.ytdlp");
        program.set("off");
    }

    @After
    public void lookAgain() {
        program.set("");
    }

    private static UIElement part(UILinkCard card, String name) {
        return composed(card).stream().filter(n -> name.equals(n.get(Attribute.PART)))
                .map(UIElement.class::cast).findFirst().orElseThrow(AssertionError::new);
    }

    @Test
    public void playSaysWhatIsMissing() {
        UILinkCard card = new UILinkCard("https://youtu.be/aXHecPdLqEs");
        document.append(card);
        frame();
        assertFalse(part(card, UILinkCard.NOTICE_PART).isDisplayed());

        card.play();
        frame();

        assertTrue(part(card, UILinkCard.NOTICE_PART).isDisplayed());
        assertTrue(part(card, UILinkCard.COPY_PART).isDisplayed());
        assertFalse(card.hasState(UILinkCard.LOADING_STATE));
    }
}
