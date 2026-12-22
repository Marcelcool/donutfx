package dev.donutfx;

import javax.net.ssl.SSLSocketFactory;
import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

/** Read-only, anonymous Twitch chat. No password or token needed. */
public final class Twitch {
    static final List<String> lines = new CopyOnWriteArrayList<>();
    static String channel = "";
    private static volatile Socket socket;
    private static volatile int session;

    static synchronized void connect(String name) {
        disconnect();
        channel = name.trim().toLowerCase().replace("#", "");
        if (!channel.matches("\\w{3,25}")) { add("Enter a channel name"); return; }
        int mine = session;
        Thread t = new Thread(() -> run(mine, channel), "donutfx-twitch");
        t.setDaemon(true);
        t.start();
    }

    static synchronized void disconnect() {
        session++;
        try { if (socket != null) socket.close(); } catch (IOException ignored) {}
    }

    private static void run(int mine, String ch) {
        try (Socket s = SSLSocketFactory.getDefault().createSocket("irc.chat.twitch.tv", 6697)) {
            if (mine != session) return;
            socket = s;
            var in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
            var out = new PrintWriter(new OutputStreamWriter(s.getOutputStream(), StandardCharsets.UTF_8), true);
            out.print("NICK justinfan" + (10000 + new Random().nextInt(80000)) + "\r\nJOIN #" + ch + "\r\n");
            out.flush();
            add("Connecting to " + ch + "...");
            String line;
            while (mine == session && (line = in.readLine()) != null) {
                if (line.startsWith("PING")) { out.print("PONG :tmi.twitch.tv\r\n"); out.flush(); continue; }
                if (line.contains(" 366 ")) add("Connected");
                int msg = line.indexOf(" PRIVMSG #");
                int bang = line.indexOf('!');
                int text = msg < 0 ? -1 : line.indexOf(" :", msg);
                if (bang > 1 && text > 0) add(line.substring(1, bang) + ": " + line.substring(text + 2));
            }
        } catch (IOException e) {
            if (mine == session) add("Twitch error: " + e.getMessage());
        }
    }

    private static void add(String s) {
        lines.add(s.replace("§", ""));
        while (lines.size() > 100) lines.remove(0);
    }
}
