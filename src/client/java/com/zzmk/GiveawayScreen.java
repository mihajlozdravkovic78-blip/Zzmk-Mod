package com.zzmk;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import java.util.*;

public class GiveawayScreen extends Screen {
    private static final String[] TABS = {"Giveaway", "Chat", "Look", "Players"};
    private static int page;
    private record Hit(int x, int y, int w, int h, Runnable run) {}
    private final List<Hit> hits = new ArrayList<>();
    private final long opened = System.currentTimeMillis();
    private GuiGraphics g;
    private int mx, my;

    public GiveawayScreen() { super(Component.literal("Giveaway")); }

    private void box(int x, int y, int w, String key, String def, String hint) {
        EditBox b = new EditBox(font, x, y, w, 18, Component.literal(hint));
        b.setMaxLength(32);
        b.setValue(Zzmk.get(key, def));
        b.setHint(Component.literal(hint));
        b.setResponder(v -> Zzmk.CFG.setProperty(key, v));
        addRenderableWidget(b);
    }

    @Override
    protected void init() {
        int x = width / 2 - 150, y = height / 2 - 105;
        if (page == 0) box(x + 45, y + 137, 255, "prize", "", "Elytra, 50m...");
        if (page == 1) {
            box(x, y + 60, 200, "twitch", "", "Twitch channel name");
            box(x, y + 105, 200, "tiktok", "", "TikTok name (set in TikFinity)");
        }
        if (page == 2) box(x + 50, y + 55, 200, "name", "Zzmk Mod", "Name of your mod");
    }

    private void button(String label, int x, int y, int w, int h, boolean gold, Runnable run) {
        boolean over = mx >= x && mx < x + w && my >= y && my < y + h;
        g.fill(x, y, x + w, y + h, over || gold ? Popup.color() : 0xFF4A4560);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, gold ? Popup.color() : over ? 0xFF3A3352 : 0xFF2B2640);
        if (gold) g.drawString(font, label, x + (w - font.width(label)) / 2, y + (h - 8) / 2, 0xFF1A1424, false);
        else g.drawCenteredString(font, label, x + w / 2, y + (h - 8) / 2, 0xFFFFFFFF);
        hits.add(new Hit(x, y, w, h, run));
    }

    private void set(String key, int value) {
        Zzmk.CFG.setProperty(key, String.valueOf(value));
        Zzmk.save();
    }

    private void cycle(String label, String key, String[] options, int x, int y, int w) {
        int i = Popup.index(key, options.length);
        button(label + ": " + options[i], x, y, w, 18, false, () -> set(key, (i + 1) % options.length));
    }

    private void stepper(String label, String key, int def, int step, int min, int max, int x, int y, boolean time) {
        int v = Zzmk.number(key, def);
        g.drawString(font, label, x, y, 0xFFBBB5D0);
        button("<", x, y + 11, 20, 18, false, () -> set(key, Math.max(min, v - step)));
        g.drawCenteredString(font, time ? String.format("%d:%02d", v / 60, v % 60) : "" + v, x + 72, y + 16, Popup.color());
        button(">", x + 125, y + 11, 20, 18, false, () -> set(key, Math.min(max, v + step)));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        g = graphics; mx = mouseX; my = mouseY;
        hits.clear();
        int x = width / 2 - 150, y = height / 2 - 105, c = Popup.color();
        int grow = Popup.index("anim", 2) == 0 ? (int) Math.max(0, 250 - (System.currentTimeMillis() - opened)) / 10 : 0;
        g.fill(x - 11 + grow, y - 11 + grow, x + 311 - grow, y + 221 - grow, c);
        g.fill(x - 10 + grow, y - 10 + grow, x + 310 - grow, y + 220 - grow, 0xFF221D33);
        g.drawCenteredString(font, Popup.modName().toUpperCase(), width / 2, y - 2, c);
        button("Close", x + 260, y - 7, 44, 16, false, this::onClose);
        for (int i = 0; i < TABS.length; i++) {
            int t = i;
            button(TABS[i], x + i * 76, y + 15, 72, 18, false, () -> { page = t; rebuildWidgets(); });
        }
        g.fill(x + page * 76, y + 33, x + page * 76 + 72, y + 35, c);

        if (page == 0) {
            button((Links.twitch.equals("linked") ? "■ Twitch on" : "□ Twitch off"), x, y + 42, 145, 18, false,
                () -> Links.twitch(Zzmk.get("twitch", "")));
            button(Links.tiktok.startsWith("linked") ? "■ TikTok on" : "□ TikTok off", x + 155, y + 42, 145, 18, false, Links::tiktok);
            String[] modes = new String[GameScreen.GAMES.length + 1];
            modes[0] = "Random";
            System.arraycopy(GameScreen.GAMES, 0, modes, 1, GameScreen.GAMES.length);
            cycle("Game", "mode", modes, x, y + 68, 300);
            stepper("Entry time", "secs", 120, 15, 15, 3600, x, y + 94, true);
            stepper("Max players", "max", 200, 10, 10, 500, x + 155, y + 94, false);
            g.drawString(font, "Prize", x, y + 142, c);
            if (Zzmk.running) {
                button("END NOW (" + Zzmk.ENTRIES.size() + " joined)", x, y + 165, 200, 24, true, () -> Zzmk.endsAt = System.currentTimeMillis());
                button("Cancel", x + 205, y + 165, 95, 24, false, () -> { Zzmk.running = false; Popup.clear(); });
            } else button("START GIVEAWAY", x, y + 165, 300, 24, true, () -> {
                if (Zzmk.get("prize", "").isBlank()) { Zzmk.say("Type a prize first"); return; }
                Zzmk.save();
                Zzmk.start(Zzmk.number("secs", 120));
                Popup.sound(SoundEvents.EXPERIENCE_ORB_PICKUP, 1f);
            });
            button("Last winner", x, y + 195, 96, 18, false, () -> minecraft.keyboardHandler.setClipboard(Zzmk.get("last", "")));
            button("Test run", x + 102, y + 195, 96, 18, false, () -> minecraft.setScreen(new GameScreen(List.of("zzmk",
                "Notch", "jeb_", "Dinnerbone", "Steve", "Alex", "Grumm", "Herobrine"), "a test prize", true)));
            cycle("HUD", "place", Popup.PLACES, x + 204, y + 195, 96);
        } else if (page == 1) {
            g.drawString(font, "Twitch: " + Links.twitch, x, y + 48, 0xFFB983FF);
            button("Link", x + 205, y + 60, 95, 18, false, () -> { Zzmk.save(); Links.twitch(Zzmk.get("twitch", "")); });
            g.drawString(font, "TikTok: " + Links.tiktok, x, y + 93, 0xFF55FFFF);
            button("Link", x + 205, y + 105, 95, 18, false, () -> { Zzmk.save(); Links.tiktok(); });
            g.drawString(font, "Viewers type: !join IngameName", x, y + 140, 0xFF55FF77);
        } else if (page == 2) {
            cycle("GUI color", "color", Popup.COLORS, x + 50, y + 82, 200);
            cycle("Animations", "anim", Popup.ON_OFF, x + 50, y + 106, 200);
            cycle("Sounds", "sound", Popup.ON_OFF, x + 50, y + 130, 200);
            button("Test join pop-up", x + 50, y + 154, 200, 18, false, () -> { if (!Zzmk.running) Popup.add("zzmk"); });
        } else {
            g.drawString(font, "Joined (" + Zzmk.ENTRIES.size() + ")", x, y + 44, c);
            int i = 0;
            for (String n : Zzmk.ENTRIES.values()) {
                if (i == 11) break;
                Heads.draw(g, n, x, y + 56 + i * 12, 10);
                g.drawString(font, n, x + 14, y + 57 + i++ * 12, 0xFFFFFFFF);
            }
            g.drawString(font, "Past winners", x + 155, y + 44, c);
            String[] wins = Zzmk.get("history", "").split(";");
            for (int w = 0; w < wins.length; w++)
                g.drawString(font, font.plainSubstrByWidth(wins[w], 145), x + 155, y + 57 + w * 12, 0xFFFFFFFF);
        }
        super.render(g, mouseX, mouseY, delta);
        if (page == 2) Popup.draw(g);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        for (Hit h : List.copyOf(hits))
            if (e.x() >= h.x() && e.x() < h.x() + h.w() && e.y() >= h.y() && e.y() < h.y() + h.h()) {
                h.run().run();
                return true;
            }
        return super.mouseClicked(e, doubleClick);
    }

    @Override public void onClose() { Zzmk.save(); super.onClose(); }
    @Override public boolean isPauseScreen() { return false; }
}
