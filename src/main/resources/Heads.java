package com.zzmk;

import net.minecraft.client.gui.GuiGraphics;
import javax.imageio.ImageIO;
import java.net.URI;
import java.util.*;
import java.util.concurrent.*;

/** Skin faces: 8x8 images from mc-heads.net drawn pixel by pixel. */
public class Heads {
    private static final Map<String, int[]> CACHE = new ConcurrentHashMap<>();
    private static final int[] NONE = new int[0];

    public static void draw(GuiGraphics g, String name, float x, float y, float size) {
        int[] px = CACHE.get(name);
        if (px == null) {
            CACHE.put(name, NONE);
            CompletableFuture.runAsync(() -> {
                try (var in = URI.create("https://mc-heads.net/avatar/" + name + "/8.png").toURL().openStream()) {
                    var img = ImageIO.read(in);
                    CACHE.put(name, img.getRGB(0, 0, 8, 8, null, 0, 8));
                } catch (Exception ignored) {}
            });
            px = NONE;
        }
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(size / 8, size / 8);
        if (px.length < 64) g.fill(0, 0, 8, 8, 0xFF000000 | name.hashCode());
        else for (int i = 0; i < 64; i++) g.fill(i % 8, i / 8, i % 8 + 1, i / 8 + 1, px[i] | 0xFF000000);
        g.pose().popMatrix();
    }
}
