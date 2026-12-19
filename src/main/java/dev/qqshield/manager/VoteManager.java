/*
 * Decompiled with CFR 0.152.
 */
package dev.qqshield.manager;

import dev.qqshield.QQShield;
import dev.qqshield.config.Config;
import dev.qqshield.manager.AutoSleepStore;
import dev.qqshield.util.AfkStatus;
import dev.qqshield.util.Msg;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarFlag;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.plugin.Plugin;

public class VoteManager {
    private static final long EXCLUDED_REPEAT_MS = 30000L;
    private static final long VOTE_COMMAND_COOLDOWN_MS = 1500L;
    private final QQShield plugin;
    private State state = State.NONE;
    private final Set<UUID> voters = new HashSet<UUID>();
    private final Map<UUID, Long> delayUntil = new HashMap<UUID, Long>();
    private final Map<UUID, Long> lastVoteCommandAt = new HashMap<UUID, Long>();
    private final Map<UUID, BossBar> cooldownBars = new HashMap<UUID, BossBar>();
    private final long[] voteEndMs = new long[]{Long.MAX_VALUE};
    private long lastEndedMs = 0L;
    private int barCount = 0;
    private int notifyTick = 0;
    private final Map<UUID, String> excludedReasons = new HashMap<UUID, String>();
    private final Map<UUID, Long> excludedNotifiedAt = new HashMap<UUID, Long>();
    private final AutoSleepStore autoSleep;
    private final Set<UUID> autoDone = new HashSet<UUID>();
    private BossBar bar;
    private double skipProgress = 0.0;
    private int skipTid = -1;
    private static final String SRC_PLAYER = "PLAYER";
    private static final String SRC_MOB = "MOB";
    private static final LegacyComponentSerializer LEGACY_SECTION = LegacyComponentSerializer.legacySection();

    public VoteManager(QQShield plugin) {
        this.plugin = plugin;
        this.autoSleep = new AutoSleepStore(plugin);
    }

    public void onReload() {
        this.autoSleep.reload();
        this.endVote();
    }

    public void shutdown() {
        this.hideBar();
        this.hideAllCooldownBars();
    }

    public State state() {
        return this.state;
    }

    public boolean active() {
        return this.state == State.ACTIVE;
    }

    public boolean skipping() {
        return this.state == State.SKIPPING;
    }

    public String stateName() {
        return this.state.name();
    }

    private Config.VoteOptions vote() {
        return this.plugin.config().vote();
    }

    private boolean disabled() {
        return this.vote().disabled();
    }

    public int scopePlayers() {
        int c = 0;
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (!this.canVoteHere(p) || this.plugin.voteExcluded(p) || this.afkIgnored(p)) continue;
            ++c;
        }
        return c;
    }

    public boolean canVoteHere(Player p) {
        if (p == null) {
            return false;
        }
        if (!this.plugin.voteWorldAllowed(p)) {
            return false;
        }
        return !"MANAGED".equals(this.vote().playerScope) || this.plugin.worlds().isManaged(p.getWorld().getName());
    }

    private boolean afkIgnored(Player p) {
        return this.plugin.config().vote().ignoreAfk && AfkStatus.is(p);
    }

    /**
     * A vote only counts while its owner is still part of the vote scope.
     * Keeping this check in one place makes the bar, messages, threshold and
     * diagnostic output show the same number at all times.
     */
    private boolean eligibleVoter(Player p) {
        if (p == null || !p.isOnline() || !this.plugin.voteWorldVisible(p)) {
            return false;
        }
        if (this.plugin.voteExcluded(p) || this.afkIgnored(p) || !this.canVoteHere(p)) {
            return false;
        }
        return this.delayRemainingSeconds(p.getUniqueId()) <= 0L;
    }

    public String exclusionReason(Player p) {
        if (p == null) {
            return null;
        }
        if (!this.plugin.voteWorldVisible(p)) {
            return "world";
        }
        boolean included = this.plugin.voteIncluded(p);
        if (this.vote().ignoreOps && p.isOp() && !included) {
            return "op";
        }
        if (this.plugin.hasVoteBypass(p)) {
            return "bypass";
        }
        if (!included) {
            if (this.plugin.isGameModeIgnored(p)) {
                return "gamemode";
            }
            if (this.plugin.isVanishedIgnored(p)) {
                return "vanish";
            }
        }
        if (!this.canVoteHere(p)) {
            return "world";
        }
        if (this.afkIgnored(p)) {
            return "afk";
        }
        if (this.delayRemainingSeconds(p.getUniqueId()) > 0L) {
            return "damage";
        }
        return null;
    }

    private void notifyExcludedAll() {
        if (!this.vote().excludedNotify.enabled) {
            return;
        }
        for (Player p : Bukkit.getOnlinePlayers()) {
            this.notifyExcludedIfNeeded(p, true);
        }
    }

    private void notifyExcludedTick() {
        if (!this.vote().excludedNotify.enabled) {
            return;
        }
        for (Player p : Bukkit.getOnlinePlayers()) {
            this.notifyExcludedIfNeeded(p, false);
        }
    }

    private void notifyExcludedIfNeeded(Player p, boolean force) {
        boolean due;
        if (p == null || !p.isOnline() || this.state != State.ACTIVE) {
            return;
        }
        Config.ExcludedNotifyOptions n = this.vote().excludedNotify;
        if (!n.enabled) {
            return;
        }
        UUID id = p.getUniqueId();
        if (!this.plugin.voteWorldVisible(p)) {
            this.excludedReasons.remove(id);
            this.excludedNotifiedAt.remove(id);
            return;
        }
        String reason = this.exclusionReason(p);
        if (reason == null) {
            this.excludedReasons.remove(id);
            this.excludedNotifiedAt.remove(id);
            return;
        }
        if (!n.shouldNotify(reason)) {
            this.excludedReasons.remove(id);
            this.excludedNotifiedAt.remove(id);
            return;
        }
        String prev = this.excludedReasons.get(id);
        long now = System.currentTimeMillis();
        boolean changed = !reason.equals(prev);
        boolean bl = due = n.repeat && now - this.excludedNotifiedAt.getOrDefault(id, 0L) >= 30000L;
        if (!(force || changed || due)) {
            return;
        }
        this.sendExcluded(p, reason);
        this.excludedReasons.put(id, reason);
        this.excludedNotifiedAt.put(id, now);
    }

    private void sendExcluded(Player p, String reason) {
        String text = this.plugin.lang().fmt("vote.excluded." + reason, "{gamemode}", p.getGameMode().name(), "{world}", p.getWorld().getName(), "{vote-world}", this.plugin.worlds().primaryManagedWorld(), "{seconds}", String.valueOf(this.delayRemainingSeconds(p.getUniqueId())), "{votes}", String.valueOf(this.votes()), "{needed}", String.valueOf(this.needed()));
        if (text == null || text.isBlank()) {
            text = this.plugin.lang().fmt("vote.bypassed", new String[0]);
        }
        this.plugin.lang().sendRaw(p, text);
        this.plugin.dbg("VoteManager: \u0443\u0432\u0435\u0434\u043e\u043c\u043b\u0435\u043d\u0438\u0435 \u043e\u0431 \u0438\u0441\u043a\u043b\u044e\u0447\u0435\u043d\u0438\u0438 (" + reason + ") \u2014 " + p.getName());
    }

    private void purgeInvalidVotes() {
        boolean purgeAfk = this.vote().afkPurgeVotes;
        Iterator<UUID> it = this.voters.iterator();
        while (it.hasNext()) {
            UUID id = it.next();
            Player p = Bukkit.getPlayer(id);
            if (p == null || !p.isOnline() || !this.plugin.voteWorldVisible(p)
                    || this.plugin.voteExcluded(p) || !this.canVoteHere(p)
                    || (purgeAfk && this.afkIgnored(p))) {
                it.remove();
                this.autoDone.remove(id);
                this.hideCooldownBar(id);
                if (p != null) {
                    this.plugin.dbg("VoteManager: \u0433\u043e\u043b\u043e\u0441 \u0441\u043d\u044f\u0442 (AFK/\u0438\u0441\u043a\u043b\u044e\u0447\u0451\u043d/\u0434\u0440\u0443\u0433\u043e\u0439 \u043c\u0438\u0440) \u2014 " + p.getName());
                }
            }
        }
    }

    /**
     * Number of votes that are actually valid right now. The raw voter set may
     * contain players that became ineligible (left the world, went AFK, ...)
     * until the next cleanup; it must never be used for the displayed counter
     * or for the completion check.
     */
    private Set<UUID> validVoterIds() {
        Set<UUID> out = new HashSet<UUID>();
        for (UUID id : this.voters) {
            Player p = Bukkit.getPlayer(id);
            if (p != null && this.eligibleVoter(p)) {
                out.add(id);
            }
        }
        return out;
    }

    public int votes() {
        return this.validVoterIds().size();
    }

    public int needed() {
        if (this.disabled()) {
            return 0;
        }
        int online = this.scopePlayers();
        if (online <= 0) {
            return 0;
        }
        return (int)Math.ceil((double)online * this.vote().percent / 100.0);
    }

    public int remaining() {
        int n = this.needed();
        return n - this.votes();
    }

    public double percent() {
        int n = this.needed();
        if (n <= 0) {
            return 0.0;
        }
        return Math.min(100.0, (double)this.votes() * 100.0 / (double)n);
    }

    public long timeLeftSeconds() {
        if (this.state != State.ACTIVE || this.voteEndMs[0] == Long.MAX_VALUE) {
            return -1L;
        }
        return Math.max(0L, (this.voteEndMs[0] - System.currentTimeMillis()) / 1000L);
    }

    public boolean hasVoted(UUID id) {
        return this.voters.contains(id);
    }

    public boolean isDelayed(UUID id) {
        return this.delayUntil.containsKey(id);
    }

    public long delayRemainingSeconds(UUID id) {
        Long end = this.delayUntil.get(id);
        if (end == null) {
            return 0L;
        }
        return Math.max(0L, (end - System.currentTimeMillis()) / 1000L);
    }

    public double skipProgressPercent() {
        return this.state == State.SKIPPING ? this.skipProgress * 100.0 : 0.0;
    }

    public boolean start() {
        if (this.disabled()) {
            return false;
        }
        if (this.state != State.NONE) {
            return false;
        }
        if (this.plugin.worlds().nightWorlds().isEmpty()) {
            this.plugin.dbg("VoteManager: \u0441\u0442\u0430\u0440\u0442 \u043e\u0442\u043a\u043b\u043e\u043d\u0451\u043d - \u0441\u0435\u0439\u0447\u0430\u0441 \u043d\u0435\u0442 \u043d\u043e\u0447\u043d\u044b\u0445 \u043c\u0438\u0440\u043e\u0432.");
            return false;
        }
        if (this.vote().minPlayers > 0 && this.scopePlayers() < this.vote().minPlayers) {
            this.plugin.broadcast("vote.not-enough-players", "{min}", String.valueOf(this.vote().minPlayers));
            return false;
        }
        if (this.vote().cooldownSeconds > 0L && System.currentTimeMillis() - this.lastEndedMs < this.vote().cooldownSeconds * 1000L) {
            this.plugin.broadcast("vote.cooldown", "{seconds}", String.valueOf(this.vote().cooldownSeconds));
            return false;
        }
        this.state = State.ACTIVE;
        this.voteEndMs[0] = this.vote().durationSeconds > 0L ? System.currentTimeMillis() + this.vote().durationSeconds * 1000L : Long.MAX_VALUE;
        this.plugin.dbg("VoteManager: \u0433\u043e\u043b\u043e\u0441\u043e\u0432\u0430\u043d\u0438\u0435 \u043d\u0430\u0447\u0430\u0442\u043e (\u043d\u0443\u0436\u043d\u043e \u0433\u043e\u043b\u043e\u0441\u043e\u0432: " + this.needed() + ")");
        if (this.plugin.config().notifyOptions().voteStart) {
            this.plugin.broadcast("vote.start", "{votes}", String.valueOf(this.votes()), "{needed}", String.valueOf(this.needed()), "{percent-needed}", VoteManager.fmtPercent(this.vote().percent));
        }
        this.notifyExcludedAll();
        this.logIncludedPlayers();
        this.autoVoteAll();
        return true;
    }

    private void logIncludedPlayers() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (!this.plugin.voteIncluded(p)) continue;
            this.plugin.getLogger().info("VoteManager: " + p.getName() + " \u0443\u0447\u0430\u0441\u0442\u0432\u0443\u0435\u0442 \u0432 \u0433\u043e\u043b\u043e\u0441\u043e\u0432\u0430\u043d\u0438\u0438 \u043f\u043e \u043f\u0440\u0430\u0432\u0443 \u00ab\u0432\u0435\u0440\u043d\u0443\u0442\u044c \u0432 \u0433\u043e\u043b\u043e\u0441\u043e\u0432\u0430\u043d\u0438\u0435\u00bb (" + this.includeSource(p) + ") \u2014 ignore-ops/ignore-gamemodes \u0434\u043b\u044f \u043d\u0435\u0433\u043e \u043d\u0435 \u0434\u0435\u0439\u0441\u0442\u0432\u0443\u044e\u0442.");
        }
    }

    public boolean onNight(World w) {
        if (!this.vote().autoStartAtNight) {
            return false;
        }
        boolean started = this.start();
        if (started) {
            this.plugin.dbg("VoteManager: \u0430\u0432\u0442\u043e-\u0441\u0442\u0430\u0440\u0442 \u0433\u043e\u043b\u043e\u0441\u043e\u0432\u0430\u043d\u0438\u044f (\u043c\u0438\u0440 " + w.getName() + ")");
        }
        return started;
    }

    public void onMorning(World w) {
        if (this.state != State.ACTIVE) {
            return;
        }
        Set<UUID> snapshot = this.validVoterIds();
        if (this.plugin.config().notifyOptions().voteExpired) {
            this.plugin.broadcast("vote.expired", "{votes}", String.valueOf(snapshot.size()), "{needed}", String.valueOf(this.needed()));
        }
        this.endVote();
        this.plugin.effects().onMorning(snapshot);
        this.plugin.dbg("VoteManager: \u0443\u0442\u0440\u043e \u2014 \u0433\u043e\u043b\u043e\u0441\u043e\u0432\u0430\u043d\u0438\u0435 \u0441\u0431\u0440\u043e\u0448\u0435\u043d\u043e (\u043c\u0438\u0440 " + w.getName() + ")");
    }

    public void stopAdmin() {
        if (this.state == State.NONE) {
            return;
        }
        this.endVote();
        this.plugin.dbg("VoteManager: \u0433\u043e\u043b\u043e\u0441\u043e\u0432\u0430\u043d\u0438\u0435 \u043e\u0441\u0442\u0430\u043d\u043e\u0432\u043b\u0435\u043d\u043e \u0430\u0434\u043c\u0438\u043d\u043e\u043c.");
    }

    public void stopForEmpty() {
        if (this.state != State.NONE) {
            this.endVote();
        }
    }

    private void endVote() {
        boolean wasSkipping = this.state == State.SKIPPING;
        this.state = State.NONE;
        this.voters.clear();
        this.autoDone.clear();
        this.delayUntil.clear();
        this.lastVoteCommandAt.clear();
        this.excludedReasons.clear();
        this.excludedNotifiedAt.clear();
        this.skipProgress = 0.0;
        if (this.skipTid >= 0) {
            this.plugin.getServer().getScheduler().cancelTask(this.skipTid);
            this.skipTid = -1;
        }
        this.hideBar();
        this.hideAllCooldownBars();
        this.lastEndedMs = System.currentTimeMillis();
        if (wasSkipping) {
            this.plugin.worlds().finishSkip();
        }
    }

    public AutoSleepStore autoSleep() {
        return this.autoSleep;
    }

    public boolean autoSleepWanted(Player p) {
        Config.VoteOptions v = this.vote();
        return v.autoSleepEnabled && p.hasPermission(v.autoSleepPermission) && this.autoSleep.isOn(p.getUniqueId());
    }

    public void setAutoSleep(Player p, boolean on) {
        this.autoSleep.set(p.getUniqueId(), on);
        if (on) {
            this.autoDone.remove(p.getUniqueId());
            this.autoVote(p);
        }
    }

    private void autoVoteAll() {
        if (this.state != State.ACTIVE || !this.vote().autoSleepEnabled) {
            return;
        }
        for (Player p : new ArrayList<Player>(Bukkit.getOnlinePlayers())) {
            this.autoVote(p);
        }
    }

    private void autoVote(Player p) {
        if (this.state != State.ACTIVE || this.disabled()) {
            return;
        }
        UUID id = p.getUniqueId();
        if (this.autoDone.contains(id) || this.voters.contains(id) || !this.autoSleepWanted(p)) {
            return;
        }
        if (!this.plugin.voteWorldVisible(p) || this.plugin.voteExcluded(p) || this.afkIgnored(p) || !this.canVoteHere(p)) {
            return;
        }
        Long blocked = this.delayUntil.get(id);
        if (blocked != null && blocked > System.currentTimeMillis()) {
            return;
        }
        if (this.addVoteInternal(p, false, "vote.auto-voted")) {
            this.autoDone.add(id);
            this.plugin.dbg("VoteManager: \u0430\u0432\u0442\u043e\u0433\u043e\u043b\u043e\u0441 (qqshield.autosleep) \u043e\u0442 " + p.getName() + " (" + this.votes() + "/" + this.needed() + ")");
        }
    }

    public boolean addVote(Player p) {
        return this.addVoteInternal(p, true, "vote.voted", true);
    }

    public boolean addVote(Player p, boolean notify) {
        return this.addVoteInternal(p, notify, "vote.voted", false);
    }

    private boolean addVoteInternal(Player p, boolean notify, String successKey) {
        return this.addVoteInternal(p, notify, successKey, false);
    }

    private boolean addVoteInternal(Player p, boolean notify, String successKey, boolean commandAction) {
        if (p == null) {
            return false;
        }
        if (commandAction) {
            UUID id = p.getUniqueId();
            long now = System.currentTimeMillis();
            long last = this.lastVoteCommandAt.getOrDefault(id, 0L);
            if (now - last < VOTE_COMMAND_COOLDOWN_MS) {
                if (notify) {
                    this.plugin.lang().send(p, "vote.cooldown-action", "{seconds}", String.valueOf(Math.max(1L, (VOTE_COMMAND_COOLDOWN_MS - (now - last) + 999L) / 1000L)));
                }
                return false;
            }
            this.lastVoteCommandAt.put(id, now);
        }
        if (!this.plugin.voteWorldVisible(p)) {
            this.plugin.dbg("VoteManager: \u0438\u0433\u0440\u043e\u043a " + p.getName() + " \u0432 \u043d\u0435\u0443\u043f\u0440\u0430\u0432\u043b\u044f\u0435\u043c\u043e\u043c \u043c\u0438\u0440\u0435 " + p.getWorld().getName() + " \u2014 \u0433\u043e\u043b\u043e\u0441 \u043f\u0440\u043e\u0438\u0433\u043d\u043e\u0440\u0438\u0440\u043e\u0432\u0430\u043d (\u0431\u0435\u0437 \u0441\u043e\u043e\u0431\u0449\u0435\u043d\u0438\u0439)");
            return false;
        }
        if (this.plugin.voteExcluded(p)) {
            String reason;
            if (!notify) {
                return false;
            }
            String string = reason = this.vote().excludedNotify.enabled ? this.exclusionReason(p) : null;
            if (!(reason == null || "world".equals(reason) || "afk".equals(reason) || "damage".equals(reason))) {
                this.sendExcluded(p, reason);
            } else {
                this.plugin.lang().send(p, "vote.bypassed", new String[0]);
            }
            return false;
        }
        if (this.afkIgnored(p)) {
            if (notify) {
                this.plugin.lang().send(p, "vote.afk-blocked", new String[0]);
            }
            return false;
        }
        if (this.disabled()) {
            this.plugin.lang().send(p, "vote.disabled", new String[0]);
            return false;
        }
        if (this.state != State.ACTIVE) {
            this.plugin.lang().send(p, "vote.not-active", new String[0]);
            return false;
        }
        if (!this.canVoteHere(p)) {
            this.plugin.lang().send(p, "vote.not-in-world", new String[0]);
            return false;
        }
        UUID id = p.getUniqueId();
        Long blocked = this.delayUntil.get(id);
        if (blocked != null && blocked > System.currentTimeMillis()) {
            long sec = Math.max(1L, (blocked - System.currentTimeMillis() + 999L) / 1000L);
            this.plugin.lang().send(p, "vote.damage-blocked", "{seconds}", String.valueOf(sec));
            return false;
        }
        if (this.voters.contains(id)) {
            this.plugin.lang().send(p, "vote.already", new String[0]);
            return false;
        }
        this.voters.add(id);
        this.delayUntil.remove(id);
        this.plugin.lang().send(p, successKey, "{votes}", String.valueOf(this.votes()), "{needed}", String.valueOf(this.needed()), "{percent}", VoteManager.fmt((int)Math.round(this.percent())));
        this.plugin.dbg("VoteManager: \u0433\u043e\u043b\u043e\u0441 \u043e\u0442 " + p.getName() + " (" + this.votes() + "/" + this.needed() + ")");
        return true;
    }

    public void removeVote(Player p) {
        if (p == null || !this.plugin.voteWorldVisible(p)) {
            return;
        }
        UUID id = p.getUniqueId();
        long now = System.currentTimeMillis();
        long last = this.lastVoteCommandAt.getOrDefault(id, 0L);
        if (now - last < VOTE_COMMAND_COOLDOWN_MS) {
            this.plugin.lang().send(p, "vote.cooldown-action", "{seconds}", String.valueOf(Math.max(1L, (VOTE_COMMAND_COOLDOWN_MS - (now - last) + 999L) / 1000L)));
            return;
        }
        this.lastVoteCommandAt.put(id, now);
        if (this.voters.remove(id)) {
            this.autoDone.add(id);
            this.plugin.lang().send(p, "vote.cancelled", "{votes}", String.valueOf(this.votes()), "{needed}", String.valueOf(this.needed()));
        } else {
            this.plugin.lang().send(p, "vote.not-voted", new String[0]);
        }
    }

    public void onQuit(UUID id) {
        this.voters.remove(id);
        this.autoDone.remove(id);
        this.delayUntil.remove(id);
        this.lastVoteCommandAt.remove(id);
        this.excludedReasons.remove(id);
        this.excludedNotifiedAt.remove(id);
        this.hideCooldownBar(id);
    }

    public void onJoin(Player p) {
        if (this.state == State.ACTIVE) {
            this.notifyExcludedIfNeeded(p, true);
        }
    }

    public void onDamage(Player p, EntityDamageEvent.DamageCause cause, World world, double finalDamage) {
        this.onDamage(p, cause, world, finalDamage, null);
    }

    public void onDamage(Player p, EntityDamageEvent.DamageCause cause, World world, double finalDamage, Entity damager) {
        if (this.plugin.voteExcluded(p)) {
            return;
        }
        Config.DamageOptions d = this.vote().damage;
        if (d.onlyManagedWorlds && world != null && !this.plugin.worlds().isManaged(world.getName())) {
            return;
        }
        if (d.ignoreCauses.contains(cause)) {
            return;
        }
        if (d.minDamage > 0.0 && finalDamage < d.minDamage) {
            return;
        }
        boolean fromPlayer = damager instanceof Player;
        boolean fromMob = damager != null && !fromPlayer;
        UUID id = p.getUniqueId();
        if (this.state == State.SKIPPING) {
            boolean cancel;
            Config.CompleteOptions c = this.plugin.config().vote().complete;
            if (this.voters.contains(id) && c.abortOnDamage && (cancel = this.cancelsVote(cause, fromPlayer, fromMob, d, c.abortOnMobDamage))) {
                this.abortSkip(p, cause);
            }
            return;
        }
        if (this.state != State.ACTIVE || d.off()) {
            return;
        }
        if (!this.cancelsVote(cause, fromPlayer, fromMob, d, d.mobDamageResetsVote)) {
            return;
        }
        if ("DELAY".equals(d.mode)) {
            if (!this.voters.contains(id) && !this.delayUntil.containsKey(id)) {
                return;
            }
            long end = System.currentTimeMillis() + d.delaySeconds * 1000L;
            boolean newlyRemoved = this.voters.remove(id);
            this.delayUntil.put(id, end);
            if (d.cooldownBossbar) {
                this.showCooldownBar(p, end);
            }
            if (newlyRemoved && this.plugin.config().notifyOptions().voteDamage) {
                this.plugin.lang().send(p, "vote.damage-delay", "{seconds}", String.valueOf(d.delaySeconds));
            }
            this.plugin.dbg("VoteManager: \u0443\u0440\u043e\u043d \u0443 " + p.getName() + " (" + String.valueOf(cause) + ") \u2014 \u0433\u043e\u043b\u043e\u0441 \u0441\u043d\u044f\u0442, \u043f\u0435\u0440\u0435\u0433\u043e\u043b\u043e\u0441\u043e\u0432\u0430\u043d\u0438\u0435 \u0447\u0435\u0440\u0435\u0437 " + d.delaySeconds + "c (\u043e\u0441\u0442\u0430\u043b\u043e\u0441\u044c \u0433\u043e\u043b\u043e\u0441\u043e\u0432: " + this.votes() + ")");
            return;
        }
        if (this.voters.remove(id) && this.plugin.config().notifyOptions().voteDamage) {
            this.plugin.lang().send(p, "vote.damage-remove", new String[0]);
            this.plugin.dbg("VoteManager: \u0443\u0440\u043e\u043d \u0443 " + p.getName() + " (" + String.valueOf(cause) + ") \u2014 \u0433\u043e\u043b\u043e\u0441 \u0441\u043d\u044f\u0442 \u043d\u0430\u0432\u0441\u0435\u0433\u0434\u0430 (ALWAYS)");
        }
    }

    private boolean cancelsVote(EntityDamageEvent.DamageCause cause, boolean fromPlayer, boolean fromMob, Config.DamageOptions d, boolean mobDefault) {
        boolean explicit;
        if (cause == null) {
            return false;
        }
        if (d.ignoreCauses.contains(cause)) {
            return false;
        }
        boolean bl = explicit = !d.resetCauses.isEmpty() || !d.resetSources.isEmpty();
        if (explicit) {
            if (d.resetCauses.contains(cause)) {
                return true;
            }
            if (fromPlayer && d.resetSources.contains(SRC_PLAYER)) {
                return true;
            }
            return fromMob && d.resetSources.contains(SRC_MOB);
        }
        if (fromPlayer) {
            return true;
        }
        if (fromMob) {
            return mobDefault;
        }
        return true;
    }

    private void abortSkip(Player p, EntityDamageEvent.DamageCause cause) {
        if (this.skipTid >= 0) {
            this.plugin.getServer().getScheduler().cancelTask(this.skipTid);
            this.skipTid = -1;
        }
        if (this.plugin.config().notifyOptions().voteAborted) {
            this.plugin.broadcast("vote.skip-aborted", new String[0]);
        }
        this.endVote();
        this.plugin.dbg("VoteManager: \u043f\u0440\u043e\u043f\u0443\u0441\u043a \u043d\u043e\u0447\u0438 \u043f\u0440\u0435\u0440\u0432\u0430\u043d \u2014 \u0443\u0440\u043e\u043d \u0443 " + p.getName() + " (" + String.valueOf(cause) + ")");
    }

    private void updateCooldownBars() {
        if (this.delayUntil.isEmpty() && this.cooldownBars.isEmpty()) {
            return;
        }
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<UUID, Long>> it = this.delayUntil.entrySet().iterator();
        while (it.hasNext()) {
            boolean expired;
            Map.Entry<UUID, Long> e = it.next();
            UUID id = e.getKey();
            Long until = e.getValue();
            Player p = Bukkit.getPlayer((UUID)id);
            boolean bl = expired = until == null || now >= until;
            if (this.state != State.ACTIVE || p == null || !p.isOnline() || !this.plugin.voteWorldVisible(p)) {
                it.remove();
                this.hideCooldownBar(id);
                continue;
            }
            if (expired) {
                it.remove();
                this.hideCooldownBar(id);
                if (!this.plugin.config().notifyOptions().voteRestored) continue;
                this.plugin.lang().send(p, "vote.vote-restored", new String[0]);
                continue;
            }
            if (!this.vote().damage.cooldownBossbar) continue;
            this.showCooldownBar(p, until);
        }
        for (UUID id : new ArrayList<UUID>(this.cooldownBars.keySet())) {
            if (this.delayUntil.containsKey(id)) continue;
            this.hideCooldownBar(id);
        }
    }

    private void showCooldownBar(Player p, long until) {
        BossBar b = this.cooldownBars.get(p.getUniqueId());
        if (b == null) {
            b = Bukkit.createBossBar((String)" ", (BarColor)BarColor.RED, (BarStyle)BarStyle.SOLID, (BarFlag[])new BarFlag[0]);
            b.setVisible(true);
            b.addPlayer(p);
            this.cooldownBars.put(p.getUniqueId(), b);
        } else if (!b.getPlayers().contains(p)) {
            b.addPlayer(p);
        }
        long total = Math.max(1L, this.vote().damage.delaySeconds) * 1000L;
        long remain = Math.max(0L, until - System.currentTimeMillis());
        b.setProgress(total > 0L ? Math.min(1.0, (double)remain / (double)total) : 0.0);
        long sec = Math.max(1L, (remain + 999L) / 1000L);
        b.setTitle(VoteManager.legacy(this.plugin.lang().fmt("vote.damage-cooldown", "{seconds}", String.valueOf(sec))));
    }

    private void hideCooldownBar(UUID id) {
        BossBar b = this.cooldownBars.remove(id);
        if (b != null) {
            b.removeAll();
        }
    }

    private void hideAllCooldownBars() {
        for (UUID id : new ArrayList<UUID>(this.cooldownBars.keySet())) {
            this.hideCooldownBar(id);
        }
    }

    public void tick() {
        if (this.plugin.config().online().enabled && Bukkit.getOnlinePlayers().isEmpty()) {
            this.hideBar();
            return;
        }
        this.updateCooldownBars();
        if (this.state == State.ACTIVE && this.notifyTick++ % 20 == 0) {
            this.purgeInvalidVotes();
            this.autoVoteAll();
            this.notifyExcludedTick();
        }
        switch (this.state.ordinal()) {
            case 1: {
                if (this.voteEndMs[0] != Long.MAX_VALUE && System.currentTimeMillis() >= this.voteEndMs[0]) {
                    if (this.plugin.config().notifyOptions().voteExpired) {
                        this.plugin.broadcast("vote.timeout", "{votes}", String.valueOf(this.votes()), "{needed}", String.valueOf(this.needed()));
                    }
                    this.endVote();
                    this.plugin.dbg("VoteManager: \u0433\u043e\u043b\u043e\u0441\u043e\u0432\u0430\u043d\u0438\u0435 \u0438\u0441\u0442\u0435\u043a\u043b\u043e \u043f\u043e \u0442\u0430\u0439\u043c\u0435\u0440\u0443.");
                    return;
                }
                int n = this.needed();
                if (n > 0 && this.votes() >= n) {
                    this.complete();
                    return;
                }
                this.updateBossbar(true);
                break;
            }
            case 2: {
                this.updateBossbar(true);
                break;
            }
            default: {
                this.hideBar();
            }
        }
    }

    private void complete() {
        if (this.state != State.ACTIVE) {
            return;
        }
        State from = this.state;
        this.state = State.SKIPPING;
        this.skipProgress = 0.0;
        this.plugin.dbg("VoteManager: \u043f\u043e\u0440\u043e\u0433 \u043d\u0430\u0431\u0440\u0430\u043d (" + this.votes() + "/" + this.needed() + ") \u2014 \u043f\u0440\u043e\u043f\u0443\u0441\u043a\u0430\u0435\u043c \u043d\u043e\u0447\u044c.");
        if (this.plugin.config().notifyOptions().voteReached) {
            this.plugin.broadcast("vote.reached", "{votes}", String.valueOf(this.votes()), "{needed}", String.valueOf(this.needed()));
        }
        this.doSkip();
    }

    private void doSkip() {
        Config.CompleteOptions c = this.vote().complete;
        List<World> night = this.plugin.worlds().nightWorlds();
        final ArrayList<SkipTarget> targets = new ArrayList<SkipTarget>();
        for (World w : night) {
            long cur;
            Config.WorldSettings ws = this.plugin.worlds().settings(w.getName());
            if (ws == null) continue;
            if (!this.plugin.worlds().isNightByTime(w)) {
                this.plugin.dbg("VoteManager: \u0432 \u043c\u0438\u0440\u0435 " + w.getName() + " \u043f\u043e \u0432\u0440\u0435\u043c\u0435\u043d\u0438 \u0434\u0435\u043d\u044c - \u043f\u0435\u0440\u0435\u043c\u043e\u0442\u043a\u0430 \u043f\u0440\u043e\u043f\u0443\u0449\u0435\u043d\u0430.");
                continue;
            }
            long target = c.targetTick >= 0L ? c.targetTick : ws.pveTick;
            long diff = Math.floorMod(target - (cur = Math.floorMod(w.getTime(), 24000L)), 24000L);
            if (diff == 0L) continue;
            targets.add(new SkipTarget(w, cur, target, diff));
        }
        this.plugin.worlds().beginSkip();
        if (targets.isEmpty()) {
            this.finishSkip();
            return;
        }
        if (c.skipSeconds <= 0.0) {
            for (SkipTarget t : targets) {
                t.world.setTime(t.target);
            }
            this.skipProgress = 1.0;
            this.finishSkip();
            return;
        }
        final int totalTicks = Math.max(1, (int)Math.round(c.skipSeconds * 20.0));
        final int[] taskId = new int[1];
        final int[] step = new int[1];
        taskId[0] = this.plugin.getServer().getScheduler().runTaskTimer(this.plugin, () -> {
            if (this.state != State.SKIPPING) {
                this.plugin.getServer().getScheduler().cancelTask(taskId[0]);
                this.skipTid = -1;
                return;
            }
            ++step[0];
            this.skipProgress = Math.min(1.0, (double)step[0] / (double)totalTicks);
            for (SkipTarget t : targets) {
                t.acc += (double)t.diff / (double)totalTicks;
                int apply = (int)t.acc;
                t.acc -= (double)apply;
                t.adv += (long)apply;
                t.world.setTime(Math.floorMod(t.base + t.adv, 24000L));
            }
            if (step[0] >= totalTicks) {
                for (SkipTarget t : targets) {
                    t.world.setTime(t.target);
                }
                this.plugin.getServer().getScheduler().cancelTask(taskId[0]);
                this.skipTid = -1;
                this.finishSkip();
            }
        }, 0L, 1L).getTaskId();
        this.skipTid = taskId[0];
    }

    private void finishSkip() {
        if (this.state != State.SKIPPING) {
            return;
        }
        Set<UUID> snapshot = this.validVoterIds();
        if (this.plugin.config().notifyOptions().nightSkipped) {
            this.plugin.broadcast("vote.night-skipped", new String[0]);
        }
        this.endVote();
        this.plugin.effects().onSkipCompleted(snapshot);
        this.plugin.dbg("VoteManager: \u043d\u043e\u0447\u044c \u043f\u0440\u043e\u043f\u0443\u0449\u0435\u043d\u0430.");
    }

    private BossBar bar() {
        if (this.bar == null) {
            BarStyle style = this.vote().bossbar.style;
            this.bar = Bukkit.createBossBar((String)" ", (BarColor)BarColor.WHITE, (BarStyle)style, (BarFlag[])new BarFlag[0]);
            this.bar.setVisible(true);
        }
        return this.bar;
    }

    private void hideBar() {
        if (this.bar == null) {
            return;
        }
        BossBar b = this.bar;
        ArrayList<Player> players = new ArrayList<Player>(b.getPlayers());
        for (Player p : players) {
            b.removePlayer(p);
        }
    }

    private void updateBossbar(boolean due) {
        Config.VoteBossbar vb = this.vote().bossbar;
        if (!vb.enabled || this.disabled()) {
            this.hideBar();
            return;
        }
        ++this.barCount;
        if (due && this.barCount < vb.updateTicks) {
            return;
        }
        this.barCount = 0;
        BossBar b = this.bar();
        List<Player> desired = this.desiredBarPlayers(vb);
        this.reconcile(b, desired);
        if (desired.isEmpty() && b.getPlayers().isEmpty()) {
            return;
        }
        if (this.state == State.ACTIVE) {
            int n = this.needed();
            int v = this.votes();
            int pct = n > 0 ? (int)Math.round((double)v * 100.0 / (double)n) : 0;
            b.setProgress(n > 0 ? Math.min(1.0, (double)v / (double)n) : 0.0);
            b.setColor(this.colorFor(vb, pct));
            b.setTitle(VoteManager.legacy(this.textFor(vb, pct).replace("{votes}", String.valueOf(v)).replace("{needed}", String.valueOf(n)).replace("{percent}", String.valueOf(pct)).replace("{remaining}", String.valueOf(Math.max(0, n - v)))));
        } else if (this.state == State.SKIPPING) {
            b.setProgress(1.0);
            b.setColor(vb.skippingColor);
            b.setTitle(VoteManager.legacy(vb.skippingText));
        }
    }

    private List<Player> desiredBarPlayers(Config.VoteBossbar vb) {
        ArrayList<Player> out = new ArrayList<Player>();
        boolean all = "ALL".equals(vb.showTo) && !this.vote().onlyManagedWorlds;
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (!this.plugin.voteParticipates(p) || !all && !this.plugin.worlds().isManaged(p.getWorld().getName())) continue;
            out.add(p);
        }
        return out;
    }

    private void reconcile(BossBar b, List<Player> desired) {
        HashSet<Player> cur = new HashSet<Player>(b.getPlayers());
        for (Player p : desired) {
            if (cur.contains(p)) continue;
            b.addPlayer(p);
        }
        for (Player p : cur) {
            if (desired.contains(p)) continue;
            b.removePlayer(p);
        }
    }

    private BarColor colorFor(Config.VoteBossbar vb, int pct) {
        if (pct < vb.colorMidBelow) {
            return vb.colorEmpty;
        }
        if (pct < vb.colorFullBelow) {
            return vb.colorMid;
        }
        return vb.colorFull;
    }

    private String textFor(Config.VoteBossbar vb, int pct) {
        for (Config.TextStage ts : vb.texts) {
            if (pct < ts.lo || pct > ts.hi) continue;
            return ts.text;
        }
        return vb.texts.get((int)(vb.texts.size() - 1)).text;
    }

    private static String legacy(String text) {
        return LEGACY_SECTION.serialize(Msg.color(text));
    }

    static String fmt(int v) {
        return String.valueOf(v);
    }

    public List<String> diag() {
        ArrayList<String> out = new ArrayList<String>();
        out.add("\u0441\u043e\u0441\u0442\u043e\u044f\u043d\u0438\u0435: " + this.stateName() + (this.disabled() ? " (\u0433\u043e\u043b\u043e\u0441\u043e\u0432\u0430\u043d\u0438\u0435 \u0432\u044b\u043a\u043b\u044e\u0447\u0435\u043d\u043e)" : ""));
        out.add("\u043f\u043e\u0440\u043e\u0433: " + this.needed() + " \u0433\u043e\u043b\u043e\u0441\u043e\u0432 (" + VoteManager.fmtPercent(this.vote().percent) + "% \u043e\u0442 " + this.scopePlayers() + " \u0443\u0447\u0438\u0442\u044b\u0432\u0430\u0435\u043c\u044b\u0445)");
        out.add("\u0433\u043e\u043b\u043e\u0441\u0430: " + this.votes());
        out.add("\u043d\u0430\u0441\u0442\u0440\u043e\u0439\u043a\u0438: player-scope=" + this.vote().playerScope + ", only-managed-worlds=" + this.vote().onlyManagedWorlds + ", vote-from-any-world=" + this.vote().voteFromAnyWorld + ", ignore-ops=" + this.vote().ignoreOps + ", ignore-gamemodes=" + String.valueOf(this.vote().ignoredGameModes) + ", ignore-vanished=" + this.vote().ignoreVanished + ", ignore-afk=" + this.vote().ignoreAfk + ", afk-timeout=" + this.vote().afkTimeoutSeconds + "s, afk-purge-votes=" + this.vote().afkPurgeVotes);
        out.add("bypass-permission: " + this.vote().bypassPermission + ", include-permission: " + this.vote().includePermission + " (\u0441\u0442\u0430\u0440\u043e\u0435 \u0438\u043c\u044f: " + this.vote().ignoreBypassPermission + ")");
        out.add("\u043f\u043e\u0434\u0441\u043a\u0430\u0437\u043a\u0430: \u0435\u0441\u043b\u0438 \u0438\u0433\u0440\u043e\u043a \u0443\u0447\u0442\u0451\u043d \u043f\u043e include \u2014 \u0441\u043d\u0438\u043c\u0438 \u044d\u0442\u043e \u043f\u0440\u0430\u0432\u043e (/lp user <\u043d\u0438\u043a> permission remove " + this.vote().includePermission + ")");
        ArrayList<String> counted = new ArrayList<String>();
        ArrayList<String> skipped = new ArrayList<String>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            String reason = this.exclusionReason(player);
            String info = player.getName() + " [" + player.getWorld().getName() + ", " + player.getGameMode().name() + (player.isOp() ? ", OP" : "") + "]";
            info = info + " (bypass:" + player.hasPermission(this.vote().bypassPermission) + ", include:" + this.includeSource(player) + ", vanish:" + this.plugin.isVanishedIgnored(player) + ", afk:" + this.afkIgnored(player) + ")";
            if (reason == null) {
                counted.add(info + (this.voters.contains(player.getUniqueId()) ? " \u2014 \u043f\u0440\u043e\u0433\u043e\u043b\u043e\u0441\u043e\u0432\u0430\u043b" : "") + (this.plugin.voteIncluded(player) ? " \u2014 \u0443\u0447\u0442\u0451\u043d \u043f\u043e \u043f\u0440\u0430\u0432\u0443 \u00ab\u0432\u0435\u0440\u043d\u0443\u0442\u044c \u0432 \u0433\u043e\u043b\u043e\u0441\u043e\u0432\u0430\u043d\u0438\u0435\u00bb" : ""));
                continue;
            }
            skipped.add(info + " \u2014 " + reason);
        }
        out.add("\u0443\u0447\u0442\u0435\u043d\u044b \u0432 \u043f\u043e\u0440\u043e\u0433\u0435 (" + counted.size() + "):");
        if (counted.isEmpty()) {
            out.add("  (\u043d\u0438\u043a\u0442\u043e)");
        } else {
            for (String string : counted) {
                out.add("  \u2022 " + string);
            }
        }
        out.add("\u043d\u0435 \u0443\u0447\u0430\u0441\u0442\u0432\u0443\u044e\u0442 (" + skipped.size() + "):");
        if (skipped.isEmpty()) {
            out.add("  (\u043d\u0438\u043a\u0442\u043e)");
        } else {
            for (String string : skipped) {
                out.add("  \u2022 " + string);
            }
        }
        return out;
    }

    private String includeSource(Player p) {
        if (p == null) {
            return "\u043d\u0435\u0442";
        }
        if (this.plugin.voteIncluded(p)) {
            if (p.hasPermission(this.vote().includePermission)) {
                return this.vote().includePermission + " (\u0432\u044b\u0434\u0430\u043d\u043e)";
            }
            return this.vote().ignoreBypassPermission + " (\u0432\u044b\u0434\u0430\u043d\u043e)";
        }
        if (p.hasPermission(this.vote().includePermission)) {
            return this.vote().includePermission + " (\u0441\u0435\u0440\u0432\u0435\u0440\u043e\u043c \u0430\u0432\u0442\u043e\u043c\u0430\u0442\u0438\u0447\u0435\u0441\u043a\u0438 \u2014 \u041d\u0415 \u0443\u0447\u0438\u0442\u044b\u0432\u0430\u0435\u0442\u0441\u044f)";
        }
        if (p.hasPermission(this.vote().ignoreBypassPermission)) {
            return this.vote().ignoreBypassPermission + " (\u0441\u0435\u0440\u0432\u0435\u0440\u043e\u043c \u0430\u0432\u0442\u043e\u043c\u0430\u0442\u0438\u0447\u0435\u0441\u043a\u0438 \u2014 \u041d\u0415 \u0443\u0447\u0438\u0442\u044b\u0432\u0430\u0435\u0442\u0441\u044f)";
        }
        return "\u043d\u0435\u0442";
    }

    static String fmtPercent(double v) {
        if (v == Math.floor(v)) {
            return String.valueOf((long)v);
        }
        return String.format(Locale.ROOT, "%.1f", v);
    }

    public static enum State {
        NONE,
        ACTIVE,
        SKIPPING;

    }

    private static class SkipTarget {
        final World world;
        final long base;
        final long target;
        final long diff;
        double acc = 0.0;
        long adv = 0L;

        SkipTarget(World world, long base, long target, long diff) {
            this.world = world;
            this.base = base;
            this.target = target;
            this.diff = diff;
        }
    }
}
