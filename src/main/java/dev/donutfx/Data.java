package dev.donutfx;

import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.*;
import java.util.*;

/** Payment history for the chart, plus the current auction. */
public final class Data {
    static final List<Double> history = new ArrayList<>(); // signed amounts
    static final Map<String, Double> bids = new LinkedHashMap<>();
    static String item = "";
    static long endsAt;
    static net.minecraft.world.item.ItemStack stack = net.minecraft.world.item.ItemStack.EMPTY;
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("donutfx-history.txt");

    static void load() {
        try { for (String s : Files.readAllLines(FILE)) history.add(Double.parseDouble(s)); }
        catch (Exception ignored) {}
    }

    static void add(double amount) {
        history.add(amount);
        try { Files.writeString(FILE, amount + "\n", StandardOpenOption.CREATE, StandardOpenOption.APPEND); }
        catch (Exception ignored) {}
    }

    static void clear() {
        history.clear();
        try { Files.deleteIfExists(FILE); } catch (Exception ignored) {}
    }

    static boolean running() { return System.currentTimeMillis() < endsAt; }

    static void bid(String name, double amount) {
        if (running()) bids.merge(name, amount, Double::sum);
    }
}
