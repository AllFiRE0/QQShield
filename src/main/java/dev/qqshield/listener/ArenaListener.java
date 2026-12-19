/*     */ package dev.qqshield.listener;
/*     */ 
/*     */ import dev.qqshield.QQShield;
/*     */ import dev.qqshield.config.Config;
/*     */ import dev.qqshield.hook.WorldGuardHook;
/*     */ import java.util.ArrayList;
/*     */ import java.util.List;
/*     */ import java.util.Locale;
/*     */ import java.util.Objects;
/*     */ import org.bukkit.Location;
/*     */ import org.bukkit.entity.AnimalTamer;
/*     */ import org.bukkit.entity.Entity;
/*     */ import org.bukkit.entity.Player;
/*     */ import org.bukkit.entity.Projectile;
/*     */ import org.bukkit.entity.Tameable;
/*     */ import org.bukkit.event.EventHandler;
/*     */ import org.bukkit.event.EventPriority;
/*     */ import org.bukkit.event.Listener;
/*     */ import org.bukkit.event.entity.EntityDamageByEntityEvent;
/*     */ import org.bukkit.event.entity.PlayerDeathEvent;
/*     */ import org.bukkit.event.player.PlayerChangedWorldEvent;
/*     */ import org.bukkit.event.player.PlayerCommandPreprocessEvent;
/*     */ import org.bukkit.event.player.PlayerJoinEvent;
/*     */ import org.bukkit.event.player.PlayerMoveEvent;
/*     */ import org.bukkit.event.player.PlayerQuitEvent;
/*     */ import org.bukkit.event.player.PlayerRespawnEvent;
/*     */ import org.bukkit.event.player.PlayerTeleportEvent;
/*     */ import org.bukkit.inventory.ItemStack;
/*     */ import org.bukkit.projectiles.ProjectileSource;
/*     */ 
/*     */ public class ArenaListener
/*     */   implements Listener
/*     */ {
/*     */   private final QQShield plugin;
/*     */   
/*     */   public ArenaListener(QQShield plugin) {
/*  37 */     this.plugin = plugin;
/*     */   }
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */   
/*     */   private boolean active() {
/*  47 */     Config.ArenaOptions o = this.plugin.config().arena();
/*  48 */     return (o != null && o.enabled && o.match);
/*     */   }
/*     */   
/*     */   private String regionAt(Location loc) {
/*  52 */     Config.ArenaOptions o = this.plugin.config().arena();
/*  53 */     if (o == null || o.regions == null || o.regions.isEmpty()) {
/*  54 */       return null;
/*     */     }
/*  56 */     return WorldGuardHook.regionFrom(loc, o.regions);
/*     */   }
/*     */ 
/*     */ 
/*     */   
/*     */   @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
/*     */   public void onMove(PlayerMoveEvent e) {
/*  63 */     if (!active()) {
/*     */       return;
/*     */     }
/*  66 */     Location from = e.getFrom();
/*  67 */     Location to = e.getTo();
/*  68 */     if (to == null) {
/*     */       return;
/*     */     }
/*  71 */     if (from.getBlockX() == to.getBlockX() && from
/*  72 */       .getBlockY() == to.getBlockY() && from
/*  73 */       .getBlockZ() == to.getBlockZ()) {
/*     */       return;
/*     */     }
/*  76 */     Player p = e.getPlayer();
/*  77 */     String regFrom = regionAt(from);
/*  78 */     String regTo = regionAt(to);
/*  79 */     if (regFrom != null && regTo == null) {
/*  80 */       handleExit(p, e, from);
/*     */       return;
/*     */     } 
/*  83 */     if (regFrom == null && regTo != null) {
/*     */       
/*  85 */       if (this.plugin.arena().shouldPushOut(p)) {
/*  86 */         e.setTo(from);
/*  87 */         this.plugin.arena().pushOut(p);
/*     */         return;
/*     */       } 
/*  90 */       if (this.plugin.arena().isFull(p)) {
/*     */         
/*  92 */         e.setTo(from);
/*  93 */         this.plugin.arena().notifyFull(p);
/*     */         return;
/*     */       } 
/*  96 */       if (this.plugin.arena().reentrySeconds(p) > 0L) {
/*     */         
/*  98 */         e.setTo(from);
/*  99 */         this.plugin.arena().notifyReentry(p);
/*     */         return;
/*     */       } 
/* 102 */       this.plugin.arena().enter(p);
/* 103 */       this.plugin.arena().updateLoc(p);
/*     */       return;
/*     */     } 
/* 106 */     if (regTo != null) {
/* 107 */       this.plugin.arena().updateLoc(p);
/*     */     }
/*     */   }
/*     */ 
/*     */   
/*     */   private void handleExit(Player p, PlayerMoveEvent e, Location from) {
/* 113 */     Config.ArenaCombat c = (this.plugin.config().arena()).combat;
/* 114 */     boolean tagged = this.plugin.arena().inCombat(p);
/* 115 */     if (tagged && c != null) {
/* 116 */       if (c.blockMoveExit) {
/* 117 */         e.setTo(from);
/* 118 */         this.plugin.arena().playSound(p, "block-exit");
/* 119 */         this.plugin.arena().sendActionBar(p, (this.plugin.config().arena()).messages.blockExit
/* 120 */             .replace("%time%", String.valueOf(c.tagSeconds))
/* 121 */             .replace("{time}", String.valueOf(c.tagSeconds)));
/*     */         return;
/*     */       } 
/* 124 */       String mode = c.onExit;
/* 125 */       if ("KILL".equals(mode)) {
/* 126 */         this.plugin.arena().playSound(p, "kill");
/* 127 */         p.setHealth(0.0D);
/* 128 */       } else if ("TELEPORT_BACK".equals(mode)) {
/* 129 */         Location last = this.plugin.arena().backLocation(p);
/* 130 */         if (last != null) {
/* 131 */           p.teleport(last);
/*     */         }
/*     */       } 
/*     */     } 
/* 135 */     this.plugin.arena().leave(p);
/* 136 */     this.plugin.arena().playSound(p, "exit");
/*     */   }
/*     */   
/*     */   @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
/*     */   public void onTeleport(PlayerTeleportEvent e) {
/* 141 */     if (!active()) {
/*     */       return;
/*     */     }
/* 144 */     Player p = e.getPlayer();
/* 145 */     String regFrom = regionAt(e.getFrom());
/* 146 */     String regTo = regionAt(e.getTo());
/* 147 */     if (regFrom == null && regTo != null) {
/*     */       
/* 149 */       if (this.plugin.arena().shouldPushOut(p)) {
/* 150 */         e.setCancelled(true);
/* 151 */         this.plugin.arena().pushOut(p);
/*     */         return;
/*     */       } 
/* 154 */       if (this.plugin.arena().isFull(p)) {
/* 155 */         e.setCancelled(true);
/* 156 */         this.plugin.arena().notifyFull(p);
/*     */         return;
/*     */       } 
/* 159 */       if (this.plugin.arena().reentrySeconds(p) > 0L) {
/* 160 */         e.setCancelled(true);
/* 161 */         this.plugin.arena().notifyReentry(p);
/*     */         return;
/*     */       } 
/* 164 */       this.plugin.arena().enter(p);
/* 165 */       this.plugin.arena().updateLoc(p);
/*     */       return;
/*     */     } 
/* 168 */     if (regFrom == null || regTo != null) {
/*     */       return;
/*     */     }
/* 171 */     Config.ArenaCombat c = (this.plugin.config().arena()).combat;
/* 172 */     if (c == null) {
/*     */       return;
/*     */     }
/* 175 */     if (this.plugin.arena().inCombat(p)) {
/* 176 */       if (c.blockTeleportExit) {
/* 177 */         e.setCancelled(true);
/* 178 */         this.plugin.arena().playSound(p, "block-exit");
/* 179 */         this.plugin.arena().sendActionBar(p, (this.plugin.config().arena()).messages.blockExit
/* 180 */             .replace("%time%", String.valueOf(c.tagSeconds))
/* 181 */             .replace("{time}", String.valueOf(c.tagSeconds)));
/*     */         return;
/*     */       } 
/* 184 */       if ("KILL".equals(c.onExit)) {
/* 185 */         this.plugin.arena().playSound(p, "kill");
/* 186 */         p.setHealth(0.0D);
/*     */       } 
/*     */     } 
/* 189 */     this.plugin.arena().leave(p);
/* 190 */     this.plugin.arena().playSound(p, "exit");
/*     */   }
/*     */   
/*     */   @EventHandler(priority = EventPriority.MONITOR)
/*     */   public void onWorldChange(PlayerChangedWorldEvent e) {
/* 195 */     if (!active()) {
/*     */       return;
/*     */     }
/* 198 */     Player p = e.getPlayer();
/* 199 */     if (regionAt(p.getLocation()) != null) {
/* 200 */       this.plugin.arena().enter(p);
/* 201 */       this.plugin.arena().updateLoc(p);
/*     */     } else {
/* 203 */       this.plugin.arena().leave(p);
/*     */     } 
/*     */   }
/*     */   
/*     */   @EventHandler(priority = EventPriority.MONITOR)
/*     */   public void onJoin(PlayerJoinEvent e) {
/* 209 */     if (!active()) {
/*     */       return;
/*     */     }
/* 212 */     Player p = e.getPlayer();
/* 213 */     if (regionAt(p.getLocation()) != null) {
/* 214 */       this.plugin.arena().enter(p);
/* 215 */       this.plugin.arena().updateLoc(p);
/*     */     } 
/*     */   }
/*     */ 
/*     */   
/*     */   @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
/*     */   public void onDamage(EntityDamageByEntityEvent e) {
/*     */     Player victim;
/* 223 */     if (!active()) {
/*     */       return;
/*     */     }
/* 226 */     Entity entity = e.getEntity(); if (entity instanceof Player) { victim = (Player)entity; }
/*     */     else
/*     */     { return; }
/* 229 */      Player attacker = attackerOf(e.getDamager());
/* 230 */     if (attacker == null || attacker.getUniqueId().equals(victim.getUniqueId())) {
/*     */       return;
/*     */     }
/* 233 */     String reg = regionAt(victim.getLocation());
/* 234 */     if (reg == null || !reg.equals(regionAt(attacker.getLocation()))) {
/*     */       return;
/*     */     }
/* 237 */     this.plugin.arena().addTag(attacker, victim, e.getFinalDamage());
/*     */   }
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */   
/*     */   static Player attackerOf(Entity damager) {
/* 248 */     Entity src = damager;
/* 249 */     if (src instanceof Projectile) { Projectile proj = (Projectile)src;
/* 250 */       ProjectileSource projectileSource = proj.getShooter(); if (projectileSource instanceof Entity) { Entity shooter = (Entity)projectileSource;
/* 251 */         src = shooter; }
/*     */        }
/* 253 */      if (src instanceof Tameable) { Tameable pet = (Tameable)src; AnimalTamer animalTamer = pet.getOwner(); if (animalTamer instanceof Player) { Player owner = (Player)animalTamer;
/* 254 */         return owner; }
/*     */        }
/* 256 */      return (src instanceof Player) ? (Player)src : null;
/*     */   }
/*     */ 
/*     */ 
/*     */   
/*     */   @EventHandler(priority = EventPriority.HIGHEST)
/*     */   public void onDeath(PlayerDeathEvent e) {
/* 263 */     if (!active()) {
/*     */       return;
/*     */     }
/* 266 */     Player victim = e.getEntity();
/* 267 */     Player killer = victim.getKiller();
/* 268 */     if (killer != null && !killer.getUniqueId().equals(victim.getUniqueId())) {
/*     */ 
/*     */ 
/*     */       
/* 272 */       String regKiller = regionAt(killer.getLocation());
/* 273 */       String regVictim = regionAt(victim.getLocation());
/* 274 */       if (killCounts(regKiller, regVictim, this.plugin.arena().isRoundActive())) {
/* 275 */         this.plugin.arena().addKill(killer);
/*     */       } else {
/* 277 */         this.plugin.dbg("Arena: убийство не засчитано (жертва не на арене или раунд не идёт) — " + killer
/* 278 */             .getName() + " -> " + victim.getName());
/*     */       } 
/*     */     } 
/*     */     
/* 282 */     this.plugin.arena().playSound(victim, "death");
/*     */   }
/*     */   
/*     */   @EventHandler(priority = EventPriority.HIGH)
/*     */   public void onRespawn(PlayerRespawnEvent e) {
/* 287 */     if (!active() || !(this.plugin.config().arena()).respawnInArena) {
/*     */       return;
/*     */     }
/* 290 */     Player p = e.getPlayer();
/*     */ 
/*     */ 
/*     */     
/* 294 */     if (regionAt(p.getLocation()) == null) {
/*     */       return;
/*     */     }
/* 297 */     Location last = this.plugin.arena().getLastLoc(p);
/* 298 */     if (last != null && regionAt(last) != null) {
/* 299 */       e.setRespawnLocation(last);
/*     */     }
/*     */   }
/*     */ 
/*     */ 
/*     */   
/*     */   @EventHandler(priority = EventPriority.HIGHEST)
/*     */   public void onQuit(PlayerQuitEvent e) {
/* 307 */     if (!active()) {
/*     */       return;
/*     */     }
/* 310 */     Player p = e.getPlayer();
/* 311 */     boolean tagged = this.plugin.arena().inCombat(p);
/* 312 */     if (tagged) {
/* 313 */       Config.ArenaCombat c = (this.plugin.config().arena()).combat;
/* 314 */       if (c != null && c.logoutEnabled) {
/* 315 */         int count = this.plugin.arena().addLogout(p);
/* 316 */         if (count >= c.logoutAttempts) {
/* 317 */           if (c.dropItems) {
/* 318 */             dropInventory(p);
/*     */           }
/* 320 */           if (c.killOnPunish) {
/* 321 */             p.setHealth(0.0D);
/*     */           }
/* 323 */           this.plugin.arena().playSound(p, "logout-punish");
/* 324 */           this.plugin.arena().resetLogout(p);
/*     */         } else {
/* 326 */           this.plugin.arena().playSound(p, "logout-warn");
/*     */         } 
/*     */       } 
/*     */     } 
/*     */ 
/*     */ 
/*     */     
/* 333 */     this.plugin.arena().leave(p);
/*     */   }
/*     */ 
/*     */   
/*     */   private void dropInventory(Player p) {
/* 338 */     if (p == null) {
/*     */       return;
/*     */     }
/* 341 */     Location loc = p.getLocation();
/* 342 */     for (ItemStack item : p.getInventory().getContents()) {
/* 343 */       if (item != null && !item.getType().isAir())
/*     */       {
/*     */         
/* 346 */         loc.getWorld().dropItemNaturally(loc, item.clone()); } 
/*     */     } 
/* 348 */     p.getInventory().clear();
/*     */   }
/*     */ 
/*     */ 
/*     */   
/*     */   @EventHandler(priority = EventPriority.HIGHEST)
/*     */   public void onCommand(PlayerCommandPreprocessEvent e) {
/* 355 */     if (!active()) {
/*     */       return;
/*     */     }
/* 358 */     Player p = e.getPlayer();
/* 359 */     if (this.plugin.arena().getRegion(p) == null) {
/*     */       return;
/*     */     }
/* 362 */     Config.ArenaCombat c = (this.plugin.config().arena()).combat;
/* 363 */     if (c == null) {
/*     */       return;
/*     */     }
/* 366 */     List<String> labels = commandLabels(e.getMessage());
/* 367 */     if (labels.isEmpty()) {
/*     */       return;
/*     */     }
/* 370 */     List<String> whitelist = c.whitelist;
/* 371 */     Objects.requireNonNull(whitelist); if (whitelist != null && labels.stream().anyMatch(whitelist::contains)) {
/*     */       return;
/*     */     }
/* 374 */     List<String> blocked = c.blockedCommands;
/* 375 */     Objects.requireNonNull(blocked); if (blocked != null && labels.stream().anyMatch(blocked::contains)) {
/* 376 */       e.setCancelled(true);
/* 377 */       this.plugin.arena().playSound(p, "block-command");
/* 378 */       this.plugin.arena().sendMessage(p, (this.plugin.config().arena()).messages.blockedCommand, new String[0]);
/*     */     } 
/*     */   }
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */   
/*     */   static boolean killCounts(String regKiller, String regVictim, boolean roundActive) {
/* 390 */     return (regKiller != null && regKiller.equals(regVictim) && roundActive);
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
/*     */   static List<String> commandLabels(String raw) {
/* 402 */     List<String> out = new ArrayList<>();
/* 403 */     if (raw == null || raw.isBlank()) {
/* 404 */       return out;
/*     */     }
/* 406 */     String trimmed = raw.trim();
/* 407 */     int space = trimmed.indexOf(' ');
/* 408 */     String label = ((space < 0) ? trimmed : trimmed.substring(0, space)).toLowerCase(Locale.ROOT);
/* 409 */     if (label.startsWith("/")) {
/* 410 */       label = label.substring(1);
/*     */     }
/* 412 */     if (!label.isEmpty()) {
/* 413 */       out.add(label);
/*     */     }
/* 415 */     if (space >= 0) {
/* 416 */       String rest = trimmed.substring(space + 1).trim();
/* 417 */       int sp2 = rest.indexOf(' ');
/* 418 */       String sub = ((sp2 < 0) ? rest : rest.substring(0, sp2)).toLowerCase(Locale.ROOT);
/* 419 */       if (!sub.isEmpty() && !out.contains(sub)) {
/* 420 */         out.add(sub);
/*     */       }
/*     */     } 
/* 423 */     return out;
/*     */   }
/*     */ }


/* Location:              C:\Users\LQDFIRE\Desktop\QQShield-1.0.0.jar!\dev\qqshield\listener\ArenaListener.class
 * Java compiler version: 21 (65.0)
 * JD-Core Version:       1.1.3
 */