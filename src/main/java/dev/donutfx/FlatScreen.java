package dev.donutfx;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import java.util.*;

/** Flat, rounded buttons instead of the vanilla ones. */
abstract class FlatScreen extends Screen {
    private record Btn(String label, int x, int y, int w, boolean active, Runnable action) {}
    private final List<Btn> buttons = new ArrayList<>();

    FlatScreen() { super(Component.literal("Marcels Donut Utilities")); }

    void button(String label, int x, int y, int w, boolean active, Runnable action) {
        buttons.add(new Btn(label, x, y, w, active, action));
    }

    void refresh() { buttons.clear(); rebuildWidgets(); }

    @Override protected void clearWidgets() { buttons.clear(); super.clearWidgets(); }

    void drawButtons(GuiGraphicsExtractor g, int mx, int my) {
        for (Btn b : buttons) {
            boolean hover = mx >= b.x && mx < b.x + b.w && my >= b.y && my < b.y + 18;
            Ui.box(g, b.x, b.y, b.w, 18, b.active ? Ui.theme().accent() : Ui.theme().card());
            if (hover) Ui.box(g, b.x, b.y, b.w, 18, 0x22FFFFFF);
            g.text(font, b.label, b.x + (b.w - font.width(b.label)) / 2, b.y + 5, 0xFFFFFFFF);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        for (Btn b : new ArrayList<>(buttons))
            if (e.button() == InputConstants.MOUSE_BUTTON_LEFT && e.x() >= b.x && e.x() < b.x + b.w && e.y() >= b.y && e.y() < b.y + 18) {
                b.action.run();
                return true;
            }
        return super.mouseClicked(e, dbl);
    }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void removed() { Ui.save(); }
}
