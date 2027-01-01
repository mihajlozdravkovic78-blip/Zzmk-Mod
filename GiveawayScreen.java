package com.zzmk;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class GiveawayScreen extends Screen {
    private EditBox twitch, tiktok, minutes, prize;
    private boolean style;

    public GiveawayScreen() { super(Component.literal("Zzmk Giveaway Mod")); }

    private EditBox box(int x, int y, int w, String key, String def, String hint) {
        EditBox b = new EditBox(font, x, y, w, 20, Component.literal(hint));
        b.setMaxLength(48);
        b.setValue(Zzmk.get(key, def));
        b.setHint(Component.literal(hint));
        b.setResponder(v -> Zzmk.CFG.setProperty(key, v));
        return addRenderableWidget(b);
    }

    private void button(String label, int x, int y, int w, Runnable r) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> r.run()).bounds(x, y, w, 20).build());
    }

    @Override
    protected void init() {
        int x = width / 2 - 150, y = height / 2 - 90;
        button(style ? "< Back" : "Customize >", x + 200, y - 6, 100, () -> { style = !style; rebuildWidgets(); });
        if (style) {
            cycle("GUI color: ", "color", Popup.COLORS, x + 50, y + 40);
            cycle("Name pop-up: ", "place", Popup.PLACES, x + 50, y + 70);
            button("Test pop-up", x + 50, y + 100, 200, () -> Popup.add("zzmk_"));
            return;
        }
        twitch = box(x, y + 25, 200, "twitch", "", "Twitch channel name");
        button("Link Twitch", x + 205, y + 25, 95, () -> { Zzmk.save(); Links.twitch(twitch.getValue()); });
        tiktok = box(x, y + 60, 200, "tiktok", "", "TikTok @ (set in TikFinity too)");
        button("Link TikTok", x + 205, y + 60, 95, () -> { Zzmk.save(); Links.tiktok(); });
        minutes = box(x + 110, y + 95, 50, "minutes", "2", "min");
        prize = box(x, y + 135, 190, "prize", "", "Prize: 50m, Elytra...");
        button("START", x + 195, y + 135, 105, this::begin);
        button("End now", x, y + 160, 147, () -> Zzmk.endsAt = System.currentTimeMillis());
        button("Cancel giveaway", x + 153, y + 160, 147, () -> Zzmk.running = false);
    }

    private void cycle(String label, String key, String[] options, int x, int y) {
        int i = Popup.index(key, options.length);
        button(label + options[i], x, y, 200, () -> {
            Zzmk.CFG.setProperty(key, String.valueOf((i + 1) % options.length));
            Zzmk.save();
            rebuildWidgets();
        });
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
        int x = width / 2 - 150, y = height / 2 - 90;
        g.fill(x - 10, y - 12, x + 310, y + 215, 0xE0101020);
        g.fill(x - 10, y - 12, x + 310, y - 10, Popup.color());
        g.fill(x - 10, y + 213, x + 310, y + 215, Popup.color());
        g.drawString(font, title, x, y, Popup.color());
        if (style) {
            super.render(g, mx, my, delta);
            Popup.draw(g);
            return;
        }
        g.drawString(font, "Twitch: " + Links.twitch, x, y + 48, 0xFFB983FF);
        g.drawString(font, "TikTok: " + Links.tiktok, x, y + 83, 0xFF55FFFF);
        g.drawString(font, "Minutes to join:", x, y + 101, 0xFFFFFFFF);
        long left = Math.max(0, (Zzmk.endsAt - System.currentTimeMillis()) / 1000);
        String state = !Zzmk.running ? "Viewers type: !join IngameName"
            : left > 0 ? "Time left " + left / 60 + ":" + String.format("%02d", left % 60) : "Waiting for the first !join";
        g.drawString(font, state, x, y + 120, 0xFF55FF55);
        g.drawCenteredString(font, "Players joined: " + Zzmk.ENTRIES.size(), width / 2, y + 190, 0xFFFFFFFF);
        super.render(g, mx, my, delta);
        Popup.draw(g);
    }

    @Override public void onClose() { Zzmk.save(); super.onClose(); }
    @Override public boolean isPauseScreen() { return false; }
}
