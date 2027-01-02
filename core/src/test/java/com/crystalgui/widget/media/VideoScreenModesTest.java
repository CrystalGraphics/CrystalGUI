package com.crystalgui.widget.media;

import com.crystalgui.core.command.CommandContext;
import com.crystalgui.core.data.DataKey;
import com.crystalgui.core.data.DataProvider;
import com.crystalgui.testsupport.UiDocumentTestBase;
import com.crystalgui.ui.dom.UIElement;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

public class VideoScreenModesTest extends UiDocumentTestBase {

    private static final class Theater extends UIElement implements DataProvider, TheaterHost {
        private boolean on;

        @Override
        public Object getData(DataKey<?> key) {
            return key == TheaterHost.KEY ? this : null;
        }

        @Override
        public boolean isTheater() {
            return on;
        }

        @Override
        public void theater(boolean theater) {
            on = theater;
        }
    }

    @Test
    public void theaterModeIsOfferedOnlyInsideAHost() {
        Theater page = new Theater();
        UIVideo inside = new UIVideo(), alone = new UIVideo();
        document.append(page);
        page.append(inside);
        document.append(alone);
        frame();
        assertNotNull(CommandContext.of(inside).data().get(TheaterHost.KEY));
        assertNull(CommandContext.of(alone).data().get(TheaterHost.KEY));
    }

    @Test
    public void aFullScreenRequestTakenElsewhereLeavesTheElementWhereItIs() {
        UIElement[] offered = new UIElement[1];
        UIVideo video = new UIVideo();
        document.append(video);
        document.fullscreen().elsewhere(wanted -> {
            offered[0] = wanted;
            return true;
        });
        video.fullScreen(true);
        assertEquals(video, offered[0]);
        assertFalse(video.isFullScreen());
    }
}
