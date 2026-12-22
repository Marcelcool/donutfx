package dev.donutfx;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;

public class DonutFx implements ClientModInitializer {
    private static final String AMOUNT = "\\$\\s?([\\d,]+(?:\\.\\d+)?)\\s?([KMBT]?)";
    // Whole-line matches, so people typing fake payments in chat are ignored.
    private static final Pattern GOT = Pattern.compile("^(\\.?\\w{2,17}) paid you " + AMOUNT + "\\.?$", Pattern.CASE_INSENSITIVE);
    private static final Pattern SENT = Pattern.compile("^You paid (\\.?\\w{2,17}) " + AMOUNT + "(?: \\(.*\\))?\\.?$", Pattern.CASE_INSENSITIVE);
    private static final Path SAVE = FabricLoader.getInstance().getConfigDir().resolve("donutfx.txt");

    private double received, paid;
    private boolean openMenu;

    @Override
    public void onInitializeClient() {
        load();
        Data.load();
        Ui.load();
        Keys.register();
        ClientTickEvents.END_CLIENT_TICK.register(Floating::tick);
        ClientTickEvents.END_CLIENT_TICK.register(Keys::tick);
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            // Wait until the chat box has closed before opening the menu.
            if (openMenu && client.gui.screen() == null) {
                openMenu = false;
                client.gui.setScreen(new Menu());
            }
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) read(message.getString().replaceAll("§.", "").trim());
        });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("donutfx", "effects"), (ctx, tick) -> { Ui.popouts(ctx); Effects.render(ctx); });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> {
            dispatcher.register(literal("donut").executes(c -> { openMenu = true; return 1; }));
            dispatcher.register(literal("paytest")
                .then(argument("amount", StringArgumentType.word()).executes(c -> {
                    String s = StringArgumentType.getString(c, "amount").toUpperCase();
                    Matcher m = Pattern.compile("^(\\d+(?:\\.\\d+)?)([KMBT]?)$").matcher(s);
                    if (!m.matches()) {
                        c.getSource().sendError(Component.literal("Try /paytest 1m, 10m, 100m or 1b"));
                        return 0;
                    }
                    Effects.play("TestPlayer", value(m.group(1), m.group(2)));
                    return 1;
                })));
            dispatcher.register(literal("gamblestats")
                .executes(c -> {
                    c.getSource().sendFeedback(Component.literal("Received " + Effects.money(received)
                        + " | Paid " + Effects.money(paid)
                        + " | Net " + (received < paid ? "-" : "+") + Effects.money(Math.abs(received - paid))));
                    return 1;
                })
                .then(literal("reset").executes(c -> {
                    received = paid = 0;
                    Data.clear();
                    save();
                    c.getSource().sendFeedback(Component.literal("Stats reset"));
                    return 1;
                })));
        });
    }

    private void read(String line) {
        Matcher m = GOT.matcher(line);
        if (m.matches()) {
            double v = value(m.group(2), m.group(3));
            received += v;
            Data.add(v);
            Data.bid(m.group(1), v);
            save();
            Effects.play(m.group(1), v);
            return;
        }
        m = SENT.matcher(line);
        if (m.matches()) {
            double v = value(m.group(2), m.group(3));
            paid += v;
            Data.add(-v);
            save();
        }
    }

    private static double value(String number, String suffix) {
        double v = Double.parseDouble(number.replace(",", ""));
        return v * switch (suffix.toUpperCase()) {
            case "K" -> 1e3; case "M" -> 1e6; case "B" -> 1e9; case "T" -> 1e12; default -> 1;
        };
    }

    private void save() {
        try { Files.writeString(SAVE, received + " " + paid); } catch (Exception ignored) {}
    }

    private void load() {
        try {
            String[] p = Files.readString(SAVE).trim().split(" ");
            received = Double.parseDouble(p[0]);
            paid = Double.parseDouble(p[1]);
        } catch (Exception ignored) {}
    }
}
