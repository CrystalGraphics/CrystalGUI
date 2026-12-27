package com.crystalgui.widget.game;

import java.util.Locale;
import java.util.Objects;

import javax.annotation.Nullable;

import org.joml.Vector2f;

import com.crystalgraphics.mc.entity.CgEntityRef;
import com.crystalgraphics.mc.render.entity.CgEntityPicture;
import com.crystalgraphics.mc.render.entity.CgEntityPose;
import com.crystalgraphics.serialization.CgCodecs;
import com.crystalgui.core.data.Transform2D;
import com.crystalgui.core.property.Property;
import com.crystalgui.style.property.StylePropertyRegistry;
import com.crystalgui.style.property.visual.ObjectFit;
import com.crystalgui.style.StyleGroup;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.contract.State;
import com.crystalgui.ui.contract.StateType;
import com.crystalgui.ui.contract.StateTypes;
import com.crystalgui.ui.contract.WidgetContract;
import com.crystalgui.ui.contract.WidgetContracts;
import com.crystalgui.ui.dom.Attribute;
import com.crystalgui.ui.dom.Name;
import com.crystalgui.ui.dom.UIDocument;
import com.crystalgui.widget.text.UIText;

/**
 * An entity drawn by Minecraft's own renderers, as the inventory draws its player: the player by default, any profile
 * with its skin, a live entity, one made from {@code /summon} data, or a picture of the author's of any entity.
 *
 * <pre>{@code
 * EntityView me = new EntityView();                                          // the player, facing front
 * me.look().set(EntityView.Look.POINTER);                                    // following the pointer, as the inventory's
 * EntityView sheep = new EntityView(CgEntityRef.parse("sheep{Color:2b}"));
 * sheep.pose().set(CgEntityPose.facing(30, 0).walking(0.3f));                // turned 30 degrees, walking
 * sheep.showName().set(true);                                                // its nametag over it
 * }</pre>
 *
 * The author's own picture, for anything the view does not set itself:
 *
 * <pre>{@code
 * CgEntityPicture knight = CgEntityPicture.of(myZombie).hook(equipSword);   // the game's object, changed per draw
 * EntityView view = new EntityView(knight);
 * view.look().set(EntityView.Look.at(20, 10));                               // looking at a point of the view's
 * }</pre>
 *
 * <pre>{@code
 * <entityview entity="sheep{Color:2b}" pose="body 30 walk 0.3" look="pointer" show-name="true"/>
 * entityview.player { object-fit: none; }   // as the game's inventory draws its player: 30 units a block, placed as it is
 * }</pre>
 *
 * <ul>
 *   <li>Sized by its sheet; the entity fills nine tenths of the box's height, centred, and is clipped to the box. With
 *       {@code object-fit: none} it is drawn at its natural size where this version's inventory draws its player, and
 *       follows the pointer from where that inventory measures it: the rule changed in 1.20.2.</li>
 *   <li>{@link #pose} is the author's; {@link #look} writes the angles over it each frame, keeping its walk and swing,
 *       as {@code InventoryScreen.renderEntityInInventoryFollowsMouse} turns the player.</li>
 *   <li>{@link #entity} is what a document saves: a view showing a picture of a gameplay handle or of the game's own
 *       object saves none.</li>
 *   <li>Its nametag is the part {@code name}, as the game draws one: half a block over the head, in Minecraft's font,
 *       white on a quarter-black ground. While it shows, the entity is fitted with that room over it. It shows once the
 *       game has made the entity, so a frame or more after it is set.</li>
 * </ul>
 */
public class EntityView extends PictureView {

    public static final Name NAME = Name.of("entityview");

    /**
     * Where the entity looks, over its pose's angles: nowhere, the pointer, or a point in the view's units from its top
     * left corner.
     */
    public record Look(boolean pointer, float x, float y) {

        /** The pose's own angles. */
        public static final Look NONE = new Look(false, Float.NaN, Float.NaN);
        /** The pointer, as the inventory's player follows it. */
        public static final Look POINTER = new Look(true, Float.NaN, Float.NaN);

        public static Look at(float x, float y) {
            return new Look(false, x, y);
        }

        public boolean none() {
            return !pointer && Float.isNaN(x);
        }

        /** {@code none}, {@code pointer}, or {@code <x> <y>}. */
        public static Look parse(String text) {
            String t = Objects.requireNonNull(text, "text").trim();
            if (t.isEmpty() || t.equals("none")) return NONE;
            if (t.equals("pointer")) return POINTER;
            String[] w = t.split("\\s+");
            if (w.length != 2) throw new IllegalArgumentException("not a look: '" + text + "': none, pointer or <x> <y>");
            return at(Float.parseFloat(w[0]), Float.parseFloat(w[1]));
        }

        @Override
        public String toString() {
            return pointer ? "pointer" : none() ? "none" : String.format(Locale.ROOT, "%s %s", x, y);
        }
    }

    /** A ref as its text: {@code @s}, {@code profile Notch}, {@code entity <uuid>}, or {@code /summon} data. */
    private static final StateType<CgEntityRef> REF = StateType.of(CgCodecs.xmap(CgCodecs.STRING,
            CgEntityRef::parse, CgEntityRef::toString), CgEntityRef.class);
    private static final StateType<CgEntityPose> POSE = StateType.of(CgCodecs.xmap(CgCodecs.STRING,
            CgEntityPose::parse, CgEntityPose::toString), CgEntityPose.class);
    private static final StateType<Look> LOOKING = StateType.of(CgCodecs.xmap(CgCodecs.STRING,
            Look::parse, Look::toString), Look.class);

    /** {@code .cgui}'s {@code entity}: {@code @s}, {@code profile Notch}, or {@code /summon} data, {@code sheep{Color:2b}}. */
    public static final State<EntityView, CgEntityRef> ENTITY = State.<EntityView, CgEntityRef>of("entity", REF,
            EntityView::saved, (v, ref) -> v.entity().set(ref), CgEntityRef.player()).omittedWhen(CgEntityRef.player())
            .describedAs("Who is shown: @s, profile <name>, or /summon data.");
    public static final State<EntityView, CgEntityPose> POSED = State.<EntityView, CgEntityPose>of("pose", POSE,
            v -> v.pose().get(), (v, p) -> v.pose().set(p), CgEntityPose.FRONT).omittedWhen(CgEntityPose.FRONT)
            .describedAs("Its pose: front, or body <deg>, head <yaw> <pitch>, tilt <deg>, walk <speed>, swing <0-1>.");
    public static final State<EntityView, Look> LOOK = State.<EntityView, Look>of("look", LOOKING, v -> v.look().get(),
            (v, l) -> v.look().set(l), Look.NONE).omittedWhen(Look.NONE)
            .describedAs("Where it looks over its pose: none, pointer, or a point <x> <y> of the view's.");
    public static final State<EntityView, Boolean> SHOW_NAME = State.<EntityView, Boolean>of("show-name", StateTypes.BOOL,
            v -> v.showName().get(), (v, on) -> v.showName().set(on), false).omittedWhen(false)
            .describedAs("Whether its nametag shows over it.");

    /** The nametag's part: {@code entityview::part(name)}. */
    public static final String NAME_PART = "name";

    public static final WidgetContract<EntityView> CONTRACT = WidgetContracts.register(
            WidgetContract.of(EntityView.class, "entityview").state(ENTITY).state(POSED).state(LOOK).state(SHOW_NAME).build());

    /** The head's height in the box, as a fraction from its top: vanilla's inventory looks from 25 of its 70 units. */
    private static final float HEAD = 17f / 70f;

    private final Property<CgEntityRef> entity = Property.of(CgEntityRef.player());
    private final Property<CgEntityPose> pose = Property.of(CgEntityPose.FRONT);
    private final Property<Look> look = Property.of(Look.NONE);
    private final Property<Boolean> showName = Property.of(false);
    private final UIText nameTag = new UIText();
    /** The tag's top and glyph height as last placed, and the scratch the picture answers into. */
    private float tagTop = Float.NaN, tagSize = Float.NaN;
    private final float[] tag = new float[2];
    private CgEntityPicture shown;
    /** Set while {@link #show} moves {@link #entity} to the shown picture's ref, so the picture is not made again. */
    private boolean showing;

    @Override
    public Name webDefaultsFor() {
        return NAME;
    }

    public EntityView() {
        this(CgEntityRef.player());
    }

    public EntityView(CgEntityRef ref) {
        this(CgEntityPicture.of(Objects.requireNonNull(ref, "ref")));
    }

    /** A picture of the author's: any source, its hook and scale kept. */
    public EntityView(CgEntityPicture picture) {
        super(NAME);
        show(picture);
        entity.changed.connect((was, now) -> {
            if (!showing && now != null) show(CgEntityPicture.of(now).hook(shown.hook()).scale(shown.scale()));
            notifyStateChanged();
        });
        pose.changed.connect((was, now) -> notifyStateChanged());
        look.changed.connect((was, now) -> notifyStateChanged());
        nameTag.set(Attribute.PART, NAME_PART);
        nameTag.setDisplayed(false);
        nameTag.setHitTest(false);
        attachShadow().append(nameTag);
        showName.changed.connect((was, now) -> notifyStateChanged());
        onConnected(() -> {
            UIDocument document = document();
            if (document != null) document.scheduler().every(this, (dt, self) -> { if (!drive()) self.disconnect(); });
        });
    }

    /** The entity shown, as a document saves it: null while it shows a picture of a handle or an object. */
    public Property<CgEntityRef> entity() {
        return entity;
    }

    /** Shows {@code picture}, the author's; {@link #entity} follows its ref. */
    public EntityView show(CgEntityPicture picture) {
        shown = Objects.requireNonNull(picture, "picture");
        picture(picture);
        showing = true;
        try {
            entity.set(picture.ref());
        } finally {
            showing = false;
        }
        return this;
    }

    /** The picture shown: the author's, or one made from {@link #entity}. */
    public CgEntityPicture entityPicture() {
        return shown;
    }

    /** Its pose, the author's: {@link #look} writes its angles over it each frame while it looks anywhere. */
    public Property<CgEntityPose> pose() {
        return pose;
    }

    /** Where it looks over its pose. */
    public Property<Look> look() {
        return look;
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

    // The game's tag: its ground a unit over its glyphs (an eighth of their height), and only written when it moves
    private void placeTag(float top, float size) {
        if (top == tagTop && size == tagSize) return;
        tagTop = top;
        tagSize = size;
        StyleGroup.inlinePipeline(nameTag.getStyle().getLayoutGroup(), l -> l.top(top - size / 8f));
        StyleGroup.inlinePipeline(nameTag.getStyle().getGeneralGroup(), g -> g.fontSize(size));
    }

    private CgEntityRef saved() {
        CgEntityRef ref = entity.get();
        return ref != null ? ref : CgEntityRef.player();
    }

    // Each frame: its nametag, its fit from the sheet, and the pose with the look's angles over it
    private boolean drive() {
        CgEntityPicture picture = shown;
        boolean named = Boolean.TRUE.equals(showName.get());
        picture.nameRoom(named);
        String name = named ? picture.name() : null;
        nameTag.setDisplayed(name != null && !name.isEmpty());
        if (name != null && !name.equals(nameTag.text())) nameTag.setText(name);
        UIDocument document = document();
        Box box = box();
        if (document == null || box == null) return true;
        if (nameTag.isDisplayed() && picture.nameTag(box.height(), tag)) placeTag(tag[0], tag[1]);
        boolean natural = computedStyle().get(StylePropertyRegistry.OBJECT_FIT) == ObjectFit.NONE;
        picture.inventory(natural);
        CgEntityPose base = pose.get() == null ? CgEntityPose.FRONT : pose.get();
        Look l = look.get() == null ? Look.NONE : look.get();
        if (l.none()) {
            picture.pose(base);
            return true;
        }
        float tx, ty;
        if (l.pointer()) {
            Vector2f local = Transform2D.apply(box.worldToLocal(), document.input().pointer().x(), document.input().pointer().y());
            tx = local.x;
            ty = local.y;
        } else {
            tx = l.x();
            ty = l.y();
        }
        // Measured from where this version's inventory measures it, or from the fitted entity's head
        float from = natural ? CgEntityPicture.inventoryLookY(box.height()) : box.height() * HEAD;
        picture.pose(base.following(tx - box.width() / 2f, ty - from));
        return true;
    }
}
