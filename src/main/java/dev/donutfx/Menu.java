package dev.donutfx;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.*;

public class Menu extends Screen {
    private static int tab;
    private static String itemText = "", secondsText = "60";
    private EditBox first, second;

    Menu() { super(Component.literal("Donut Pay FX")); }

    @Override
    protected void init() {
        String[] names = {"Twitch chat", "Profit chart", "Auction"};
        for (int i = 0; i < 3; i++) {
            int n = i;
            button(names[i], width / 2 - 153 + i * 103, 8, 100, () -> { tab = n; rebuildWidgets(); });
        }
        int y = height - 28, x = width / 2 - 150;
        if (tab == 0) {
            first = box(x, y, 150, "channel name", Twitch.channel);
            button("Connect", x + 155, y, 70, () -> Twitch.connect(first.getValue()));
            button("Disconnect", x + 230, y, 70, Twitch::disconnect);
        } else if (tab == 2) {
            first = box(x, y, 130, "item", itemText);
            second = box(x + 135, y, 40, "secs", secondsText);
            button("Start", x + 180, y, 60, () -> {
                int secs;
                try { secs = Math.max(5, Math.min(3600, Integer.parseInt(second.getValue().trim()))); }
                catch (NumberFormatException e) { secs = 60; }
                itemText = Data.item = first.getValue();
                secondsText = String.valueOf(secs);
                Data.bids.clear();
                Data.endsAt = System.currentTimeMillis() + secs * 1000L;
            });
            button("Stop", x + 245, y, 55, () -> Data.endsAt = 0);
        }
    }

    private void button(String label, int x, int y, int w, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> action.run()).bounds(x, y, w, 20).build());
    }

    private EditBox box(int x, int y, int w, String hint, String value) {
        EditBox b = new EditBox(font, x, y, w, 20, Component.literal(hint));
        b.setHint(Component.literal(hint));
        b.setValue(value);
        return addRenderableWidget(b);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        int left = width / 2 - 153, right = width / 2 + 153, top = 34, bottom = height - 34;
        g.fill(left, top, right, bottom, 0xD0101018);
        super.extractRenderState(g, mouseX, mouseY, delta);
        if (tab == 0) chat(g, left + 6, top + 6, bottom - 6);
        else if (tab == 1) chart(g, left + 10, top + 30, right - 10, bottom - 10);
        else auction(g, left + 8, top + 8, bottom);
    }

    private void chat(GuiGraphicsExtractor g, int x, int top, int bottom) {
        int y = bottom - 9;
        for (int i = Twitch.lines.size() - 1; i >= 0 && y >= top; i--, y -= 11)
            g.text(font, font.plainSubstrByWidth(Twitch.lines.get(i), 294), x, y, 0xFFFFFFFF);
    }

    private void chart(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2) {
        double total = 0, min = 0, max = 0;
        double[] points = new double[Data.history.size() + 1];
        for (int i = 1; i < points.length; i++) {
            points[i] = total += Data.history.get(i - 1);
            min = Math.min(min, total);
            max = Math.max(max, total);
        }
        String label = (total >= 0 ? "Won +" : "Lost -") + Effects.money(Math.abs(total));
        g.text(font, label, x1, y1 - 20, total >= 0 ? 0xFF55FF55 : 0xFFFF5555);
        double range = Math.max(1, max - min);
        int zero = y2 - (int) ((0 - min) / range * (y2 - y1));
        g.fill(x1, zero, x2, zero + 1, 0xFF777777);
        if (points.length < 2) { g.text(font, "No payments yet", x1, y1, 0xFFAAAAAA); return; }
        int width = x2 - x1, prev = zero;
        for (int px = 0; px < width; px++) {
            double v = points[(int) ((long) px * (points.length - 1) / (width - 1))];
            int y = y2 - (int) ((v - min) / range * (y2 - y1));
            g.fill(x1 + px, Math.min(prev, y), x1 + px + 1, Math.max(prev, y) + 2, v >= 0 ? 0xFF55FF55 : 0xFFFF5555);
            prev = y;
        }
    }

    private void auction(GuiGraphicsExtractor g, int x, int y, int bottom) {
        long left = Math.max(0, (Data.endsAt - System.currentTimeMillis() + 999) / 1000);
        g.text(font, Data.running() ? Data.item + " - " + left + "s left" : "Auction closed. Payments made while open count as bids.", x, y, 0xFFFFD030);
        var sorted = new ArrayList<>(Data.bids.entrySet());
        sorted.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));
        int rank = 1;
        for (var e : sorted) {
            y += 12;
            if (y > bottom - 12) break;
            g.text(font, rank++ + ". " + e.getKey() + "  " + Effects.money(e.getValue()), x, y, 0xFFFFFFFF);
        }
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
