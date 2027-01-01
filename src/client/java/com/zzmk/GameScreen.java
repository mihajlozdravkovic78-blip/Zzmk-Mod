package com.zzmk;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.*;

/** Winner is drawn fairly first; one of 10 minigames then reveals it. */
public class GameScreen extends Screen {
    private static final String[] GAMES = {"Name Wheel", "Horse Race", "Last One Standing", "Slot Machine", "Hot Potato",
        "Spotlight", "Lucky Chests", "Boss Battle", "High Roll", "TNT Drop"};
    private static final long LENGTH = 9000;
    private final List<String> all, shown = new ArrayList<>();
    private final String prize, winner;
    private final int game, win;
    private final long start = System.currentTimeMillis();
    private boolean done;

    public GameScreen(List<String> names, String prize) {
        super(Component.literal("Giveaway"));
        Random r = new Random();
        this.all = names;
        this.prize = prize;
        this.winner = names.get(r.nextInt(names.size()));
        this.game = r.nextInt(GAMES.length);
        // show up to 8 names, always including the winner
        List<String> others = new ArrayList<>(names);
        others.remove(winner);
        Collections.shuffle(others);
        shown.addAll(others.subList(0, Math.min(7, others.size())));
        win = r.nextInt(shown.size() + 1);
        shown.add(win, winner);
    }

    private void big(GuiGraphics g, String s, int y, float scale, int color) {
        float fit = Math.min(scale, (width - 20f) / Math.max(1, font.width(s)));
        g.pose().pushMatrix();
        g.pose().translate(width / 2f, y);
        g.pose().scale(fit, fit);
        g.drawCenteredString(font, s, 0, 0, color);
        g.pose().popMatrix();
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        long t = System.currentTimeMillis() - start;
        g.fill(0, 0, width, height, 0xF0080814);
        if (t >= LENGTH) {
            if (!done) finish();
            big(g, "WINNER!", height / 5, 4, 0xFF55FF55);
            big(g, winner, height / 5 + 50, 6, 0xFFFFD700);
            big(g, "won " + prize, height / 5 + 120, 2, 0xFFFFFFFF);
        } else draw(g, t / (double) LENGTH, t);
        super.render(g, mx, my, delta);
    }

    private void draw(GuiGraphics g, double p, long t) {
        int n = shown.size(), cx = width / 2, cy = height / 2 + 10;
        double ease = 1 - Math.pow(1 - p, 3);
        // highlight that slows down and lands on the winner
        int hot = (int) (ease * (n * 6 + win)) % n;
        big(g, GAMES[game] + " - " + all.size() + " players", 12, 2, 0xFF55FFFF);
        if (game == 3) { // slots
            for (int i = 0; i < 3; i++) {
                double stop = 0.6 + i * 0.18;
                String s = p > stop ? winner : shown.get((int) (t / 70 + i * 3) % n);
                big(g, s, cy - 40 + i * 30, 2, p > stop ? 0xFFFFD700 : 0xFFFFFFFF);
            }
            return;
        }
        // knockout order, winner never included
        List<Integer> out = new ArrayList<>();
        for (int i = 1; i < n; i++) out.add((win + i) % n);
        int gone = (int) (p * n);
        for (int i = 0; i < n; i++) {
            int x = cx - 100, y = 45 + i * Math.max(12, (height - 80) / 8), color = 0xFFFFFFFF;
            String s = shown.get(i);
            boolean dead = out.indexOf(i) >= 0 && out.indexOf(i) < gone;
            switch (game) {
                case 0 -> { // wheel
                    double a = (i - ease * (n * 5 + win)) * Math.PI * 2 / n - Math.PI / 2;
                    x = cx + (int) (Math.cos(a) * 110) - font.width(s) / 2;
                    y = cy + (int) (Math.sin(a) * Math.min(80, height / 3));
                    g.drawCenteredString(font, "▼", cx, cy - Math.min(80, height / 3) - 14, 0xFFFF5555);
                }
                case 1 -> { // race
                    double speed = i == win ? 1 : 0.65 + (i * 37 % 25) / 100.0;
                    x = 20 + (int) ((width - 130) * Math.min(1, p * speed + Math.sin(t / 200.0 + i) * 0.02));
                    s = "♞ " + s;
                }
                case 2, 9 -> { // elimination, TNT
                    if (dead) { color = 0xFF555555; s = (game == 9 ? "BOOM " : "OUT ") + s; }
                }
                case 4 -> { if (i == hot) { s = "🔥 " + s + " 🔥"; color = 0xFFFF8800; } }
                case 5 -> {
                    if (i == hot) g.fill(cx - 110, y - 2, cx + 110, y + 10, 0xFFFFFFAA);
                    color = i == hot ? 0xFF000000 : 0xFF666666;
                }
                case 6 -> { // chests
                    x = cx - 190 + (i % 4) * 100;
                    y = cy - 40 + (i / 4) * 60;
                    g.fill(x - 4, y - 16, x + 90, y + 20, i == hot ? 0xFFFFD700 : 0xFF6B4423);
                    color = i == hot ? 0xFF000000 : 0xFFFFFFFF;
                }
                case 7 -> { // boss battle health bars
                    double hp = i == win ? 1 - p * 0.6 : Math.max(0, 1 - p * (1.1 + out.indexOf(i) * -0.01 + (i % 3) * 0.3));
                    g.fill(cx, y, cx + (int) (100 * hp), y + 8, 0xFFFF3333);
                }
                case 8 -> { // high roll
                    int roll = p < 0.85 ? (int) ((t / 80 + i * 31) % 100) : i == win ? 100 : 10 + i * 11;
                    s = s + "  " + roll;
                    if (p >= 0.85 && i == win) color = 0xFFFFD700;
                }
                default -> {}
            }
            g.drawString(font, s, x, y, color);
        }
    }

    private void finish() {
        done = true;
        Zzmk.announce(winner, prize);
        addRenderableWidget(Button.builder(Component.literal("Copy name"), b -> {
            minecraft.keyboardHandler.setClipboard(winner);
            b.setMessage(Component.literal("Copied!"));
        }).bounds(width / 2 - 105, height - 40, 100, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Close"), b -> onClose())
            .bounds(width / 2 + 5, height - 40, 100, 20).build());
    }

    @Override public boolean shouldCloseOnEsc() { return done; }
    @Override public boolean isPauseScreen() { return false; }
}
