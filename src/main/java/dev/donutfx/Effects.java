package dev.donutfx;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayDeque;
import java.util.Random;

public final class Effects {
    private record Pay(String name, double amount) {}
    private static final ArrayDeque<Pay> QUEUE = new ArrayDeque<>();
    private static Pay current;
    private static long start;
    private static boolean boomed;

    static void play(String name, double amount) {
        if (amount >= 1e6) QUEUE.add(new Pay(name, amount));
    }

    static String money(double v) {
        String[] s = {"", "K", "M", "B", "T"};
        int i = 0;
        while (v >= 1000 && i < 4) { v /= 1000; i++; }
        return "$" + (v == Math.floor(v) ? String.valueOf((long) v) : String.format("%.2f", v)) + s[i];
    }

    static void render(GuiGraphicsExtractor ctx) {
        long now = System.currentTimeMillis();
        if (current == null) {
            current = QUEUE.poll();
            if (current == null) return;
            start = now;
            boomed = false;
            sound(SoundEvents.PLAYER_LEVELUP);
        }
        float t = (now - start) / 5000f; // 0..1 over 5 seconds
        if (t >= 1) { current = null; return; }

        int w = ctx.guiWidth(), h = ctx.guiHeight();
        if (current.amount >= 1e9) blackHole(ctx, w / 2, h / 2, t);
        else if (current.amount >= 1e8) planet(ctx, w / 2, h / 2, t);
        else if (current.amount >= 1e7) fireworks(ctx, w, h, t);

        ctx.text(Minecraft.getInstance().font,
            current.name + " paid you " + money(current.amount), 8, 8, 0xFF55FF55);
    }

    private static void fireworks(GuiGraphicsExtractor ctx, int w, int h, float t) {
        int[] colors = {0xFF4060, 0x40E0FF, 0xFFD030, 0x80FF60, 0xD070FF};
        for (int f = 0; f < 7; f++) {
            float p = (t - f * 0.1f) / 0.4f;
            if (p < 0 || p > 1) continue;
            Random r = new Random(f * 97L);
            int x = w / 8 + r.nextInt(w * 3 / 4), y = h / 8 + r.nextInt(h / 2);
            if (p < 0.3f) { dot(ctx, x, y + (h - y) * (1 - p / 0.3f), 3, 0xFFFFFFFF); continue; }
            float e = (p - 0.3f) / 0.7f;
            for (int i = 0; i < 60; i++) {
                double a = i * Math.PI / 30;
                float d = (30 + r.nextInt(40)) * (float) Math.sqrt(e);
                dot(ctx, x + Math.cos(a) * d, y + Math.sin(a) * d + 30 * e * e, 2, argb(1 - e, colors[f % 5]));
            }
        }
        if (!boomed && t > 0.12f) { boomed = true; sound(SoundEvents.FIREWORK_ROCKET_LARGE_BLAST); }
    }

    private static void planet(GuiGraphicsExtractor ctx, int cx, int cy, float t) {
        int rad = Math.min(cx, cy) / 2;
        if (t < 0.4f) {
            int shake = t > 0.25f ? (int) (Math.sin(t * 900) * 4) : 0;
            circle(ctx, cx + shake, cy, rad, 0xFF2060C0);
            circle(ctx, cx + shake - rad / 3, cy - rad / 4, rad / 3, 0xFF30A050);
            circle(ctx, cx + shake + rad / 3, cy + rad / 3, rad / 4, 0xFF30A050);
            return;
        }
        if (!boomed) { boomed = true; sound(SoundEvents.DRAGON_FIREBALL_EXPLODE); }
        float e = (t - 0.4f) / 0.6f;
        ctx.fill(0, 0, cx * 2, cy * 2, argb(Math.max(0, 0.8f - e * 3), 0xFFFFFF));
        Random r = new Random(5);
        for (int i = 0; i < 250; i++) {
            double a = r.nextDouble() * Math.PI * 2;
            double d = r.nextDouble() * rad + e * (50 + r.nextInt(300));
            int color = new int[]{0xFF5010, 0xFFB020, 0x2060C0, 0x30A050}[i % 4];
            dot(ctx, cx + Math.cos(a) * d, cy + Math.sin(a) * d, 2 + r.nextInt(5), argb(1 - e, color));
        }
    }

    private static void blackHole(GuiGraphicsExtractor ctx, int cx, int cy, float t) {
        if (!boomed) { boomed = true; sound(SoundEvents.ENDER_DRAGON_GROWL); }
        float grow = Math.min(1, t * 3) * Math.min(1, (1 - t) * 5);
        ctx.fill(0, 0, cx * 2, cy * 2, argb(0.7f * grow, 0x05000F));
        int rad = (int) (Math.min(cx, cy) / 4 * grow);
        Random r = new Random(9);
        for (int i = 0; i < 500; i++) { // matter spiralling inward
            double fall = (r.nextDouble() + t * 1.5) % 1;
            double d = rad + (1 - fall) * cx;
            double a = r.nextDouble() * Math.PI * 2 + fall * 7 + t * 6;
            int color = i % 3 == 0 ? 0xFFFFFF : i % 3 == 1 ? 0xFF9030 : 0xA060FF;
            dot(ctx, cx + Math.cos(a) * d, cy + Math.sin(a) * d * 0.55, 2, argb(grow * (float) fall, color));
        }
        circle(ctx, cx, cy, rad + 3, argb(grow, 0xFFA040));
        circle(ctx, cx, cy, rad, 0xFF000000);
    }

    private static void circle(GuiGraphicsExtractor ctx, int cx, int cy, int r, int color) {
        for (int y = -r; y <= r; y++) {
            int x = (int) Math.sqrt(r * r - y * y);
            ctx.fill(cx - x, cy + y, cx + x, cy + y + 1, color);
        }
    }

    private static void dot(GuiGraphicsExtractor ctx, double x, double y, int s, int color) {
        ctx.fill((int) x, (int) y, (int) x + s, (int) y + s, color);
    }

    private static int argb(float alpha, int rgb) {
        return ((int) (Math.max(0, Math.min(1, alpha)) * 255) << 24) | rgb;
    }

    private static void sound(SoundEvent s) {
        var p = Minecraft.getInstance().player;
        if (p != null) p.playSound(s, 1f, 1f);
    }
}
