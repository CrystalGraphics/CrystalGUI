package com.crystalgui.app;

import com.crystalgui.app.crystaleditor.CrystalEditor;
import com.crystalgui.app.cues.CueSelector;
import com.crystalgui.app.frameprofiler.FrameProfiler;
import com.crystalgui.app.gamegallery.GameGallery;
import com.crystalgui.app.machine.MachineExample;
import com.crystalgui.app.screens.InventoryScreen;
import com.crystalgui.app.screens.ScreenExample;
import com.crystalgui.app.vfxlab.VfxLab;
import com.crystalgui.application.ApplicationKinds;
import com.crystalgui.application.ApplicationRegistry;

/**
 * <b>The products this jar offers a desktop</b> - the application layer's {@link ApplicationKinds}
 * service.
 *
 * <p>Found on the classpath and run once per desktop, so shipping the jar is what makes Crystal Editor
 * appear in a launcher, and VfxLab beside it. No host names a product, which means a fourth host cannot forget to - and a
 * mod's own application arrives through the same door rather than needing a line in code it does not
 * own.</p>
 *
 * <p>Beside {@link AppKinds}, which does the same job for this layer's element tags. Two services
 * because they answer different questions at different moments: a tag is needed the instant a
 * description is decoded, a manifest the instant a launcher is drawn.</p>
 */
public final class Applications implements ApplicationKinds {

    /** {@code ServiceLoader} needs a public no-argument constructor. */
    public Applications() {
    }

    @Override
    public void register(ApplicationRegistry applications) {
        applications.installPrimary(CrystalEditor.KIND);
        applications.install(VfxLab.KIND);
        applications.install(CueSelector.KIND);
        applications.install(MachineExample.KIND);
        applications.install(ScreenExample.KIND);
        applications.install(InventoryScreen.KIND);
        applications.install(GameGallery.KIND);
        // AN INSTRUMENT, not a product, and installed all the same: the frames worth measuring are an
        // editor's and a game client's, and a profiler reachable only from a harness scene can see
        // neither. Every desktop that has this jar can open it.
        applications.install(FrameProfiler.KIND);
        // Its command and the readout's door, with the kind: both are how it is reached.
        FrameProfiler.register();
    }
}
