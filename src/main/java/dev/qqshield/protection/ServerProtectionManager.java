/*     */ package dev.qqshield.protection;
/*     */ 
/*     */ import dev.qqshield.QQShield;
/*     */ import dev.qqshield.config.Config;
/*     */ import dev.qqshield.util.AfkStatus;
/*     */ import dev.qqshield.util.Msg;
/*     */ import dev.qqshield.util.Papi;
/*     */ import java.io.File;
/*     */ import java.io.IOException;
/*     */ import java.util.ArrayList;
/*     */ import java.util.HashMap;
/*     */ import java.util.HashSet;
/*     */ import java.util.List;
/*     */ import java.util.Locale;
/*     */ import java.util.Map;
/*     */ import java.util.Set;
/*     */ import java.util.UUID;
/*     */ import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
/*     */ import org.bukkit.Bukkit;
/*     */ import org.bukkit.GameMode;
/*     */ import org.bukkit.OfflinePlayer;
/*     */ import org.bukkit.Statistic;
/*     */ import org.bukkit.boss.BossBar;
/*     */ import org.bukkit.command.CommandSender;
/*     */ import org.bukkit.configuration.ConfigurationSection;
/*     */ import org.bukkit.configuration.file.YamlConfiguration;
/*     */ import org.bukkit.entity.Player;
/*     */ import org.bukkit.plugin.Plugin;
/*     */ import org.bukkit.scheduler.BukkitTask;
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ public final class ServerProtectionManager
/*     */ {
/*  42 */   private static final LegacyComponentSerializer LEGACY_SECTION = LegacyComponentSerializer.legacySection();
/*     */   private final QQShield plugin;
/*     */   
/*     */   private static final class PlayerData
/*     */   {
/*     */     long base;
/*     */     long played;
/*     */   }
/*  50 */   private final Map<UUID, PlayerData> data = new HashMap<>();
/*  51 */   private final Map<UUID, BossBar> bars = new HashMap<>();
/*  52 */   private final Map<UUID, GameMode> savedModes = new HashMap<>();
/*  53 */   private final Set<UUID> commandsDone = new HashSet<>();
/*     */   
/*  55 */   private final Set<UUID> active = new HashSet<>();
/*  56 */   private final Map<UUID, Long> lastDenied = new HashMap<>();
/*     */   
/*     */   private Statistic playStat;
/*     */   private BukkitTask task;
/*     */   private boolean dirty;
/*     */   private int saveCounter;
/*     */   
/*     */   public ServerProtectionManager(QQShield plugin) {
/*  64 */     this.plugin = plugin;
/*     */   }
/*     */ 
/*     */ 
/*     */   
/*     */   public void start() {
/*  70 */     resolveStatistic();
/*  71 */     load();
/*  72 */     this.task = this.plugin.getServer().getScheduler().runTaskTimer((Plugin)this.plugin, this::tickSafe, 20L, 20L);
/*     */   }
/*     */   
/*     */   public void reload() {
/*  76 */     hideAllBars();
/*  77 */     this.active.clear();
/*  78 */     if (!(opt()).enabled) {
/*  79 */       releaseAllModes();
/*     */     }
/*     */   }
/*     */   
/*     */   public void shutdown() {
/*  84 */     if (this.task != null) {
/*  85 */       this.task.cancel();
/*  86 */       this.task = null;
/*     */     } 
/*  88 */     hideAllBars();
/*  89 */     save();
/*     */   }
/*     */   
/*     */   private Config.ProtectionOptions opt() {
/*  93 */     return this.plugin.config().protection();
/*     */   }
/*     */   
/*     */   private void resolveStatistic() {
/*  97 */     this.playStat = null;
/*  98 */     for (String n : new String[] { "PLAY_ONE_MINUTE", "PLAY_TIME", "TOTAL_WORLD_TIME" }) {
/*     */       try {
/* 100 */         this.playStat = Statistic.valueOf(n);
/*     */         return;
/* 102 */       } catch (IllegalArgumentException illegalArgumentException) {}
/*     */     } 
/*     */   }
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */   
/*     */   public boolean isExempt(Player p) {
/* 112 */     Config.ProtectionOptions o = opt();
/* 113 */     if (o.permission.isEmpty()) {
/* 114 */       return false;
/*     */     }
/* 116 */     if (o.exactPermission) {
/* 117 */       return (p.isPermissionSet(o.permission) && p.hasPermission(o.permission));
/*     */     }
/* 119 */     return p.hasPermission(o.permission);
/*     */   }
/*     */   
/*     */   public long requiredSeconds() {
/* 123 */     return (opt()).requiredSeconds;
/*     */   }
/*     */   
/*     */   public long playedSeconds(Player p) {
/* 127 */     PlayerData d = this.data.get(p.getUniqueId());
/* 128 */     return (d == null) ? 0L : (d.base + d.played);
/*     */   }
/*     */   
/*     */   public long remainingSeconds(Player p) {
/* 132 */     if (!(opt()).enabled) {
/* 133 */       return 0L;
/*     */     }
/* 135 */     PlayerData d = this.data.get(p.getUniqueId());
/* 136 */     if (d == null) {
/* 137 */       return (opt()).requiredSeconds;
/*     */     }
/* 139 */     return Math.max(0L, (opt()).requiredSeconds - (d.base + d.played));
/*     */   }
/*     */ 
/*     */   
/*     */   public boolean isProtected(Player p) {
/* 144 */     return (p != null && (opt()).enabled && !isExempt(p) && remainingSeconds(p) > 0L);
/*     */   }
/*     */ 
/*     */   
/*     */   public boolean isRestricted(Player p, String type) {
/* 149 */     return ((opt()).enabled && (opt()).restrict.contains(type) && isProtected(p));
/*     */   }
/*     */ 
/*     */   
/*     */   public void deny(Player p) {
/* 154 */     long now = System.currentTimeMillis();
/* 155 */     Long last = this.lastDenied.get(p.getUniqueId());
/* 156 */     if (last != null && now - last.longValue() < 1000L) {
/*     */       return;
/*     */     }
/* 159 */     this.lastDenied.put(p.getUniqueId(), Long.valueOf(now));
/* 160 */     this.plugin.lang().send(p, "protection.denied", new String[] { "{time}", this.plugin.timeFmt().format(remainingSeconds(p)) });
/*     */   }
/*     */ 
/*     */ 
/*     */   
/*     */   public void onJoin(Player p) {
/* 166 */     this.plugin.getServer().getScheduler().runTaskLater((Plugin)this.plugin, () -> { if (p.isOnline()) process(p);  }, 5L);
/*     */   }
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */   
/*     */   public void onRespawnOrWorldChange(Player p) {
/* 174 */     this.plugin.getServer().getScheduler().runTaskLater((Plugin)this.plugin, () -> { if (!p.isOnline()) return;  BossBar b = this.bars.get(p.getUniqueId()); if (b != null) b.removePlayer(p);  process(p); }, 2L);
/*     */   }
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */   
/*     */   public void onQuit(Player p) {
/* 187 */     UUID id = p.getUniqueId();
/* 188 */     removeBar(id);
/* 189 */     this.active.remove(id);
/* 190 */     this.lastDenied.remove(id);
/* 191 */     this.dirty = true;
/*     */   }
/*     */ 
/*     */ 
/*     */   
/*     */   private void tickSafe() {
/*     */     try {
/* 198 */       tick();
/* 199 */     } catch (Throwable t) {
/* 200 */       this.plugin.getLogger().warning("ServerProtection: ошибка тика: " + String.valueOf(t));
/*     */     } 
/*     */   }
/*     */   
/*     */   private void tick() {
/* 205 */     if (!(opt()).enabled) {
/* 206 */       if (!this.bars.isEmpty()) {
/* 207 */         hideAllBars();
/*     */       }
/* 209 */       if (!this.savedModes.isEmpty()) {
/* 210 */         releaseAllModes();
/*     */       }
/* 212 */       this.active.clear();
/*     */       return;
/*     */     } 
/* 215 */     for (Player p : new ArrayList<Player>(Bukkit.getOnlinePlayers())) {
/*     */       try {
/* 217 */         process(p);
/* 218 */       } catch (Throwable t) {
/* 219 */         this.plugin.getLogger().warning("ServerProtection: ошибка для " + p.getName() + ": " + String.valueOf(t));
/*     */       } 
/*     */     } 
/* 222 */     if (++this.saveCounter >= 60) {
/* 223 */       this.saveCounter = 0;
/* 224 */       if (this.dirty) {
/* 225 */         save();
/*     */       }
/*     */     } 
/*     */   }
/*     */   
/*     */   private PlayerData data(Player p) {
/* 231 */     PlayerData d = this.data.get(p.getUniqueId());
/* 232 */     if (d == null) {
/* 233 */       d = new PlayerData();
/* 234 */       if ((opt()).useVanillaStatistic && this.playStat != null) {
/*     */         try {
/* 236 */           d.base = Math.max(0L, p.getStatistic(this.playStat) / 20L);
/* 237 */         } catch (Throwable ignored) {
/* 238 */           d.base = 0L;
/*     */         } 
/*     */       }
/* 241 */       this.data.put(p.getUniqueId(), d);
/* 242 */       this.dirty = true;
/*     */     } 
/* 244 */     return d;
/*     */   }
/*     */ 
/*     */   
/*     */   private void process(Player p) {
/* 249 */     Config.ProtectionOptions o = opt();
/* 250 */     if (!o.enabled) {
/*     */       return;
/*     */     }
/* 253 */     UUID id = p.getUniqueId();
/* 254 */     PlayerData d = data(p);
/* 255 */     boolean counts = (o.countWhileAfk || !AfkStatus.is(p));
/* 256 */     if (counts) {
/* 257 */       d.played++;
/* 258 */       this.dirty = true;
/*     */     } 
/* 260 */     long left = Math.max(0L, o.requiredSeconds - (d.base + d.played));
/* 261 */     boolean exempt = isExempt(p);
/* 262 */     if (!exempt && left > 0L) {
/* 263 */       enter(p, id, d, left);
/*     */     } else {
/* 265 */       leave(p, id, exempt);
/*     */     } 
/*     */   }
/*     */   
/*     */   private void enter(Player p, UUID id, PlayerData d, long left) {
/* 270 */     Config.ProtectionOptions o = opt();
/* 271 */     if (o.adventureMode) {
/* 272 */       GameMode gm = p.getGameMode();
/* 273 */       if (gm != GameMode.ADVENTURE) {
/* 274 */         this.savedModes.putIfAbsent(id, gm);
/* 275 */         this.dirty = true;
/* 276 */         p.setGameMode(GameMode.ADVENTURE);
/*     */       } 
/*     */     } 
/* 279 */     if (o.barEnabled) {
/* 280 */       updateBar(p, id, d, left);
/*     */     } else {
/* 282 */       removeBar(id);
/*     */     } 
/* 284 */     if (this.active.add(id)) {
/* 285 */       this.plugin.lang().send(p, "protection.started", new String[] { "{time}", this.plugin.timeFmt().format(left) });
/* 286 */       runCommands(p, o.startCommands);
/*     */     } 
/*     */   }
/*     */   
/*     */   private void leave(Player p, UUID id, boolean exempt) {
/* 291 */     removeBar(id);
/* 292 */     boolean wasActive = this.active.remove(id);
/* 293 */     restoreMode(p, wasActive);
/* 294 */     if (wasActive) {
/* 295 */       if (exempt) {
/* 296 */         this.plugin.lang().send(p, "protection.bypassed", new String[0]);
/*     */       } else {
/* 298 */         this.plugin.lang().send(p, "protection.finished", new String[0]);
/* 299 */         if (this.commandsDone.add(id)) {
/* 300 */           this.dirty = true;
/* 301 */           runCommands(p, (opt()).commands);
/*     */         } 
/*     */       } 
/*     */     }
/*     */   }
/*     */ 
/*     */ 
/*     */ 
/*     */   
/*     */   private void restoreMode(Player p, boolean wasActive) {
/* 311 */     UUID id = p.getUniqueId();
/* 312 */     GameMode saved = this.savedModes.remove(id);
/* 313 */     if (saved != null) {
/* 314 */       this.dirty = true;
/* 315 */     } else if (wasActive && (opt()).adventureMode) {
/* 316 */       saved = (opt()).afterMode;
/*     */     } else {
/*     */       return;
/*     */     } 
/* 320 */     if (p.getGameMode() == GameMode.ADVENTURE && saved != GameMode.ADVENTURE) {
/* 321 */       p.setGameMode(saved);
/*     */     }
/*     */   }
/*     */   
/*     */   private void releaseAllModes() {
/* 326 */     for (UUID id : new ArrayList<UUID>(this.savedModes.keySet())) {
/* 327 */       Player p = Bukkit.getPlayer(id);
/* 328 */       if (p != null) {
/* 329 */         restoreMode(p, false);
/*     */       }
/*     */     } 
/*     */   }
/*     */ 
/*     */ 
/*     */ 
/*     */   
/*     */   private void updateBar(Player p, UUID id, PlayerData d, long left) {
/* 338 */     Config.ProtectionOptions o = opt();
/* 339 */     BossBar bar = this.bars.get(id);
/* 340 */     if (bar == null) {
/* 341 */       bar = Bukkit.createBossBar(" ", o.barColor, o.barStyle, new org.bukkit.boss.BarFlag[0]);
/* 342 */       this.bars.put(id, bar);
/*     */     } 
/* 344 */     if (!bar.getPlayers().contains(p)) {
/* 345 */       bar.addPlayer(p);
/*     */     }
/* 347 */     double progress = Math.min(1.0D, Math.max(0.0D, (double)(d.base + d.played) / o.requiredSeconds));
/* 348 */     bar.setProgress(progress);
/* 349 */     bar.setColor(o.barColor);
/* 350 */     bar.setStyle(o.barStyle);
/*     */ 
/*     */ 
/*     */ 
/*     */     
/* 355 */     String title = o.barTitle.replace("{time}", this.plugin.timeFmt().format(left)).replace("{seconds}", String.valueOf(left)).replace("{minutes}", String.valueOf((left + 59L) / 60L)).replace("{percent}", String.valueOf((int)Math.round(progress * 100.0D)));
/* 356 */     title = Papi.set((OfflinePlayer)p, title);
/* 357 */     bar.setTitle(LEGACY_SECTION.serialize(Msg.color(title)));
/* 358 */     bar.setVisible(true);
/*     */   }
/*     */   
/*     */   private void removeBar(UUID id) {
/* 362 */     BossBar b = this.bars.remove(id);
/* 363 */     if (b != null) {
/* 364 */       b.removeAll();
/* 365 */       b.setVisible(false);
/*     */     } 
/*     */   }
/*     */   
/*     */   private void hideAllBars() {
/* 370 */     for (UUID id : new ArrayList<UUID>(this.bars.keySet())) {
/* 371 */       removeBar(id);
/*     */     }
/*     */   }
/*     */ 
/*     */ 
/*     */   
/*     */   private void runCommands(Player p, List<String> lines) {
/* 378 */     if (lines == null || lines.isEmpty()) {
/*     */       return;
/*     */     }
/* 381 */     for (String line : lines) {
/* 382 */       if (line == null || line.isBlank()) {
/*     */         continue;
/*     */       }
/* 385 */       String c = line.trim();
/* 386 */       boolean asPlayer = false;
/* 387 */       if (c.regionMatches(true, 0, "asConsole!", 0, 10)) {
/* 388 */         c = c.substring(10).trim();
/* 389 */       } else if (c.regionMatches(true, 0, "asPlayer!", 0, 9)) {
/* 390 */         asPlayer = true;
/* 391 */         c = c.substring(9).trim();
/*     */       } 
/* 393 */       c = c.replace("%player_name%", p.getName()).replace("{player}", p.getName());
/* 394 */       c = Papi.set((OfflinePlayer)p, c);
/* 395 */       if (c.startsWith("/")) {
/* 396 */         c = c.substring(1);
/*     */       }
/* 398 */       if (c.isBlank()) {
/*     */         continue;
/*     */       }
/*     */       try {
/* 402 */         CommandSender who = asPlayer ? (CommandSender)p : (CommandSender)Bukkit.getConsoleSender();
/* 403 */         boolean ok = Bukkit.dispatchCommand(who, c);
/* 404 */         this.plugin.dbg("ServerProtection: " + (asPlayer ? "asPlayer" : "asConsole") + " '" + c + "' -> " + ok);
/* 405 */       } catch (Throwable t) {
/* 406 */         this.plugin.getLogger().warning("ServerProtection: команда '" + c + "' не выполнена: " + String.valueOf(t));
/*     */       } 
/*     */     } 
/*     */   }
/*     */ 
/*     */ 
/*     */   
/*     */   public String adminStatus(Player p) {
/* 414 */     return "наиграно " + this.plugin.timeFmt().format(playedSeconds(p)) + " из " + this.plugin
/* 415 */       .timeFmt().format(requiredSeconds()) + ", осталось " + this.plugin
/* 416 */       .timeFmt().format(remainingSeconds(p)) + ", право обхода: " + 
/* 417 */       isExempt(p) + ", ограничен: " + 
/* 418 */       isProtected(p);
/*     */   }
/*     */ 
/*     */   
/*     */   public void adminReset(Player p) {
/* 423 */     PlayerData d = data(p);
/* 424 */     d.base = 0L;
/* 425 */     d.played = 0L;
/* 426 */     this.commandsDone.remove(p.getUniqueId());
/* 427 */     this.dirty = true;
/* 428 */     process(p);
/*     */   }
/*     */ 
/*     */   
/*     */   public void adminFinish(Player p) {
/* 433 */     PlayerData d = data(p);
/* 434 */     d.played = Math.max(d.played, (opt()).requiredSeconds - d.base);
/* 435 */     this.dirty = true;
/* 436 */     process(p);
/*     */   }
/*     */ 
/*     */ 
/*     */   
/*     */   private File file() {
/* 442 */     return new File(this.plugin.getDataFolder(), "protection.yml");
/*     */   }
/*     */   
/*     */   private void load() {
/* 446 */     File f = file();
/* 447 */     if (!f.exists()) {
/*     */       return;
/*     */     }
/*     */     try {
/* 451 */       YamlConfiguration y = YamlConfiguration.loadConfiguration(f);
/* 452 */       ConfigurationSection pl = y.getConfigurationSection("players");
/* 453 */       if (pl != null) {
/* 454 */         for (String k : pl.getKeys(false)) {
/*     */           try {
/* 456 */             PlayerData d = new PlayerData();
/* 457 */             d.base = pl.getLong(k + ".base", 0L);
/* 458 */             d.played = pl.getLong(k + ".played", 0L);
/* 459 */             this.data.put(UUID.fromString(k), d);
/* 460 */           } catch (IllegalArgumentException illegalArgumentException) {}
/*     */         } 
/*     */       }
/*     */ 
/*     */       
/* 465 */       ConfigurationSection sm = y.getConfigurationSection("saved-modes");
/* 466 */       if (sm != null) {
/* 467 */         for (String k : sm.getKeys(false)) {
/*     */           try {
/* 469 */             this.savedModes.put(UUID.fromString(k), 
/* 470 */                 GameMode.valueOf(sm.getString(k, "SURVIVAL").toUpperCase(Locale.ROOT)));
/* 471 */           } catch (IllegalArgumentException illegalArgumentException) {}
/*     */         } 
/*     */       }
/*     */ 
/*     */       
/* 476 */       for (String s : y.getStringList("commands-done")) {
/*     */         try {
/* 478 */           this.commandsDone.add(UUID.fromString(s));
/* 479 */         } catch (IllegalArgumentException illegalArgumentException) {}
/*     */       }
/*     */     
/*     */     }
/* 483 */     catch (Exception ex) {
/* 484 */       this.plugin.getLogger().warning("Не удалось прочитать protection.yml: " + ex.getMessage());
/*     */     } 
/*     */   }
/*     */   
/*     */   private void save() {
/* 489 */     YamlConfiguration y = new YamlConfiguration();
/* 490 */     for (Map.Entry<UUID, PlayerData> e : this.data.entrySet()) {
/* 491 */       y.set("players." + String.valueOf(e.getKey()) + ".base", Long.valueOf(((PlayerData)e.getValue()).base));
/* 492 */       y.set("players." + String.valueOf(e.getKey()) + ".played", Long.valueOf(((PlayerData)e.getValue()).played));
/*     */     } 
/* 494 */     for (Map.Entry<UUID, GameMode> e : this.savedModes.entrySet()) {
/* 495 */       y.set("saved-modes." + String.valueOf(e.getKey()), ((GameMode)e.getValue()).name());
/*     */     }
/* 497 */     List<String> done = new ArrayList<>();
/* 498 */     for (UUID id : this.commandsDone) {
/* 499 */       done.add(id.toString());
/*     */     }
/* 501 */     y.set("commands-done", done);
/*     */     try {
/* 503 */       y.save(file());
/* 504 */       this.dirty = false;
/* 505 */     } catch (IOException ex) {
/* 506 */       this.plugin.getLogger().warning("Не удалось сохранить protection.yml: " + ex.getMessage());
/*     */     } 
/*     */   }
/*     */ }


/* Location:              C:\Users\LQDFIRE\Desktop\QQShield-1.0.0.jar!\dev\qqshield\protection\ServerProtectionManager.class
 * Java compiler version: 21 (65.0)
 * JD-Core Version:       1.1.3
 */