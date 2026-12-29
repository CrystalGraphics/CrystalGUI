package com.crystalgui.ui.service;

import com.crystalgraphics.media.image.codec.png.CgPngEncoder;
import com.crystalgraphics.platform.input.CgClipboard;
import com.crystalgui.core.async.JobScheduler;
import com.crystalgui.testsupport.TestPlatformService;
import com.crystalgui.ui.data.UiDataKeys;
import com.crystalgui.widget.display.UIImage;
import org.junit.Before;
import org.junit.Test;

import java.util.Base64;

import static org.junit.Assert.*;

public class CopyImageTest {

    @Before
    public void clipboard() {
        TestPlatformService.install();
        UiClipboard.process().clear();
    }

    @Test
    public void aPictureOnAPageIsCopiedFromItsAddress() {
        byte[] file = CgPngEncoder.encode(new byte[]{9, 8, 7, -1}, 1, 1);
        String address = "data:image/png;base64," + Base64.getEncoder().encodeToString(file);
        assertEquals(address, new UIImage(address).getData(UiDataKeys.PICTURE_ADDRESS));
        assertNull(new UIImage("linear-gradient(red, blue)").getData(UiDataKeys.PICTURE_ADDRESS));

        UiClipboard.process().copyImage(address);
        long until = System.currentTimeMillis() + 5000;
        while (!CgClipboard.formats().contains(CgClipboard.PNG)) {
            assertTrue("never copied", System.currentTimeMillis() < until);
            JobScheduler.shared().drain();
        }

        assertArrayEquals(file, CgClipboard.read(CgClipboard.PNG));
    }
}
