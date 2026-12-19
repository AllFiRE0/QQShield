/*
 * Decompiled with CFR 0.152.
 */
package dev.qqshield.manager;

import dev.qqshield.QQShield;
import dev.qqshield.config.Config;
import dev.qqshield.hook.WorldGuardHook;
import dev.qqshield.util.Msg;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarFlag;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

public class ArenaManager {
    private final QQShield plugin;
    private final Map<UUID, CombatTag> tags = new HashMap<UUID, CombatTag>();
    private final Map<UUID, Location> lastArenaLoc = new HashMap<UUID, Location>();
    private final Map<UUID, Integer> logoutCounts = new HashMap<UUID, Integer>();
    private final Set<UUID> participants = new LinkedHashSet<UUID>();
    private final Map<UUID, Integer> kills = new HashMap<UUID, Integer>();
    private final Map<UUID, BossBar> bars = new HashMap<UUID, BossBar>();
    private Phase phase = Phase.IDLE;
    private int round = 0;
    private long phaseEndMs = 0L;
    private long phaseDurationMs = 1L;
    private int playersAtRoundStart = 0;
    private boolean waiting = false;
    private UUID winnerId;
    private Location winnerLoc;
    private String winnerNameCache;
    private int winnerKillsCache;
    private Location loserLoc;
    private final Map<UUID, Long> lastLeft = new HashMap<UUID, Long>();
    private final Map<UUID, Long> lastNotify = new HashMap<UUID, Long>();
    private final Map<UUID, Long> lastCombatMsg = new HashMap<UUID, Long>();
    private final Map<UUID, Long> presenceMs = new HashMap<UUID, Long>();
    private final Map<UUID, Long> enteredAt = new HashMap<UUID, Long>();
    private final Random random = new Random();
    private int visualTick = 0;

    public ArenaManager(QQShield plugin) {
        this.plugin = plugin;
    }

    public boolean enabled() {
        Config.ArenaOptions o = this.plugin.config().arena();
        return o != null && o.enabled;
    }

    public boolean match() {
        Config.ArenaOptions o = this.plugin.config().arena();
        return o != null && o.enabled && o.match;
    }

    private boolean roundsEnabled() {
        Config.ArenaRounds r = this.rounds();
        return r != null && r.enabled;
    }

    public Phase phase() {
        return this.phase;
    }

    public String phaseName() {
        if (this.waiting) {
            return "waiting";
        }
        switch (this.phase.ordinal()) {
            case 1: {
                return "countdown";
            }
            case 2: {
                return "round";
            }
            case 3: {
                return "next-round";
            }
            case 4: {
                return "finish";
            }
        }
        return "idle";
    }

    public long timeLeftSeconds() {
        if (this.phase == Phase.IDLE) {
            return 0L;
        }
        return Math.max(0L, (this.phaseEndMs - System.currentTimeMillis()) / 1000L);
    }

    public void shutdown() {
        this.tags.clear();
        this.lastArenaLoc.clear();
        this.logoutCounts.clear();
        this.participants.clear();
        this.kills.clear();
        this.hideAllBars();
        this.phase = Phase.IDLE;
        this.round = 0;
    }

    public void enter(Player p) {
        if (!this.match() || p == null) {
            return;
        }
        UUID id = p.getUniqueId();
        if (this.isFull(p)) {
            this.send(p, this.messages().full, "current", String.valueOf(this.participants.size()), "max", String.valueOf(this.maxPlayers(this.getRegion(p))));
            this.playSound(p, "arena-full");
            return;
        }
        long reentry = this.reentrySeconds(p);
        if (reentry > 0L) {
            this.send(p, this.messages().reentry, "seconds", String.valueOf(reentry));
            this.playSound(p, "arena-full");
            return;
        }
        boolean fresh = this.participants.add(id);
        this.kills.putIfAbsent(id, 0);
        if (fresh) {
            this.enteredAt.put(id, System.currentTimeMillis());
            this.send(p, this.messages().entry, "player_name", p.getName());
            this.playSound(p, "entry");
        }
        if (this.phase == Phase.IDLE) {
            this.startCountdown();
        }
        this.attachBar(p);
        this.updateBar(p);
    }

    public int minPlayers(String region) {
        Config.ArenaOptions o = this.arena();
        if (o == null) {
            return 0;
        }
        int[] pair = o.playerLimits.get(region == null ? "" : region.toLowerCase(Locale.ROOT));
        if (pair != null) {
            return pair[0];
        }
        return o.minPlayers;
    }

    public int maxPlayers(String region) {
        Config.ArenaOptions o = this.arena();
        if (o == null) {
            return 0;
        }
        int[] pair = o.playerLimits.get(region == null ? "" : region.toLowerCase(Locale.ROOT));
        if (pair != null) {
            return pair[1];
        }
        return o.maxPlayers;
    }

    public boolean isFull(Player p) {
        if (p == null || !this.enabled()) {
            return false;
        }
        if (this.participants.contains(p.getUniqueId())) {
            return false;
        }
        int max = this.maxPlayers(this.getRegion(p));
        if (max <= 0) {
            return false;
        }
        return this.participants.size() >= max;
    }

    public boolean waitingForPlayers() {
        return this.waiting;
    }

    public void notifyFull(Player p) {
        if (p == null) {
            return;
        }
        if (!this.notifyAllowed(p)) {
            return;
        }
        this.send(p, this.messages().full, "current", String.valueOf(this.participants.size()), "max", String.valueOf(this.maxPlayers(this.getRegion(p))));
        this.playSound(p, "arena-full");
    }

    public void leave(Player p) {
        if (p == null) {
            return;
        }
        UUID id = p.getUniqueId();
        boolean wasParticipant = this.participants.remove(id);
        if (wasParticipant) {
            Long since;
            if (this.matchStarted()) {
                this.lastLeft.put(id, System.currentTimeMillis());
            }
            if ((since = this.enteredAt.remove(id)) != null) {
                this.presenceMs.merge(id, System.currentTimeMillis() - since, Long::sum);
            }
            this.send(p, this.messages().exit, "player_name", p.getName());
        }
        this.tags.remove(id);
        this.removeBar(id);
        this.lastArenaLoc.remove(id);
        if (this.participants.isEmpty() && this.phase != Phase.IDLE) {
            this.reset();
        }
    }

    private boolean matchStarted() {
        return this.phase == Phase.ACTIVE || this.phase == Phase.DELAY || this.phase == Phase.STOPPING;
    }

    public long reentrySeconds(Player p) {
        if (p == null) {
            return 0L;
        }
        long cooldown = this.reentryCooldownSeconds();
        if (cooldown <= 0L) {
            return 0L;
        }
        Long left = this.lastLeft.get(p.getUniqueId());
        if (left == null) {
            return 0L;
        }
        long diff = (System.currentTimeMillis() - left) / 1000L;
        long rest = cooldown - diff;
        return rest > 0L ? rest : 0L;
    }

    private long reentryCooldownSeconds() {
        Config.ArenaOptions o = this.arena();
        return o == null ? 0L : o.reentryCooldownSeconds;
    }

    public void notifyReentry(Player p) {
        if (p == null) {
            return;
        }
        if (!this.notifyAllowed(p)) {
            return;
        }
        this.send(p, this.messages().reentry, "seconds", String.valueOf(this.reentrySeconds(p)));
        this.playSound(p, "arena-full");
    }

    private boolean notifyAllowed(Player p) {
        long now = System.currentTimeMillis();
        long cd = Math.max(0L, this.arena() == null ? 5L : this.arena().notifyCooldownSeconds) * 1000L;
        Long last = this.lastNotify.get(p.getUniqueId());
        if (last != null && now - last < cd) {
            return false;
        }
        this.lastNotify.put(p.getUniqueId(), now);
        return true;
    }

    private long presenceMs(UUID id) {
        long total = this.presenceMs.getOrDefault(id, 0L);
        Long since = this.enteredAt.get(id);
        if (since != null) {
            total += System.currentTimeMillis() - since;
        }
        return total;
    }

    public void removeParticipant(Player p) {
        if (p == null) {
            return;
        }
        this.participants.remove(p.getUniqueId());
        this.removeBar(p.getUniqueId());
    }

    public boolean isParticipant(Player p) {
        return p != null && this.participants.contains(p.getUniqueId());
    }

    public Set<UUID> participantIds() {
        return new LinkedHashSet<UUID>(this.participants);
    }

    public int participantCount() {
        return this.participants.size();
    }

    public void startRound(Player p) {
        this.enter(p);
    }

    private void startCountdown() {
        if (!this.roundsEnabled()) {
            return;
        }
        this.round = 0;
        this.winnerId = null;
        this.winnerLoc = null;
        this.loserLoc = null;
        this.winnerNameCache = null;
        this.winnerKillsCache = 0;
        this.presenceMs.clear();
        this.enteredAt.clear();
        this.phase = Phase.STARTING;
        long sec = Math.max(0L, this.plugin.config().arena().timerStart);
        this.phaseDurationMs = Math.max(1L, sec * 1000L);
        this.phaseEndMs = System.currentTimeMillis() + this.phaseDurationMs;
        int min = this.minPlayers(this.primaryRegion());
        boolean bl = this.waiting = min > 0 && this.participants.size() < min;
        if (!this.waiting) {
            this.broadcastTitle(this.messages().countdown, "seconds", String.valueOf(sec), "round", String.valueOf(this.round + 1), "total", String.valueOf(this.maxRound()));
            this.playSoundAll("round-start");
        }
    }

    private void beginRound() {
        if (!this.roundsEnabled()) {
            return;
        }
        Config.ArenaRounds r = this.rounds();
        this.waiting = false;
        this.phase = Phase.ACTIVE;
        this.phaseDurationMs = Math.max(5L, r.roundDurationSeconds) * 1000L;
        this.phaseEndMs = System.currentTimeMillis() + this.phaseDurationMs;
        this.playersAtRoundStart = this.participants.size();
        if (r.enabled && r.bonusRound > 0 && this.round == r.bonusRound) {
            this.applyBonus();
        }
        for (UUID id : new ArrayList<UUID>(this.participants)) {
            Player p = Bukkit.getPlayer((UUID)id);
            if (p == null) continue;
            this.runCommands(p, this.plugin.config().arena().startCommands);
        }
        this.broadcastTitle(r.roundStartSubtitle, "round", String.valueOf(this.round), "total", String.valueOf(this.maxRound()));
        this.broadcast(this.messages().roundStart, "round", String.valueOf(this.round), "total", String.valueOf(this.maxRound()));
        this.playSoundAll("round-start");
        this.plugin.dbg("Arena: \u0440\u0430\u0443\u043d\u0434 " + this.round + "/" + this.maxRound() + " \u043d\u0430\u0447\u0430\u043b\u0441\u044f, \u0443\u0447\u0430\u0441\u0442\u043d\u0438\u043a\u043e\u0432: " + this.playersAtRoundStart);
    }

    private void applyBonus() {
        Config.ArenaRounds r = this.rounds();
        for (UUID id : new ArrayList<UUID>(this.participants)) {
            Player p = Bukkit.getPlayer((UUID)id);
            if (p == null) continue;
            this.runCommands(p, r.bonusCommands);
            for (String eff : r.bonusEffects) {
                String[] parts;
                if (eff == null || eff.isBlank() || (parts = eff.trim().split("\\s+")).length < 3) continue;
                try {
                    PotionEffectType type = PotionEffectType.getByName((String)parts[0].toUpperCase(Locale.ROOT));
                    if (type == null) continue;
                    int amplifier = Math.max(0, Integer.parseInt(parts[1]) - 1);
                    int seconds = Math.max(1, Integer.parseInt(parts[2]));
                    p.addPotionEffect(new PotionEffect(type, seconds * 20, amplifier));
                }
                catch (Throwable throwable) {}
            }
        }
        this.broadcast(this.messages().roundStart, "round", String.valueOf(this.round), "total", String.valueOf(this.maxRound()));
    }

    private void roundFinished() {
        if (!this.roundsEnabled()) {
            return;
        }
        Config.ArenaRounds r = this.rounds();
        long roundMs = Math.max(1L, r.roundDurationSeconds) * 1000L;
        int minPercent = Math.max(0, Math.min(100, r.rewardMinPresencePercent));
        for (UUID id : new ArrayList<UUID>(this.participants)) {
            Player p = Bukkit.getPlayer((UUID)id);
            if (p == null) continue;
            if (minPercent > 0 && this.presenceMs(id) < roundMs * (long)minPercent / 100L) {
                this.plugin.dbg("Arena: " + p.getName() + " \u043d\u0435 \u0434\u043e\u0441\u0438\u0434\u0435\u043b \u0440\u0430\u0443\u043d\u0434 \u2014 \u043d\u0430\u0433\u0440\u0430\u0434\u0430 \u043d\u0435 \u0432\u044b\u0434\u0430\u043d\u0430.");
                continue;
            }
            if (!r.rewardsEnabled) continue;
            this.runCommands(p, r.rewardsFor(this.round));
        }
        if (this.round < this.maxRound()) {
            long delay = Math.max(0L, r.roundDelaySeconds);
            this.phase = Phase.DELAY;
            this.phaseDurationMs = Math.max(1L, delay * 1000L);
            this.phaseEndMs = System.currentTimeMillis() + this.phaseDurationMs;
            this.broadcastTitle(this.messages().nextRound, "seconds", String.valueOf(delay), "round", String.valueOf(this.round + 1), "total", String.valueOf(this.maxRound()));
            this.playSoundAll("round-end");
            return;
        }
        this.endCountdown();
    }

    private void endCountdown() {
        if (!this.roundsEnabled()) {
            return;
        }
        this.phase = Phase.STOPPING;
        long sec = Math.max(0L, this.plugin.config().arena().timerStop);
        this.phaseDurationMs = Math.max(1L, sec * 1000L);
        this.phaseEndMs = System.currentTimeMillis() + this.phaseDurationMs;
        this.broadcastTitle(this.messages().roundEnd, "seconds", String.valueOf(sec));
        this.playSoundAll("round-end");
    }

    public void finishArena() {
        if (!this.roundsEnabled()) {
            return;
        }
        if (this.phase == Phase.IDLE && this.participants.isEmpty()) {
            return;
        }
        Config.ArenaRounds r = this.rounds();
        Config.ArenaOptions o = this.arena();
        Config.ArenaFinishOptions f = o == null ? null : o.finish;
        String winnerName = "\u2014";
        UUID winner = null;
        int winnerKills = -1;
        for (UUID id : this.participants) {
            Integer k = this.kills.get(id);
            if (k == null || k <= winnerKills) continue;
            winnerKills = k;
            winner = id;
            Player p = Bukkit.getPlayer((UUID)id);
            winnerName = p != null ? p.getName() : String.valueOf(id);
        }
        this.winnerId = winner;
        this.winnerLoc = null;
        this.loserLoc = null;
        this.winnerNameCache = winnerName;
        this.winnerKillsCache = Math.max(0, winnerKills);
        for (UUID id : new ArrayList<UUID>(this.participants)) {
            Player p = Bukkit.getPlayer((UUID)id);
            if (p == null) continue;
            if (winner != null && winner.equals(id)) {
                this.winnerLoc = p.getLocation();
            } else if (this.loserLoc == null) {
                this.loserLoc = p.getLocation();
            }
            this.runCommands(p, o == null ? List.of() : o.stopCommands);
            if (f != null && f.rewardsEnabled) {
                if (winner != null && winner.equals(id)) {
                    this.runCommands(p, f.winnerRewards);
                } else {
                    this.runCommands(p, f.loserRewards);
                }
            }
            this.applyFinish(p);
        }
        this.broadcastTitle(ArenaManager.fill(this.messages().winner, "winner", winnerName, "kills", String.valueOf(Math.max(0, winnerKills))), new String[0]);
        this.broadcast(ArenaManager.fill(r.finishMessage, "winner", winnerName, "kills", String.valueOf(Math.max(0, winnerKills))), new String[0]);
        this.playSoundAll("winner");
        this.tags.clear();
        this.reset();
        this.plugin.dbg("Arena: \u0430\u0440\u0435\u043d\u0430 \u0437\u0430\u0432\u0435\u0440\u0448\u0435\u043d\u0430, \u043f\u043e\u0431\u0435\u0434\u0438\u0442\u0435\u043b\u044c " + winnerName);
    }

    private void reset() {
        this.phase = Phase.IDLE;
        this.round = 0;
        this.waiting = false;
        this.phaseEndMs = 0L;
        this.phaseDurationMs = 1L;
        this.playersAtRoundStart = 0;
        this.tags.clear();
        this.participants.clear();
        this.kills.clear();
        this.hideAllBars();
    }

    private Location spawnLocation() {
        Config.ArenaRounds r = this.rounds();
        World w = Bukkit.getWorld((String)r.spawnWorld);
        if (w == null) {
            return null;
        }
        Location loc = new Location(w, r.spawnX, r.spawnY, r.spawnZ);
        if (r.spawnY <= 0.0 || r.spawnX == 0.0 && r.spawnY == 0.0 && r.spawnZ == 0.0 || ArenaManager.inVoid(loc)) {
            return w.getSpawnLocation();
        }
        return loc;
    }

    private static boolean inVoid(Location loc) {
        try {
            int z;
            int y;
            World w = loc.getWorld();
            if (w == null) {
                return true;
            }
            int x = loc.getBlockX();
            return w.getBlockAt(x, y = loc.getBlockY(), z = loc.getBlockZ()).isEmpty() && w.getBlockAt(x, y - 1, z).isEmpty();
        }
        catch (Throwable t) {
            return false;
        }
    }

    public int getRound() {
        return this.round;
    }

    public boolean isRoundActive() {
        return this.phase != Phase.IDLE;
    }

    public void nextRound() {
        if (this.phase == Phase.IDLE) {
            return;
        }
        if (this.round < this.maxRound()) {
            ++this.round;
            this.beginRound();
        } else {
            this.endCountdown();
        }
    }

    public void stopArena() {
        if (this.phase == Phase.IDLE) {
            return;
        }
        this.finishArena();
    }

    public void resetArena() {
        this.reset();
        this.plugin.dbg("Arena: \u0436\u0451\u0441\u0442\u043a\u0438\u0439 \u0441\u0431\u0440\u043e\u0441 \u043f\u043e \u043a\u043e\u043c\u0430\u043d\u0434\u0435 \u0430\u0434\u043c\u0438\u043d\u0438\u0441\u0442\u0440\u0430\u0442\u043e\u0440\u0430.");
    }

    public int getMaxRound() {
        return this.maxRound();
    }

    private int maxRound() {
        if (!this.roundsEnabled()) {
            return 0;
        }
        Config.ArenaRounds r = this.rounds();
        int count = Math.max(1, r.count);
        if (r.finalRound > 0 && r.finalRound < count) {
            count = r.finalRound;
        }
        return count;
    }

    private String primaryRegion() {
        for (UUID id : this.participants) {
            String reg;
            Player p = Bukkit.getPlayer((UUID)id);
            if (p == null || (reg = this.getRegion(p)) == null) continue;
            return reg;
        }
        return null;
    }

    public CombatTag getTag(Player p) {
        return p == null ? null : this.tags.get(p.getUniqueId());
    }

    public boolean inCombat(Player p) {
        CombatTag t = this.getTag(p);
        return t != null && t.untilMs > System.currentTimeMillis();
    }

    public void addTag(Player a, Player b, double damage) {
        boolean newOpponentA;
        if (!this.match()) {
            return;
        }
        Config.ArenaCombat c = this.combat();
        if (c == null) {
            return;
        }
        long now = System.currentTimeMillis();
        long end = now + c.tagSeconds * 1000L;
        CombatTag ta = this.tags.get(a.getUniqueId());
        boolean freshA = ta == null || ta.untilMs <= now;
        boolean bl = newOpponentA = ta != null && !ta.opponent.equals(b.getName());
        if (ta == null) {
            ta = new CombatTag(b.getName(), end);
            this.tags.put(a.getUniqueId(), ta);
        }
        ta.opponent = b.getName();
        ta.untilMs = end;
        ta.damageDealt += damage;
        boolean freshB = false;
        boolean newOpponentB = false;
        if (c.tagBoth) {
            CombatTag tb = this.tags.get(b.getUniqueId());
            freshB = tb == null || tb.untilMs <= now;
            boolean bl2 = newOpponentB = tb != null && !tb.opponent.equals(a.getName());
            if (tb == null) {
                tb = new CombatTag(a.getName(), end);
                this.tags.put(b.getUniqueId(), tb);
            }
            tb.opponent = a.getName();
            tb.untilMs = end;
            tb.damageTaken += damage;
        }
        if (freshA || newOpponentA) {
            this.sendCombatStart(a, c);
        }
        if (c.tagBoth && (freshB || newOpponentB)) {
            this.sendCombatStart(b, c);
        }
        this.spawnHitParticles(b);
    }

    private void sendCombatStart(Player p, Config.ArenaCombat c) {
        long now = System.currentTimeMillis();
        Long last = this.lastCombatMsg.get(p.getUniqueId());
        if (last != null && now - last < 3000L) {
            return;
        }
        this.lastCombatMsg.put(p.getUniqueId(), now);
        this.send(p, this.messages().combatStart, "time", String.valueOf(c.tagSeconds));
        this.playSound(p, "hit");
    }

    public void updateLoc(Player p) {
        if (this.getRegion(p) != null) {
            this.lastArenaLoc.put(p.getUniqueId(), p.getLocation());
        }
    }

    public Location getLastLoc(Player p) {
        return p == null ? null : this.lastArenaLoc.get(p.getUniqueId());
    }

    public Location backLocation(Player p) {
        String[] parts;
        Config.ArenaCombat c = this.combat();
        if (c != null && c.teleportBackTo != null && !c.teleportBackTo.isBlank() && (parts = c.teleportBackTo.split(",")).length >= 4) {
            try {
                World w = Bukkit.getWorld((String)parts[0].trim());
                if (w != null) {
                    double x = Double.parseDouble(parts[1].trim());
                    double y = Double.parseDouble(parts[2].trim());
                    double z = Double.parseDouble(parts[3].trim());
                    float yaw = parts.length > 4 ? Float.parseFloat(parts[4].trim()) : 0.0f;
                    float pitch = parts.length > 5 ? Float.parseFloat(parts[5].trim()) : 0.0f;
                    return new Location(w, x, y, z, yaw, pitch);
                }
            }
            catch (Throwable throwable) {
                // empty catch block
            }
        }
        return this.getLastLoc(p);
    }

    public String finishMode() {
        String m;
        Config.ArenaOptions o = this.arena();
        String string = m = o == null || o.finish == null ? "" : o.finish.mode;
        if (m == null || m.isEmpty()) {
            return "COMMANDS";
        }
        switch (m) {
            case "RANDOM": 
            case "COMMANDS": 
            case "NEAREST": 
            case "SAFE_ZONE": 
            case "NONE": 
            case "TELEPORT_SPAWN": {
                return m;
            }
        }
        return "COMMANDS";
    }

    public void applyFinish(Player p) {
        Config.ArenaFinishOptions f;
        if (p == null) {
            return;
        }
        Config.ArenaOptions o = this.arena();
        Config.ArenaFinishOptions arenaFinishOptions = f = o == null ? null : o.finish;
        if (f != null && !f.teleport) {
            return;
        }
        switch (this.finishMode()) {
            case "COMMANDS": {
                if (f == null || f.commands.isEmpty()) break;
                this.runCommands(p, f.commands);
                Player target = p;
                this.plugin.getServer().getScheduler().runTaskLater((Plugin)this.plugin, () -> {
                    if (!target.isOnline()) {
                        return;
                    }
                    if (this.getRegion(target) == null) {
                        return;
                    }
                    Location out = this.nearestOutside(target.getLocation(), o == null ? List.of() : o.regions, 32, 2);
                    if (out != null) {
                        target.teleport(out);
                        this.plugin.dbg("Arena: \u043a\u043e\u043c\u0430\u043d\u0434\u0430 \u0432\u043e\u0437\u0432\u0440\u0430\u0442\u0430 \u043d\u0435 \u0441\u0440\u0430\u0431\u043e\u0442\u0430\u043b\u0430 \u2014 " + target.getName() + " \u0432\u044b\u043d\u0435\u0441\u0435\u043d \u0437\u0430 \u043f\u0440\u0435\u0434\u0435\u043b\u044b \u0440\u0435\u0433\u0438\u043e\u043d\u0430.");
                    }
                }, 5L);
                break;
            }
            case "NEAREST": {
                Location out = this.nearestOutside(p.getLocation(), o == null ? List.of() : o.regions, 32, 2);
                if (out == null) break;
                p.teleport(out);
                break;
            }
            case "SAFE_ZONE": {
                Location loc = this.safeZoneLocation();
                if (loc == null) break;
                p.teleport(loc);
                break;
            }
            case "NONE": {
                break;
            }
            default: {
                Location loc = this.spawnLocation();
                if (loc == null) break;
                p.teleport(loc);
                break;
            }
        }
    }

    private Location randomLocation() {
        Location base = this.safeZoneLocation();
        if (base == null) {
            return null;
        }
        World w = base.getWorld();
        if (w == null) {
            return base;
        }
        Config.ArenaFinishOptions f = this.arena().finish;
        int radius = f == null ? 40 : f.randomRadius;
        int minY = f == null ? 60 : f.randomMinY;
        int maxY = f == null ? 100 : f.randomMaxY;
        double angle = this.random.nextDouble() * Math.PI * 2.0;
        double dist = this.random.nextDouble() * (double)Math.max(1, radius);
        int x = base.getBlockX() + (int)Math.round(Math.cos(angle) * dist);
        int z = base.getBlockZ() + (int)Math.round(Math.sin(angle) * dist);
        int y = maxY > minY ? minY + this.random.nextInt(maxY - minY + 1) : minY;
        Location ground = ArenaManager.safeGround(new Location(w, (double)x, (double)y, (double)z));
        return ground != null ? ground : base;
    }

    public Location safeZoneLocation() {
        World w;
        Config.ArenaOptions o = this.arena();
        if (o != null && o.safeZoneSet && (w = Bukkit.getWorld((String)o.safeWorld)) != null) {
            Location loc = new Location(w, o.safeX, o.safeY, o.safeZ);
            Location ground = ArenaManager.safeGround(loc);
            return ground != null ? ground : loc;
        }
        return this.spawnLocation();
    }

    private static Location safeGround(Location loc) {
        if (loc == null || loc.getWorld() == null) {
            return null;
        }
        World w = loc.getWorld();
        int x = loc.getBlockX();
        int z = loc.getBlockZ();
        int y = Math.min(loc.getBlockY(), w.getMaxHeight() - 3);
        int min = w.getMinHeight() + 1;
        for (int i = 0; i < 256 && y >= min; ++i, --y) {
            if (!w.getBlockAt(x, y - 1, z).isSolid() || !w.getBlockAt(x, y, z).isEmpty() || !w.getBlockAt(x, y + 1, z).isEmpty()) continue;
            return new Location(w, (double)x + 0.5, (double)y, (double)z + 0.5, loc.getYaw(), loc.getPitch());
        }
        return null;
    }

    public boolean shouldPushOut(Player p) {
        Config.ArenaPushOutOptions po;
        Config.ArenaPushOutOptions arenaPushOutOptions = po = this.arena() == null ? null : this.arena().pushOut;
        if (po == null || !po.enabled || p == null) {
            return false;
        }
        if ("ANY".equals(po.mode)) {
            return true;
        }
        return p.isGliding() || p.isFlying();
    }

    public Location pushOutLocation(Player p) {
        Location found;
        String dest;
        Config.ArenaPushOutOptions po = this.arena() == null ? null : this.arena().pushOut;
        Config.ArenaOptions o = this.arena();
        String string = dest = po == null ? "NEAREST" : po.destination;
        if ("SAFE".equals(dest)) {
            return this.safeZoneLocation();
        }
        if ("SPAWN".equals(dest)) {
            World w = p.getWorld();
            return w.getSpawnLocation();
        }
        if (o != null && (found = this.nearestOutside(p.getLocation(), o.regions, po == null ? 32 : po.maxRadius, po == null ? 2 : po.padding)) != null) {
            return found;
        }
        return this.safeZoneLocation();
    }

    private Location nearestOutside(Location from, List<String> regionNames, int maxRadius, int padding) {
        if (from == null || from.getWorld() == null) {
            return null;
        }
        World w = from.getWorld();
        int px = from.getBlockX();
        int pz = from.getBlockZ();
        for (int r = padding; r <= maxRadius; ++r) {
            for (int dx = -r; dx <= r; ++dx) {
                for (int dz = -r; dz <= r; ++dz) {
                    Location ground;
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    int x = px + dx;
                    int z = pz + dz;
                    Location probe = new Location(w, (double)x, (double)from.getBlockY(), (double)z);
                    if (regionNames != null && WorldGuardHook.regionFrom(probe, regionNames) != null || (ground = ArenaManager.safeGround(probe)) == null) continue;
                    return ground;
                }
            }
        }
        return null;
    }

    public boolean pushOut(Player p) {
        Config.ArenaPushOutOptions po;
        Config.ArenaPushOutOptions arenaPushOutOptions = po = this.arena() == null ? null : this.arena().pushOut;
        if (po == null || !po.enabled || p == null) {
            return false;
        }
        Location out = this.pushOutLocation(p);
        if (out == null) {
            return false;
        }
        if (po.teleport) {
            p.teleport(out);
        } else {
            double dz;
            Location from = p.getLocation();
            double dx = out.getX() - from.getX();
            double len = Math.sqrt(dx * dx + (dz = out.getZ() - from.getZ()) * dz);
            if (len < 0.1) {
                p.teleport(out);
            } else {
                p.setVelocity(new Vector(dx / len * 1.4, 0.25, dz / len * 1.4));
            }
        }
        this.send(p, this.messages().pushedOut, new String[0]);
        this.playSound(p, "push-out");
        this.plugin.dbg("Arena: " + p.getName() + " \u0432\u044b\u0442\u043e\u043b\u043a\u043d\u0443\u0442 \u0437\u0430 \u043f\u0440\u0435\u0434\u0435\u043b\u044b \u0440\u0435\u0433\u0438\u043e\u043d\u0430.");
        return true;
    }

    public Location arenaCenter(Player p) {
        Location c;
        Config.ArenaOptions o = this.arena();
        if (o == null) {
            return null;
        }
        if (p != null && (c = WorldGuardHook.regionCenter(p.getLocation(), o.regions)) != null) {
            return c;
        }
        for (UUID id : this.participants) {
            Location c2;
            Player pl = Bukkit.getPlayer((UUID)id);
            if (pl == null || (c2 = WorldGuardHook.regionCenter(pl.getLocation(), o.regions)) == null) continue;
            return c2;
        }
        return null;
    }

    public UUID winnerId() {
        return this.winnerId;
    }

    public Location winnerLocation() {
        return this.winnerLoc;
    }

    public Location loserLocation() {
        return this.loserLoc;
    }

    public String participantsList() {
        StringBuilder sb = new StringBuilder();
        for (UUID id : this.participants) {
            Player p = Bukkit.getPlayer((UUID)id);
            if (p == null) continue;
            if (sb.length() > 0) {
                sb.append(", ");
            }
            sb.append(p.getName()).append(" (").append(p.getLocation().getBlockX()).append(", ").append(p.getLocation().getBlockY()).append(", ").append(p.getLocation().getBlockZ()).append(')');
        }
        return sb.toString();
    }

    public String getRegion(Player p) {
        if (!this.enabled() || p == null) {
            return null;
        }
        Config.ArenaOptions o = this.plugin.config().arena();
        if (o == null || o.regions == null || o.regions.isEmpty()) {
            return null;
        }
        return WorldGuardHook.regionFrom(p.getLocation(), o.regions);
    }

    public int addLogout(Player p) {
        int count = this.logoutCounts.getOrDefault(p.getUniqueId(), 0) + 1;
        this.logoutCounts.put(p.getUniqueId(), count);
        return count;
    }

    public void resetLogout(Player p) {
        if (p != null) {
            this.logoutCounts.remove(p.getUniqueId());
        }
    }

    public void addKill(Player p) {
        if (p == null || !this.match()) {
            return;
        }
        if (!this.participants.contains(p.getUniqueId())) {
            return;
        }
        this.kills.merge(p.getUniqueId(), 1, Integer::sum);
        this.broadcast(ArenaManager.fill(this.messages().killFeed, "player_name", p.getName(), "kills", String.valueOf(this.getKills(p))), new String[0]);
        this.playSoundAll("kill");
    }

    public int getKills(Player p) {
        return p == null ? 0 : this.kills.getOrDefault(p.getUniqueId(), 0);
    }

    public void tick() {
        if (!this.enabled()) {
            return;
        }
        if (!this.match()) {
            if (!(this.phase == Phase.IDLE && this.participants.isEmpty() && this.tags.isEmpty() && this.bars.isEmpty())) {
                this.reset();
            }
            return;
        }
        long now = System.currentTimeMillis();
        this.tags.entrySet().removeIf(e -> ((CombatTag)e.getValue()).untilMs <= now);
        if (!this.lastLeft.isEmpty() && this.visualTick % 100 == 0) {
            long maxAge = Math.max(60L, this.reentryCooldownSeconds() * 4L) * 1000L;
            this.lastLeft.entrySet().removeIf(e -> now - (Long)e.getValue() > maxAge);
        }
        if (!this.roundsEnabled()) {
            this.phase = Phase.IDLE;
            this.round = 0;
            this.waiting = false;
            this.phaseEndMs = 0L;
            this.phaseDurationMs = 0L;
            this.updateCombatBars();
            ++this.visualTick;
            return;
        }
        switch (this.phase.ordinal()) {
            case 1: {
                boolean enough;
                int min = this.minPlayers(this.primaryRegion());
                boolean bl = enough = min <= 0 || this.participants.size() >= min;
                if (!enough) {
                    this.waiting = true;
                    if (now < this.phaseEndMs) break;
                    this.phaseEndMs = now + 1000L;
                    break;
                }
                if (this.waiting) {
                    this.waiting = false;
                    long start = Math.max(0L, this.plugin.config().arena().timerStart);
                    this.phaseDurationMs = Math.max(1L, start * 1000L);
                    this.phaseEndMs = now + this.phaseDurationMs;
                    this.broadcastTitle(this.messages().countdown, "seconds", String.valueOf(start), "round", String.valueOf(this.round + 1), "total", String.valueOf(this.maxRound()));
                    this.playSoundAll("round-start");
                    break;
                }
                if (now < this.phaseEndMs) break;
                ++this.round;
                this.beginRound();
                break;
            }
            case 3: {
                if (now < this.phaseEndMs) break;
                ++this.round;
                this.beginRound();
                break;
            }
            case 2: {
                if (now < this.phaseEndMs) break;
                this.roundFinished();
                break;
            }
            case 4: {
                if (now < this.phaseEndMs) break;
                this.finishArena();
                break;
            }
        }
        Config.ArenaRounds r = this.rounds();
        if (this.phase == Phase.ACTIVE && "LAST_ALIVE".equals(r.winnerMode) && this.playersAtRoundStart > 1 && this.participants.size() == 1) {
            this.finishArena();
            return;
        }
        int min = this.minPlayers(this.primaryRegion());
        if (min > 0 && this.phase != Phase.IDLE && this.phase != Phase.STARTING && this.participants.size() < min) {
            this.plugin.dbg("Arena: \u0443\u0447\u0430\u0441\u0442\u043d\u0438\u043a\u043e\u0432 \u043c\u0435\u043d\u044c\u0448\u0435 \u043c\u0438\u043d\u0438\u043c\u0443\u043c\u0430 (" + this.participants.size() + "/" + min + ") \u2014 \u0430\u0440\u0435\u043d\u0430 \u0437\u0430\u0432\u0435\u0440\u0448\u0430\u0435\u0442\u0441\u044f.");
            this.finishArena();
            return;
        }
        for (UUID id : new ArrayList<UUID>(this.participants)) {
            Player p = Bukkit.getPlayer((UUID)id);
            if (p == null || !p.isOnline()) continue;
            this.updateBar(p);
            if (this.visualTick % 4 != 0) continue;
            this.updateActionBar(p);
        }
        ++this.visualTick;
    }

    private void attachBar(Player p) {
        if (!this.roundsEnabled()) {
            return;
        }
        if (!this.visual().bossbar) {
            return;
        }
        UUID id = p.getUniqueId();
        BossBar bar = this.bars.get(id);
        if (bar == null) {
            bar = Bukkit.createBossBar((String)" ", (BarColor)BarColor.GREEN, (BarStyle)BarStyle.SOLID, (BarFlag[])new BarFlag[0]);
            bar.setVisible(true);
            this.bars.put(id, bar);
        }
        if (!bar.getPlayers().contains(p)) {
            bar.addPlayer(p);
        }
    }

    private void updateBar(Player p) {
        if (!this.roundsEnabled()) {
            return;
        }
        Config.ArenaVisual v = this.visual();
        if (!v.bossbar) {
            return;
        }
        this.attachBar(p);
        BossBar bar = this.bars.get(p.getUniqueId());
        if (bar == null) {
            return;
        }
        long left = Math.max(0L, this.phaseEndMs - System.currentTimeMillis());
        if (this.waiting) {
            int min = this.minPlayers(this.primaryRegion());
            bar.setProgress(1.0);
            bar.setColor(v.bossbarColorStart);
            String waitingText = ArenaManager.fill(this.messages().waiting, "current", String.valueOf(this.participants.size()), "min", String.valueOf(min), "total", String.valueOf(this.maxRound()));
            bar.setTitle(LegacyComponentSerializer.legacySection().serialize(Msg.color(waitingText)));
            return;
        }
        bar.setProgress(this.phaseDurationMs > 0L ? Math.min(1.0, (double)left / (double)this.phaseDurationMs) : 0.0);
        bar.setColor(this.phase == Phase.ACTIVE ? v.bossbarColorActive : (this.phase == Phase.STOPPING ? v.bossbarColorStop : v.bossbarColorStart));
        String title = ArenaManager.fill(v.bossbarTitle, "round", String.valueOf(Math.max(1, this.round)), "total", String.valueOf(this.maxRound()), "time", ArenaManager.formatTime(left / 1000L), "kills", String.valueOf(this.getKills(p)), "state", this.phaseName());
        bar.setTitle(LegacyComponentSerializer.legacySection().serialize(Msg.color(title)));
    }

    private void updateActionBar(Player p) {
        if (!this.roundsEnabled()) {
            return;
        }
        Config.ArenaVisual v = this.visual();
        if (!v.actionbar) {
            return;
        }
        String state = "";
        CombatTag t = this.tags.get(p.getUniqueId());
        if (t != null) {
            state = ArenaManager.fill(this.messages().tag, "opponent", t.opponent, "time", String.valueOf(Math.max(0L, (t.untilMs - System.currentTimeMillis()) / 1000L)));
        }
        String text = ArenaManager.fill(v.actionbarText, "kills", String.valueOf(this.getKills(p)), "state", state, "round", String.valueOf(Math.max(1, this.round)), "total", String.valueOf(this.maxRound()), "time", ArenaManager.formatTime(this.timeLeftSeconds()));
        this.sendActionBar(p, text);
    }

    private void updateCombatBars() {
        Config.ArenaOptions o = this.arena();
        Config.ArenaVisual v = o == null ? null : o.visual;
        long now = System.currentTimeMillis();
        HashMap<UUID, Player> active = new HashMap<UUID, Player>();
        if (v != null && v.bossbar) {
            for (Map.Entry entry : this.tags.entrySet()) {
                Player p;
                CombatTag tag = (CombatTag)entry.getValue();
                if (tag.untilMs <= now || (p = Bukkit.getPlayer((UUID)((UUID)entry.getKey()))) == null || !p.isOnline() || p.isDead()) continue;
                active.put((UUID)entry.getKey(), p);
            }
        }
        for (UUID uUID : new ArrayList<UUID>(this.bars.keySet())) {
            if (active.containsKey(uUID)) continue;
            this.removeBar(uUID);
        }
        if (active.isEmpty()) {
            return;
        }
        long tagMs = Math.max(1L, o == null || o.combat == null ? 15L : o.combat.tagSeconds) * 1000L;
        for (Map.Entry entry : active.entrySet()) {
            Player p = (Player)entry.getValue();
            CombatTag tag = this.tags.get(entry.getKey());
            long left = tag.untilMs - now;
            long seconds = (long)Math.ceil((double)left / 1000.0);
            String text = v.bossbarTitle.replace("{time}", seconds + "\u0441").replace("{opponent}", tag.opponent).replace("{kills}", String.valueOf(this.getKills(p))).replace("{state}", "\u0431\u043e\u0439").replace("{round}", "0").replace("{total}", "0");
            String title = LegacyComponentSerializer.legacySection().serialize(Msg.color(text));
            BossBar bar = this.bars.get(entry.getKey());
            if (bar == null) {
                bar = Bukkit.createBossBar((String)" ", (BarColor)v.bossbarColorActive, (BarStyle)BarStyle.SOLID, (BarFlag[])new BarFlag[0]);
                this.bars.put((UUID)entry.getKey(), bar);
            }
            if (!title.equals(bar.getTitle())) {
                bar.setTitle(title);
            }
            bar.setColor(v.bossbarColorActive);
            bar.setProgress(Math.max(0.0, Math.min(1.0, (double)left / (double)tagMs)));
            if (!bar.getPlayers().contains(p)) {
                bar.addPlayer(p);
            }
            bar.setVisible(true);
        }
    }

    private void spawnHitParticles(Player victim) {
        Config.ArenaVisual v = this.visual();
        if (!v.hitParticles || victim == null) {
            return;
        }
        try {
            Particle type = Particle.valueOf((String)v.hitParticle.trim().toUpperCase(Locale.ROOT));
            victim.getWorld().spawnParticle(type, victim.getLocation().add(0.0, 1.0, 0.0), 12, 0.3, 0.5, 0.3, 0.0);
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }

    private void removeBar(UUID id) {
        BossBar bar = this.bars.remove(id);
        if (bar != null) {
            bar.removeAll();
            bar.setVisible(false);
        }
    }

    private void hideAllBars() {
        for (UUID id : new ArrayList<UUID>(this.bars.keySet())) {
            this.removeBar(id);
        }
    }

    public void playSound(Player p, String key) {
        if (p == null) {
            return;
        }
        String spec = this.plugin.config().arena().sounds.get(key.toLowerCase(Locale.ROOT));
        if (spec == null || spec.isBlank()) {
            return;
        }
        String[] parts = spec.trim().split("\\s+");
        String name = parts[0].toUpperCase(Locale.ROOT);
        float volume = parts.length > 1 ? ArenaManager.parseFloat(parts[1], 1.0f) : 1.0f;
        float pitch = parts.length > 2 ? ArenaManager.parseFloat(parts[2], 1.0f) : 1.0f;
        try {
            p.playSound(p.getLocation(), name, volume, pitch);
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }

    public void playSoundAll(String key) {
        for (UUID id : new ArrayList<UUID>(this.participants)) {
            Player p = Bukkit.getPlayer((UUID)id);
            if (p == null) continue;
            this.playSound(p, key);
        }
    }

    private void broadcastTitle(String template, String ... kv) {
        if (template == null || template.isBlank()) {
            return;
        }
        String text = ArenaManager.fill(template, kv);
        boolean channel = this.plugin.lang().hasChannelPrefix(text);
        for (UUID id : new ArrayList<UUID>(this.participants)) {
            Player p = Bukkit.getPlayer((UUID)id);
            if (p == null || !p.isOnline()) continue;
            if (channel) {
                this.plugin.lang().sendRaw(p, text);
                continue;
            }
            this.plugin.lang().sendRaw(p, "title!" + text);
        }
    }

    private void broadcast(String template, String ... kv) {
        if (template == null || template.isBlank()) {
            return;
        }
        String text = ArenaManager.fill(template, kv);
        for (UUID id : new ArrayList<UUID>(this.participants)) {
            Player p = Bukkit.getPlayer((UUID)id);
            if (p == null || !p.isOnline()) continue;
            this.plugin.lang().sendRaw(p, text);
        }
    }

    public void sendActionBar(Player p, String text) {
        if (p == null || text == null || text.isBlank()) {
            return;
        }
        if (this.plugin.lang().hasChannelPrefix(text)) {
            this.plugin.lang().sendRaw(p, text);
            return;
        }
        p.sendActionBar(Msg.color(text));
    }

    private void send(Player p, String template, String ... kv) {
        if (p == null || template == null || template.isBlank()) {
            return;
        }
        this.plugin.lang().sendRaw(p, ArenaManager.fill(template, kv));
    }

    public void sendMessage(Player p, String template, String ... kv) {
        if (p == null || template == null || template.isBlank()) {
            return;
        }
        this.plugin.lang().sendRaw(p, ArenaManager.fill(template, kv));
    }

    private static String fill(String template, String ... kv) {
        if (template == null) {
            return "";
        }
        String out = template;
        int i = 0;
        while (i + 1 < kv.length) {
            if (kv[i + 1] != null) {
                out = out.replace("%" + kv[i] + "%", kv[i + 1]).replace("{" + kv[i] + "}", kv[i + 1]);
            }
            i += 2;
        }
        return out;
    }

    private static String formatTime(long seconds) {
        long m = Math.max(0L, seconds) / 60L;
        long s = Math.max(0L, seconds) % 60L;
        return String.format(Locale.ROOT, "%02d:%02d", m, s);
    }

    private static float parseFloat(String v, float def) {
        try {
            return Float.parseFloat(v.trim());
        }
        catch (Exception e) {
            return def;
        }
    }

    public void runCommands(Player p, List<String> cmds) {
        if (p == null || cmds == null) {
            return;
        }
        for (String c : cmds) {
            if (c == null || c.isBlank()) continue;
            String cmd = ArenaManager.fill(c, "player_name", p.getName(), "player", p.getName(), "winner", this.winnerNameCache == null ? "" : this.winnerNameCache, "kills", String.valueOf(this.winnerKillsCache), "player_kills", String.valueOf(this.getKills(p)), "round", String.valueOf(this.round), "total", String.valueOf(this.maxRound()));
            if (cmd.toLowerCase(Locale.ROOT).startsWith("asconsole! ")) {
                Bukkit.dispatchCommand((CommandSender)Bukkit.getConsoleSender(), (String)cmd.substring(11));
                continue;
            }
            if (cmd.toLowerCase(Locale.ROOT).startsWith("asplayer! ")) {
                p.performCommand(cmd.substring(10));
                continue;
            }
            Bukkit.dispatchCommand((CommandSender)Bukkit.getConsoleSender(), (String)cmd);
        }
    }

    private Config.ArenaOptions arena() {
        return this.plugin.config().arena();
    }

    private Config.ArenaMessages messages() {
        Config.ArenaOptions o = this.arena();
        return o == null ? null : o.messages;
    }

    private Config.ArenaCombat combat() {
        Config.ArenaOptions o = this.arena();
        return o == null ? null : o.combat;
    }

    private Config.ArenaRounds rounds() {
        Config.ArenaOptions o = this.arena();
        return o == null ? null : o.rounds;
    }

    private Config.ArenaVisual visual() {
        Config.ArenaOptions o = this.arena();
        return o == null ? null : o.visual;
    }

    public static enum Phase {
        IDLE,
        STARTING,
        ACTIVE,
        DELAY,
        STOPPING;

    }

    public static class CombatTag {
        public String opponent = "";
        public double damageDealt = 0.0;
        public double damageTaken = 0.0;
        public long untilMs = 0L;

        public CombatTag(String opp, long ms) {
            this.opponent = opp;
            this.untilMs = ms;
        }
    }
}
