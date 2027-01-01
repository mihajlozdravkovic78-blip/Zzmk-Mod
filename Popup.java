package com.zzmk;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import java.util.*;

/** Shows each new player on screen for a few seconds. */
public class Popup {
    public static final String[] COLORS = {"Gold", "Red", "Green", "Blue", "Purple", "Pink", "Aqua", "White"};
    private static final int[] RGB = {0xFFFFD700, 0xFFFF5555, 0xFF55FF55, 0xFF5599FF, 0xFFB366FF, 0xFFFF77CC, 0xFF55FFFF, 0xFFFFFFFF};
    public static final String[] PLACES = {"Top", "Top Left", "Top Right", "Middle", "Bottom Left", "Bottom Right"};
    private record Item(String name, long time) {}
    private static final List<Item> ITEMS = new ArrayList<>();

    public static int index(String key, int size) {
        try { return Math.floorMod(Integer.parseInt(Zzmk.get(key, "0")), size); }
        catch (NumberFormatException e) { return 0; }
    }

    public static int color() { return RGB[index("color", RGB.length)]; }

    public static void add(String name) {
        ITEMS.add(new Item(name, System.currentTimeMillis()));
        if (ITEMS.size() > 5) ITEMS.remove(0);
    }

    public static void draw(GuiGraphics g) {
        ITEMS.removeIf(i -> System.currentTimeMillis() - i.time() > 4000);
        var font = Minecraft.getInstance().font;
        int place = index("place", PLACES.length), w = g.guiWidth(), h = g.guiHeight();
        for (int i = 0; i < ITEMS.size(); i++) {
            String s = "+ " + ITEMS.get(i).name() + " joined!";
            int bw = font.width(s) + 12;
            int x = place == 1 || place == 4 ? 6 : place == 2 || place == 5 ? w - bw - 6 : (w - bw) / 2;
            int y = place < 3 ? 6 + i * 18 : place == 3 ? h / 2 - 45 + i * 18 : h - 60 - i * 18;
            g.fill(x, y, x + bw, y + 16, 0xD0000000);
            g.fill(x, y, x + 2, y + 16, color());
            g.drawString(font, s, x + 6, y + 4, color());
        }
    }
}
