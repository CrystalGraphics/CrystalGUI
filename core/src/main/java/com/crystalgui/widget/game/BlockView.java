package com.crystalgui.widget.game;

import java.util.Objects;

import com.crystalgraphics.mc.block.CgBlockState;
import com.crystalgraphics.mc.render.block.CgBlockPicture;
import com.crystalgui.core.property.Property;
import com.crystalgraphics.serialization.CgCodecs;
import com.crystalgui.ui.contract.State;
import com.crystalgui.ui.contract.StateType;
import com.crystalgui.ui.contract.WidgetContract;
import com.crystalgui.ui.contract.WidgetContracts;
import com.crystalgui.ui.dom.Name;

/**
 * A block drawn by Minecraft as it draws a block in the world, its block entity included: a chest's lid, a lit
 * furnace's face, a banner's pattern.
 *
 * <pre>{@code
 * BlockView furnace = new BlockView(CgBlockState.parse("minecraft:furnace[lit=true,facing=south]"));
 * furnace.block().set(CgBlockState.parse("minecraft:chest[facing=south]"));   // another block, the same view
 * }</pre>
 *
 * <p>Sized by its sheet; the block fills the box's smaller side, centred.</p>
 */
public class BlockView extends PictureView {

    public static final Name NAME = Name.of("blockview");

    private static final StateType<CgBlockState> STATE = StateType.of(CgCodecs.xmap(CgCodecs.STRING,
            CgBlockState::parse, CgBlockState::toString), CgBlockState.class);
    private static final CgBlockState STONE = CgBlockState.parse("minecraft:stone");

    /** {@code .cgui}'s {@code block}: a state as {@code /setblock} takes it, {@code furnace[lit=true]}. */
    public static final State<BlockView, CgBlockState> BLOCK = State.<BlockView, CgBlockState>of("block", STATE, v -> v.block().get(),
            (v, state) -> v.block().set(state), STONE)
            .describedAs("The block, as /setblock takes it: furnace[lit=true], chest{Items:[...]}.");

    public static final WidgetContract<BlockView> CONTRACT = WidgetContracts.register(
            WidgetContract.of(BlockView.class, "blockview").state(BLOCK).build());

    private final Property<CgBlockState> block;

    /** Stone, until its state says otherwise: what a registry builds. */
    public BlockView() {
        this(STONE);
    }

    public BlockView(CgBlockState state) {
        super(NAME);
        block = Property.of(Objects.requireNonNull(state, "state"));
        picture(CgBlockPicture.of(state));
        block.changed.connect((was, now) -> {
            picture(CgBlockPicture.of(now));
            notifyStateChanged();
        });
    }

    /** The block shown. */
    public Property<CgBlockState> block() {
        return block;
    }
}
