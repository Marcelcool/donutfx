package dev.donutfx;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import java.util.*;
import java.util.function.Consumer;

public class Menu extends FlatScreen {
    private static int tab;
    private static String seconds = "60";
    private final List<int[]> fields = new ArrayList<>();

    private int waiting = -1;

    private int left() { return 16; }
    private int top() { return 16; }
    private int wide() { return width - 32; }
    private int tall() { return height - 32; }

    @Override
    protected void init() {
        fields.clear();
        int left = left() + 8, inner = wide() - 16, y = top() + tall() - 48;
        String[] tabs = {"Chat", "Chart", "Auction", "Text", "Style", "Keys"};
        int step = inner / 6;
        for (int i = 0; i < 6; i++) {
            int n = i;
            button(tabs[i], left + i * step, top() + 22, step - 3, tab == i, () -> { tab = n; waiting = -1; refresh(); });
        }
        if (tab == 0) {
            EditBox c = field(left, y, inner - 160, "channel name", Twitch.channel, s -> {});
            button("Connect", left + inner - 154, y, 74, false, () -> Twitch.connect(c.getValue()));
            button("Disconnect", left + inner - 76, y, 76, false, Twitch::disconnect);
        } else if (tab == 2) {
            button(Data.stack.isEmpty() ? "Pick item..." : font.plainSubstrByWidth(Data.item, inner - 170), left, y, inner - 160, false, () -> minecraft.gui.setScreen(new ItemScreen()));
            field(left + inner - 154, y, 44, "secs", seconds, s -> seconds = s);
            button("Start", left + inner - 104, y, 52, false, () -> {
                int secs;
                try { secs = Math.max(5, Math.min(3600, Integer.parseInt(seconds.trim()))); }
                catch (NumberFormatException e) { secs = 60; }
                Ui.set("on2", 1);
                Ui.set("hidden", 0);
                Data.bids.clear();
                Data.endsAt = System.currentTimeMillis() + secs * 1000L;
            });
            button("Stop", left + inner - 48, y, 48, false, () -> Data.endsAt = 0);
        } else if (tab == 3) {
            field(left, y, inner - 74, "your text ( | starts a new line)", Ui.P.getProperty("text", ""), s -> Ui.set("text", s));
            button("Color", left + inner - 68, y, 68, false, () -> Ui.set("color", (int) Ui.num("color", 0) + 1));
        } else if (tab == 4) {
            for (int i = 0; i < Ui.THEMES.length; i++) {
                int n = i;
                button(Ui.THEMES[i].name(), left + 20, top() + 52 + i * 20, 130,
                    Ui.theme() == Ui.THEMES[i], () -> { Ui.set("theme", n); refresh(); });
            }
            boolean lite = Effects.lite();
            button(lite ? "Low lag: ON" : "Low lag: OFF", left + 160, top() + 52, 100, lite, () -> { Ui.set("lite", lite ? 0 : 1); refresh(); });
        } else if (tab == 5) {
            for (int i = 0; i < 3; i++) {
                int n = i;
                String key = waiting == i ? "Press a key..." : Keys.ALL[i].getTranslatedKeyMessage().getString();
                button(Keys.NAMES[i] + ": " + key, left + 10, top() + 56 + i * 24, Math.min(230, inner - 90),
                    waiting == i, () -> { waiting = n; refresh(); });
            }
        }
        if (tab < 4) {
            boolean on = Ui.popped(tab);
            button(on ? "Popped out" : "Pop out", left, y + 24, 90, on, () -> { Ui.set("on" + tab, on ? 0 : 1); Ui.set("hidden", 0); refresh(); });
        }
        button("Edit layout", left + inner - 90, y + 24, 90, false, () -> minecraft.gui.setScreen(new LayoutScreen()));
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (waiting >= 0) {
            // Escape clears the binding.
            Keys.bind(waiting, e.key() == InputConstants.KEY_ESCAPE ? InputConstants.UNKNOWN : InputConstants.getKey(e));
            waiting = -1;
            refresh();
            return true;
        }
        if (!(getFocused() instanceof EditBox) && Keys.ALL[0].matches(e)) {
            onClose();
            return true;
        }
        return super.keyPressed(e);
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
        int left = left(), top = top(), w = wide(), h = tall();
        Ui.box(g, left, top, w, h, theme.bg());
        String name = "Marcels Donut Utilities";
        g.text(font, name, left + (w - font.width(name)) / 2, top + 8, theme.accent2());
        g.fill(left + 8, top + 44, left + w - 8, top + 45, theme.accent());
        if (theme.snow() != 0) { // snow, embers, confetti or sprinkles
            long t = System.currentTimeMillis() / 40;
            for (int i = 0; i < 60; i++) {
                int x = left + 4 + (i * 83) % (w - 8), y = top + 46 + (int) ((t / (1 + i % 3) + i * 47) % Math.max(1, h - 50));
                g.fill(x, y, x + 2, y + 2, theme.snow());
            }
        }
        int themeIndex = java.util.Arrays.asList(Ui.THEMES).indexOf(theme);
        int artSpace = themeIndex == 0 ? 0 : 76;
        int cardW = w - 16 - artSpace, cardH = h - 102;
        if (tab < 4) {
            Ui.box(g, left + 8, top + 50, cardW, cardH, theme.card());
            Ui.content(g, tab, left + 14, top + 56, cardW - 12, cardH - 12);
        }
        if (artSpace > 0) Art.draw(g, themeIndex, left + w - 8 - artSpace / 2, top + 50 + cardH / 2, 6);
        for (int[] f : fields) Ui.box(g, f[0], f[1], f[2], 18, theme.card());
        drawButtons(g, mx, my);
        super.extractRenderState(g, mx, my, delta);
    }
}
