package com.crystalgui.app.gamegallery;

import com.crystalgui.app.gallery.GalleryChecks;
import com.crystalgui.app.gallery.GalleryKit;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import javax.annotation.Nullable;

import org.joml.Vector2f;

import com.crystalgraphics.mc.entity.CgEntityData;
import com.crystalgraphics.mc.entity.CgEntityHook;
import com.crystalgraphics.mc.entity.CgEntityRef;
import com.crystalgraphics.mc.render.entity.CgEntityPicture;
import com.crystalgraphics.mc.render.entity.CgEntityPictures;
import com.crystalgraphics.mc.render.entity.CgEntityPose;
import com.crystalgraphics.platform.CgPlatform;
import com.crystalgui.app.gallery.GalleryChecks.Result;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.game.PictureView;

/**
 * NR4's entities: the player following the pointer as the inventory's does, a sheep turning on a turntable, and a few
 * mobs made from their data, each posed (NR22); the player's picture carries a hook that counts its draws.
 */
final class EntitiesPage extends UIElement {

    private static final int SETTLE = 300;
    /** Degrees a second the turntable turns. */
    private static final float SPIN = 60;

    @Nullable
    private static volatile EntitiesPage shown;

    final List<PictureView> views = new ArrayList<>();
    /** The player picture's hook: how often it ran before and after a draw. Render thread writes, the checks read. */
    final AtomicInteger before = new AtomicInteger(), after = new AtomicInteger();
    private final CgEntityPicture player = CgEntityPicture.of(CgEntityRef.player()).hook(new CgEntityHook() {
        @Override
        public void before(Object entity, float partialTick) {
            before.incrementAndGet();
        }

        @Override
        public void after(Object entity) {
            after.incrementAndGet();
        }
    });
    private final CgEntityPicture turntable = CgEntityPicture.of(CgEntityRef.of(CgEntityData.parse("minecraft:sheep{Color:2b}")))
            .scale(120);
    private float spin;
    /** The skeleton's swing, played as a mob's attack: six ticks of swing, then a rest, again. */
    private final CgEntityPicture swinger = CgEntityPicture.of(CgEntityRef.of(CgEntityData.parse("minecraft:skeleton")));
    private static final CgEntityPose SWINGER = CgEntityPose.facing(-30, 0);
    private static final float SWING_SECONDS = 6 / 20f, SWING_EVERY = 1.5f;
    private float swingClock;

    EntitiesPage() {
        addClass("gallery-page");
        PictureView me = view(player);
        me.addClass("gallery-entity-large");
        PictureView sheep = view(turntable);
        sheep.addClass("gallery-entity-large");
        UIElement live = GalleryKit.card("Living pictures", "Posed every frame from Java, drawn by Minecraft");
        live.append(GalleryKit.row("gallery-tiles",
                GalleryKit.fullTile(me, "You", "Looking at the pointer, as the inventory's player does"),
                GalleryKit.fullTile(sheep, "A turntable", "CgEntityPose.facing, turned 60 degrees a second")));
        UIElement mobs = GalleryKit.card("Made from their data", "Never added to the world, each posed: walking, its head "
                + "turned past its body, an arm swinging");
        UIElement row = GalleryKit.element("gallery-tiles");
        row.append(mob("minecraft:zombie", "Zombie, walking", CgEntityPose.facing(-30, 0).walking(0.4f)));
        row.append(mob("minecraft:villager", "Villager, looking aside", CgEntityPose.FRONT.body(-30).head(20, 10)));
        row.append(GalleryKit.fullTile(view(swinger.pose(SWINGER.swinging(0f))), "Skeleton, swinging", "minecraft:skeleton"));
        mobs.append(row);
        append(GalleryKit.header(GalleryPage.ENTITIES), live, mobs);
        onConnected(() -> {
            shown = this;
            if (document() != null) document().scheduler().every(this, dt -> {
                follow(me);
                spin = (spin + SPIN * dt) % 360;
                turntable.pose(CgEntityPose.facing(spin - 180, 0));
                swingClock = (swingClock + dt) % SWING_EVERY;
                swinger.pose(SWINGER.swinging(Math.min(1f, swingClock / SWING_SECONDS) % 1f));
            });
        });
    }

    private UIElement mob(String id, String title, CgEntityPose pose) {
        return GalleryKit.fullTile(view(CgEntityPicture.of(CgEntityRef.of(CgEntityData.parse(id))).pose(pose)), title, id);
    }

    private PictureView view(CgEntityPicture picture) {
        PictureView v = new PictureView(picture);
        v.addClass("gallery-entity");
        views.add(v);
        return v;
    }

    // The pointer from the middle of the player's view, as the inventory measures it from its own box
    private void follow(PictureView me) {
        Box box = me.box();
        if (box == null || document() == null) return;
        Vector2f local = me.toLocal(document().input().pointer().x(), document().input().pointer().y());
        player.pose(CgEntityPose.followingPointer(local.x - box.width() / 2, local.y - box.height() / 2));
    }

    /** NR4's claims on this page. */
    static void checks() {
        GalleryChecks.add("entities.drawn", GalleryPage.ENTITIES.id(), "The player and every mob draw by Minecraft's renderers",
                frame -> {
                    String absent = CgPlatform.get(CgEntityPictures.HOST).absent();
                    if (absent != null) return Result.skip(absent);
                    EntitiesPage p = shown;
                    if (p == null) return frame < SETTLE ? null : Result.fail("the page never showed");
                    // Every view whose entity exists: the harness has no player, so its "You" has none
                    int drawn = 0, made = 0;
                    for (PictureView v : p.views) {
                        if (((CgEntityPicture) v.picture()).entity() == null) continue;
                        made++;
                        if (v.paintedVersion() > 0) drawn++;
                    }
                    if (made > 0 && drawn == made) return Result.pass(drawn + " drawn by frame " + frame);
                    return frame < SETTLE ? null : Result.fail(drawn + " of " + made + " made drawn, of " + p.views.size());
                });
        GalleryChecks.add("entities.hook", GalleryPage.ENTITIES.id(), "An entity picture's hook runs around each of its draws",
                frame -> {
                    String absent = CgPlatform.get(CgEntityPictures.HOST).absent();
                    if (absent != null) return Result.skip(absent);
                    EntitiesPage p = shown;
                    if (p == null) return frame < SETTLE ? null : Result.fail("the page never showed");
                    int b = p.before.get(), a = p.after.get();
                    // A draw may be under way on the render thread: before leads after by at most one
                    if (b > 0 && (b == a || b == a + 1)) return Result.pass(a + " draws hooked by frame " + frame);
                    return frame < SETTLE ? null : Result.fail("before ran " + b + " times, after " + a);
                });
    }
}
