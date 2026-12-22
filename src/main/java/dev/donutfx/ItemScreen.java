package dev.donutfx;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import java.util.*;

/** Searchable grid of every item in the game. */
public class ItemScreen extends FlatScreen {
    private List<ItemStack> all, shown;
    private int scroll;
    private String query = "";

    @Override
    protected void init() {
        all = BuiltInRegistries.ITEM.stream().filter(i -> i != Items.AIR).map(ItemStack::new).toList();
        EditBox box = new EditBox(font, 24, 26, width - 130, 16, Component.literal("search"));
        box.setHint(Component.literal("Search items"));
        box.setValue(query);
        box.setResponder(this::filter);
        addRenderableWidget(box);
        setInitialFocus(box);
        button("Back", width - 96, 25, 72, false, () -> minecraft.gui.setScreen(new Menu()));
        filter(query);
    }

    private void filter(String text) {
        query = text;
        String q = text.toLowerCase().trim();
        shown = all.stream().filter(s -> s.getHoverName().getString().toLowerCase().contains(q)).toList();
        scroll = 0;
    }

    private int columns() { return Math.max(1, (width - 48) / 20); }
    private int rows() { return Math.max(1, (height - 72) / 20); }

    private ItemStack at(double x, double y) {
        if (x < 24 || y < 50 || x >= 24 + columns() * 20 || y >= 50 + rows() * 20) return null;
        int index = (scroll + (int) (y - 50) / 20) * columns() + (int) (x - 24) / 20;
        return index < shown.size() ? shown.get(index) : null;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        ItemStack picked = at(e.x(), e.y());
        if (picked != null) {
            Data.stack = picked;
            Data.item = picked.getHoverName().getString();
            minecraft.gui.setScreen(new Menu());
            return true;
        }
        return super.mouseClicked(e, dbl);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double sx, double sy) {
        int max = Math.max(0, (shown.size() + columns() - 1) / columns() - rows());
        scroll = Math.max(0, Math.min(max, scroll - (int) Math.signum(sy)));
        return true;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        Ui.box(g, 16, 16, width - 32, height - 32, Ui.theme().bg());
        for (int i = scroll * columns(), n = 0; i < shown.size() && n < rows() * columns(); i++, n++) {
            int x = 24 + n % columns() * 20, y = 50 + n / columns() * 20;
            Ui.box(g, x, y, 19, 19, Ui.theme().card());
            g.item(shown.get(i), x + 1, y + 1);
        }
        ItemStack hover = at(mx, my);
        if (hover != null) g.text(font, hover.getHoverName().getString(), 24, height - 28, Ui.theme().accent2());
        drawButtons(g, mx, my);
        super.extractRenderState(g, mx, my, delta);
    }
}
