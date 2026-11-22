package com.crystalgui.app.gamegallery;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import org.joml.Vector2f;

import com.crystalgraphics.mc.entity.CgEntityData;
import com.crystalgraphics.mc.entity.CgEntityRef;
import com.crystalgraphics.mc.render.entity.CgEntityPicture;
import com.crystalgraphics.mc.render.entity.CgEntityPictures;
import com.crystalgraphics.mc.render.entity.CgEntityPose;
import com.crystalgraphics.platform.CgPlatform;
import com.crystalgui.app.gamegallery.GalleryChecks.Result;
import com.crystalgui.ui.box.Box;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.game.PictureView;
import com.crystalgui.widget.text.UIText;

/**
 * NR4's entities: the player following the pointer as the inventory's does, a sheep turning on a turntable, and a few
 * mobs made from their data.
 */
final class EntitiesPage extends UIElement {

    private static final int SETTLE = 300;
    /** Degrees a second the turntable turns. */
    private static final float SPIN = 60;

    @Nullable
    private static volatile EntitiesPage shown;

    final List<PictureView> views = new ArrayList<>();
    private final CgEntityPicture player = CgEntityPicture.of(CgEntityRef.player());
    private final CgEntityPicture turntable = CgEntityPicture.of(CgEntityRef.of(CgEntityData.parse("minecraft:sheep{Color:2b}")));
    private float spin;

    EntitiesPage() {
        addClass("gg-section");
        UIElement row = new UIElement();
        row.addClass("gg-row");
        append(row);
        PictureView me = view(player);
        row.append(me, view(turntable));
        for (String data : new String[] {"minecraft:zombie", "minecraft:villager", "minecraft:creeper"}) {
            row.append(view(CgEntityPicture.of(CgEntityRef.of(CgEntityData.parse(data))).pose(CgEntityPose.facing(-30, 0))));
        }
        append(new UIText("Entities as Minecraft's renderers draw them (CgEntityPicture): you, looking at the pointer as the "
                + "inventory's player does (CgEntityPose.followingPointer), a sheep on a turntable, and mobs made from "
                + "their data, never added to the world. Before 1.19.4 Minecraft turns a model only toward a pointer, so "
                + "the turntable stops at about 60 degrees."));
        onConnected(() -> {
            shown = this;
            if (document() != null) document().animation().every(this, dt -> {
                follow(me);
                spin = (spin + SPIN * dt) % 360;
                turntable.pose(CgEntityPose.facing(spin - 180, 0));
                return true;
            });
        });
    }

    private PictureView view(CgEntityPicture picture) {
        PictureView v = new PictureView(picture);
        v.addClass("gg-entity");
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
                    int drawn = 0;
                    for (PictureView v : p.views) {
                        if (v.paintedVersion() > 0) drawn++;
                    }
                    if (drawn == p.views.size()) return Result.pass(drawn + " drawn by frame " + frame);
                    return frame < SETTLE ? null : Result.fail(drawn + " of " + p.views.size() + " drawn");
                });
    }
}
