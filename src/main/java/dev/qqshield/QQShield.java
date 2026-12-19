/*     */ package dev.qqshield;
/*     */ import dev.qqshield.commands.CommandManager;
/*     */ import dev.qqshield.config.Config;
/*     */ import dev.qqshield.config.Lang;
/*     */ import dev.qqshield.hook.GsitHook;
/*     */ import dev.qqshield.hook.MinepacksHook;
/*     */ import dev.qqshield.hook.WorldGuardHook;
/*     */ import dev.qqshield.listener.ActivityListener;
/*     */ import dev.qqshield.listener.ArenaListener;
/*     */ import dev.qqshield.listener.DeathListener;
/*     */ import dev.qqshield.listener.PlayerListener;
/*     */ import dev.qqshield.listener.ProtectionListener;
/*     */ import dev.qqshield.listener.PvpListener;
/*     */ import dev.qqshield.listener.RegionFlagListener;
/*     */ import dev.qqshield.listener.SleepListener;
/*     */ import dev.qqshield.manager.ArenaManager;
/*     */ import dev.qqshield.manager.EffectsManager;
/*     */ import dev.qqshield.manager.StatusBarManager;
/*     */ import dev.qqshield.manager.TimerManager;
/*     */ import dev.qqshield.manager.VoteManager;
/*     */ import dev.qqshield.manager.WorldManager;
/*     */ import dev.qqshield.papi.QQShieldExpansion;
/*     */ import dev.qqshield.patch.ContinuousPvp;
/*     */ import dev.qqshield.protection.ServerProtectionManager;
/*     */ import dev.qqshield.util.AfkStatus;
/*     */ import dev.qqshield.util.Papi;
/*     */ import dev.qqshield.util.TimeFmt;
/*     */ import dev.qqshield.util.Vanished;
/*     */ import java.util.logging.Level;
/*     */ import org.bukkit.Bukkit;
/*     */ import org.bukkit.entity.Player;
/*     */ import org.bukkit.event.Listener;
/*     */ import org.bukkit.plugin.Plugin;
/*     */ import org.bukkit.plugin.java.JavaPlugin;
/*     */ 
/*     */ public final class QQShield extends JavaPlugin {
/*     */   private Config config;
/*     */   private Lang lang;
/*     */   private TimeFmt timeFmt;
/*     */   private WorldManager worlds;
/*     */   private VoteManager votes;
/*     */   private StatusBarManager statusBar;
/*     */   
/*     */   public void onLoad() {
/*  45 */     WorldGuardHook.registerFlag(this);
/*     */   }
/*     */   private EffectsManager effects; private ServerProtectionManager protection; private ArenaManager arenaManager; private TimerManager timers; private QQShieldExpansion expansion; private int worldTickCounter; private long lastTickErrorMs;
/*     */   
/*     */   public void onEnable() {
/*  50 */     getDataFolder().mkdirs();
/*     */     
/*  52 */     this.config = new Config(this);
/*  53 */     AfkStatus.setIdleTimeoutSeconds((this.config.vote()).afkTimeoutSeconds);
/*  54 */     this.lang = new Lang(this);
/*  55 */     this.timeFmt = new TimeFmt(this.lang, this.config.timeTwoUnits());
/*     */     
/*  57 */     this.worlds = new WorldManager(this);
/*  58 */     this.votes = new VoteManager(this);
/*  59 */     this.statusBar = new StatusBarManager(this);
/*  60 */     this.effects = new EffectsManager(this);
/*  61 */     this.protection = new ServerProtectionManager(this);
/*  62 */     this.arenaManager = new ArenaManager(this);
/*  63 */     this.timers = new TimerManager(this);
/*     */     
/*  65 */     this.worlds.reload();
/*  66 */     WorldGuardHook.init(this);
/*     */     
/*  68 */     WorldGuardHook.registerFlag(this, (this.config.pvpRegion() == null) ? "pvp-phase" : (this.config.pvpRegion()).flag);
/*     */     
/*  70 */     ContinuousPvp.setupSpawnRegion(this);
/*     */     
/*  72 */     if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
/*  73 */       Papi.setEnabled(true);
/*     */       try {
/*  75 */         this.expansion = new QQShieldExpansion(this);
/*  76 */         if (this.expansion.register()) {
/*  77 */           getLogger().info("PlaceholderAPI найден — зарегистрировано расширение %qqshield_*%");
/*     */         } else {
/*  79 */           getLogger().warning("PlaceholderAPI: расширение qqshield не зарегистрировано (идентификатор уже занят — удалите старую копию из plugins/PlaceholderAPI/expansions).");
/*     */         }
/*     */       
/*  82 */       } catch (Throwable t) {
/*  83 */         getLogger().warning("Не удалось зарегистрировать PAPI-расширение: " + t.getMessage());
/*     */       } 
/*     */     } 
/*     */     
/*  87 */     CommandManager.register(this);
/*  88 */     getServer().getPluginManager().registerEvents((Listener)new PvpListener(this), (Plugin)this);
/*  89 */     getServer().getPluginManager().registerEvents((Listener)new DeathListener(this), (Plugin)this);
/*  90 */     getServer().getPluginManager().registerEvents((Listener)new SleepListener(this), (Plugin)this);
/*  91 */     getServer().getPluginManager().registerEvents((Listener)new PlayerListener(this), (Plugin)this);
/*  92 */     getServer().getPluginManager().registerEvents((Listener)new ActivityListener(), (Plugin)this);
/*  93 */     getServer().getPluginManager().registerEvents((Listener)new ProtectionListener(this), (Plugin)this);
/*  94 */     getServer().getPluginManager().registerEvents((Listener)new MinepacksHook(this), (Plugin)this);
/*  95 */     getServer().getPluginManager().registerEvents((Listener)new RegionFlagListener(this), (Plugin)this);
/*  96 */     getServer().getPluginManager().registerEvents((Listener)new ArenaListener(this), (Plugin)this);
/*     */     
/*  98 */     GsitHook.tryRegister(this);
/*     */     
/* 100 */     this.protection.start();
/* 101 */     startTickTask();
/*     */     
/* 103 */     getLogger().info("QQShield v" + getDescription().getVersion() + " загружен (миров: " + this.config
/* 104 */         .worlds().size() + ", голосование: " + (
/* 105 */         this.config.vote().disabled() ? "выключено" : "включено") + ").");
/* 106 */     logArenaState();
/*     */   }
/*     */ 
/*     */   
/*     */   public void onDisable() {
/* 111 */     if (this.expansion != null) {
/*     */       try {
/* 113 */         this.expansion.unregister();
/* 114 */       } catch (Throwable throwable) {}
/*     */       
/* 116 */       this.expansion = null;
/*     */     } 
/* 118 */     if (this.protection != null) {
/* 119 */       this.protection.shutdown();
/*     */     }
/* 121 */     if (this.arenaManager != null) {
/* 122 */       this.arenaManager.shutdown();
/*     */     }
/* 124 */     if (this.votes != null) {
/* 125 */       this.votes.shutdown();
/*     */     }
/* 127 */     if (this.statusBar != null) {
/* 128 */       this.statusBar.shutdown();
/*     */     }
/* 130 */     if (this.effects != null) {
/* 131 */       this.effects.shutdown();
/*     */     }
/* 133 */     if (this.timers != null) {
/* 134 */       this.timers.save();
/*     */     }
/* 136 */     if (this.lang != null) {
/* 137 */       this.lang.cancelAll();
/*     */     }
/*     */   }
/*     */ 
/*     */   
/*     */   public void reloadAll() {
/* 143 */     this.config.reload();
/* 144 */     AfkStatus.setIdleTimeoutSeconds((this.config.vote()).afkTimeoutSeconds);
/* 145 */     this.lang.reload();
/* 146 */     this.timeFmt = new TimeFmt(this.lang, this.config.timeTwoUnits());
/* 147 */     this.worlds.reload();
/* 148 */     this.votes.onReload();
/* 149 */     this.statusBar.onReload();
/* 150 */     this.effects.reload();
/* 151 */     this.protection.reload();
/* 152 */     this.arenaManager.shutdown();
/* 153 */     this.arenaManager = new ArenaManager(this);
/* 154 */     if (this.timers != null) {
/* 155 */       this.timers.load();
/*     */     }
/* 157 */     WorldGuardHook.init(this);
/* 158 */     WorldGuardHook.init(this);
/* 159 */     ContinuousPvp.setupSpawnRegion(this);
/* 160 */     logArenaState();
/*     */   }
/*     */ 
/*     */   
/*     */   private void logArenaState() {
/* 165 */     Config.ArenaOptions arena = this.config.arena();
/* 166 */     if (arena == null || !arena.enabled) {
/* 167 */       getLogger().info("Арена выключена (arena.Enabled: false).");
/*     */       return;
/*     */     } 
/* 170 */     boolean wg = WorldGuardHook.available();
/* 171 */     getLogger().info("Арена включена. Регионы: " + String.valueOf(arena.regions) + ", WorldGuard: " + (
/* 172 */         wg ? "подключён" : "НЕ ПОДКЛЮЧЁН") + ", InventoryDrop: " + arena.inventoryDrop);
/*     */     
/* 174 */     if (!wg) {
/* 175 */       getLogger().warning("Арена включена, но WorldGuard недоступен — регионы не определяются! Проверь, что WorldGuard установлен и загружается раньше QQShield.");
/*     */     }
/*     */   }
/*     */ 
/*     */   
/*     */   private void startTickTask() {
/* 181 */     getServer().getScheduler().runTaskTimer((Plugin)this, () -> {
/*     */           try {
/*     */             this.votes.tick();
/* 184 */           } catch (Throwable t) {
/*     */             tickError("votes.tick", t);
/*     */           } 
/*     */           try {
/*     */             this.statusBar.tick();
/* 189 */           } catch (Throwable t) {
/*     */             tickError("statusBar.tick", t);
/*     */           }  try {
/*     */             if (this.arenaManager != null)
/*     */               this.arenaManager.tick(); 
/* 194 */           } catch (Throwable t) {
/*     */             tickError("arena.tick", t);
/*     */           } 
/*     */           if (++this.worldTickCounter >= this.config.checkTicks()) {
/*     */             this.worldTickCounter = 0;
/*     */             try {
/*     */               this.worlds.tick();
/* 201 */             } catch (Throwable t) {
/*     */               tickError("worlds.tick", t);
/*     */             } 
/*     */           } 
/*     */         }, 1L, 1L);
/*     */   }
/*     */ 
/*     */ 
/*     */ 
/*     */   
/*     */   private void tickError(String where, Throwable t) {
/* 212 */     long now = System.currentTimeMillis();
/* 213 */     if (now - this.lastTickErrorMs < 30000L) {
/*     */       return;
/*     */     }
/* 216 */     this.lastTickErrorMs = now;
/* 217 */     getLogger().log(Level.SEVERE, "Ошибка в " + where + " (повтор не чаще раза в 30 с)", t);
/*     */   }
/*     */ 
/*     */   
/*     */   public void dbg(String s) {
/* 222 */     if (this.config != null && this.config.debug()) {
/* 223 */       getLogger().info("[DEBUG] " + s);
/*     */     }
/*     */   }
/*     */   
/*     */   public void broadcast(String key, String... kv) {
/* 228 */     String msg = this.lang.fmt(key, kv);
/* 229 */     if (msg == null || msg.isBlank()) {
/*     */       return;
/*     */     }
/* 232 */     for (Player p : Bukkit.getOnlinePlayers()) {
/* 233 */       if (!voteParticipates(p)) {
/*     */         continue;
/*     */       }
/* 236 */       this.lang.sendRaw(p, msg);
/*     */     } 
/*     */   }
/*     */ 
/*     */ 
/*     */   
/*     */   public Config config() {
/* 243 */     return this.config;
/*     */   }
/*     */   
/*     */   public Lang lang() {
/* 247 */     return this.lang;
/*     */   }
/*     */   
/*     */   public TimeFmt timeFmt() {
/* 251 */     return this.timeFmt;
/*     */   }
/*     */   
/*     */   public WorldManager worlds() {
/* 255 */     return this.worlds;
/*     */   }
/*     */   
/*     */   public VoteManager votes() {
/* 259 */     return this.votes;
/*     */   }
/*     */   
/*     */   public StatusBarManager statusBar() {
/* 263 */     return this.statusBar;
/*     */   }
/*     */   
/*     */   public EffectsManager effects() {
/* 267 */     return this.effects;
/*     */   }
/*     */   
/*     */   public ServerProtectionManager protection() {
/* 271 */     return this.protection;
/*     */   }
/*     */   
/*     */   public ArenaManager arena() {
/* 275 */     return this.arenaManager;
/*     */   }
/*     */ 
/*     */   
/*     */   public TimerManager timers() {
/* 280 */     return this.timers;
/*     */   }
/*     */   
/*     */   public boolean voteWorldVisible(Player p) {
/* 284 */     if (p == null || this.config == null) {
/* 285 */       return false;
/*     */     }
/* 287 */     if (!(this.config.vote()).onlyManagedWorlds) {
/* 288 */       return true;
/*     */     }
/* 290 */     return (this.worlds != null && this.worlds.isManaged(p.getWorld().getName()));
/*     */   }
/*     */   
/*     */   public boolean voteWorldAllowed(Player p) {
/* 294 */     if (p == null || this.config == null) {
/* 295 */       return false;
/*     */     }
/* 297 */     if ((this.config.vote()).onlyManagedWorlds) {
/* 298 */       return (this.worlds != null && this.worlds.isManaged(p.getWorld().getName()));
/*     */     }
/* 300 */     return ((this.config.vote()).voteFromAnyWorld || (this.worlds != null && this.worlds
/* 301 */       .isManaged(p.getWorld().getName())));
/*     */   }
/*     */ 
/*     */ 
/*     */   
/*     */   public boolean hasVoteBypass(Player p) {
/* 307 */     return explicitlyHas(p, (this.config == null) ? null : (this.config.vote()).bypassPermission);
/*     */   }
/*     */   
/*     */   public boolean voteParticipates(Player p) {
/* 311 */     if (p == null || this.config == null) {
/* 312 */       return false;
/*     */     }
/* 314 */     if (this.votes != null && !this.votes.canVoteHere(p)) {
/* 315 */       return false;
/*     */     }
/* 317 */     if (voteExcluded(p)) {
/* 318 */       return false;
/*     */     }
/* 320 */     return (!(this.config.vote()).ignoreAfk || !AfkStatus.is(p));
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
/*     */ 
/*     */ 
/*     */   
/*     */   public boolean voteIncluded(Player p) {
/* 336 */     if (p == null || this.config == null) {
/* 337 */       return false;
/*     */     }
/* 339 */     if (explicitlyHas(p, (this.config.vote()).includePermission)) {
/* 340 */       return true;
/*     */     }
/* 342 */     return explicitlyHas(p, (this.config.vote()).ignoreBypassPermission);
/*     */   }
/*     */ 
/*     */   
/*     */   private boolean explicitlyHas(Player p, String node) {
/* 347 */     if (p == null || node == null || node.isBlank()) {
/* 348 */       return false;
/*     */     }
/* 350 */     if (!p.hasPermission(node)) {
/* 351 */       return false;
/*     */     }
/* 353 */     if (!p.isOp())
/*     */     {
/* 355 */       return true;
/*     */     }
/*     */ 
/*     */     
/* 359 */     return p.isPermissionSet(node);
/*     */   }
/*     */   
/*     */   public boolean voteExcluded(Player p) {
/* 363 */     if (p == null || this.config == null) {
/* 364 */       return true;
/*     */     }
/*     */ 
/*     */ 
/*     */     
/* 369 */     boolean included = voteIncluded(p);
/* 370 */     if ((this.config.vote()).ignoreOps && p.isOp() && !included) {
/* 371 */       return true;
/*     */     }
/* 373 */     if (hasVoteBypass(p)) {
/* 374 */       return true;
/*     */     }
/* 376 */     if (included) {
/* 377 */       return false;
/*     */     }
/* 379 */     return (isGameModeIgnored(p) || isVanishedIgnored(p));
/*     */   }
/*     */   
/*     */   public boolean isGameModeIgnored(Player p) {
/* 383 */     return (this.config != null && (this.config.vote()).ignoredGameModes.contains(p.getGameMode()));
/*     */   }
/*     */   
/*     */   public boolean isVanishedIgnored(Player p) {
/* 387 */     return (this.config != null && (this.config.vote()).ignoreVanished && Vanished.is(p));
/*     */   }
/*     */   
/*     */   public boolean effectsExcluded(Player p) {
/* 391 */     if (p == null || this.config == null) {
/* 392 */       return true;
/*     */     }
/* 394 */     Config.EffectsOptions o = this.config.effects();
/* 395 */     if (p.hasPermission(o.bypassPermission)) {
/* 396 */       return true;
/*     */     }
/* 398 */     return (o.ignoreOps && p.isOp());
/*     */   }
/*     */   
/*     */   public boolean hasRulesBypass(Player p) {
/* 402 */     return (p != null && this.config != null && p
/* 403 */       .hasPermission((this.config.pvp()).bypassPermission));
/*     */   }
/*     */ }


/* Location:              C:\Users\LQDFIRE\Desktop\QQShield-1.0.0.jar!\dev\qqshield\QQShield.class
 * Java compiler version: 21 (65.0)
 * JD-Core Version:       1.1.3
 */