/*     */ package dev.qqshield.papi;
/*     */ 
/*     */ import dev.qqshield.QQShield;
/*     */ import dev.qqshield.hook.WorldGuardHook;
/*     */ import dev.qqshield.manager.ArenaManager;
/*     */ import dev.qqshield.manager.TimerManager;
/*     */ import dev.qqshield.manager.VoteManager;
/*     */ import dev.qqshield.model.Phase;
/*     */ import dev.qqshield.protection.ServerProtectionManager;
/*     */ import dev.qqshield.util.Msg;
/*     */ import java.util.Locale;
/*     */ import me.clip.placeholderapi.expansion.PlaceholderExpansion;
/*     */ import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
/*     */ import org.bukkit.Bukkit;
/*     */ import org.bukkit.Location;
/*     */ import org.bukkit.World;
/*     */ import org.bukkit.entity.Player;
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ public class QQShieldExpansion
/*     */   extends PlaceholderExpansion
/*     */ {
/*  26 */   private static final String[] WORLD_TOKENS = new String[] { "phase_localized", "phase_alert", "next_phase", "next_change_seconds", "next_change", "is_managed", "forced", "phase" };
/*     */ 
/*     */   
/*     */   private final QQShield plugin;
/*     */ 
/*     */ 
/*     */   
/*     */   public QQShieldExpansion(QQShield plugin) {
/*  34 */     this.plugin = plugin;
/*     */   }
/*     */ 
/*     */   
/*     */   public String getIdentifier() {
/*  39 */     return "qqshield";
/*     */   }
/*     */ 
/*     */   
/*     */   public String getAuthor() {
/*  44 */     return "AllFiRE0";
/*     */   }
/*     */ 
/*     */   
/*     */   public String getVersion() {
/*  49 */     return this.plugin.getDescription().getVersion();
/*     */   }
/*     */ 
/*     */ 
/*     */   
/*     */   public boolean persist() {
/*  55 */     return true;
/*     */   }
/*     */ 
/*     */   
/*     */   public boolean canRegister() {
/*  60 */     return true;
/*     */   }
/*     */ 
/*     */   
/*     */   public String onPlaceholderRequest(Player player, String params) {
/*  65 */     if (params == null) {
/*  66 */       return "";
/*     */     }
/*     */ 
/*     */ 
/*     */     
/*     */     try {
/*  72 */       return resolve(player, params.toLowerCase(Locale.ROOT), params);
/*  73 */     } catch (Throwable t) {
/*  74 */       this.plugin.dbg("PAPI: ошибка в %qqshield_" + params + "%: " + String.valueOf(t));
/*  75 */       return "";
/*     */     } 
/*     */   }
/*     */   
/*     */   private String resolve(Player player, String p, String raw) {
/*  80 */     VoteManager v = this.plugin.votes();
/*     */     
/*  82 */     if (p.startsWith("timers_")) {
/*  83 */       switch (p.substring("timers_".length())) { case "active":
/*  84 */           return this.plugin.timers().anyActive() ? "yes" : "no";
/*  85 */         case "count": return String.valueOf(this.plugin.timers().count());
/*  86 */         case "list": return this.plugin.timers().namesList(); }
/*     */ 
/*     */ 
/*     */       
/*  90 */       return timerValue(player, raw.substring("timers_".length()));
/*     */     } 
/*     */ 
/*     */     
/*  94 */     if (p.startsWith("timer_")) {
/*  95 */       return timerValue(player, raw.substring("timer_".length()));
/*     */     }
/*     */     
/*  98 */     if (p.startsWith("arena_")) {
/*  99 */       String r; if (player == null) return ""; 
/* 100 */       ArenaManager am = this.plugin.arena();
/* 101 */       ArenaManager.CombatTag tag = am.getTag(player);
/* 102 */       boolean inCombat = am.inCombat(player);
/*     */       
/* 104 */       switch (p) { case "arena_combat":
/* 105 */           return String.valueOf(inCombat);
/* 106 */         case "arena_opponent": return (inCombat && tag != null) ? tag.opponent : "";
/* 107 */         case "arena_damage_dealt": return (inCombat && tag != null) ? String.format(Locale.ROOT, "%.1f", new Object[] { Double.valueOf(tag.damageDealt) }) : "0";
/* 108 */         case "arena_damage_taken": return (inCombat && tag != null) ? String.format(Locale.ROOT, "%.1f", new Object[] { Double.valueOf(tag.damageTaken) }) : "0";
/* 109 */         case "arena_tag": return plain((this.plugin.config().arena()).messages.tagDisplay);
/*     */         case "arena_time_left":
/* 111 */           return (inCombat && tag != null) ? String.valueOf((tag.untilMs - System.currentTimeMillis()) / 1000L) : "0";
/*     */         case "arena_in_pvp_region":
/* 113 */           return String.valueOf(WorldGuardHook.isPvpAllowed(player.getLocation(), 
/* 114 */                 (this.plugin.config().pvpRegion() == null) ? "pvp-phase" : (this.plugin.config().pvpRegion()).flag));
/*     */         case "arena_in_arena":
/* 116 */           return String.valueOf((am.getRegion(player) != null));
/*     */         case "arena_region":
/* 118 */           r = am.getRegion(player);
/* 119 */           return (r != null) ? r : "";
/* 120 */         case "arena_round": return String.valueOf(am.getRound());
/* 121 */         case "arena_round_total": return String.valueOf(am.getMaxRound());
/* 122 */         case "arena_kills": return String.valueOf(am.getKills(player));
/* 123 */         case "arena_is_participant": return String.valueOf(am.isParticipant(player));
/* 124 */         case "arena_phase": return am.phaseName();
/* 125 */         case "arena_players": return String.valueOf(am.participantCount());
/* 126 */         case "arena_round_time_left": return String.valueOf(am.timeLeftSeconds());
/* 127 */         case "arena_player_x": return coord((player == null) ? null : player.getLocation(), 0);
/* 128 */         case "arena_player_y": return coord((player == null) ? null : player.getLocation(), 1);
/* 129 */         case "arena_player_z": return coord((player == null) ? null : player.getLocation(), 2);
/* 130 */         case "arena_x": return coord(am.arenaCenter(player), 0);
/* 131 */         case "arena_y": return coord(am.arenaCenter(player), 1);
/* 132 */         case "arena_z": return coord(am.arenaCenter(player), 2);
/* 133 */         case "arena_spawn_x": return coord(am.safeZoneLocation(), 0);
/* 134 */         case "arena_spawn_y": return coord(am.safeZoneLocation(), 1);
/* 135 */         case "arena_spawn_z": return coord(am.safeZoneLocation(), 2);
/* 136 */         case "arena_winner_x": return coord(am.winnerLocation(), 0);
/* 137 */         case "arena_winner_y": return coord(am.winnerLocation(), 1);
/* 138 */         case "arena_winner_z": return coord(am.winnerLocation(), 2);
/* 139 */         case "arena_loser_x": return coord(am.loserLocation(), 0);
/* 140 */         case "arena_loser_y": return coord(am.loserLocation(), 1);
/* 141 */         case "arena_loser_z": return coord(am.loserLocation(), 2);
/* 142 */         case "arena_players_list": return am.participantsList();
/* 143 */         case "arena_finish_mode": return am.finishMode();
/* 144 */         case "arena_min_players": return String.valueOf(am.minPlayers(am.getRegion(player)));
/* 145 */         case "arena_max_players": return String.valueOf(am.maxPlayers(am.getRegion(player))); }
/* 146 */        return "";
/*     */     } 
/*     */ 
/*     */ 
/*     */     
/* 151 */     if (p.startsWith("protection_")) {
/* 152 */       return protection(player, p.substring("protection_".length()));
/*     */     }
/*     */ 
/*     */     
/* 156 */     if ((p.startsWith("vote_") || "night_skip_progress".equals(p)) && player != null && 
/* 157 */       !this.plugin.voteWorldVisible(player)) {
/* 158 */       return "";
/*     */     }
/* 160 */     switch (p) {
/*     */       case "vote_active":
/* 162 */         return bool(v.active());
/*     */       case "vote_skipping":
/* 164 */         return bool(v.skipping());
/*     */       case "vote_votes":
/* 166 */         return String.valueOf(v.votes());
/*     */       case "vote_needed":
/* 168 */         return String.valueOf(v.needed());
/*     */       case "vote_remaining":
/* 170 */         return String.valueOf(Math.max(0, v.remaining()));
/*     */       case "vote_percent":
/* 172 */         return trim(v.percent());
/*     */       case "vote_left":
/* 174 */         return String.valueOf(v.timeLeftSeconds());
/*     */       case "vote_state":
/* 176 */         return v.stateName().toLowerCase(Locale.ROOT);
/*     */       case "vote_has_voted":
/* 178 */         return bool((player != null && (v.hasVoted(player.getUniqueId()) || v
/* 179 */             .isDelayed(player.getUniqueId()))));
/*     */       case "night_skip_progress":
/* 181 */         return String.valueOf((int)Math.round(v.skipProgressPercent()));
/*     */     } 
/*     */ 
/*     */ 
/*     */ 
/*     */     
/* 187 */     String defaultWorld = (player != null) ? player.getWorld().getName() : this.plugin.worlds().primaryManagedWorld();
/* 188 */     for (String token : WORLD_TOKENS) {
/* 189 */       if (p.equals(token)) {
/* 190 */         return worldToken(token, defaultWorld);
/*     */       }
/* 192 */       if (p.startsWith(token + "_")) {
/* 193 */         String w = p.substring(token.length() + 1);
/* 194 */         return worldToken(token, resolveWorldName(w));
/*     */       } 
/*     */     } 
/* 197 */     return "";
/*     */   }
/*     */ 
/*     */   
/*     */   private String resolveWorldName(String lower) {
/* 202 */     World w = Bukkit.getWorld(lower);
/* 203 */     if (w != null) {
/* 204 */       return w.getName();
/*     */     }
/* 206 */     for (World x : Bukkit.getWorlds()) {
/* 207 */       if (x.getName().equalsIgnoreCase(lower)) {
/* 208 */         return x.getName();
/*     */       }
/*     */     } 
/* 211 */     return lower;
/*     */   }
/*     */   
/*     */   private String worldToken(String token, String world) {
/* 215 */     switch (token) {
/*     */       case "phase":
/* 217 */         return phaseRaw(this.plugin.worlds().phase(world));
/*     */       case "phase_localized":
/* 219 */         return phaseLocalized(this.plugin.worlds().phase(world));
/*     */       case "next_phase":
/* 221 */         return phaseRaw(this.plugin.worlds().nextPhase(world));
/*     */       case "next_change":
/* 223 */         return this.plugin.timeFmt().format(this.plugin.worlds().nextChangeSeconds(world));
/*     */       case "next_change_seconds":
/* 225 */         return String.valueOf(this.plugin.worlds().nextChangeSeconds(world));
/*     */       case "is_managed":
/* 227 */         return bool(this.plugin.worlds().isManaged(world));
/*     */       case "forced":
/* 229 */         return this.plugin.worlds().forced(world);
/*     */       case "phase_alert":
/* 231 */         return this.plugin.worlds().phaseAlert(world);
/*     */     } 
/* 233 */     return "";
/*     */   }
/*     */ 
/*     */   
/*     */   private String protection(Player player, String key) {
/* 238 */     if (player == null) {
/* 239 */       return "";
/*     */     }
/* 241 */     ServerProtectionManager sp = this.plugin.protection();
/* 242 */     long required = sp.requiredSeconds();
/* 243 */     long played = sp.playedSeconds(player);
/* 244 */     long left = sp.remainingSeconds(player);
/* 245 */     boolean enabled = (this.plugin.config().protection()).enabled;
/* 246 */     switch (key) {
/*     */       case "active":
/* 248 */         return bool(sp.isProtected(player));
/*     */       case "left":
/* 250 */         return this.plugin.timeFmt().format(enabled ? left : 0L);
/*     */       case "left_seconds":
/* 252 */         return String.valueOf(enabled ? left : 0L);
/*     */       case "left_minutes":
/* 254 */         return String.valueOf(enabled ? ((left + 59L) / 60L) : 0L);
/*     */       case "played":
/* 256 */         return this.plugin.timeFmt().format(played);
/*     */       case "required":
/* 258 */         return this.plugin.timeFmt().format(required);
/*     */       case "percent":
/* 260 */         return String.valueOf((int)Math.min(100L, Math.round(100.0D * played / Math.max(1L, required))));
/*     */       case "exempt":
/* 262 */         return bool(sp.isExempt(player));
/*     */     } 
/* 264 */     return "";
/*     */   }
/*     */ 
/*     */   
/*     */   private String phaseRaw(Phase ph) {
/* 269 */     return (ph == null) ? "" : ph.name().toLowerCase(Locale.ROOT);
/*     */   }
/*     */   
/*     */   private String phaseLocalized(Phase ph) {
/* 273 */     return (ph == null) ? "" : this.plugin.lang().get("phase-name." + ph.name().toLowerCase(Locale.ROOT));
/*     */   }
/*     */ 
/*     */   
/*     */   private static String plain(String raw) {
/* 278 */     if (raw == null || raw.isBlank()) {
/* 279 */       return "";
/*     */     }
/*     */     try {
/* 282 */       return 
/* 283 */         PlainTextComponentSerializer.plainText().serialize(Msg.color(raw));
/* 284 */     } catch (Throwable t) {
/* 285 */       return raw;
/*     */     } 
/*     */   }
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */   
/*     */   private String timerValue(Player viewer, String params) {
/* 296 */     if (params == null || params.isBlank()) {
/* 297 */       return "";
/*     */     }
/* 299 */     TimerManager.Placeholder ph = this.plugin.timers().parse(viewer, params);
/* 300 */     if (ph == null) {
/* 301 */       return "";
/*     */     }
/* 303 */     String mod = ph.modifier();
/* 304 */     String fmt = ph.format();
/* 305 */     String text = ph.text();
/* 306 */     if (text != null && !text.isEmpty()) {
/* 307 */       boolean running = this.plugin.timers().isRunning(ph.owner(), ph.name());
/*     */       
/* 309 */       int sep = text.indexOf('|');
/* 310 */       if (sep >= 0) {
/* 311 */         String yes = text.substring(0, sep);
/* 312 */         String no = text.substring(sep + 1);
/* 313 */         if (!running) {
/* 314 */           return no;
/*     */         }
/* 316 */         if (!yes.isEmpty()) {
/* 317 */           return yes;
/*     */         }
/*     */         
/* 320 */         return timerTime(ph, fmt, mod, text);
/*     */       } 
/*     */       
/* 323 */       if (!running) {
/* 324 */         return text;
/*     */       }
/* 326 */       return timerTime(ph, fmt, mod, text);
/*     */     } 
/* 328 */     if ("auto".equals(mod)) {
/*     */       
/* 330 */       if (fmt != null && !fmt.isBlank()) {
/* 331 */         Long rem = this.plugin.timers().remaining(ph.owner(), ph.name());
/* 332 */         return (rem == null) ? "" : 
/* 333 */           TimerManager.format(rem.longValue() / 1000L, fmt);
/*     */       } 
/*     */       
/* 336 */       if (!this.plugin.timers().isRunning(ph.owner(), ph.name())) {
/* 337 */         return (this.plugin.config().timers()).textNotRunning;
/*     */       }
/* 339 */       return this.plugin.timers().value(ph.owner(), ph.name(), "auto", null);
/*     */     } 
/* 341 */     if (mod == null || mod.isBlank()) {
/* 342 */       Long rem = this.plugin.timers().remaining(ph.owner(), ph.name());
/* 343 */       if (rem == null) {
/* 344 */         return "";
/*     */       }
/* 346 */       return TimerManager.format(rem.longValue() / 1000L, fmt);
/*     */     } 
/* 348 */     return this.plugin.timers().value(ph.owner(), ph.name(), mod, fmt);
/*     */   }
/*     */ 
/*     */ 
/*     */   
/*     */   private String timerTime(TimerManager.Placeholder ph, String fmt, String mod, String fallback) {
/* 354 */     boolean hasFormat = (fmt != null && !fmt.isBlank());
/* 355 */     if (hasFormat) {
/* 356 */       Long long_ = this.plugin.timers().remaining(ph.owner(), ph.name());
/* 357 */       return (long_ == null) ? fallback : 
/* 358 */         TimerManager.format(long_.longValue() / 1000L, fmt);
/*     */     } 
/* 360 */     if ("active".equals(mod))
/*     */     {
/* 362 */       return "yes";
/*     */     }
/* 364 */     if ("auto".equals(mod)) {
/*     */       
/* 366 */       Long long_ = this.plugin.timers().remaining(ph.owner(), ph.name());
/* 367 */       return (long_ == null) ? fallback : this.plugin.timers().formatAuto(long_.longValue() / 1000L);
/*     */     } 
/* 369 */     if (mod != null && !mod.isBlank()) {
/* 370 */       return this.plugin.timers().value(ph.owner(), ph.name(), mod, null);
/*     */     }
/* 372 */     Long rem = this.plugin.timers().remaining(ph.owner(), ph.name());
/* 373 */     return (rem == null) ? fallback : String.valueOf(rem.longValue() / 1000L);
/*     */   }
/*     */ 
/*     */   
/*     */   private static String coord(Location loc, int axis) {
/* 378 */     if (loc == null) {
/* 379 */       return "";
/*     */     }
/* 381 */     switch (axis) { case 0:
/* 382 */         return String.valueOf(loc.getBlockX());
/* 383 */       case 1: return String.valueOf(loc.getBlockY());
/* 384 */       case 2: return String.valueOf(loc.getBlockZ()); }
/* 385 */      return "";
/*     */   }
/*     */ 
/*     */   
/*     */   private static String bool(boolean b) {
/* 390 */     return b ? "true" : "false";
/*     */   }
/*     */   
/*     */   private static String trim(double d) {
/* 394 */     if (d == Math.floor(d)) {
/* 395 */       return String.valueOf((long)d);
/*     */     }
/* 397 */     return String.format(Locale.ROOT, "%.1f", new Object[] { Double.valueOf(d) });
/*     */   }
/*     */ }


/* Location:              C:\Users\LQDFIRE\Desktop\QQShield-1.0.0.jar!\dev\qqshield\papi\QQShieldExpansion.class
 * Java compiler version: 21 (65.0)
 * JD-Core Version:       1.1.3
 */