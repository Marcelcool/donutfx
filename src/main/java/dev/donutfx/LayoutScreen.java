package dev.donutfx;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;

/** Drag panels to move them. Drag the corner square, or scroll, to resize. */
public class LayoutScreen extends FlatScreen {
    private int held = -1;
    private boolean resizing;
    private double offX, offY;

    @Override
    protected void init() {
        button("Done", width / 2 - 40, height - 26, 80, true, () -> minecraft.gui.setScreen(new Menu()));
    }

    private int w(int i) { return (int) (Ui.W * Ui.scale(i)); }
    private int h(int i) { return (int) ((i == 3 ? 30 : Ui.H) * Ui.scale(i)); }

    private int at(double x, double y) {
        for (int i = 3; i >= 0; i--)
            if (Ui.popped(i) && x >= Ui.px(i) && x <= Ui.px(i) + w(i) && y >= Ui.py(i) && y <= Ui.py(i) + h(i)) return i;
        return -1;
    }

    private void resize(int i, float s) { Ui.set("s" + i, Math.max(0.5f, Math.min(3f, s))); }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        if (super.mouseClicked(e, dbl)) return true;
        held = at(e.x(), e.y());
        if (held < 0) return false;
        offX = e.x() - Ui.px(held);
        offY = e.y() - Ui.py(held);
        resizing = offX > w(held) - 10 && offY > h(held) - 10;
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (held < 0) return super.mouseDragged(e, dx, dy);
        if (resizing) resize(held, (float) (e.x() - Ui.px(held)) / Ui.W);
        else {
            Ui.set("x" + held, (int) Math.max(0, Math.min(width - 20, e.x() - offX)));
            Ui.set("y" + held, (int) Math.max(0, Math.min(height - 20, e.y() - offY)));
        }
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) { held = -1; return super.mouseReleased(e); }

    @Override
    public boolean mouseScrolled(double x, double y, double sx, double sy) {
        int i = at(x, y);
        if (i >= 0) resize(i, Ui.scale(i) + (float) sy * 0.1f);
        return i >= 0;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        g.text(font, "Drag to move. Corner or scroll to resize.", width / 2 - 110, 8, 0xFFFFFFFF);
        for (int i = 0; i < 4; i++) {
            if (!Ui.popped(i)) continue;
            Ui.popout(g, i);
            g.text(font, Ui.PANELS[i], Ui.px(i), Ui.py(i) - 10, Ui.theme().accent());
            Ui.box(g, Ui.px(i) + w(i) - 8, Ui.py(i) + h(i) - 8, 8, 8, Ui.theme().accent());
        }
        drawButtons(g, mx, my);
        super.extractRenderState(g, mx, my, delta);
    }
}
