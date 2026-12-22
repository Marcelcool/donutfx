package dev.donutfx;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import java.util.*;
import java.util.function.Consumer;

public class Menu extends FlatScreen {
    private static int tab;
    private static String item = "", seconds = "60";
    private final List<int[]> fields = new ArrayList<>();

    @Override
    protected void init() {
        fields.clear();
        int left = width / 2 - 155, y = height / 2 + 62;
        String[] tabs = {"Chat", "Chart", "Auction", "Text", "Style"};
        for (int i = 0; i < 5; i++) {
            int n = i;
            button(tabs[i], left + 5 + i * 60, height / 2 - 86, 58, tab == i, () -> { tab = n; refresh(); });
        }
        if (tab == 0) {
            EditBox c = field(left + 8, y, 144, "channel name", Twitch.channel, s -> {});
            button("Connect", left + 158, y, 70, false, () -> Twitch.connect(c.getValue()));
            button("Disconnect", left + 232, y, 70, false, Twitch::disconnect);
        } else if (tab == 2) {
            field(left + 8, y, 144, "item", item, s -> item = s);
            field(left + 158, y, 40, "secs", seconds, s -> seconds = s);
            button("Start", left + 204, y, 48, false, () -> {
                int secs;
                try { secs = Math.max(5, Math.min(3600, Integer.parseInt(seconds.trim()))); }
                catch (NumberFormatException e) { secs = 60; }
                Data.item = item;
                Data.bids.clear();
                Data.endsAt = System.currentTimeMillis() + secs * 1000L;
            });
            button("Stop", left + 256, y, 46, false, () -> Data.endsAt = 0);
        } else if (tab == 3) {
            field(left + 8, y, 224, "your text ( | starts a new line)", Ui.P.getProperty("text", ""), s -> Ui.set("text", s));
            button("Color", left + 236, y, 66, false, () -> Ui.set("color", (int) Ui.num("color", 0) + 1));
        } else if (tab == 4) {
            for (int i = 0; i < Ui.THEMES.length; i++) {
                int n = i;
                button(Ui.THEMES[i].name(), left + 90, height / 2 - 56 + i * 24, 130,
                    Ui.theme() == Ui.THEMES[i], () -> { Ui.set("theme", n); refresh(); });
            }
        }
        if (tab < 4) {
            boolean on = Ui.popped(tab);
            button(on ? "Popped out" : "Pop out", left + 8, y + 24, 90, on, () -> { Ui.set("on" + tab, on ? 0 : 1); refresh(); });
        }
        button("Edit layout", left + 212, y + 24, 90, false, () -> minecraft.gui.setScreen(new LayoutScreen()));
    }

    private EditBox field(int x, int y, int w, String hint, String value, Consumer<String> change) {
        EditBox b = new EditBox(font, x + 5, y + 5, w - 8, 12, Component.literal(hint));
        b.setBordered(false);
        b.setMaxLength(100);
        b.setHint(Component.literal(hint));
        b.setValue(value);
        b.setResponder(change);
        fields.add(new int[]{x, y, w});
        return addRenderableWidget(b);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        var theme = Ui.theme();
        int left = width / 2 - 155, top = height / 2 - 92;
        Ui.box(g, left, top, 310, 202, theme.bg());
        g.fill(left + 8, top + 28, left + 302, top + 29, theme.accent());
        if (theme.snow() != 0) { // snow, embers, confetti or sprinkles
            long t = System.currentTimeMillis() / 40;
            for (int i = 0; i < 35; i++) {
                int x = left + 4 + (i * 83) % 300, y = top + 30 + (int) ((t / (1 + i % 3) + i * 47) % 168);
                g.fill(x, y, x + 2, y + 2, theme.snow());
            }
        }
        if (tab < 4) {
            Ui.box(g, left + 8, top + 34, 294, 114, theme.card());
            Ui.content(g, tab, left + 14, top + 40, 282, 102);
        }
        for (int[] f : fields) Ui.box(g, f[0], f[1], f[2], 18, theme.card());
        drawButtons(g, mx, my);
        super.extractRenderState(g, mx, my, delta);
    }
}
