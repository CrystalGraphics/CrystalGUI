package com.crystalgui.workbench.preview;

import com.crystalgraphics.media.image.codec.png.CgPngEncoder;
import com.crystalgraphics.platform.input.CgClipboard;
import com.crystalgui.core.async.JobScheduler;
import com.crystalgui.testsupport.TestPlatformService;
import com.crystalgui.ui.service.TransferFiles;
import com.crystalgui.ui.service.UiClipboard;
import org.junit.Before;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.Assert.*;

public class PictureCopyTest {

    @Before
    public void clipboard() {
        TestPlatformService.install();
        UiClipboard.process().clear();
    }

    @Test
    public void aPictureIsCopiedAsPixelsAndAsItsFile() throws Exception {
        byte[] file = CgPngEncoder.encode(new byte[]{9, 8, 7, -1}, 1, 1);
        PictureCanvas canvas = new PictureCanvas();
        canvas.copy("dot.png", file);

        PictureCommands.copyImage(canvas);
        long until = System.currentTimeMillis() + 5000;
        while (!CgClipboard.formats().contains(CgClipboard.PNG)) {
            assertTrue("never copied", System.currentTimeMillis() < until);
            JobScheduler.shared().drain();
        }

        assertArrayEquals(file, CgClipboard.read(CgClipboard.PNG));
        assertNotNull(CgClipboard.read(CgClipboard.BITMAP));
        List<Path> files = UiClipboard.process().read(TransferFiles.class).result().files();
        assertEquals("dot.png", files.get(0).getFileName().toString());
        assertArrayEquals(file, Files.readAllBytes(files.get(0)));
    }
}
