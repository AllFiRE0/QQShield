/*     */ package dev.qqshield.manager;
/*     */ 
/*     */ import dev.qqshield.QQShield;
/*     */ import dev.qqshield.config.Config;
/*     */ import dev.qqshield.model.Phase;
/*     */ import dev.qqshield.util.RuleLookup;
/*     */ import java.io.File;
/*     */ import java.io.IOException;
/*     */ import java.util.ArrayList;
/*     */ import java.util.HashMap;
/*     */ import java.util.List;
/*     */ import java.util.Locale;
/*     */ import java.util.Map;
/*     */ import org.bukkit.Bukkit;
/*     */ import org.bukkit.GameRule;
/*     */ import org.bukkit.World;
/*     */ import org.bukkit.configuration.file.YamlConfiguration;
/*     */ import org.bukkit.entity.Player;
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ public class WorldManager
/*     */ {
/*     */   private final QQShield plugin;
/*  27 */   private final Map<String, WorldState> states = new HashMap<>();
/*     */   
/*     */   private boolean skipping = false;
/*     */   
/*     */   private boolean idleApplied = false;
/*     */   
/*     */   private boolean ruleMissingLogged = false;
/*     */   
/*  35 */   private final Map<String, Long> lastNightChange = new HashMap<>();
/*     */   
/*  37 */   private final Map<String, Long> lastDayChange = new HashMap<>();
/*     */   
/*     */   public WorldManager(QQShield plugin) {
/*  40 */     this.plugin = plugin;
/*     */   }
/*     */   
/*     */   public void reload() {
/*  44 */     this.idleApplied = false;
/*  45 */     this.states.clear();
/*  46 */     this.lastNightChange.clear();
/*  47 */     this.lastDayChange.clear();
/*  48 */     for (Map.Entry<String, Config.WorldSettings> e : (Iterable<Map.Entry<String, Config.WorldSettings>>)this.plugin.config().worlds().entrySet()) {
/*  49 */       Config.WorldSettings ws = e.getValue();
/*  50 */       if (!ws.enabled) {
/*     */         continue;
/*     */       }
/*  53 */       WorldState st = new WorldState(ws);
/*  54 */       this.states.put(e.getKey(), st);
/*  55 */       World w = Bukkit.getWorld(ws.name);
/*  56 */       if (w != null) {
/*  57 */         GameRule<Integer> sleepRule = RuleLookup.playersSleepingPercentage();
/*  58 */         Integer g = (sleepRule != null) ? (Integer)w.getGameRuleValue(sleepRule) : null;
/*     */         
/*  60 */         st.sleepPct = resolveSleepPct(ws.name, g);
/*  61 */         st.current = compute(st, w);
/*  62 */         applyGameRule(st, w);
/*     */       } 
/*     */     } 
/*  65 */     this.skipping = false;
/*     */   }
/*     */ 
/*     */   
/*     */   private static class WorldState
/*     */   {
/*     */     final Config.WorldSettings settings;
/*     */     
/*     */     Phase current;
/*     */     String forced;
/*     */     Phase idlePhase;
/*     */     long nextVoteAttemptMs;
/*  77 */     int sleepPct = 100;
/*     */     
/*     */     WorldState(Config.WorldSettings settings) {
/*  80 */       this.settings = settings;
/*  81 */       this.current = Phase.PVE;
/*     */     }
/*     */   }
/*     */   
/*     */   private WorldState state(String name) {
/*  86 */     return (name == null) ? null : this.states.get(name.toLowerCase(Locale.ROOT));
/*     */   }
/*     */   
/*     */   public boolean isManaged(String name) {
/*  90 */     return (name != null && state(name) != null);
/*     */   }
/*     */ 
/*     */   
/*     */   public String primaryManagedWorld() {
/*  95 */     WorldState w = this.states.get("world");
/*  96 */     if (w != null) {
/*  97 */       return w.settings.name;
/*     */     }
/*  99 */     return this.states.isEmpty() ? "" : ((WorldState)this.states.values().iterator().next()).settings.name;
/*     */   }
/*     */   
/*     */   public boolean isTimeEnabled(String name) {
/* 103 */     WorldState st = state(name);
/* 104 */     return (st != null && st.settings.timeEnabled);
/*     */   }
/*     */ 
/*     */   
/*     */   public Phase phase(String name) {
/* 109 */     WorldState st = state(name);
/* 110 */     if (st == null) {
/* 111 */       return null;
/*     */     }
/* 113 */     World w = Bukkit.getWorld(st.settings.name);
/* 114 */     if (w == null) {
/* 115 */       return st.current;
/*     */     }
/* 117 */     return compute(st, w);
/*     */   }
/*     */   
/*     */   private Phase compute(WorldState st, World w) {
/* 121 */     if (st.idlePhase != null) {
/* 122 */       return st.idlePhase;
/*     */     }
/* 124 */     if (st.forced != null) {
/* 125 */       return "pve".equalsIgnoreCase(st.forced) ? Phase.PVE : Phase.PVP;
/*     */     }
/* 127 */     if (!st.settings.timeEnabled) {
/* 128 */       return Phase.PVE;
/*     */     }
/* 130 */     long t = Math.floorMod(w.getTime(), 24000L);
/* 131 */     return (t >= st.settings.pveTick && t < st.settings.pvpTick) ? Phase.PVE : Phase.PVP;
/*     */   }
/*     */ 
/*     */   
/*     */   private void recordPhaseChange(WorldState st, Phase phase) {
/* 136 */     long now = System.currentTimeMillis();
/* 137 */     String key = st.settings.name.toLowerCase(Locale.ROOT);
/* 138 */     if (phase == Phase.PVP) {
/* 139 */       this.lastNightChange.put(key, Long.valueOf(now));
/*     */     } else {
/* 141 */       this.lastDayChange.put(key, Long.valueOf(now));
/*     */     } 
/*     */   }
/*     */ 
/*     */ 
/*     */   
/*     */   public String phaseAlert(String name) {
/* 148 */     WorldState st = state(name);
/* 149 */     if (st == null) {
/* 150 */       return "";
/*     */     }
/* 152 */     long seconds = (this.plugin.config().alert()).seconds;
/* 153 */     if (seconds <= 0L) {
/* 154 */       return "";
/*     */     }
/* 156 */     long now = System.currentTimeMillis();
/* 157 */     String key = st.settings.name.toLowerCase(Locale.ROOT);
/* 158 */     Long night = this.lastNightChange.get(key);
/* 159 */     if (night != null && now - night.longValue() < seconds * 1000L) {
/* 160 */       return "night";
/*     */     }
/* 162 */     Long day = this.lastDayChange.get(key);
/* 163 */     if (day != null && now - day.longValue() < seconds * 1000L) {
/* 164 */       return "day";
/*     */     }
/* 166 */     return "";
/*     */   }
/*     */ 
/*     */   
/*     */   public boolean force(String name, String mode) {
/* 171 */     WorldState st = state(name);
/* 172 */     if (st == null) {
/* 173 */       return false;
/*     */     }
/* 175 */     String m = mode.toLowerCase(Locale.ROOT);
/* 176 */     st.forced = "auto".equals(m) ? null : m;
/* 177 */     World w = Bukkit.getWorld(st.settings.name);
/* 178 */     if (w != null) {
/* 179 */       Phase old = st.current;
/* 180 */       st.current = compute(st, w);
/* 181 */       if (st.current != old) {
/* 182 */         recordPhaseChange(st, st.current);
/* 183 */         if (st.current == Phase.PVE) {
/* 184 */           st.nextVoteAttemptMs = 0L;
/*     */         }
/* 186 */         notifyPhaseChange(st, w, st.current);
/*     */       } 
/* 188 */       applyGameRule(st, w);
/*     */     } 
/* 190 */     this.plugin.dbg("WorldManager: force " + st.settings.name + " -> " + mode + " (текущая фаза: " + String.valueOf(st.current) + ")");
/*     */     
/* 192 */     return true;
/*     */   }
/*     */ 
/*     */   
/*     */   public String forced(String name) {
/* 197 */     WorldState st = state(name);
/* 198 */     return (st == null) ? "" : ((st.forced == null) ? "auto" : st.forced);
/*     */   }
/*     */   
/*     */   public Config.WorldSettings settings(String name) {
/* 202 */     WorldState st = state(name);
/* 203 */     return (st == null) ? null : st.settings;
/*     */   }
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */   
/*     */   public void tick() {
/* 212 */     if (this.skipping) {
/* 213 */       if (this.plugin.votes().skipping()) {
/*     */         return;
/*     */       }
/*     */       
/* 217 */       this.plugin.dbg("WorldManager: флаг skipping завис — сбрасываем.");
/* 218 */       finishSkip();
/*     */     } 
/* 220 */     Config.OnlineOptions onl = this.plugin.config().online();
/* 221 */     if (onl.enabled && Bukkit.getOnlinePlayers().isEmpty()) {
/*     */       
/* 223 */       if (!this.idleApplied) {
/* 224 */         applyIdleState();
/*     */       }
/*     */       return;
/*     */     } 
/* 228 */     if (onl.enabled && this.idleApplied)
/*     */     {
/* 230 */       applySyncAfterIdle();
/*     */     }
/* 232 */     for (WorldState st : new ArrayList<WorldState>(this.states.values())) {
/*     */       try {
/* 234 */         tickWorld(st);
/* 235 */       } catch (Throwable t) {
/* 236 */         this.plugin.getLogger().warning("WorldManager: ошибка обработки мира " + st.settings.name + ": " + String.valueOf(t));
/*     */       } 
/*     */     } 
/*     */   }
/*     */ 
/*     */ 
/*     */   
/*     */   private void tickWorld(WorldState st) {
/* 244 */     if (!st.settings.timeEnabled) {
/*     */       return;
/*     */     }
/* 247 */     World w = Bukkit.getWorld(st.settings.name);
/* 248 */     if (w == null) {
/*     */       return;
/*     */     }
/* 251 */     Phase cur = compute(st, w);
/* 252 */     if (cur != st.current) {
/* 253 */       Phase old = st.current;
/* 254 */       st.current = cur;
/* 255 */       if (cur == Phase.PVE) {
/* 256 */         st.nextVoteAttemptMs = 0L;
/*     */       }
/* 258 */       recordPhaseChange(st, cur);
/* 259 */       this.plugin.dbg("WorldManager: " + st.settings.name + " -> " + String.valueOf(cur));
/* 260 */       if ((this.plugin.config().notifyOptions()).phaseChange) {
/* 261 */         notifyPhaseChange(st, w, cur);
/*     */       }
/* 263 */       if (old == Phase.PVP && cur == Phase.PVE) {
/* 264 */         this.plugin.votes().onMorning(w);
/*     */       }
/* 266 */       applyGameRule(st, w);
/*     */     } 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */     
/* 273 */     if (cur == Phase.PVP && st.forced == null) {
/* 274 */       long now = System.currentTimeMillis();
/* 275 */       if (this.plugin.votes().state() == VoteManager.State.NONE && now >= st.nextVoteAttemptMs) {
/*     */         
/* 277 */         boolean started = this.plugin.votes().onNight(w);
/* 278 */         long base = Math.max(1500L, (this.plugin.config().vote()).cooldownSeconds * 1000L);
/* 279 */         st.nextVoteAttemptMs = now + (started ? base : 30000L);
/*     */       } 
/*     */     } 
/*     */   }
/*     */ 
/*     */   
/*     */   private void notifyPhaseChange(WorldState st, World w, Phase phase) {
/* 286 */     String key = (phase == Phase.PVE) ? "phase.to-pve" : "phase.to-pvp";
/* 287 */     for (Player p : w.getPlayers()) {
/* 288 */       if (this.plugin.hasRulesBypass(p)) {
/*     */         continue;
/*     */       }
/* 291 */       this.plugin.lang().sendMsg(p, key, new String[] { "world", w.getName() });
/*     */     } 
/*     */   }
/*     */ 
/*     */   
/*     */   private void applyIdleState() {
/* 297 */     this.idleApplied = true;
/* 298 */     this.plugin.votes().stopForEmpty();
/*     */     
/* 300 */     Phase idle = "PVP".equalsIgnoreCase((this.plugin.config().online()).defaultState) ? Phase.PVP : Phase.PVE;
/* 301 */     for (WorldState st : this.states.values()) {
/* 302 */       st.idlePhase = idle;
/* 303 */       st.current = idle;
/* 304 */       World w = Bukkit.getWorld(st.settings.name);
/* 305 */       if (w != null) {
/* 306 */         applyGameRule(st, w);
/*     */       }
/*     */     } 
/* 309 */     if (!this.states.isEmpty()) {
/* 310 */       this.plugin.dbg("WorldManager: сервер пуст — зафиксирован режим " + 
/* 311 */           (this.plugin.config().online()).defaultState + " во всех мирах.");
/*     */     }
/*     */   }
/*     */ 
/*     */   
/*     */   private void applySyncAfterIdle() {
/* 317 */     this.idleApplied = false;
/* 318 */     for (WorldState st : this.states.values()) {
/* 319 */       st.idlePhase = null;
/* 320 */       World w = Bukkit.getWorld(st.settings.name);
/* 321 */       if (w == null) {
/*     */         continue;
/*     */       }
/* 324 */       Phase old = st.current;
/* 325 */       st.current = compute(st, w);
/* 326 */       if (st.current != old) {
/* 327 */         recordPhaseChange(st, st.current);
/* 328 */         if (st.current == Phase.PVE) {
/* 329 */           st.nextVoteAttemptMs = 0L;
/*     */         }
/* 331 */         this.plugin.dbg("WorldManager: первый игрок — " + st.settings.name + " -> " + String.valueOf(st.current) + " (по времени)");
/*     */         
/* 333 */         if ((this.plugin.config().notifyOptions()).phaseChange) {
/* 334 */           notifyPhaseChange(st, w, st.current);
/*     */         }
/*     */       } 
/* 337 */       applyGameRule(st, w);
/*     */     } 
/*     */   }
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */   
/*     */   private <T> void setRule(World w, GameRule<T> rule, T value) {
/* 347 */     if (rule == null) {
/* 348 */       if (!this.ruleMissingLogged) {
/* 349 */         this.ruleMissingLogged = true;
/* 350 */         this.plugin.getLogger().warning("WorldManager: игровое правило не найдено в Registry.GAME_RULE - gamerule-часть (keepInventory / playersSleepingPercentage) пропущена.");
/*     */       } 
/*     */       
/*     */       return;
/*     */     } 
/* 355 */     w.setGameRule(rule, value);
/*     */   }
/*     */   
/*     */   /** Исходный % сна мира: если сейчас >100 (поставили мы), берём сохранённое значение. */
  private int resolveSleepPct(String world, Integer current) {
    File f = new File(this.plugin.getDataFolder(), "sleep-percent.yml");
    YamlConfiguration y = YamlConfiguration.loadConfiguration(f);
    String key = "worlds." + world.toLowerCase(Locale.ROOT).replace('.', '_');
    if (current != null && current.intValue() <= 100) {
      if (y.getInt(key, -1) != current.intValue()) {
        y.set(key, Integer.valueOf(current.intValue()));
        try {
          y.save(f);
        } catch (IOException ex) {
          this.plugin.getLogger().warning("sleep-percent.yml не сохранён: " + ex.getMessage());
        }
      }
      return current.intValue();
    }
    return y.getInt(key, 100);
  }

  private void applyGameRule(WorldState st, World w) {
/*     */     try {
/* 360 */       applyGameRuleUnsafe(st, w);
/* 361 */     } catch (Throwable t) {
/* 362 */       this.plugin.getLogger().warning("WorldManager: не удалось применить правила мира " + st.settings.name + ": " + String.valueOf(t));
/*     */     } 
/*     */   }
/*     */ 
/*     */ 
/*     */ 
/*     */   
/*     */   private void applyGameRuleUnsafe(WorldState st, World w) {
/* 370 */     if ((this.plugin.config().pvp()).enforceWorldFlag && !w.getPVP()) {
/* 371 */       w.setPVP(true);
/* 372 */       this.plugin.getLogger().info("WorldManager: у мира " + w.getName() + " был выключен флаг PVP — включён (pvp.enforce-world-flag).");
/*     */     } 
/*     */     
/* 375 */     if ("GAMERULE".equals((this.plugin.config().keepInv()).method)) {
/* 376 */       Config.KeepInvOptions ki = this.plugin.config().keepInv();
/* 377 */       boolean val = (st.current == Phase.PVE) ? ki.gamerulePveValue : ki.gamerulePvpValue;
/* 378 */       setRule(w, RuleLookup.keepInventory(), Boolean.valueOf(val));
/* 379 */       this.plugin.dbg("WorldManager: gamerule keepInv(" + st.settings.name + ") = " + val);
/* 380 */     } else if ("EVENT".equals((this.plugin.config().keepInv()).method)) {
/* 381 */       boolean val = (st.current == Phase.PVE);
/* 382 */       setRule(w, RuleLookup.keepInventory(), Boolean.valueOf(val));
/* 383 */       this.plugin.dbg("WorldManager: EVENT — gamerule keepInv(" + st.settings.name + ") = " + val);
/*     */     } 
/* 385 */     boolean blockNight = (this.plugin.config().sleep()).blockNightSkip;
/* 386 */     boolean blockDay = (this.plugin.config().sleep()).blockDaySkip;
/* 387 */     if (blockNight || blockDay) {
/*     */       
/* 389 */       boolean block = (st.current == Phase.PVP) ? blockNight : blockDay;
/* 390 */       int pct = block ? 101 : st.sleepPct;
/* 391 */       setRule(w, RuleLookup.playersSleepingPercentage(), Integer.valueOf(pct));
/* 392 */       this.plugin.dbg("WorldManager: gamerule playersSleeping(" + st.settings.name + ") = " + pct);
/*     */     } else {
      GameRule<Integer> rule = RuleLookup.playersSleepingPercentage();
      Integer cur = (rule != null) ? (Integer)w.getGameRuleValue(rule) : null;
      if (cur != null && cur.intValue() > 100) {
        setRule(w, rule, Integer.valueOf(st.sleepPct));
        this.plugin.dbg("WorldManager: gamerule playersSleeping(" + st.settings.name + ") восстановлен = " + st.sleepPct);
      }
    } 
/*     */   }
/*     */ 
/*     */   
/*     */   public boolean anyNight() {
/* 398 */     for (WorldState st : this.states.values()) {
/* 399 */       if (phase(st.settings.name) == Phase.PVP) {
/* 400 */         return true;
/*     */       }
/*     */     } 
/* 403 */     return false;
/*     */   }
/*     */ 
/*     */   
/*     */   public boolean isNightByTime(World w) {
/* 408 */     WorldState st = state(w.getName());
/* 409 */     if (st == null) {
/* 410 */       return false;
/*     */     }
/* 412 */     if (!st.settings.timeEnabled) {
/* 413 */       return true;
/*     */     }
/* 415 */     long t = Math.floorMod(w.getTime(), 24000L);
/* 416 */     return (t < st.settings.pveTick || t >= st.settings.pvpTick);
/*     */   }
/*     */ 
/*     */   
/*     */   public List<World> nightWorlds() {
/* 421 */     List<World> out = new ArrayList<>();
/* 422 */     for (WorldState st : this.states.values()) {
/* 423 */       if (phase(st.settings.name) == Phase.PVP) {
/* 424 */         World w = Bukkit.getWorld(st.settings.name);
/* 425 */         if (w != null) {
/* 426 */           out.add(w);
/*     */         }
/*     */       } 
/*     */     } 
/* 430 */     return out;
/*     */   }
/*     */ 
/*     */   
/*     */   public List<String> pveWorldNames() {
/* 435 */     List<String> out = new ArrayList<>();
/* 436 */     for (WorldState st : this.states.values()) {
/* 437 */       if (phase(st.settings.name) == Phase.PVE) {
/* 438 */         out.add(st.settings.name);
/*     */       }
/*     */     } 
/* 441 */     return out;
/*     */   }
/*     */ 
/*     */   
/*     */   public long nextChangeSeconds(String name) {
/*     */     long target;
/* 447 */     WorldState st = state(name);
/* 448 */     if (st == null || !st.settings.timeEnabled || st.forced != null) {
/* 449 */       return -1L;
/*     */     }
/* 451 */     World w = Bukkit.getWorld(st.settings.name);
/* 452 */     if (w == null) {
/* 453 */       return -1L;
/*     */     }
/* 455 */     long t = Math.floorMod(w.getTime(), 24000L);
/*     */     
/* 457 */     if (compute(st, w) == Phase.PVE) {
/* 458 */       target = st.settings.pvpTick;
/*     */     } else {
/* 460 */       target = st.settings.pveTick;
/*     */     } 
/* 462 */     long diff = Math.floorMod(target - t, 24000L);
/* 463 */     if (diff == 0L) {
/* 464 */       diff = 24000L;
/*     */     }
/* 466 */     return diff / 20L;
/*     */   }
/*     */ 
/*     */   
/*     */   public Phase nextPhase(String name) {
/* 471 */     Phase p = phase(name);
/* 472 */     return (p == null) ? null : p.opposite();
/*     */   }
/*     */ 
/*     */   
/*     */   public List<String> diag(String name) {
/* 477 */     List<String> out = new ArrayList<>();
/* 478 */     WorldState st = state(name);
/* 479 */     if (st == null) {
/* 480 */       out.add("мир не управляется плагином");
/* 481 */       return out;
/*     */     } 
/* 483 */     World w = Bukkit.getWorld(st.settings.name);
/* 484 */     out.add("время мира: " + ((w == null) ? "мир не загружен" : String.valueOf(Math.floorMod(w.getTime(), 24000L))));
/* 485 */     out.add("pve-start-tick=" + st.settings.pveTick + ", pvp-start-tick=" + st.settings.pvpTick + ", time-enabled=" + st.settings.timeEnabled);
/*     */     
/* 487 */     out.add("фаза по времени сейчас: " + ((w == null) ? "?" : String.valueOf(computeIgnoringIdle(st, w))));
/* 488 */     out.add("итоговая фаза (phase()): " + String.valueOf(phase(name)));
/* 489 */     out.add("кэш current: " + String.valueOf(st.current));
/* 490 */     out.add("forced: " + ((st.forced == null) ? "auto" : st.forced));
/* 491 */     out.add("idlePhase: " + String.valueOf(st.idlePhase) + ", idleApplied: " + this.idleApplied);
/* 492 */     out.add("skipping(world): " + this.skipping + ", голосование: " + this.plugin.votes().stateName());
/* 493 */     if (w != null) {
/* 494 */       out.add("флаг PVP мира (world.getPVP): " + w.getPVP());
/*     */     }
/* 496 */     return out;
/*     */   }
/*     */   
/*     */   private Phase computeIgnoringIdle(WorldState st, World w) {
/* 500 */     if (!st.settings.timeEnabled) {
/* 501 */       return Phase.PVE;
/*     */     }
/* 503 */     long t = Math.floorMod(w.getTime(), 24000L);
/* 504 */     return (t >= st.settings.pveTick && t < st.settings.pvpTick) ? Phase.PVE : Phase.PVP;
/*     */   }
/*     */ 
/*     */   
/*     */   public void beginSkip() {
/* 509 */     this.skipping = true;
/*     */   }
/*     */ 
/*     */   
/*     */   public void finishSkip() {
/* 514 */     this.skipping = false;
/* 515 */     for (WorldState st : this.states.values()) {
/* 516 */       World w = Bukkit.getWorld(st.settings.name);
/* 517 */       if (w == null) {
/*     */         continue;
/*     */       }
/* 520 */       Phase next = compute(st, w);
/* 521 */       if (next != st.current) {
/* 522 */         recordPhaseChange(st, next);
/* 523 */         st.current = next;
/* 524 */         if (next == Phase.PVE) {
/* 525 */           st.nextVoteAttemptMs = 0L;
/*     */         }
/*     */       } 
/* 528 */       applyGameRule(st, w);
/*     */     } 
/*     */   }
/*     */ }


/* Location:              C:\Users\LQDFIRE\Desktop\QQShield-1.0.0.jar!\dev\qqshield\manager\WorldManager.class
 * Java compiler version: 21 (65.0)
 * JD-Core Version:       1.1.3
 */