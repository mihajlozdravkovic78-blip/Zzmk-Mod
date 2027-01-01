package com.zzmk;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.*;

/** Winner is drawn fairly first; a minigame then reveals it. */
public class GameScreen extends Screen {
    public static final String[] GAMES = {"Hide and Seek", "Catch", "Zombie Apocalypse", "Push Ups", "Chess",
        "Random Win", "Thumb Fight", "Glass Bridge", "Red Light Green Light", "Marble Race"};
    private static final long INTRO = 3000, LENGTH = 14000;
    private final List<String> shown = new ArrayList<>();
    private final String prize, winner;
    private final int game, win, total;
    private final int[] rank; // knockout order, winner is last
    private final boolean test;
    private final long start = System.currentTimeMillis();
    private boolean done;

    public GameScreen(List<String> names, String prize) { this(names, prize, false); }

    public GameScreen(List<String> names, String prize, boolean test) {
        super(Component.literal("Giveaway"));
        Random r = new Random();
        this.prize = prize;
        this.test = test;
        total = names.size();
        winner = names.get(r.nextInt(total));
        int mode = Popup.index("game", GAMES.length + 1);
        game = mode == 0 ? r.nextInt(GAMES.length) : mode - 1;
        List<String> others = new ArrayList<>(names);
        others.remove(winner);
        Collections.shuffle(others);
        shown.addAll(others.subList(0, Math.min(23, others.size())));
        win = r.nextInt(shown.size() + 1);
        shown.add(win, winner);
        rank = new int[shown.size()];
        int k = 0;
        for (int i = 1; i < shown.size(); i++) rank[(win + i) % shown.size()] = k++;
        rank[win] = k;
    }

    private void big(GuiGraphics g, String s, float x, float y, float scale, int color) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);
        g.drawCenteredString(font, s, 0, 0, color);
        g.pose().popMatrix();
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        long t = System.currentTimeMillis() - start;
        int w = width, h = height, c = Popup.color();
        g.fillGradient(0, 0, w, h, 0xFF2A1B4D, 0xFF0B0B18);
        big(g, GAMES[game].toUpperCase(), w / 2f, 8, 2, 0xFFFFD700);
        g.drawCenteredString(font, total + " players - " + prize, w / 2, 28, c);
        if (t < INTRO + LENGTH) {
            double p = Math.max(0, t - INTRO) / (double) LENGTH;
            play(g, p, t);
            if (t < INTRO + 600) {
                String s = t < 1000 ? "READY" : t < 2000 ? "SET" : t < INTRO ? "GO!" : "";
                big(g, s, w / 2f, h / 2f - 20, 6 - (t % 1000) / 500f, 0xFFFFD84A);
            }
        } else {
            if (!done) finish();
            for (int i = 0; i < 90; i++) { // confetti
                int x = Math.floorMod(i * 97, w), y = (int) ((t / (6 + i % 5) + i * 53) % h);
                g.fill(x, y, x + 3, y + 5, 0xFF000000 | java.awt.Color.HSBtoRGB(i / 13f, 0.7f, 1));
            }
            float grow = Math.min(1, (t - INTRO - LENGTH) / 500f), s = 64 * grow;
            big(g, "WINNER!", w / 2f, h * 0.18f, 3, 0xFF55FF77);
            Heads.draw(g, winner, w / 2f - s / 2, h * 0.32f, s);
            big(g, winner, w / 2f, h * 0.32f + 74, 4 * grow, 0xFFFFD700);
            big(g, "won " + prize, w / 2f, h * 0.32f + 114, 2, 0xFFFFFFFF);
        }
        super.render(g, mx, my, delta);
    }

    private void play(GuiGraphics g, double p, long t) {
        int n = shown.size(), w = width, h = height;
        double out = Math.min(n - 1, p / 0.92 * (n - 1)); // how many are knocked out
        int next = (int) out;
        int cols = Math.min(8, n), rows = (n + cols - 1) / cols;
        float gx = (w - 40f) / cols, gy = (h - 100f) / Math.max(3, rows), size = Math.min(20, gy - 10);
        int target = 0;
        for (int i = 0; i < n; i++) if (rank[i] == next) target = i;
        double bridge = p * 12;
        boolean red = t / 1300 % 2 == 1;

        if (game == 4) for (int i = 0; i < 64; i++) { // chess board
            int s = (h - 80) / 8, x = w / 2 - s * 4 + i % 8 * s, y = 44 + i / 8 * s;
            g.fill(x, y, x + s, y + s, (i % 8 + i / 8) % 2 == 0 ? 0xFFEAD9B5 : 0xFF8B5A2B);
        }
        if (game == 7) for (int i = 0; i < 20; i++) { // glass tiles
            int x = 50 + i / 2 * (w - 100) / 10, y = h / 2 - 28 + i % 2 * 34;
            g.fill(x, y, x + (w - 100) / 10 - 4, y + 26, i / 2 < bridge && (i / 2 * 7 % 3 == i % 2) ? 0xAA55FF99 : 0x6688CCFF);
        }
        if (game == 8) {
            g.fill(w - 40, 40, w - 36, h - 30, 0xFFFFFFFF);
            big(g, red ? "RED LIGHT" : "GREEN LIGHT", w / 2f, 42, 1.5f, red ? 0xFFFF4444 : 0xFF44FF66);
        }
        if (game == 9) for (int y = 40; y < h - 24; y += 20) {
            g.fill(40, y, w - 40, y + 20, y / 20 % 2 == 0 ? 0xFF8B35D6 : 0xFF7528BC);
            g.fill(36, y, 40, y + 20, y / 20 % 2 == 0 ? 0xFFFFFFFF : 0xFFE0405A);
            g.fill(w - 40, y, w - 36, y + 20, y / 20 % 2 == 0 ? 0xFFFFFFFF : 0xFFE0405A);
        }

        int hot = (int) ((1 - Math.pow(1 - p, 3)) * (n * 8 + win)) % n;
        for (int i = 0; i < n; i++) {
            boolean dead = rank[i] < next && game != 5 && game != 9;
            float x = 20 + (i % cols) * gx + gx / 2 - size / 2, y = 52 + (i / cols) * gy;
            float s = size;
            switch (game) {
                case 0 -> { // bushes hide players until found
                    if (!dead && i != win || !dead && p < 0.92) {
                        g.fill((int) x - 6, (int) y - 3, (int) (x + s) + 6, (int) (y + s) + 3, 0xFF2E7D32);
                        if (t / 400 % 5 == i % 5) Heads.draw(g, shown.get(i), x, y - 7, s);
                        continue;
                    }
                }
                case 1, 2 -> { x += (float) Math.sin(t / 250.0 + i * 2) * 8; y += (float) Math.cos(t / 300.0 + i) * 4; }
                case 3 -> { if (!dead) y += (float) Math.abs(Math.sin(t / 220.0 + i)) * 7; else y += 8; }
                case 4 -> {
                    int sq = (h - 80) / 8, cell = (i * 11 + (int) (t / 900 + i) % 2 * 8) % 64;
                    x = w / 2f - sq * 4 + cell % 8 * sq + 1;
                    y = 45 + cell / 8 * sq;
                    s = sq - 2;
                    if (dead) continue;
                }
                case 6 -> { // two thumbs fight, loser drops out
                    if (rank[i] < next || i != target && i != win) continue;
                    s = 40;
                    float shake = (float) Math.sin(t / 60.0) * 6;
                    x = w / 2f + (i == win ? -70 : 30) + shake;
                    y = h / 2f - 20;
                    if (p >= 0.92) x = w / 2f - 20;
                    g.fill((int) x + 10, (int) y + 44, (int) x + 30, (int) (y + 70 + shake), 0xFFE0AC7E);
                }
                case 7 -> {
                    float step = (float) Math.min(1, bridge / 11);
                    x = 30 + step * (w - 70) - (i % 6) * 9;
                    y = h / 2f - 22 + i / 6 * 16;
                    s = 13;
                    if (dead) { x = 20 + (rank[i] * 16) % (w - 40); y = h - 52; }
                }
                case 8 -> {
                    double move = (t / 2600 * 1300 + Math.min(1300, t % 2600) - INTRO / 2.0) / (LENGTH / 2.0);
                    double speed = i == win ? 1 : 0.45 + i % 7 * 0.06;
                    double reach = dead ? (double) rank[i] / n : Math.max(0, Math.min(1, move));
                    x = 20 + (float) (reach * speed * (w - 75));
                    y = 60 + i * (h - 100f) / n;
                    s = 11;
                }
                case 9 -> { // marbles roll down, winner first over the line
                    double speed = i == win ? 1 : 0.6 + (i * 37 % 33) / 100.0;
                    x = 52 + (i * 53 % Math.max(1, w - 120)) + (float) Math.sin(t / 300.0 + i) * 10;
                    y = 44 + (float) (Math.min(1, p * speed + Math.sin(t / 500.0 + i) * 0.02) * (h - 88));
                    s = 12;
                    g.fill((int) x - 3, (int) y - 1, (int) x + 15, (int) y + 13, 0x99000000 | i * 1234567);
                    g.fill((int) x - 1, (int) y - 3, (int) x + 13, (int) y + 15, 0x99000000 | i * 1234567);
                }
                default -> {}
            }
            if (game == 5 && i == hot) g.fill((int) x - 4, (int) y - 4, (int) (x + s) + 4, (int) (y + s) + 4, 0xFFFFD700);
            Heads.draw(g, shown.get(i), x, y, s);
            if (dead) {
                g.fill((int) x, (int) y, (int) (x + s), (int) (y + s), game == 2 ? 0xAA33AA33 : 0xAA000000);
                g.drawCenteredString(font, game == 2 ? "Z" : "X", (int) (x + s / 2), (int) (y + s / 2) - 4, 0xFFFF5555);
            } else if (game < 7 || i == win && p > 0.92) {
                g.drawCenteredString(font, font.plainSubstrByWidth(shown.get(i), (int) gx), (int) (x + s / 2), (int) (y + s) + 2, 0xFFFFFFFF);
            }
            if (game == 3 && !dead) g.drawString(font, "" + (t / 690), (int) (x + s) + 2, (int) y, 0xFFFFD700);
        }
        if (game < 2 && p < 0.92) { // seeker or catcher runs to the next one
            float f = (float) (out - next);
            float tx = 20 + (target % cols) * gx + gx / 2, ty = 52 + (target / cols) * gy;
            int x = (int) (w / 2f + (tx - w / 2f) * f), y = (int) (h - 40 + (ty - h + 40) * f);
            g.fill(x - 7, y - 7, x + 7, y + 7, 0xFFFF3333);
            g.drawCenteredString(font, game == 0 ? "SEEKER" : "CATCHER", x, y - 18, 0xFFFF6666);
        }
        if (game == 2) for (int i = 0; i < 12; i++) {
            int x = (int) (w - (t / 15 + i * 71) % w), y = 45 + i * (h - 80) / 12;
            g.fill(x, y, x + 12, y + 12, 0xFF3E8E41);
            g.fill(x + 2, y + 4, x + 5, y + 6, 0xFF000000);
            g.fill(x + 8, y + 4, x + 11, y + 6, 0xFF000000);
        }
    }

    private void finish() {
        done = true;
        if (!test) Zzmk.announce(winner, prize);
        addRenderableWidget(Button.builder(Component.literal("Copy name"), b -> {
            minecraft.keyboardHandler.setClipboard(winner);
            b.setMessage(Component.literal("Copied!"));
        }).bounds(width / 2 - 105, height - 30, 100, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Close"), b -> onClose())
            .bounds(width / 2 + 5, height - 30, 100, 20).build());
    }

    @Override public boolean shouldCloseOnEsc() { return done || test; }
    @Override public boolean isPauseScreen() { return false; }
}
