package dev.donutfx;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Themes, saved settings and the four panels (chat, chart, auction, text). */
public final class Ui {
    record Theme(String name, int bg, int card, int accent, int accent2, int snow) {}
    static final Theme[] THEMES = {
        new Theme("Midnight", 0xF0111318, 0xFF1D2028, 0xFF5B8CFF, 0xFF8FE3FF, 0),
        new Theme("Christmas", 0xF00E1F17, 0xFF173225, 0xFFD6333F, 0xFF4CC46A, 0xCCFFFFFF),
        new Theme("Halloween", 0xF0120B18, 0xFF22162C, 0xFFFF7A18, 0xFFA45CFF, 0x99FF7A18),
        new Theme("Easter", 0xF0232135, 0xFF322F4A, 0xFFE58FBF, 0xFF8FDDB5, 0x99FFE27A),
        new Theme("Donut", 0xF0241519, 0xFF3A222A, 0xFFFF6FAE, 0xFFF2B866, 0xCC7FE0FF)
    };
    static final String[] PANELS = {"Chat", "Chart", "Auction", "Text"};
    static final int W = 180, H = 100;
    static final Properties P = new Properties();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("donutfx-ui.properties");

    static void load() {
        try (Reader r = Files.newBufferedReader(FILE)) { P.load(r); } catch (IOException ignored) {}
    }
    static void save() {
        try (Writer w = Files.newBufferedWriter(FILE)) { P.store(w, null); } catch (IOException ignored) {}
    }
    static float num(String key, float fallback) {
        try { return Float.parseFloat(P.getProperty(key)); } catch (Exception e) { return fallback; }
    }
    static void set(String key, Object value) { P.setProperty(key, String.valueOf(value)); }

    static Theme theme() { return THEMES[Math.floorMod((int) num("theme", 0), THEMES.length)]; }
    static boolean popped(int i) { return num("on" + i, 0) == 1; }
    static int px(int i) { return (int) num("x" + i, 8 + (i % 2) * 190); }
    static int py(int i) { return (int) num("y" + i, 24 + (i / 2) * 110); }
    static float scale(int i) { return num("s" + i, 1); }

    static void popouts(GuiGraphicsExtractor g) {
        var screen = Minecraft.getInstance().gui.screen();
        if (screen instanceof Menu || screen instanceof LayoutScreen || num("hidden", 0) == 1) return;
        for (int i = 0; i < 4; i++) if (popped(i)) popout(g, i);
    }

    static void popout(GuiGraphicsExtractor g, int i) {
        g.pose().pushMatrix();
        g.pose().translate(px(i), py(i));
        g.pose().scale(scale(i), scale(i));
        if (i == 3) text(g, 0, 0);
        else {
            box(g, 0, 0, W, H, theme().bg);
            g.fill(2, 0, W - 2, 2, theme().accent);
            content(g, i, 6, 7, W - 12, H - 12);
        }
        g.pose().popMatrix();
    }

    /** A rectangle with softened corners. */
    static void box(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        g.fill(x + 2, y, x + w - 2, y + h, color);
        g.fill(x, y + 2, x + 2, y + h - 2, color);
        g.fill(x + w - 2, y + 2, x + w, y + h - 2, color);
    }

    static void content(GuiGraphicsExtractor g, int i, int x, int y, int w, int h) {
        if (i == 0) chat(g, x, y, w, h);
        else if (i == 1) chart(g, x, y, w, h);
        else if (i == 2) auction(g, x, y, w, h);
        else text(g, x, y);
    }

    static void text(GuiGraphicsExtractor g, int x, int y) {
        Font font = Minecraft.getInstance().font;
        int color = new int[]{0xFFFFFFFF, theme().accent, theme().accent2, 0xFFFFE066}[Math.floorMod((int) num("color", 0), 4)];
        for (String line : P.getProperty("text", "").split("\\|")) {
            g.text(font, line, x, y, color);
            y += 11;
        }
    }

    private static void chat(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        Font font = Minecraft.getInstance().font;
        int line = y + h - 9;
        if (Twitch.lines.isEmpty()) g.text(font, "Not connected", x, y, 0xFF9AA0AA);
        for (int i = Twitch.lines.size() - 1; i >= 0 && line >= y; i--, line -= 11)
            g.text(font, font.plainSubstrByWidth(Twitch.lines.get(i), w), x, line, 0xFFFFFFFF);
    }

    private static void chart(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        double total = 0, min = 0, max = 0;
        double[] pts = new double[Data.history.size() + 1];
        for (int i = 1; i < pts.length; i++) {
            pts[i] = total += Data.history.get(i - 1);
            min = Math.min(min, total);
            max = Math.max(max, total);
        }
        int up = 0xFF4ADE80, down = 0xFFF87171;
        g.text(Minecraft.getInstance().font, (total >= 0 ? "Won +" : "Lost -") + Effects.money(Math.abs(total)),
            x, y, total >= 0 ? up : down);
        int top = y + 14, bottom = y + h - 2;
        double range = Math.max(1, max - min);
        int zero = bottom - (int) (-min / range * (bottom - top)), prev = zero;
        g.fill(x, zero, x + w, zero + 1, 0x55FFFFFF);
        if (pts.length < 2) return;
        for (int i = 0; i < w; i++) {
            double v = pts[(int) ((long) i * (pts.length - 1) / (w - 1))];
            int py = bottom - (int) ((v - min) / range * (bottom - top));
            g.fill(x + i, Math.min(py, zero), x + i + 1, Math.max(py, zero), v >= 0 ? 0x334ADE80 : 0x33F87171);
            g.fill(x + i, Math.min(prev, py), x + i + 1, Math.max(prev, py) + 2, v >= 0 ? up : down);
            prev = py;
        }
    }

    private static void auction(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        Font font = Minecraft.getInstance().font;
        long left = Math.max(0, (Data.endsAt - System.currentTimeMillis() + 999) / 1000);
        String title = Data.running() ? Data.item + "  " + left + "s" : "Auction closed";
        if (!Data.stack.isEmpty()) g.item(Data.stack, x, y - 4);
        g.text(font, font.plainSubstrByWidth(title, w - 20), x + 20, y, theme().accent2);
        var top = Data.bids.entrySet().stream().max(Map.Entry.comparingByValue()).orElse(null);
        String leader = top == null ? "No bids yet" : (Data.running() ? "Highest: " : "Winner: ")
            + top.getKey() + "  " + Effects.money(top.getValue());
        g.text(font, font.plainSubstrByWidth(leader, w), x, y + 14, 0xFFFFE066);
        var sorted = new ArrayList<>(Data.bids.entrySet());
        sorted.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));
        int rank = 1, line = y + 28;
        for (var e : sorted) {
            if (line > y + h - 9) break;
            g.text(font, rank++ + ". " + e.getKey(), x, line, 0xFFFFFFFF);
            String amount = Effects.money(e.getValue());
            g.text(font, amount, x + w - font.width(amount), line, theme().accent);
            line += 12;
        }
    }
}
