package com.crystalgui.widget.config;

import com.crystalgui.core.config.ConfigDescriptor;
import com.crystalgui.testsupport.TestPlatformService;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.ui.service.TransferData;
import com.crystalgui.ui.service.TransferFiles;
import com.crystalgui.ui.service.TransferPicture;
import com.crystalgui.ui.service.UiClipboard;
import com.crystalgui.widget.config.control.AssetControl;
import com.crystalgui.widget.config.control.PictureControl;
import org.junit.Before;
import org.junit.Test;

import java.nio.file.Paths;
import java.util.List;

import static org.junit.Assert.*;

public class PictureControlTest {

    private final UIDocument document = new UIDocument();

    @Before
    public void clipboard() {
        TestPlatformService.install();
        UiClipboard.process().clear();
    }

    @Test
    public void aPastedFileSetsThePath() {
        AssetControl sound = new AssetControl(ConfigDescriptor.asset("sound", "Sound"), "old");
        document.append(sound);
        UiClipboard.process().put(TransferData.of(new TransferFiles(List.of(Paths.get("howl.ogg")), false)));

        UiClipboard.process().paste(sound.field(), text -> fail("pasted as text"));

        assertEquals("howl.ogg", sound.getValue());
    }

    @Test
    public void aPastedPictureIsKeptByItsHost() {
        PictureControl icon = new PictureControl(ConfigDescriptor.picture("icon", "Icon"), "");
        document.append(icon);
        assertTrue(icon.hasState(PictureControl.EMPTY_STATE));
        icon.keepsPictures((picture, kept) -> kept.accept("textures/shot.png"));
        UiClipboard.process().put(TransferData.of(TransferPicture.ofPixels(new byte[]{1, 2, 3, -1}, 1, 1)));

        UiClipboard.process().paste(icon.field(), text -> fail("pasted as text"));

        assertEquals("textures/shot.png", icon.getValue());
        assertFalse(icon.hasState(PictureControl.EMPTY_STATE));
    }
}
