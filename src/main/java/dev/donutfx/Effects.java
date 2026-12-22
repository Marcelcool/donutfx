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
        int[] colors = {Ui.theme().accent() & 0xFFFFFF, Ui.theme().accent2() & 0xFFFFFF, 0xFFD030, 0xFFFFFF, 0x40E0FF};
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
            int shake = t > 0.28f ? (int) (Math.sin(t * 900) * 4) : 0;
            globe(ctx, cx + shake, cy, rad, t);
            return;
        }
        if (!boomed) { boomed = true; sound(SoundEvents.DRAGON_FIREBALL_EXPLODE); }
        float e = (t - 0.4f) / 0.6f;
        ctx.fill(0, 0, cx * 2, cy * 2, argb(Math.max(0, 0.8f - e * 3), 0xFFFFFF));
        for (int i = 0; i < 240; i++) { // shockwave ring
            double a = i * Math.PI / 120, d = rad + e * cx * 1.4;
            dot(ctx, cx + Math.cos(a) * d, cy + Math.sin(a) * d * 0.35, 3, argb(1 - e, 0xFFE0A0));
        }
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
        float grow = Math.min(1, t * 3) * Math.min(1, (1 - t) * 7);
        ctx.fill(0, 0, cx * 2, cy * 2, argb(0.85f * grow, 0x030008));
        int rad = Math.max(1, (int) (Math.min(cx, cy) / 4f * grow));
        Random r = new Random(9);
        for (int i = 0; i < (lite() ? 70 : 220); i++) { // stars being stretched and swallowed
            double fall = (r.nextDouble() + t * 1.3) % 1, a = r.nextDouble() * Math.PI * 2 + fall * fall * 3;
            double d = rad * 1.3 + (1 - fall) * (1 - fall) * cx * 1.3;
            for (int k = 0; k < (lite() ? 2 : 4); k++)
                dot(ctx, cx + Math.cos(a - k * 0.03) * (d + k * fall * 5), cy + Math.sin(a - k * 0.03) * (d + k * fall * 5),
                    1, argb(grow * (float) fall / (k + 1), 0xBFD8FF));
        }
        for (int i = 14; i > 0; i -= lite() ? 3 : 1) circle(ctx, cx, cy, rad + i * 2, argb(0.05f * grow, 0xFF7A20));
        disk(ctx, cx, cy, rad, t, grow, false); // far side
        for (int i = 0; i < 260; i += lite() ? 2 : 1) { // light from the far side bent over and under
            double a = i * Math.PI / 130;
            for (int k = 0; k < 7; k += lite() ? 2 : 1) {
                double d = rad + 3 + k * (Math.sin(a) < 0 ? 2.2 : 0.8);
                dot(ctx, cx + Math.cos(a) * d, cy + Math.sin(a) * d, 2,
                    argb(grow * (1 - k / 7f) * 0.8f, k < 2 ? 0xFFF4D0 : k < 4 ? 0xFFA030 : 0xC0401A));
            }
        }
        circle(ctx, cx, cy, rad + 2, argb(grow, 0xFFE8B0)); // photon ring
        circle(ctx, cx, cy, rad, 0xFF000000);
        disk(ctx, cx, cy, rad, t, grow, true); // near side crosses in front
        if (t > 0.86f) ctx.fill(0, 0, cx * 2, cy * 2, argb(1 - Math.abs(t - 0.93f) / 0.07f, 0xFFFFFF));
    }

    static boolean lite() { return Ui.num("lite", 1) == 1; }

    private static void disk(GuiGraphicsExtractor ctx, int cx, int cy, int rad, float t, float grow, boolean front) {
        Random r = new Random(21);
        for (int i = 0; i < (lite() ? 450 : 1400); i++) {
            double depth = r.nextDouble(), d = rad * (1.35 + depth * depth * 2.2);
            double a = r.nextDouble() * Math.PI * 2 + t * 22 / (1 + depth * 3);
            if ((Math.sin(a) > 0) != front) continue;
            int color = depth < 0.2 ? 0xFFF8E0 : depth < 0.45 ? 0xFFC050 : depth < 0.7 ? 0xFF7018 : 0x902878;
            float light = (float) (0.65 - 0.35 * Math.cos(a)) * grow; // one side is brighter
            for (int k = 0; k < (lite() ? 1 : 3); k++)
                dot(ctx, cx + Math.cos(a - k * 0.05) * d, cy + Math.sin(a - k * 0.05) * d * 0.22, 2,
                    argb(light / (k * 0.7f + 1), color));
        }
    }

    /** Shaded, spinning planet with continents, ice caps, atmosphere and growing cracks. */
    private static void globe(GuiGraphicsExtractor ctx, int cx, int cy, int r, float t) {
        for (int i = 8; i > 0; i--) circle(ctx, cx, cy, r + i, argb(0.07f, 0x60B0FF));
        float crack = Math.max(0, (t - 0.2f) / 0.2f);
        int size = lite() ? 4 : 2;
        for (int y = -r; y < r; y += size) {
            for (int x = -r; x < r; x += size) {
                double nx = (double) x / r, ny = (double) y / r, d = nx * nx + ny * ny;
                if (d > 1) continue;
                double nz = Math.sqrt(1 - d);
                double lon = Math.atan2(nx, nz) + t * 3, lat = Math.asin(ny);
                double land = Math.sin(lon * 3 + Math.sin(lat * 4)) + Math.sin(lat * 5 + lon * 2)
                    + 0.5 * Math.sin(lon * 9) * Math.sin(lat * 11);
                int rgb = Math.abs(ny) > 0.85 ? 0xE8F4FF : land > 0.9 ? 0x8A7A45 : land > 0.3 ? 0x2F9048 : 0x1D5CB8;
                double light = 0.15 + 0.85 * Math.max(0, -0.5 * nx - 0.5 * ny + 0.7 * nz);
                if (Math.abs(Math.sin(lon * 5 + Math.sin(lat * 7) * 2)) < crack * 0.2) { rgb = 0xFF7010; light = 1; }
                int shaded = ((int) (((rgb >> 16) & 255) * light) << 16)
                    | ((int) (((rgb >> 8) & 255) * light) << 8) | (int) ((rgb & 255) * light);
                ctx.fill(cx + x, cy + y, cx + x + size, cy + y + size, 0xFF000000 | shaded);
            }
        }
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
