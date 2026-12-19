/*    */ package dev.qqshield.listener;
/*    */ 
/*    */ import dev.qqshield.QQShield;
/*    */ import org.bukkit.entity.Entity;
/*    */ import org.bukkit.entity.Player;
/*    */ import org.bukkit.entity.Projectile;
/*    */ import org.bukkit.event.EventHandler;
/*    */ import org.bukkit.event.EventPriority;
/*    */ import org.bukkit.event.Listener;
/*    */ import org.bukkit.event.entity.EntityDamageByEntityEvent;
/*    */ import org.bukkit.event.entity.EntityDamageEvent;
/*    */ import org.bukkit.event.player.PlayerJoinEvent;
/*    */ import org.bukkit.event.player.PlayerQuitEvent;
/*    */ import org.bukkit.projectiles.ProjectileSource;
/*    */ 
/*    */ public class PlayerListener
/*    */   implements Listener {
/*    */   private final QQShield plugin;
/*    */   
/*    */   public PlayerListener(QQShield plugin) {
/* 21 */     this.plugin = plugin;
/*    */   }
/*    */   
/*    */   @EventHandler(priority = EventPriority.LOW)
/*    */   public void onJoin(PlayerJoinEvent e) {
/* 26 */     this.plugin.votes().onJoin(e.getPlayer());
/*    */   }
/*    */   
/*    */   @EventHandler(priority = EventPriority.LOW)
/*    */   public void onQuit(PlayerQuitEvent e) {
/* 31 */     this.plugin.votes().onQuit(e.getPlayer().getUniqueId());
/* 32 */     this.plugin.statusBar().hideTemporaryBossbar(e.getPlayer().getUniqueId());
/*    */   }
/*    */   @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
/*    */   public void onDamage(EntityDamageEvent e) {
/*    */     Player p;
/* 37 */     Entity entity = e.getEntity(); if (entity instanceof Player) { p = (Player)entity; }
/*    */     else
/*    */     { return; }
/* 40 */      this.plugin.votes().onDamage(p, e.getCause(), p.getWorld(), e.getFinalDamage(), attacker(e));
/*    */   }
/*    */   
/*    */   private static Entity attacker(EntityDamageEvent e) {
/*    */     EntityDamageByEntityEvent by;
/* 45 */     if (e instanceof EntityDamageByEntityEvent) { by = (EntityDamageByEntityEvent)e; }
/* 46 */     else { return null; }
/*    */     
/* 48 */     Entity src = by.getDamager();
/* 49 */     if (src instanceof Projectile) { Projectile proj = (Projectile)src;
/* 50 */       ProjectileSource projectileSource = proj.getShooter(); if (projectileSource instanceof Entity) { Entity shooter = (Entity)projectileSource;
/* 51 */         src = shooter; }
/*    */        }
/* 53 */      return src;
/*    */   }
/*    */ }


/* Location:              C:\Users\LQDFIRE\Desktop\QQShield-1.0.0.jar!\dev\qqshield\listener\PlayerListener.class
 * Java compiler version: 21 (65.0)
 * JD-Core Version:       1.1.3
 */