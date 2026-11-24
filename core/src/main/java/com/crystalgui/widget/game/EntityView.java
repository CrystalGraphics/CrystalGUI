package com.crystalgui.widget.game;

import java.util.Objects;

import javax.annotation.Nullable;

import org.joml.Vector2f;

import com.crystalgraphics.mc.entity.CgEntityRef;
import com.crystalgraphics.mc.render.entity.CgEntityPicture;
import com.crystalgraphics.mc.render.entity.CgEntityPose;
import com.crystalgui.core.data.Transform2D;
import com.crystalgraphics.serialization.CgCodecs;
import com.crystalgui.ui.contract.State;
import com.crystalgui.ui.contract.StateType;
import com.crystalgui.ui.contract.StateTypes;
import com.crystalgui.ui.contract.WidgetContract;
import com.crystalgui.ui.contract.WidgetContracts;
import com.crystalgui.core.property.Property;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.DrawableFit;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.widget.text.UIText;

/**
 * An entity drawn by Minecraft's own renderers, as the inventory draws its player: the player by default, any profile
 * with its skin, a live entity, or one made from {@code /summon} data.
 *
 * <pre>{@code
 * EntityView me = new EntityView();                                          // the player, facing front
 * me.look().set(true);                                                       // following the pointer, as the inventory's
 * EntityView sheep = new EntityView(CgEntityRef.of(CgEntityData.parse("sheep{Color:2b}")));
 * sheep.turn().set(30f);                                                     // turned 30 degrees
 * sheep.showName().set(true);                                                // its nametag over it
 * }</pre>
 *
 * <pre>{@code
 * entityview.player { object-fit: none; }   // as the game's inventory draws its player: 30 units a block, placed as it is
 * }</pre>
 *
 * <ul>
 *   <li>Sized by its sheet; the entity fills nine tenths of the box's height, centred, and is clipped to the box. With
 *       {@code object-fit: none} it is drawn at its natural size where this version's inventory draws its player, and
 *       follows the pointer from where that inventory measures it: the rule changed in 1.20.2.</li>
 *   <li>Following the pointer, it turns toward where the pointer is relative to its head, as
 *       {@code InventoryScreen.renderEntityInInventoryFollowsMouse} turns the player; {@link #turn} is then ignored.</li>
 *   <li>Its nametag is the part {@code name}, styled as the game's: white on a quarter-black ground, at the box's top.
 *       It shows once the game has made the entity, so a frame or more after it is set.</li>
 * </ul>
 */
public class EntityView extends PictureView {

    public static final Name NAME = Name.of("entityview");

    /** A ref as its text: {@code @s}, {@code profile Notch}, {@code entity <uuid>}, or {@code /summon} data. */
    private static final StateType<CgEntityRef> REF = StateType.of(CgCodecs.xmap(CgCodecs.STRING,
            CgEntityRef::parse, CgEntityRef::toString), CgEntityRef.class);

    /** {@code .cgui}'s {@code entity}: {@code @s}, {@code profile Notch}, or {@code /summon} data, {@code sheep{Color:2b}}. */
    public static final State<EntityView, CgEntityRef> ENTITY = State.<EntityView, CgEntityRef>of("entity", REF, v -> v.entity().get(),
            (v, ref) -> v.entity().set(ref), CgEntityRef.player()).omittedWhen(CgEntityRef.player())
            .describedAs("Who is shown: @s, profile <name>, or /summon data.");
    public static final State<EntityView, Boolean> LOOK = State.<EntityView, Boolean>of("look", StateTypes.BOOL, v -> v.look().get(),
            (v, on) -> v.look().set(on), false).omittedWhen(false)
            .describedAs("Whether it follows the pointer, as the inventory's player does.");
    public static final State<EntityView, Float> TURN = State.<EntityView, Float>of("turn", StateTypes.FLOAT, v -> v.turn().get(),
            (v, deg) -> v.turn().set(deg), 0f).omittedWhen(0f)
            .describedAs("Its turn in degrees while it does not follow the pointer.");
    public static final State<EntityView, Boolean> SHOW_NAME = State.<EntityView, Boolean>of("show-name", StateTypes.BOOL,
            v -> v.showName().get(), (v, on) -> v.showName().set(on), false).omittedWhen(false)
            .describedAs("Whether its nametag shows over it.");

    /** The nametag's part: {@code entityview::part(name)}. */
    public static final String NAME_PART = "name";

    public static final WidgetContract<EntityView> CONTRACT = WidgetContracts.register(
            WidgetContract.of(EntityView.class, "entityview").state(ENTITY).state(LOOK).state(TURN).state(SHOW_NAME).build());

    /** The head's height in the box, as a fraction from its top: vanilla's inventory looks from 25 of its 70 units. */
    private static final float HEAD = 17f / 70f;

    private final Property<CgEntityRef> entity = Property.of(CgEntityRef.player());
    private final Property<Boolean> look = Property.of(false);
    private final Property<Float> turn = Property.of(0f);
    private final Property<Boolean> showName = Property.of(false);
    private final UIText nameTag = new UIText();
    private CgEntityPicture picture;

    public EntityView() {
        this(CgEntityRef.player());
    }

    public EntityView(CgEntityRef ref) {
        super(NAME);
        entity.set(Objects.requireNonNull(ref, "ref"));
        picture = CgEntityPicture.of(ref);
        picture(picture);
        entity.changed.connect((was, now) -> {
            picture = CgEntityPicture.of(now);
            picture(picture);
            notifyStateChanged();
        });
        look.changed.connect((was, now) -> notifyStateChanged());
        turn.changed.connect((was, now) -> notifyStateChanged());
        nameTag.set(Attribute.PART, NAME_PART);
        nameTag.setDisplayed(false);
        nameTag.setHitTest(false);
        attachShadow().append(nameTag);
        showName.changed.connect((was, now) -> notifyStateChanged());
        onConnected(() -> {
            UIDocument document = document();
            if (document != null) document.animation().every(this, dt -> pose());
        });
    }

    /** The entity shown. */
    public Property<CgEntityRef> entity() {
        return entity;
    }

    /** Whether it follows the pointer, as the inventory's player does. */
    public Property<Boolean> look() {
        return look;
    }

    /** Its body's turn in degrees, clockwise seen from above, while it does not follow the pointer. */
    public Property<Float> turn() {
        return turn;
    }

    /** Whether its nametag shows over it: its name as the game names it, once the game has made it. */
    public Property<Boolean> showName() {
        return showName;
    }

    /** The nametag's text while it shows; null while hidden. */
    @Nullable
    public String nameTag() {
        return nameTag.isDisplayed() ? nameTag.text() : null;
    }

    // Each frame: its nametag, its fit from the sheet, the pose taken from the pointer, or the turn
    private boolean pose() {
        String name = Boolean.TRUE.equals(showName.get()) ? picture.name() : null;
        nameTag.setDisplayed(name != null && !name.isEmpty());
        if (name != null && !name.equals(nameTag.text())) nameTag.setText(name);
        UIDocument document = document();
        Box box = box();
        if (document == null || box == null) return true;
        boolean natural = computedStyle().get(StylePropertyRegistry.OBJECT_FIT) == DrawableFit.NONE;
        picture.inventory(natural);
        if (Boolean.TRUE.equals(look.get())) {
            Vector2f local = Transform2D.apply(box.worldToLocal(), document.input().pointer().x(), document.input().pointer().y());
            // Measured from where this version's inventory measures it, or from the fitted entity's head
            float from = natural ? CgEntityPicture.inventoryLookY(box.height()) : box.height() * HEAD;
            picture.pose(CgEntityPose.followingPointer(local.x - box.width() / 2f, local.y - from));
        } else {
            Float yaw = turn.get();
            picture.pose(CgEntityPose.facing(yaw == null ? 0f : yaw, 0f));
        }
        return true;
    }
}
