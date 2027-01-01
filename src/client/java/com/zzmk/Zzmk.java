package com.zzmk;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.resources.Identifier;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

public class Zzmk implements ClientModInitializer {
    public static final Properties CFG = new Properties();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("zzmk.properties");
    private static final Pattern JOIN = Pattern.compile("(?i)^\\s*!\\s*join\\s+\\(?([A-Za-z0-9_]{3,16})\\)?(\\s.*)?$");
    /** chat account -> Minecraft name */
    public static final Map<String, String> ENTRIES = new LinkedHashMap<>();
    public static boolean running;
    public static long endsAt, total;

    public static String get(String k, String def) { return CFG.getProperty(k, def); }

    public static int number(String k, int def) {
        try { return Integer.parseInt(get(k, "" + def)); } catch (NumberFormatException e) { return def; }
    }

    public static void save() {
        try (Writer w = Files.newBufferedWriter(FILE)) { CFG.store(w, "Zzmk"); } catch (IOException ignored) {}
    }

    public static void start(int seconds) {
        ENTRIES.clear();
        Popup.clear();
        total = seconds * 1000L;
        running = true;
        endsAt = System.currentTimeMillis() + seconds * 1000L;
        say("Giveaway started! Type !join YourName in chat");
    }

    public static void chat(String user, String msg) {
        Minecraft.getInstance().execute(() -> {
            if (!running || System.currentTimeMillis() > endsAt && !ENTRIES.isEmpty()) return;
            Matcher m = JOIN.matcher(msg);
            if (!m.matches()) return;
            String name = m.group(1);
            if (ENTRIES.values().stream().anyMatch(name::equalsIgnoreCase)) return;
            if (ENTRIES.size() >= number("max", 200)) return;
            if (ENTRIES.putIfAbsent(user, name) == null) Popup.add(name);
        });
    }

    public static void say(String text) {
        var p = Minecraft.getInstance().player;
        if (p != null) p.displayClientMessage(Component.literal("[" + Popup.modName() + "] " + text), false);
    }

    public static void announce(String winner, String prize) {
        var old = new ArrayList<>(List.of((winner + " - " + prize.replace(";", ",") + ";" + get("history", "")).split(";")));
        CFG.setProperty("history", String.join(";", old.subList(0, Math.min(8, old.size()))));
        CFG.setProperty("last", winner);
        save();
        Popup.sound(net.minecraft.sounds.SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1f);
        var p = Minecraft.getInstance().player;
        if (p == null) return;
        p.displayClientMessage(Component.literal("[" + Popup.modName() + "] " + winner + " won " + prize + "!  [CLICK TO COPY NAME]")
            .withStyle(s -> s.withColor(0xFFD700).withClickEvent(new ClickEvent.CopyToClipboard(winner))), false);
    }

    @Override
    public void onInitializeClient() {
        try (Reader r = Files.newBufferedReader(FILE)) { CFG.load(r); } catch (IOException ignored) {}
        KeyMapping key = KeyBindingHelper.registerKeyBinding(new KeyMapping("Open Zzmk Giveaway",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, KeyMapping.Category.MISC));
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("zzmk", "popup"), (g, delta) -> Popup.draw(g));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (key.consumeClick()) mc.setScreen(new GiveawayScreen());
            if (running && System.currentTimeMillis() >= endsAt && !ENTRIES.isEmpty() && mc.player != null) {
                running = false;
                mc.setScreen(new GameScreen(new ArrayList<>(ENTRIES.values()), get("prize", "a prize"), false));
            }
        });
    }
}
