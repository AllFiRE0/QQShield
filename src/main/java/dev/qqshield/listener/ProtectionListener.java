/*     */ package dev.qqshield.listener;
/*     */ 
/*     */ import dev.qqshield.QQShield;
/*     */ import org.bukkit.entity.Entity;
/*     */ import org.bukkit.entity.Player;
/*     */ import org.bukkit.entity.Projectile;
/*     */ import org.bukkit.event.EventHandler;
/*     */ import org.bukkit.event.EventPriority;
/*     */ import org.bukkit.event.Listener;
/*     */ import org.bukkit.event.block.BlockBreakEvent;
/*     */ import org.bukkit.event.block.BlockIgniteEvent;
/*     */ import org.bukkit.event.block.BlockPlaceEvent;
/*     */ import org.bukkit.event.entity.EntityDamageByEntityEvent;
/*     */ import org.bukkit.event.player.PlayerBucketEmptyEvent;
/*     */ import org.bukkit.event.player.PlayerBucketFillEvent;
/*     */ import org.bukkit.event.player.PlayerChangedWorldEvent;
/*     */ import org.bukkit.event.player.PlayerJoinEvent;
/*     */ import org.bukkit.event.player.PlayerQuitEvent;
/*     */ import org.bukkit.event.player.PlayerRespawnEvent;
/*     */ import org.bukkit.projectiles.ProjectileSource;
/*     */ 
/*     */ public class ProtectionListener
/*     */   implements Listener {
/*     */   private final QQShield plugin;
/*     */   
/*     */   public ProtectionListener(QQShield plugin) {
/*  27 */     this.plugin = plugin;
/*     */   }
/*     */   
/*     */   @EventHandler(priority = EventPriority.MONITOR)
/*     */   public void onJoin(PlayerJoinEvent e) {
/*  32 */     this.plugin.protection().onJoin(e.getPlayer());
/*     */   }
/*     */   
/*     */   @EventHandler(priority = EventPriority.MONITOR)
/*     */   public void onRespawn(PlayerRespawnEvent e) {
/*  37 */     this.plugin.protection().onRespawnOrWorldChange(e.getPlayer());
/*     */   }
/*     */   
/*     */   @EventHandler(priority = EventPriority.MONITOR)
/*     */   public void onWorld(PlayerChangedWorldEvent e) {
/*  42 */     this.plugin.protection().onRespawnOrWorldChange(e.getPlayer());
/*     */   }
/*     */ 
/*     */   
/*     */   @EventHandler(priority = EventPriority.MONITOR)
/*     */   public void onQuit(PlayerQuitEvent e) {
/*  48 */     this.plugin.protection().onQuit(e.getPlayer());
/*     */   }
/*     */   
/*     */   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
/*     */   public void onBreak(BlockBreakEvent e) {
/*  53 */     if (this.plugin.protection().isRestricted(e.getPlayer(), "BREAK")) {
/*  54 */       e.setCancelled(true);
/*  55 */       this.plugin.protection().deny(e.getPlayer());
/*     */     } 
/*     */   }
/*     */   
/*     */   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
/*     */   public void onPlace(BlockPlaceEvent e) {
/*  61 */     if (this.plugin.protection().isRestricted(e.getPlayer(), "PLACE")) {
/*  62 */       e.setCancelled(true);
/*  63 */       this.plugin.protection().deny(e.getPlayer());
/*     */     } 
/*     */   }
/*     */   
/*     */   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
/*     */   public void onBucketEmpty(PlayerBucketEmptyEvent e) {
/*  69 */     if (this.plugin.protection().isRestricted(e.getPlayer(), "BUCKETS")) {
/*  70 */       e.setCancelled(true);
/*  71 */       this.plugin.protection().deny(e.getPlayer());
/*     */     } 
/*     */   }
/*     */   
/*     */   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
/*     */   public void onBucketFill(PlayerBucketFillEvent e) {
/*  77 */     if (this.plugin.protection().isRestricted(e.getPlayer(), "BUCKETS")) {
/*  78 */       e.setCancelled(true);
/*  79 */       this.plugin.protection().deny(e.getPlayer());
/*     */     } 
/*     */   }
/*     */   
/*     */   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
/*     */   public void onIgnite(BlockIgniteEvent e) {
/*  85 */     Player p = e.getPlayer();
/*  86 */     if (p != null && this.plugin.protection().isRestricted(p, "IGNITE")) {
/*  87 */       e.setCancelled(true);
/*  88 */       this.plugin.protection().deny(p);
/*     */     } 
/*     */   }
/*     */   
/*     */   @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
/*     */   public void onHitPlayer(EntityDamageByEntityEvent e) {
/*  94 */     if (!(e.getEntity() instanceof Player)) {
/*     */       return;
/*     */     }
/*  97 */     Player attacker = attackerOf(e.getDamager());
/*  98 */     if (attacker == null || attacker.equals(e.getEntity())) {
/*     */       return;
/*     */     }
/* 101 */     if (this.plugin.protection().isRestricted(attacker, "ATTACK_PLAYERS")) {
/* 102 */       e.setCancelled(true);
/* 103 */       this.plugin.protection().deny(attacker);
/*     */     } 
/*     */   }
/*     */   
/*     */   private Player attackerOf(Entity damager) {
/* 108 */     if (damager instanceof Player) { Player p = (Player)damager;
/* 109 */       return p; }
/*     */     
/* 111 */     if (damager instanceof Projectile) { Projectile proj = (Projectile)damager; ProjectileSource projectileSource = proj.getShooter(); if (projectileSource instanceof Player) { Player p = (Player)projectileSource;
/* 112 */         return p; }
/*     */        }
/* 114 */      return null;
/*     */   }
/*     */ }


/* Location:              C:\Users\LQDFIRE\Desktop\QQShield-1.0.0.jar!\dev\qqshield\listener\ProtectionListener.class
 * Java compiler version: 21 (65.0)
 * JD-Core Version:       1.1.3
 */