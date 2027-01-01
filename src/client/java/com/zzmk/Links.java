package com.zzmk;

import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.*;
import java.util.concurrent.*;

/** Twitch: anonymous read-only chat. TikTok: local events from the TikFinity desktop app. */
public class Links {
    public static volatile String twitch = "not linked", tiktok = "not linked";
    private static final HttpClient HTTP = HttpClient.newHttpClient();
    private static WebSocket tw, tt;

    public static void twitch(String channel) {
        if (tw != null) tw.abort();
        String c = channel.trim().toLowerCase().replace("@", "").replace("#", "");
        if (c.isEmpty()) { twitch = "not linked"; return; }
        twitch = "connecting...";
        HTTP.newWebSocketBuilder().buildAsync(URI.create("wss://irc-ws.chat.twitch.tv:443"), new Reader(true))
            .thenAccept(ws -> {
                tw = ws;
                ws.sendText("NICK justinfan" + ThreadLocalRandom.current().nextInt(10000, 99999), true)
                  .thenCompose(w -> w.sendText("JOIN #" + c, true));
            }).exceptionally(e -> { twitch = "failed"; return null; });
    }

    public static void tiktok() {
        if (tt != null) tt.abort();
        tiktok = "connecting...";
        HTTP.newWebSocketBuilder().buildAsync(URI.create("ws://127.0.0.1:21213/"), new Reader(false))
            .thenAccept(ws -> { tt = ws; tiktok = "linked (TikFinity)"; })
            .exceptionally(e -> { tiktok = "open TikFinity first"; return null; });
    }

    private static class Reader implements WebSocket.Listener {
        private final boolean isTwitch;
        private final StringBuilder buf = new StringBuilder();
        Reader(boolean t) { isTwitch = t; }

        public CompletionStage<?> onText(WebSocket ws, CharSequence data, boolean last) {
            buf.append(data);
            if (last) {
                String all = buf.toString();
                buf.setLength(0);
                if (isTwitch) for (String line : all.split("\r\n")) irc(ws, line);
                else json(all);
            }
            ws.request(1);
            return null;
        }

        private void irc(WebSocket ws, String l) {
            if (l.startsWith("PING")) { ws.sendText("PONG :tmi.twitch.tv", true); return; }
            if (l.contains(" JOIN #")) twitch = "linked";
            int i = l.indexOf(" PRIVMSG #"), bang = l.indexOf('!');
            if (i < 0 || bang < 1) return;
            int msg = l.indexOf(" :", i);
            if (msg > 0) Zzmk.chat("twitch:" + l.substring(1, bang), l.substring(msg + 2));
        }

        private void json(String s) {
            try {
                var o = JsonParser.parseString(s).getAsJsonObject();
                if (!"chat".equals(o.get("event").getAsString())) return;
                var d = o.getAsJsonObject("data");
                Zzmk.chat("tiktok:" + d.get("uniqueId").getAsString(), d.get("comment").getAsString());
            } catch (RuntimeException ignored) {}
        }

        public CompletionStage<?> onClose(WebSocket ws, int code, String reason) { lost(ws); return null; }
        public void onError(WebSocket ws, Throwable e) { lost(ws); }
        private void lost(WebSocket ws) {
            if (isTwitch && ws == tw) twitch = "disconnected";
            if (!isTwitch && ws == tt) tiktok = "disconnected";
        }
    }
}
