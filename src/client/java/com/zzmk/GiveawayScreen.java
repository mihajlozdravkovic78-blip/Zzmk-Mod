package com.zzmk;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.*;

public class GiveawayScreen extends Screen {
    private static final String[] TABS = {"Giveaway", "Style", "Players"};
    private static int page;
    private final long opened = System.currentTimeMillis();
    private EditBox minutes, prize;

    public GiveawayScreen() { super(Component.literal("Giveaway")); }

    private EditBox box(int x, int y, int w, String key, String def, String hint) {
        EditBox b = new EditBox(font, x, y, w, 20, Component.literal(hint));
        b.setMaxLength(32);
        b.setValue(Zzmk.get(key, def));
        b.setHint(Component.literal(hint));
        b.setResponder(v -> Zzmk.CFG.setProperty(key, v));
        return addRenderableWidget(b);
    }

    private void button(String label, int x, int y, int w, Runnable r) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> r.run()).bounds(x, y, w, 20).build());
    }

    private void cycle(String label, String key, String[] options, int x, int y) {
        int i = Popup.index(key, options.length);
        button(label + ": " + options[i], x, y, 200, () -> {
            Zzmk.CFG.setProperty(key, String.valueOf((i + 1) % options.length));
            Zzmk.save();
            rebuildWidgets();
        });
    }

    @Override
    protected void init() {
        int x = width / 2 - 150, y = height / 2 - 100;
        for (int i = 0; i < TABS.length; i++) {
            int t = i;
            button(TABS[i], x + i * 101, y + 18, 98, () -> { page = t; rebuildWidgets(); });
        }
        if (page == 0) {
            EditBox twitch = box(x, y + 45, 200, "twitch", "", "Twitch channel name");
            button("Link Twitch", x + 205, y + 45, 95, () -> { Zzmk.save(); Links.twitch(twitch.getValue()); });
            box(x, y + 80, 200, "tiktok", "", "TikTok name (set in TikFinity)");
            button("Link TikTok", x + 205, y + 80, 95, () -> { Zzmk.save(); Links.tiktok(); });
            minutes = box(x + 100, y + 115, 40, "minutes", "2", "min");
            prize = box(x, y + 150, 190, "prize", "", "Prize: 50m, Elytra...");
            button("★ START ★", x + 195, y + 150, 105, this::begin);
            button("+1 minute", x, y + 175, 98, () -> {
                if (Zzmk.running) { Zzmk.endsAt += 60000; Zzmk.total += 60000; }
            });
            button("End now", x + 101, y + 175, 98, () -> Zzmk.endsAt = System.currentTimeMillis());
            button("Cancel", x + 202, y + 175, 98, () -> { Zzmk.running = false; Popup.clear(); });
        } else if (page == 1) {
            box(x + 50, y + 55, 200, "name", "Zzmk Mod", "Name of your mod");
            cycle("GUI color", "color", Popup.COLORS, x + 50, y + 80);
            cycle("Card position", "place", Popup.PLACES, x + 50, y + 105);
            cycle("Animations", "anim", Popup.ON_OFF, x + 50, y + 130);
            cycle("Sounds", "sound", Popup.ON_OFF, x + 50, y + 155);
            button("Test join pop-up", x + 50, y + 180, 200, () -> { if (!Zzmk.running) Popup.add("zzmk"); });
        } else {
            button("Copy last winner", x, y + 175, 147, () -> {
                String last = Zzmk.get("last", "");
                if (!last.isEmpty()) minecraft.keyboardHandler.setClipboard(last);
            });
            button("Draw again", x + 153, y + 175, 147, () -> {
                if (!Zzmk.running && !Zzmk.ENTRIES.isEmpty())
                    minecraft.setScreen(new GameScreen(new ArrayList<>(Zzmk.ENTRIES.values()), Zzmk.get("prize", "a prize")));
            });
        }
    }

    private void begin() {
        try {
            int m = Integer.parseInt(minutes.getValue().trim());
            if (m < 1 || m > 180) throw new NumberFormatException();
            if (prize.getValue().isBlank()) { Zzmk.say("Type a prize first"); return; }
            Zzmk.save();
            Zzmk.start(m);
        } catch (NumberFormatException e) { Zzmk.say("Minutes must be 1 to 180"); }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        int x = width / 2 - 150, y = height / 2 - 100, c = Popup.color();
        int grow = Popup.index("anim", 2) == 0 ? (int) Math.max(0, 250 - (System.currentTimeMillis() - opened)) / 10 : 0;
        g.fill(x - 12 + grow, y - 12 + grow, x + 312 - grow, y + 212 - grow, c);
        g.fillGradient(x - 10 + grow, y - 10 + grow, x + 310 - grow, y + 210 - grow, 0xF52A1B4D, 0xF50B0B18);
        g.drawCenteredString(font, "✦ " + Popup.modName() + " ✦", width / 2, y, c);
        g.fill(x + page * 101, y + 40, x + page * 101 + 98, y + 42, c);
        if (page == 0) {
            g.drawString(font, "Twitch: " + Links.twitch, x, y + 68, 0xFFB983FF);
            g.drawString(font, "TikTok: " + Links.tiktok, x, y + 103, 0xFF55FFFF);
            g.drawString(font, "Minutes to join:", x, y + 121, 0xFFFFFFFF);
            g.drawString(font, "Joined: " + Zzmk.ENTRIES.size(), x + 200, y + 121, 0xFFFFD700);
            g.drawString(font, Zzmk.running ? "Giveaway is LIVE" : "Viewers type: !join IngameName", x, y + 138, 0xFF55FF77);
        } else if (page == 2) {
            g.drawString(font, "Joined (" + Zzmk.ENTRIES.size() + ")", x, y + 50, c);
            int i = 0;
            for (String n : Zzmk.ENTRIES.values()) {
                if (i == 10) break;
                g.drawString(font, ++i + ". " + n, x, y + 52 + i * 11, 0xFFFFFFFF);
            }
            g.drawString(font, "Past winners", x + 155, y + 50, 0xFFFFD700);
            String[] wins = Zzmk.get("history", "").split(";");
            for (int w = 0; w < wins.length; w++)
                g.drawString(font, font.plainSubstrByWidth(wins[w], 145), x + 155, y + 63 + w * 11, 0xFFFFFFFF);
        }
        super.render(g, mx, my, delta);
        if (page == 1) Popup.draw(g);
    }

    @Override public void onClose() { Zzmk.save(); super.onClose(); }
    @Override public boolean isPauseScreen() { return false; }
}
