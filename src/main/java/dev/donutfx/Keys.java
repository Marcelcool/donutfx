package dev.donutfx;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

public final class Keys {
    static final String[] NAMES = {"Open menu", "Show/hide pop-outs", "Edit layout"};
    static final KeyMapping[] ALL = new KeyMapping[3];

    static void register() {
        ALL[0] = make("menu", InputConstants.KEY_O);
        ALL[1] = make("popouts", InputConstants.UNKNOWN.getValue());
        ALL[2] = make("layout", InputConstants.UNKNOWN.getValue());
    }

    private static KeyMapping make(String id, int code) {
        return KeyMappingHelper.registerKeyMapping(new KeyMapping("key.donutfx." + id,
            InputConstants.Type.KEYBOARD, code, KeyMapping.Category.MISC));
    }

    static void bind(int i, InputConstants.Key key) {
        ALL[i].setKey(key);
        KeyMapping.resetMapping();
        Minecraft.getInstance().options.save();
    }

    static void tick(Minecraft client) {
        while (ALL[0].consumeClick()) client.gui.setScreen(new Menu());
        while (ALL[1].consumeClick()) Ui.set("hidden", Ui.num("hidden", 0) == 1 ? 0 : 1);
        while (ALL[2].consumeClick()) client.gui.setScreen(new LayoutScreen());
    }
}
