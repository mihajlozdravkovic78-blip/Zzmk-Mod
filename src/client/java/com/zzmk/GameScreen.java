package com.zzmk;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import java.util.*;

/** The winner is drawn fairly first; a minigame then reveals it. */
public class GameScreen extends Screen {
    public static final String[] GAMES = {"Hide and Seek", "Catch", "Zombie Apocalypse", "Push Ups", "Chess",
        "Random Win", "Thumb Fight", "Glass Bridge", "Red Light Green Light", "Marble Race"};
    private static final long INTRO = 2400, PLAY = 12000;
    private final List<String> shown = new ArrayList<>();
    private final String prize, winner;
    private final int game, win, total;
    private final double[] out;
    private final long start = System.currentTimeMillis();
    private final boolean test;
    private boolean done;
    private int beeps;

    public GameScreen(List<String> names, String prize, boolean test) {
        super(Component.literal("Giveaway"));
        Random r = new Random();
        this.prize = prize;
        this.test = test;
        total = names.size();
        winner = names.get(r.nextInt(total));
        int mode = Popup.index("mode", GAMES.length + 1);
        game = mode == 0 ? r.nextInt(GAMES.length) : mode - 1;
        List<String> others = new ArrayList<>(names);
        others.remove(winner);
        Collections.shuffle(others);
        shown.addAll(others.subList(0, Math.min(23, others.size())));
        win = r.nextInt(shown.size() + 1);
        shown.add(win, winner);
        // each loser gets its own knockout moment
        out = new double[shown.size()];
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < out.length; i++) if (i != win) order.add(i);
        Collections.shuffle(order);
        for (int k = 0; k < order.size(); k++) out[order.get(k)] = 0.12 + 0.8 * (k + 1) / order.size();
        out[win] = 2;
    }

    private void big(GuiGraphics g, String s, int x, int y, float scale, int color) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);
        g.drawCenteredString(font, s, 0, 0, color);
        g.pose().popMatrix();
    }

    private void player(GuiGraphics g, int i, int x, int y, boolean dead) {
        Heads.draw(g, shown.get(i), x - 8, y - 8, 16);
        if (dead) {
            g.fill(x - 8, y - 8, x + 8, y + 8, 0xB0200000);
            g.drawCenteredString(font, "✖", x, y - 4, 0xFFFF5555);
        }
        if (shown.size() <= 10) g.drawCenteredString(font, shown.get(i), x, y + 10, dead ? 0xFF777777 : 0xFFFFFFFF);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        long t = System.currentTimeMillis() - start;
        int cx = width / 2, c = Popup.color();
        g.fillGradient(0, 0, width, height, 0xFF2A1B4D, 0xFF0B0B18);
        big(g, GAMES[game].toUpperCase(), cx, 8, 2, c);
        g.drawCenteredString(font, total + " players - " + prize, cx, 28, 0xFFFFFFFF);
        if (t < INTRO) {
            int step = (int) (t / 800);
            if (beeps == step) { beeps++; Popup.sound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.8f + step * 0.3f); }
            big(g, new String[]{"READY", "SET", "GO!"}[step], cx, height / 2 - 20, 6 - (t % 800) / 400f, 0xFFFFD700);
        } else if (t < INTRO + PLAY) play(g, (t - INTRO) / (double) PLAY, t);
        else winnerScreen(g, t - INTRO - PLAY);
        super.render(g, mx, my, delta);
    }

    private void play(GuiGraphics g, double p, long t) {
        int n = shown.size(), cx = width / 2, top = 42, h = height - top - 10, w = Math.min(width - 40, 420), left = cx - w / 2;
        int cols = Math.min(n, 8), rows = (n + cols - 1) / cols;
        double ease = 1 - Math.pow(1 - p, 3);
        boolean red = game == 8 && (t / 1100) % 2 == 1;
        if (game == 8) big(g, red ? "● RED LIGHT" : "● GREEN LIGHT", cx, top, 1.5f, red ? 0xFFFF4444 : 0xFF44FF66);
        if (game == 4) for (int i = 0; i < 64; i++) {
            int s = Math.min(w, h) / 8, bx = cx - s * 4 + i % 8 * s, by = top + i / 8 * s;
            g.fill(bx, by, bx + s, by + s, (i % 8 + i / 8) % 2 == 0 ? 0xFFD9C29A : 0xFF7A5230);
        }
        if (game == 5) { // reel that slows down onto the winner
            double pos = ease * (n * 6 + win);
            for (int k = -4; k <= 4; k++) {
                int i = Math.floorMod((int) Math.floor(pos) + k, n);
                int x = cx + (int) ((k - pos % 1) * 52), y = height / 2;
                g.fill(x - 24, y - 30, x + 24, y + 30, k == 0 ? Popup.color() : 0xFF3A3352);
                Heads.draw(g, shown.get(i), x - 16, y - 24, 32);
                g.drawCenteredString(font, font.plainSubstrByWidth(shown.get(i), 46), x, y + 14, 0xFFFFFFFF);
            }
            big(g, "▼", cx, height / 2 - 50, 2, 0xFFFF5555);
            return;
        }
        if (game == 9) g.fill(left + w - 20, top, left + w - 16, top + h, 0xFFFFFFFF);
        for (int i = 0; i < n; i++) {
            boolean dead = p > out[i];
            double since = Math.max(0, p - out[i]);
            int x = left + (i % cols) * w / cols + w / cols / 2;
            int y = top + 14 + (i / cols) * (h - 20) / rows + 10;
            switch (game) {
                case 0 -> { // hide behind bushes until found
                    if (!dead) {
                        player(g, i, x, y - 8 - (int) (Math.max(0, Math.sin(t / 300.0 + i * 2)) * 6), false);
                        g.fill(x - 14, y - 6, x + 14, y + 12, 0xFF2E7D32);
                        g.fill(x - 9, y - 11, x + 9, y - 6, 0xFF43A047);
                        continue;
                    }
                }
                case 1 -> {
                    double at = Math.min(t, INTRO + PLAY * Math.min(out[i], 1)) / 700.0;
                    x = cx + (int) (Math.sin(at * (1 + i % 3 * 0.3) + i * 2.4) * (w / 2 - 20));
                    y = top + h / 2 + (int) (Math.cos(at * (1.3 + i % 4 * 0.2) + i) * (h / 2 - 20));
                    if (!dead && out[i] - p < 0.06) big(g, "✋", x + (int) ((out[i] - p) * 900), y - 8, 2, 0xFFFF4444);
                }
                case 2 -> { // zombies close in on each player
                    if (!dead && i != win) {
                        int gap = (int) (Math.min(1, (out[i] - p) * 3) * 60) + 10;
                        g.fill(x - gap - 6, y - 6, x - gap + 6, y + 6, 0xFF3C8D2F);
                        g.fill(x - gap - 3, y - 2, x - gap - 1, y, 0xFF000000);
                        g.fill(x - gap + 2, y - 2, x - gap + 4, y, 0xFF000000);
                    }
                    if (!dead) x += (int) (Math.sin(t / 60.0 + i) * 2);
                }
                case 3 -> {
                    double bob = dead ? 1 : Math.abs(Math.sin(t / 250.0 + i));
                    y += (int) (bob * 8);
                    g.fill(x - 14, y + 9, x + 14, y + 11, 0xFFAAAAAA);
                    if (!dead) g.drawString(font, "" + (int) (p * 60 + i % 3), x + 10, y - 14, 0xFFFFD700);
                }
                case 4 -> {
                    int s = Math.min(w, h) / 8, move = (int) (t / 700 + i);
                    x = cx - s * 4 + (i * 3 + (dead ? 0 : move / 3)) % 8 * s + s / 2;
                    y = top + (i % 8 + (i / 8) * 3) % 8 * s + s / 2;
                    if (dead && since > 0.08) continue;
                }
                case 6 -> {
                    y += i % 2 == 0 ? 0 : -2;
                    if (!dead) x += (int) (Math.sin(t / 80.0) * 4) * (i % 2 == 0 ? 1 : -1);
                    g.drawCenteredString(font, i % 2 == 0 ? "👍 ⚔" : "👍", x + 12, y - 16, 0xFFFFCC99);
                }
                case 7 -> { // glass bridge: losers fall through
                    double at = Math.min(p, Math.min(out[i], 1));
                    for (int k = 0; k < 8 && i == 0; k++) for (int lane = 0; lane < 2; lane++)
                        g.fill(left + 30 + k * (w - 60) / 8, top + h / 2 - 34 + lane * 40,
                            left + 26 + (k + 1) * (w - 60) / 8, top + h / 2 - 6 + lane * 40, 0x8055CCFF);
                    x = left + 20 + (int) (Math.min(1, at * 1.1) * (w - 40)) - i % 6 * 5;
                    y = top + h / 2 - 20 + i % 2 * 40 - (dead ? 0 : (int) (Math.abs(Math.sin(t / 150.0 + i)) * 7));
                    if (dead) { y += (int) (since * 1500); if (y > height) continue; }
                }
                case 8 -> {
                    double at = i == win ? p : Math.min(p, out[i]) * (0.55 + i % 5 * 0.07);
                    x = left + 10 + (int) (at * (w - 30));
                    y = top + 24 + i * (h - 34) / n;
                }
                case 9 -> { // marbles roll to the finish line
                    double speed = i == win ? 1 : 0.6 + (i * 37 % 30) / 100.0;
                    double at = Math.min(1, p * speed + Math.sin(p * 14 + i * 2) * 0.04 * (1 - p));
                    x = left + 10 + (int) (at * (w - 26));
                    y = top + 12 + i * (h - 24) / n + (int) (Math.sin(at * 12 + i) * 5);
                    g.fill(x - 11, y - 11, x + 11, y + 11, 0xFF000000 | java.awt.Color.HSBtoRGB(i / (float) n, 0.7f, 1));
                }
                default -> {}
            }
            player(g, i, x, y, dead && game != 9);
        }
        g.fill(left, height - 6, left + (int) (w * p), height - 3, 0xFFFFD700);
    }

    private void winnerScreen(GuiGraphics g, long t) {
        int cx = width / 2;
        if (!done) finish();
        for (int i = 0; i < 90; i++) {
            int x = Math.floorMod(i * 97 + (int) (Math.sin(t / 300.0 + i) * 12), width);
            int y = (int) ((t / (6 + i % 5) + i * 53) % height);
            g.fill(x, y, x + 3, y + 5, 0xFF000000 | java.awt.Color.HSBtoRGB(i / 13f, 0.8f, 1));
        }
        int size = (int) Math.min(64, t / 6);
        big(g, "WINNER!", cx, 44, 3, 0xFF55FF77);
        Heads.draw(g, winner, cx - size / 2, 110 - size / 2, size);
        big(g, winner, cx, 148, 3, 0xFFFFD700);
        g.drawCenteredString(font, "won " + prize, cx, 178, 0xFFFFFFFF);
    }

    private void finish() {
        done = true;
        if (test) Popup.sound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1f);
        else Zzmk.announce(winner, prize);
        addRenderableWidget(Button.builder(Component.literal("Copy name"), b -> {
            minecraft.keyboardHandler.setClipboard(winner);
            b.setMessage(Component.literal("Copied!"));
        }).bounds(width / 2 - 105, height - 28, 100, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Close"), b -> onClose())
            .bounds(width / 2 + 5, height - 28, 100, 20).build());
    }

    @Override public boolean shouldCloseOnEsc() { return done || test; }
    @Override public boolean isPauseScreen() { return false; }
}
