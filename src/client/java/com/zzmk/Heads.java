package com.zzmk;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.http.*;
import java.util.*;

/** Skin faces by username, from mc-heads.net. */
public class Heads {
    private static final HttpClient HTTP = HttpClient.newHttpClient();
    private static final Map<String, Identifier> READY = new HashMap<>();
    private static final Set<String> ASKED = new HashSet<>();

    public static void draw(GuiGraphics g, String name, int x, int y, int size) {
        String key = name.toLowerCase(Locale.ROOT);
        Identifier id = READY.get(key);
        if (id != null) {
            g.blit(RenderPipelines.GUI_TEXTURED, id, x, y, 0f, 0f, size, size, size, size);
            return;
        }
        g.fill(x, y, x + size, y + size, 0xFF000000 | key.hashCode() | 0x404040);
        if (!ASKED.add(key)) return;
        var request = HttpRequest.newBuilder(URI.create("https://mc-heads.net/avatar/" + key + "/32")).build();
        HTTP.sendAsync(request, HttpResponse.BodyHandlers.ofByteArray()).thenAccept(r -> {
            if (r.statusCode() != 200) return;
            Minecraft.getInstance().execute(() -> {
                try {
                    NativeImage image = NativeImage.read(new ByteArrayInputStream(r.body()));
                    Identifier made = Identifier.fromNamespaceAndPath("zzmk", "head/" + key);
                    Minecraft.getInstance().getTextureManager().register(made, new DynamicTexture(() -> "zzmk head", image));
                    READY.put(key, made);
                } catch (java.io.IOException ignored) {}
            });
        });
    }
}
