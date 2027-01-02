package com.crystalgui.world;

import com.crystalgraphics.net.object.CgNetObject;
import com.crystalgraphics.net.object.CgNetTestRig;
import com.crystalgraphics.world.placement.CgPlacement;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.IOException;

import static org.junit.Assert.assertEquals;

public class DesktopWallTest {

    @Rule
    public final TemporaryFolder temp = new TemporaryFolder();

    @Test
    public void theWallAPlayerSetsIsBackAfterARestart() throws IOException {
        DesktopWall.declare();
        try (CgNetTestRig rig = CgNetTestRig.of(1).saveTo(temp.newFolder().toPath())) {
            DesktopWall.TYPE.of(rig.client(0).id());
            rig.tick(3);
            DesktopWall.Wall wall = new DesktopWall.Wall("minecraft:overworld", new CgPlacement(1, 2, 3, 90, 0, 4, 2.25f));
            rig.client(0).visible(DesktopWall.TYPE).get(0).set(DesktopWall.WALL, wall);
            rig.tick(3);
            assertEquals(wall, DesktopWall.TYPE.of(rig.client(0).id()).get(DesktopWall.WALL));
            rig.restart();
            rig.tick(3);
            CgNetObject back = DesktopWall.TYPE.of(rig.client(0).id());
            assertEquals(wall, back.get(DesktopWall.WALL));
        }
    }
}
