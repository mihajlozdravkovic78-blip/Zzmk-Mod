package com.zzmk;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import java.util.*;

/** Live giveaway card with timer and sliding join names. */
public class Popup {
    public static final String[] COLORS = {"Gold", "Purple", "Red", "Green", "Blue", "Pink", "Aqua", "Orange", "Rainbow"};
    private static final int[] RGB = {0xFFF5C451, 0xFFB366FF, 0xFFFF5555, 0xFF55FF77, 0xFF4C9BFF, 0xFFFF66C4, 0xFF44EEFF, 0xFFFF9933};
    public static final String[] PLACES = {"Top Right", "Top Left", "Bottom Right", "Bottom Left", "Top"};
    public static final String[] ON_OFF = {"On", "Off"};
    private record Item(String name, int number, long time) {}
    private static final List<Item> ITEMS = new ArrayList<>();
    private static long shownSince;
    private static int tests;

    public static String modName() { return Zzmk.get("name", "Zzmk Mod"); }

    public static int index(String key, int size) {
        try { return Math.floorMod(Integer.parseInt(Zzmk.get(key, "0")), size); }
        catch (NumberFormatException e) { return 0; }
    }

    public static int color() {
        int i = index("color", COLORS.length);
        if (i < RGB.length) return RGB[i];
        return 0xFF000000 | java.awt.Color.HSBtoRGB(System.currentTimeMillis() % 4000 / 4000f, 0.65f, 1f);
    }

    public static void sound(SoundEvent s, float pitch) {
        if (index("sound", 2) == 0) Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(s, pitch));
    }

    public static void clear() { ITEMS.clear(); tests = 0; }

    public static void add(String name) {
        int n = Zzmk.running ? Zzmk.ENTRIES.size() : ++tests;
        ITEMS.add(0, new Item(name, n, System.currentTimeMillis()));
        if (ITEMS.size() > 4) ITEMS.remove(4);
        sound(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.4f);
    }

    public static void draw(GuiGraphics g) {
        long now = System.currentTimeMillis();
        if (!Zzmk.running) ITEMS.removeIf(i -> now - i.time() > 5000);
        if (!Zzmk.running && ITEMS.isEmpty()) { shownSince = 0; return; }
        if (shownSince == 0) shownSince = now;
        var font = Minecraft.getInstance().font;
        int place = index("place", PLACES.length), w = g.guiWidth(), h = g.guiHeight(), c = color();
        boolean anim = index("anim", 2) == 0, right = place == 0 || place == 2, bottom = place == 2 || place == 3;
        int x = right ? w - 156 : place == 4 ? w / 2 - 75 : 6;
        int y = bottom ? h - 150 : 6;
        if (anim && now - shownSince < 300) x += (int) ((300 - (now - shownSince)) / 2) * (right ? 1 : -1);

        g.fill(x - 1, y - 1, x + 151, y + 69, c);
        g.fill(x, y, x + 150, y + 68, 0xF0150F26);
        String title = Zzmk.get("prize", "PRIZE").toUpperCase() + " GIVEAWAY";
        g.drawCenteredString(font, font.plainSubstrByWidth(title, 144), x + 75, y + 4, 0xFFFFD700);

        long left = Zzmk.running ? Math.max(0, Zzmk.endsAt - now) : 0;
        boolean blink = anim && now / 500 % 2 == 0;
        g.fill(x + 6, y + 19, x + 10, y + 23, blink ? 0xFF2A7A3A : 0xFF55FF77);
        g.drawString(font, Zzmk.running ? "ENTRIES OPEN" : "PREVIEW", x + 14, y + 17, 0xFFFFFFFF);
        String time = String.format("%d:%02d", left / 60000, left / 1000 % 60);
        g.pose().pushMatrix();
        g.pose().translate(x + 144 - font.width(time) * 1.5f, y + 15);
        g.pose().scale(1.5f, 1.5f);
        g.drawString(font, time, 0, 0, left > 0 && left < 10000 && blink ? 0xFFFF5555 : 0xFFFFD700);
        g.pose().popMatrix();

        int bar = Zzmk.total > 0 ? (int) Math.min(138, 138 * left / Zzmk.total) : 0;
        g.fill(x + 6, y + 30, x + 144, y + 34, 0xFF332B4A);
        g.fill(x + 6, y + 30, x + 6 + bar, y + 34, 0xFFFFC21A);
        if (anim && bar > 8) {
            int shine = (int) (now / 12 % bar);
            g.fill(x + 6 + shine, y + 30, x + 6 + Math.min(bar, shine + 6), y + 34, 0xAAFFFFFF);
        }
        g.drawCenteredString(font, "Type !join (ign)", x + 75, y + 40, 0xFFFFFFFF);
        g.drawString(font, "Surprise game", x + 6, y + 55, 0xFFBBAADD);
        String count = (Zzmk.running ? Zzmk.ENTRIES.size() : tests) + " joined";
        g.drawString(font, count, x + 144 - font.width(count), y + 55, c);

        for (int i = 0; i < ITEMS.size(); i++) {
            Item it = ITEMS.get(i);
            int row = bottom ? y - 18 - i * 17 : y + 73 + i * 17;
            long age = now - it.time();
            int slide = anim && age < 350 ? (int) ((350 - age) / 2) * (right ? 1 : -1) : 0;
            boolean fresh = age < 1200;
            g.fill(x + slide, row, x + 150 + slide, row + 15, fresh ? 0xF0C98A1E : 0xE02A1F4A);
            g.fill(x + slide, row, x + 3 + slide, row + 15, c);
            Heads.draw(g, it.name(), x + 6 + slide, row + 2, 11);
            g.drawString(font, it.name(), x + 21 + slide, row + 4, 0xFFFFFFFF);
            String num = "#" + it.number();
            g.drawString(font, num, x + 145 - font.width(num) + slide, row + 4, 0xFFFFE9A0);
        }
    }
}
