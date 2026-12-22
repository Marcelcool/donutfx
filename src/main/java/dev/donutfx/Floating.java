package dev.donutfx;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.item.ItemEntity;

/** A client-only item that floats in front of you during an auction. Only you can see it. */
final class Floating {
    private static ItemEntity entity;

    static void tick(Minecraft client) {
        if (client.level == null || client.player == null || !Data.running() || Data.stack.isEmpty()) {
            if (entity != null) entity.discard();
            entity = null;
            return;
        }
        var look = client.player.getViewVector(1f);
        var pos = client.player.getEyePosition().add(look.x * 2, look.y * 2 - 0.35, look.z * 2);
        if (entity == null || entity.isRemoved() || entity.level() != client.level) {
            entity = new ItemEntity(client.level, pos.x, pos.y, pos.z, Data.stack.copy(), 0, 0, 0);
            entity.setId(-731900);
            entity.setNoGravity(true);
            entity.noPhysics = true;
            client.level.addEntity(entity);
        }
        entity.setDeltaMovement(0, 0, 0);
        entity.setPos(pos.x, pos.y, pos.z);
    }
}
