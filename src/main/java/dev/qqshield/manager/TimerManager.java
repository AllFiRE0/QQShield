/*
 * Decompiled with CFR 0.152.
 */
package dev.qqshield.manager;

import dev.qqshield.QQShield;
import dev.qqshield.config.Config;
import java.io.File;
import java.io.IOException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

public class TimerManager {
    private static final List<String> MODIFIERS = List.of("active", "exists", "state", "total", "started", "ends", "owner", "name", "auto");
    private static final Pattern TOKEN = Pattern.compile("(?i)(?<![\\p{L}\\d_])(dd|hh|mm|ss)([\u0434\u0447\u043c\u0441\u0414\u0427\u041c\u0421]?)(?![\\p{L}\\d_])");
    private final QQShield plugin;
    private final List<Timer> timers = new ArrayList<Timer>();

    public TimerManager(QQShield plugin) {
        this.plugin = plugin;
        this.load();
    }

    public synchronized Timer start(String name, long durationMs, UUID owner, String ownerName) {
        Timer t = this.find(name, owner);
        if (t == null) {
            t = new Timer();
            t.name = name;
            t.key = name.toLowerCase(Locale.ROOT);
            this.timers.add(t);
        }
        t.owner = owner;
        t.ownerName = ownerName;
        t.durationMs = Math.max(0L, durationMs);
        t.startedAt = System.currentTimeMillis();
        t.endsAt = t.startedAt + t.durationMs;
        t.remainingMs = t.durationMs;
        t.state = State.RUNNING;
        this.save();
        return t;
    }

    public synchronized Timer stop(String name, UUID owner) {
        Timer t = this.find(name, owner);
        if (t == null) {
            return null;
        }
        if (t.state == State.RUNNING) {
            t.remainingMs = Math.max(0L, t.endsAt - System.currentTimeMillis());
            t.state = State.STOPPED;
            this.save();
        }
        return t;
    }

    public synchronized Timer resume(String name, UUID owner) {
        Timer t = this.find(name, owner);
        if (t == null) {
            return null;
        }
        t.endsAt = System.currentTimeMillis() + Math.max(0L, t.remainingMs);
        t.state = State.RUNNING;
        this.save();
        return t;
    }

    public synchronized boolean remove(String name, UUID owner) {
        Timer t = this.find(name, owner);
        if (t == null) {
            return false;
        }
        this.timers.remove(t);
        this.save();
        return true;
    }

    public synchronized Timer find(String name, UUID owner) {
        if (name == null) {
            return null;
        }
        String key = name.toLowerCase(Locale.ROOT);
        for (Timer t : this.timers) {
            if (!t.key.equals(key) || !(owner == null ? t.owner == null : owner.equals(t.owner))) continue;
            return t;
        }
        return null;
    }

    public synchronized Long remaining(UUID owner, String name) {
        Timer t = this.find(name, owner);
        if (t == null) {
            return null;
        }
        return t.remaining(System.currentTimeMillis());
    }

    public synchronized boolean isRunning(UUID owner, String name) {
        Timer t = this.find(name, owner);
        return t != null && t.state == State.RUNNING && t.remaining(System.currentTimeMillis()) > 0L;
    }

    public synchronized List<Timer> all() {
        return new ArrayList<Timer>(this.timers);
    }

    public synchronized List<String> names() {
        ArrayList<String> out = new ArrayList<String>();
        for (Timer t : this.timers) {
            if (out.contains(t.name)) continue;
            out.add(t.name);
        }
        out.sort(Comparator.comparingInt(String::length).reversed());
        return out;
    }

    public synchronized List<String> knownPlayers() {
        HashMap<String, String> map = new HashMap<String, String>();
        for (Timer t : this.timers) {
            if (t.owner == null || t.ownerName == null) continue;
            map.put(t.ownerName.toLowerCase(Locale.ROOT), t.ownerName);
        }
        for (Player p : Bukkit.getOnlinePlayers()) {
            map.put(p.getName().toLowerCase(Locale.ROOT), p.getName());
        }
        ArrayList<String> out = new ArrayList<String>(map.values());
        out.sort(Comparator.comparingInt(String::length).reversed());
        return out;
    }

    private UUID uuidOf(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        Player online = Bukkit.getPlayerExact((String)name);
        if (online != null) {
            return online.getUniqueId();
        }
        for (Timer t : this.timers) {
            if (t.owner == null || t.ownerName == null || !t.ownerName.equalsIgnoreCase(name)) continue;
            return t.owner;
        }
        try {
            OfflinePlayer off = Bukkit.getOfflinePlayer((String)name);
            return off.getUniqueId();
        }
        catch (Throwable ignored) {
            return null;
        }
    }

    public synchronized Resolved resolve(Player viewer, String prefix) {
        Timer t;
        if (prefix == null || prefix.isBlank()) {
            return null;
        }
        String p = prefix.toLowerCase(Locale.ROOT);
        if (viewer != null && (t = this.find(p, viewer.getUniqueId())) != null) {
            return new Resolved(viewer.getUniqueId(), t.name);
        }
        Timer g = this.find(p, null);
        if (g != null) {
            return new Resolved(null, g.name);
        }
        for (String player : this.knownPlayers()) {
            UUID owner;
            String pl = player.toLowerCase(Locale.ROOT);
            if (!p.startsWith(pl + "_")) continue;
            String rest = p.substring(pl.length() + 1);
            Timer t2 = this.find(rest, owner = this.uuidOf(player));
            if (t2 != null) {
                return new Resolved(owner, t2.name);
            }
            Timer global = this.find(rest, null);
            if (global == null) continue;
            return new Resolved(null, global.name);
        }
        for (Timer t3 : this.all()) {
            String rest;
            UUID owner;
            if (!p.startsWith(t3.key + "_") || (owner = this.uuidOfKnown(rest = p.substring(t3.key.length() + 1))) == null) continue;
            Timer personal = this.find(t3.key, owner);
            return new Resolved(personal != null ? owner : null, t3.name);
        }
        return null;
    }

    private UUID uuidOfKnown(String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        Player online = Bukkit.getPlayerExact((String)name);
        if (online != null) {
            return online.getUniqueId();
        }
        for (Timer t : this.timers) {
            if (t.owner == null || t.ownerName == null || !t.ownerName.equalsIgnoreCase(name)) continue;
            return t.owner;
        }
        return null;
    }

    public static boolean isModifier(String s) {
        if (s == null) {
            return false;
        }
        String t = s.trim().toLowerCase(Locale.ROOT);
        for (String m : MODIFIERS) {
            if (!m.equals(t)) continue;
            return true;
        }
        return false;
    }

    public Placeholder parse(Player viewer, String params) {
        Tail t;
        if (params == null || params.isBlank()) {
            return null;
        }
        String[] seg = params.split("_");
        for (int k = 1; k <= seg.length; ++k) {
            Resolved r = this.resolve(viewer, TimerManager.join(seg, 0, k));
            if (r == null || (t = TimerManager.tail(seg, k)).text() != null) continue;
            return new Placeholder(r.owner(), r.name(), t.modifier(), t.format(), null);
        }
        Placeholder shortest = null;
        for (int k = 1; k <= seg.length; ++k) {
            Resolved r;
            t = TimerManager.tail(seg, k);
            if (t.text() == null || (r = this.resolve(viewer, TimerManager.join(seg, 0, k))) == null) continue;
            Placeholder p = new Placeholder(r.owner(), r.name(), t.modifier(), t.format(), t.text());
            if (shortest == null) {
                shortest = p;
            }
            if (!TimerManager.looksLikeText(TimerManager.head(t.text()))) continue;
            return p;
        }
        if (shortest != null) {
            return shortest;
        }
        int b = TimerManager.nameBoundary(seg);
        if (b <= 0) {
            return null;
        }
        t = TimerManager.tail(seg, b);
        if (t.modifier() == null && t.format() == null && t.text() == null) {
            return null;
        }
        return new Placeholder(null, TimerManager.join(seg, 0, b), t.modifier(), t.format(), t.text());
    }

    private static int nameBoundary(String[] seg) {
        for (int i = 0; i < seg.length; ++i) {
            String s = seg[i];
            if (s == null || s.isBlank() || !TimerManager.isModifier(s) && !TimerManager.looksLikeFormat(s)) continue;
            return i;
        }
        return Math.max(0, seg.length - 1);
    }

    private static String join(String[] seg, int from, int to) {
        return String.join((CharSequence)"_", Arrays.copyOfRange(seg, from, to));
    }

    private static Tail tail(String[] seg, int from) {
        String modifier = null;
        String format = null;
        int textStart = -1;
        for (int i = from; i < seg.length; ++i) {
            String s = seg[i];
            if (s == null || s.isBlank() || textStart >= 0) continue;
            if (modifier == null && TimerManager.isModifier(s)) {
                modifier = s.toLowerCase(Locale.ROOT);
                continue;
            }
            if (format == null && TimerManager.looksLikeFormat(s)) {
                format = s;
                continue;
            }
            textStart = i;
        }
        if (textStart < 0) {
            return new Tail(modifier, format, null);
        }
        StringBuilder sb = new StringBuilder();
        for (int i = textStart; i < seg.length; ++i) {
            if (sb.length() > 0) {
                sb.append('_');
            }
            sb.append(seg[i]);
        }
        return new Tail(modifier, format, sb.toString());
    }

    private static boolean looksLikeText(String s) {
        if (s == null || s.isBlank()) {
            return false;
        }
        for (int i = 0; i < s.length(); ++i) {
            char c = s.charAt(i);
            if (c != '&' && c != '\u00a7' && c != ' ' && c <= '\u007f') continue;
            return true;
        }
        return false;
    }

    private static String head(String text) {
        if (text == null) {
            return "";
        }
        int i = text.indexOf(95);
        return i < 0 ? text : text.substring(0, i);
    }

    public String value(UUID owner, String name, String modifier, String format) {
        Timer t = this.find(name, owner);
        long now = System.currentTimeMillis();
        if (modifier == null || modifier.isBlank()) {
            return t == null ? "" : String.valueOf(t.remaining(now) / 1000L);
        }
        switch (modifier) {
            case "active": {
                return t != null && t.state == State.RUNNING && t.remaining(now) > 0L ? "yes" : "no";
            }
            case "exists": {
                return t == null ? "no" : "yes";
            }
            case "state": {
                if (t == null) {
                    return "";
                }
                return t.state == State.RUNNING ? "running" : "stopped";
            }
            case "total": {
                return t == null ? "" : String.valueOf(t.durationMs / 1000L);
            }
            case "started": {
                return t == null ? "" : TimerManager.formatDate(t.startedAt);
            }
            case "ends": {
                return t == null ? "" : TimerManager.formatDate(t.endsAt);
            }
            case "owner": {
                if (t == null) {
                    return "";
                }
                return t.ownerName == null || t.ownerName.isBlank() ? "\u0432\u0441\u0435" : t.ownerName;
            }
            case "name": {
                return t == null ? "" : t.name;
            }
            case "auto": {
                return t == null ? "" : this.formatAuto(t.remaining(now) / 1000L);
            }
        }
        return "";
    }

    public String formatAuto(long seconds) {
        Config.TimersOptions opt = this.plugin.config().timers();
        long s = Math.max(0L, seconds);
        long days = s / 86400L;
        long hours = s % 86400L / 3600L;
        long mins = s % 3600L / 60L;
        long secs = s % 60L;
        List<String> show = null;
        boolean total = true;
        for (Config.AutoRule rule : opt.rules) {
            if (!rule.matches(days, hours, mins)) continue;
            show = rule.units();
            total = rule.total();
            break;
        }
        if (show == null || show.isEmpty()) {
            show = List.of("second");
        }
        StringBuilder sb = new StringBuilder();
        boolean first = true;
        Iterator<String> iterator = show.iterator();
        block13: while (iterator.hasNext()) {
            long value;
            String u;
            switch (u = iterator.next()) {
                case "day": {
                    value = days;
                    break;
                }
                case "hour": {
                    value = first && total ? s / 3600L : hours;
                    break;
                }
                case "minute": {
                    value = first && total ? s / 60L : mins;
                    break;
                }
                case "second": {
                    value = first && total ? s : secs;
                    break;
                }
                default: {
                    continue block13;
                }
            }
            if (!first) {
                sb.append(opt.separator);
            }
            sb.append(String.format(Locale.ROOT, "%02d", value)).append(opt.unit(u));
            first = false;
        }
        return sb.toString();
    }

    public boolean anyActive() {
        long now = System.currentTimeMillis();
        for (Timer t : this.timers) {
            if (t.state != State.RUNNING || t.remaining(now) <= 0L) continue;
            return true;
        }
        return false;
    }

    public int count() {
        return this.timers.size();
    }

    public String namesList() {
        ArrayList<String> out = new ArrayList<String>();
        for (Timer t : this.timers) {
            Object label = t.ownerName == null || t.ownerName.isBlank() ? t.name : t.name + " (" + t.ownerName + ")";
            if (out.contains(label)) continue;
            out.add((String)label);
        }
        return String.join((CharSequence)", ", out);
    }

    private static String formatDate(long epochMs) {
        if (epochMs <= 0L) {
            return "";
        }
        try {
            return DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss").withZone(ZoneId.systemDefault()).format(Instant.ofEpochMilli(epochMs));
        }
        catch (Throwable ignored) {
            return "";
        }
    }

    public static boolean looksLikeFormat(String s) {
        if (s == null || s.isBlank()) {
            return false;
        }
        return TOKEN.matcher(s).find();
    }

    public static String format(long seconds, String template) {
        boolean singleToken;
        long s = Math.max(0L, seconds);
        if (template == null || template.isBlank()) {
            return String.valueOf(s);
        }
        String t = template.trim();
        Matcher single = TOKEN.matcher(t);
        boolean bl = singleToken = single.matches() && single.group(1) != null;
        if (singleToken) {
            String unit = single.group(1).toLowerCase(Locale.ROOT);
            String suffix = single.group(2);
            long value = switch (unit) {
                case "dd" -> s / 86400L;
                case "hh" -> s / 3600L;
                case "mm" -> s / 60L;
                default -> s;
            };
            return value + suffix;
        }
        long days = s / 86400L;
        long hours = s % 86400L / 3600L;
        long mins = s % 3600L / 60L;
        long secs = s % 60L;
        int count = 0;
        Matcher cnt = TOKEN.matcher(t);
        while (cnt.find()) {
            ++count;
        }
        boolean totalFirst = count > 1;
        boolean first = true;
        Matcher m = TOKEN.matcher(t);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            long value;
            String unit = m.group(1).toLowerCase(Locale.ROOT);
            String suffix = m.group(2);
            if (first && totalFirst) {
                value = switch (unit) {
                    case "dd" -> days;
                    case "hh" -> s / 3600L;
                    case "mm" -> s / 60L;
                    default -> s;
                };
            } else {
                value = switch (unit) {
                    case "dd" -> days;
                    case "hh" -> hours;
                    case "mm" -> mins;
                    default -> secs;
                };
            }
            first = false;
            m.appendReplacement(sb, Matcher.quoteReplacement(String.format("%02d", value) + suffix));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    public static long parseDuration(String raw) {
        if (raw == null) {
            return -1L;
        }
        String s = raw.trim().toLowerCase(Locale.ROOT);
        if (s.isEmpty()) {
            return -1L;
        }
        if (s.matches("\\d+")) {
            return Long.parseLong(s) * 1000L;
        }
        Matcher m = Pattern.compile("(\\d+)\\s*([dhms])").matcher(s);
        long total = 0L;
        boolean any = false;
        int lastEnd = 0;
        block10: while (m.find()) {
            if (m.start() != lastEnd) {
                return -1L;
            }
            lastEnd = m.end();
            any = true;
            long value = Long.parseLong(m.group(1));
            switch (m.group(2)) {
                case "d": {
                    total += value * 86400L;
                    continue block10;
                }
                case "h": {
                    total += value * 3600L;
                    continue block10;
                }
                case "m": {
                    total += value * 60L;
                    continue block10;
                }
            }
            total += value;
        }
        if (!any || lastEnd != s.length()) {
            return -1L;
        }
        return total * 1000L;
    }

    private File file() {
        return new File(this.plugin.getDataFolder(), "timers.yml");
    }

    public synchronized void load() {
        this.timers.clear();
        File f = this.file();
        if (!f.isFile()) {
            return;
        }
        try {
            YamlConfiguration y = YamlConfiguration.loadConfiguration((File)f);
            ConfigurationSection list = y.getConfigurationSection("timers");
            if (list == null) {
                return;
            }
            for (String key : list.getKeys(false)) {
                ConfigurationSection s = list.getConfigurationSection(key);
                if (s == null) continue;
                Timer t = new Timer();
                t.name = s.getString("name", key);
                t.key = t.name.toLowerCase(Locale.ROOT);
                String owner = s.getString("owner", "");
                if (!owner.isBlank()) {
                    try {
                        t.owner = UUID.fromString(owner);
                    }
                    catch (IllegalArgumentException ignored) {
                        t.owner = null;
                    }
                }
                t.ownerName = s.getString("owner-name", "");
                t.durationMs = s.getLong("duration", 0L);
                t.endsAt = s.getLong("ends-at", 0L);
                t.startedAt = s.getLong("started-at", 0L);
                t.remainingMs = s.getLong("remaining", 0L);
                t.state = "STOPPED".equalsIgnoreCase(s.getString("state", "RUNNING")) ? State.STOPPED : State.RUNNING;
                this.timers.add(t);
            }
        }
        catch (Exception e) {
            this.plugin.getLogger().warning("\u041d\u0435 \u0443\u0434\u0430\u043b\u043e\u0441\u044c \u043f\u0440\u043e\u0447\u0438\u0442\u0430\u0442\u044c timers.yml: " + e.getMessage());
        }
    }

    public synchronized void save() {
        try {
            File f = this.file();
            File dir = f.getParentFile();
            if (dir != null && !dir.exists() && !dir.mkdirs()) {
                return;
            }
            YamlConfiguration y = new YamlConfiguration();
            int i = 0;
            for (Timer t : this.timers) {
                String path = "timers." + i++;
                y.set(path + ".name", (Object)t.name);
                y.set(path + ".owner", (Object)(t.owner == null ? "" : t.owner.toString()));
                y.set(path + ".owner-name", (Object)(t.ownerName == null ? "" : t.ownerName));
                y.set(path + ".duration", (Object)t.durationMs);
                y.set(path + ".ends-at", (Object)t.endsAt);
                y.set(path + ".started-at", (Object)t.startedAt);
                y.set(path + ".remaining", (Object)t.remainingMs);
                y.set(path + ".state", (Object)t.state.name());
            }
            y.save(f);
        }
        catch (IOException e) {
            this.plugin.getLogger().warning("\u041d\u0435 \u0443\u0434\u0430\u043b\u043e\u0441\u044c \u0441\u043e\u0445\u0440\u0430\u043d\u0438\u0442\u044c timers.yml: " + e.getMessage());
        }
    }

    public static class Timer {
        public String name;
        public String key;
        public UUID owner;
        public String ownerName;
        public long durationMs;
        public long endsAt;
        public long startedAt;
        public long remainingMs;
        public State state = State.RUNNING;

        public long remaining(long now) {
            if (this.state == State.STOPPED) {
                return Math.max(0L, this.remainingMs);
            }
            return Math.max(0L, this.endsAt - now);
        }
    }

    public static enum State {
        RUNNING,
        STOPPED;

    }

    public record Resolved(UUID owner, String name) {
    }

    private record Tail(String modifier, String format, String text) {
    }

    public record Placeholder(UUID owner, String name, String modifier, String format, String text) {
    }
}
