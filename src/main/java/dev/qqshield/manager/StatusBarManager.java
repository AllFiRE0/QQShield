/*
 * Decompiled with CFR 0.152.
 */
package dev.qqshield.manager;

import dev.qqshield.QQShield;
import dev.qqshield.config.Config;
import dev.qqshield.model.Phase;
import dev.qqshield.util.Msg;
import dev.qqshield.util.Papi;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.World;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarFlag;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

public class StatusBarManager {
    private static final String MODE_ALWAYS = "ALWAYS";
    private static final String MODE_PVP_ONLY = "PVP_ONLY";
    private static final String MODE_COUNTDOWN = "COUNTDOWN";
    private final QQShield plugin;
    private final Map<String, BossBar> bars = new HashMap<String, BossBar>();
    private final Map<String, Phase> lastAlertShown = new HashMap<String, Phase>();
    private int barCount = 0;
    private long epochMs = System.currentTimeMillis();
    private final Map<UUID, BossBar> tempBars = new HashMap<UUID, BossBar>();
    private final Map<UUID, Integer> tempTasks = new HashMap<UUID, Integer>();
    private static final Pattern ACTIONBAR_PREFIX = Pattern.compile("^actionbar:(\\d+)!\\s*(.*)$", 32);
    private static final Pattern ACTIONBAR_SIMPLE = Pattern.compile("^actionbar!\\s*(.*)$", 32);
    private static final LegacyComponentSerializer LEGACY_SECTION = LegacyComponentSerializer.legacySection();

    public StatusBarManager(QQShield plugin) {
        this.plugin = plugin;
    }

    public void onReload() {
        this.hideAll();
        this.hideAllTempBars();
        this.lastAlertShown.clear();
        this.epochMs = System.currentTimeMillis();
        this.barCount = 0;
    }

    public void shutdown() {
        this.hideAll();
        this.hideAllTempBars();
    }

    private Config.StatusBarOptions opt() {
        return this.plugin.config().statusBar();
    }

    public void tick() {
        Config.StatusBarOptions o = this.opt();
        if (!o.enabled || "OFF".equals(o.mode)) {
            this.hideAll();
            return;
        }
        ++this.barCount;
        if (this.barCount < o.updateTicks) {
            return;
        }
        this.barCount = 0;
        boolean counting = this.isCountingDown(o);
        for (Map.Entry<String, Config.WorldSettings> e : this.plugin.config().worlds().entrySet()) {
            String text;
            Phase ph;
            World w = Bukkit.getWorld((String)e.getValue().name);
            if (w == null || (ph = this.plugin.worlds().phase(w.getName())) == null) continue;
            BarState bs = this.stateFor(o, w, ph, counting);
            String string = text = bs == null ? null : this.textFor(bs, o);
            if (StatusBarManager.isActionbar(text)) {
                if (this.lastAlertShown.get(e.getKey()) != ph) {
                    this.lastAlertShown.put(e.getKey(), ph);
                    this.sendPhaseAlert(w, text);
                }
                this.removeWorldBar(e.getKey(), this.bars.get(e.getKey()));
                continue;
            }
            this.lastAlertShown.remove(e.getKey());
            BossBar bar = this.bars.get(e.getKey());
            if (bs == null) {
                this.removeWorldBar(e.getKey(), bar);
                continue;
            }
            this.apply(o, w, ph, bs, e.getKey());
        }
    }

    private boolean isCountingDown(Config.StatusBarOptions o) {
        long every;
        if (!MODE_COUNTDOWN.equals(o.mode)) {
            return false;
        }
        long elapsed = (System.currentTimeMillis() - this.epochMs) / 1000L;
        return Math.floorMod(elapsed, every = Math.max(1L, o.countdownEverySeconds)) < o.countdownShowSeconds;
    }

    private BarState stateFor(Config.StatusBarOptions o, World w, Phase ph, boolean counting) {
        if (ph == Phase.PVP) {
            return BarState.PVP;
        }
        switch (o.mode) {
            case "ALWAYS": {
                return BarState.PVE;
            }
            case "COUNTDOWN": {
                return counting ? BarState.COUNTDOWN : null;
            }
        }
        return null;
    }

    private String textFor(BarState bs, Config.StatusBarOptions o) {
        switch (bs.ordinal()) {
            case 1: {
                return o.pvpText;
            }
            case 2: {
                return o.countdownText;
            }
        }
        return o.pveText;
    }

    private static int parseIntSafe(String s, int def) {
        try {
            return Integer.parseInt(s.trim());
        }
        catch (Exception e) {
            return def;
        }
    }

    private static boolean isActionbar(String text) {
        return text != null && (ACTIONBAR_PREFIX.matcher(text).matches() || ACTIONBAR_SIMPLE.matcher(text).matches());
    }

    private void sendPhaseAlert(World w, String text) {
        String raw;
        int seconds;
        Matcher m = ACTIONBAR_PREFIX.matcher(text);
        if (m.matches()) {
            seconds = StatusBarManager.parseIntSafe(m.group(1), 5);
            raw = m.group(2);
        } else {
            Matcher ms = ACTIONBAR_SIMPLE.matcher(text);
            if (!ms.matches()) {
                return;
            }
            seconds = 5;
            raw = ms.group(1);
        }
        raw = raw.replace("{world}", w.getName());
        for (Player p : w.getPlayers()) {
            if (this.plugin.hasRulesBypass(p)) continue;
            this.plugin.lang().sendActionbar(p, raw, seconds);
        }
    }

    private void apply(Config.StatusBarOptions o, World w, Phase ph, BarState bs, String key) {
        BossBar bar = this.bars.computeIfAbsent(key, k -> Bukkit.createBossBar((String)" ", (BarColor)o.pveColor, (BarStyle)o.style, (BarFlag[])new BarFlag[0]));
        List<Player> desired = this.playersIn(w);
        this.reconcile(bar, desired);
        if (desired.isEmpty() && bar.getPlayers().isEmpty()) {
            return;
        }
        switch (bs.ordinal()) {
            case 1: {
                bar.setColor(o.pvpColor);
                bar.setProgress(o.pvpFill);
                bar.setTitle(this.legacy(o.pvpText, w));
                break;
            }
            case 2: {
                long sec = this.plugin.worlds().nextChangeSeconds(w.getName());
                Phase next = this.plugin.worlds().nextPhase(w.getName());
                bar.setColor(o.countdownColor);
                bar.setProgress(0.5);
                bar.setTitle(this.legacy(o.countdownText.replace("{time}", this.plugin.timeFmt().format(sec)).replace("{next-phase}", this.phaseName(next)), w));
                break;
            }
            default: {
                bar.setColor(o.pveColor);
                bar.setProgress(o.pveFill);
                bar.setTitle(this.legacy(o.pveText, w));
            }
        }
        this.plugin.dbg("StatusBar: " + w.getName() + " -> " + String.valueOf((Object)bs) + " (\u0444\u0430\u0437\u0430 " + String.valueOf((Object)ph) + ")");
    }

    private String phaseName(Phase ph) {
        return ph == null ? "" : this.plugin.lang().get("phase-name." + ph.name().toLowerCase());
    }

    private String legacy(String text, World w) {
        return LEGACY_SECTION.serialize(Msg.color(text.replace("{world}", w.getName())));
    }

    private List<Player> playersIn(World w) {
        ArrayList<Player> out = new ArrayList<Player>(w.getPlayers());
        return out;
    }

    private void reconcile(BossBar bar, List<Player> desired) {
        HashSet<Player> cur = new HashSet<Player>(bar.getPlayers());
        for (Player p : desired) {
            if (cur.contains(p)) continue;
            bar.addPlayer(p);
        }
        for (Player p : cur) {
            if (desired.contains(p)) continue;
            bar.removePlayer(p);
        }
    }

    private void removeWorldBar(String key, BossBar bar) {
        if (bar == null) {
            return;
        }
        for (Player p : new ArrayList<Player>(bar.getPlayers())) {
            bar.removePlayer(p);
        }
        this.bars.remove(key);
    }

    public void sendTemporaryBossbar(Player p, String raw, int seconds) {
        if (p == null || raw == null || raw.isBlank()) {
            return;
        }
        UUID id = p.getUniqueId();
        this.hideTemporaryBossbar(id);
        String resolved = Papi.set((OfflinePlayer)p, raw);
        if (resolved == null || resolved.isBlank()) {
            return;
        }
        BossBar b = Bukkit.createBossBar((String)LEGACY_SECTION.serialize(Msg.color(resolved)), (BarColor)BarColor.PURPLE, (BarStyle)BarStyle.SOLID, (BarFlag[])new BarFlag[0]);
        b.addPlayer(p);
        b.setVisible(true);
        this.tempBars.put(id, b);
        int sec = Math.max(0, seconds);
        if (sec > 0) {
            int tid = this.plugin.getServer().getScheduler().runTaskLater((Plugin)this.plugin, () -> {
                if (this.tempBars.get(id) == b) {
                    this.hideTemporaryBossbar(id);
                }
            }, (long)sec * 20L).getTaskId();
            this.tempTasks.put(id, tid);
        }
    }

    public void hideTemporaryBossbar(UUID id) {
        BossBar b;
        if (id == null) {
            return;
        }
        Integer tid = this.tempTasks.remove(id);
        if (tid != null) {
            this.plugin.getServer().getScheduler().cancelTask(tid.intValue());
        }
        if ((b = this.tempBars.remove(id)) != null) {
            b.removeAll();
            b.setVisible(false);
        }
    }

    private void hideAllTempBars() {
        for (UUID id : new ArrayList<UUID>(this.tempBars.keySet())) {
            this.hideTemporaryBossbar(id);
        }
        this.tempTasks.clear();
    }

    private void hideAll() {
        for (BossBar bar : this.bars.values()) {
            for (Player p : new ArrayList<Player>(bar.getPlayers())) {
                bar.removePlayer(p);
            }
        }
        this.bars.clear();
    }

    private static enum BarState {
        PVE,
        PVP,
        COUNTDOWN;

    }
}
