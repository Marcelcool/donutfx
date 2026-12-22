package dev.donutfx;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;
import java.util.Map;

/** Client-only auction display: the item stays put, with text above it that faces you. */
final class Floating {
    private static ItemEntity item;
    private static final ArmorStand[] lines = new ArmorStand[3];
    private static Vec3 anchor;
    private static long auction;

    static void tick(Minecraft client) {
        if (client.level == null || client.player == null || !Data.running() || Data.stack.isEmpty()) {
            clear();
            return;
        }
        // New auction or new world: place the display where you are now.
        if (item == null || item.isRemoved() || item.level() != client.level || auction != Data.endsAt) {
            clear();
            auction = Data.endsAt;
            var look = client.player.getViewVector(1f);
            var flat = new Vec3(look.x, 0, look.z).normalize().scale(2.5);
            anchor = client.player.position().add(flat.x, 1.0, flat.z);

            item = new ItemEntity(client.level, anchor.x, anchor.y, anchor.z, Data.stack.copy(), 0, 0, 0);
            item.setId(-731900);
            item.setNoGravity(true);
            item.noPhysics = true;
            client.level.addEntity(item);

            for (int i = 0; i < 3; i++) {
                // Invisible name tag holder that can't be clicked.
                lines[i] = new ArmorStand(client.level, anchor.x, anchor.y, anchor.z) {
                    @Override public boolean isPickable() { return false; }
                };
                lines[i].setId(-731901 - i);
                lines[i].setInvisible(true);
                lines[i].setNoGravity(true);
                lines[i].noPhysics = true;
                lines[i].setCustomNameVisible(true);
                client.level.addEntity(lines[i]);
            }
        }
        item.setDeltaMovement(0, 0, 0);
        item.setPos(anchor.x, anchor.y, anchor.z);

        var top = Data.bids.entrySet().stream().max(Map.Entry.comparingByValue()).orElse(null);
        String[] text = {Data.item, "HIGHEST BID",
            top == null ? "No bids yet" : top.getKey() + "  " + Effects.money(top.getValue())};
        int[] colors = {0xFFFFFF, 0xFFD030, 0x55FF55};
        for (int i = 0; i < 3; i++) {
            int color = colors[i];
            lines[i].setCustomName(Component.literal(text[i]).withStyle(s -> s.withColor(color)));
            // A name tag draws about 2.5 blocks above an armor stand's feet.
            lines[i].setDeltaMovement(0, 0, 0);
            lines[i].setPos(anchor.x, anchor.y + 1.25 - i * 0.27 - 2.48, anchor.z);
        }
    }

    private static void clear() {
        if (item != null) item.discard();
        item = null;
        for (int i = 0; i < 3; i++) {
            if (lines[i] != null) lines[i].discard();
            lines[i] = null;
        }
    }
}
