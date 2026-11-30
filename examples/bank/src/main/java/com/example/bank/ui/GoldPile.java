package com.example.bank.ui;

import com.crystalgraphics.mc.block.CgBlockState;
import com.crystalgraphics.mc.item.CgItemStack;
import com.crystalgraphics.mc.level.CgStructure;
import com.crystalgui.core.property.Property;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.game.ItemView;
import com.crystalgui.widget.scene.SceneView;
import org.joml.Vector3f;

/**
 * A pile of gold blocks on a stone base, turning slowly. Each 10 gold in the bank adds a layer, up to 10. Where the
 * game cannot show blocks, such as 1.7.10, a picture of a gold block takes its place.
 */
final class GoldPile extends UIElement {

    private static final int LAYERS = 10;

    /** How many gold blocks are in each of the pile's 25 columns. The tallest one is all 10 layers. */
    private static final int[][] HEIGHTS = {
            {2, 4, 5, 4, 1},
            {4, 7, 8, 6, 4},
            {5, 9, 10, 9, 5},
            {3, 7, 9, 7, 4},
            {1, 4, 5, 3, 2}};

    GoldPile(Property<Integer> banked) {
        addClass("vault");
        Property<Integer> layers = banked.map(gold -> Math.min(gold / 10, LAYERS));
        if (SceneView.showsBlocks()) {
            SceneView scene = new SceneView();
            scene.addClass("pile");
            scene.structure(build());
            // Closer than the scene's own framing: as near as the whole pile can be and still fit as it turns
            scene.camera().target().set(new Vector3f(3.5f, 4.5f, 3.5f));
            scene.camera().distance().set(16.2f);
            scene.turn().set((float) Math.toRadians(20));       // each second
            scene.bind(SceneView.LAYERS, layers);               // the highest layer shown; 0 is the stone base
            append(scene);
        } else {
            ItemView block = new ItemView(CgItemStack.of("minecraft:gold_block", 1));
            block.addClass("block");
            block.setHitTest(false);
            append(block);
        }
    }

    /** The whole pile. The scene hides the layers the player has not reached. */
    private static CgStructure build() {
        CgBlockState gold = CgBlockState.of("minecraft:gold_block");
        CgStructure.Builder pile = CgStructure.builder(7, LAYERS + 1, 7);
        pile.fill(0, 0, 0, 6, 0, 6, CgBlockState.of("minecraft:stone"));
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) {
                pile.fill(x + 1, 1, z + 1, x + 1, HEIGHTS[x][z], z + 1, gold);      // one block in from the base's edge
            }
        }
        return pile.build();
    }
}
