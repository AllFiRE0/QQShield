/*     */ package dev.qqshield.hook;
/*     */ 
/*     */ import dev.qqshield.QQShield;
/*     */ import dev.qqshield.config.Config;
/*     */ import dev.qqshield.model.Phase;
/*     */ import java.util.HashMap;
/*     */ import java.util.Map;
/*     */ import java.util.UUID;
/*     */ import org.bukkit.Bukkit;
/*     */ import org.bukkit.entity.Entity;
/*     */ import org.bukkit.entity.Player;
/*     */ import org.bukkit.event.EventHandler;
/*     */ import org.bukkit.event.EventPriority;
/*     */ import org.bukkit.event.Listener;
/*     */ import org.bukkit.event.entity.EntityDamageEvent;
/*     */ import org.bukkit.event.entity.PlayerDeathEvent;
/*     */ import org.bukkit.permissions.PermissionAttachment;
/*     */ import org.bukkit.plugin.Plugin;
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ public class MinepacksHook
/*     */   implements Listener
/*     */ {
/*     */   private final QQShield plugin;
/*  30 */   private final Map<UUID, PermissionAttachment> attachments = new HashMap<>();
/*     */   
/*     */   public MinepacksHook(QQShield plugin) {
/*  33 */     this.plugin = plugin;
/*     */   }
/*     */   
/*     */   private boolean available() {
/*  37 */     return ((this.plugin.config().minepacks()).enabled && 
/*  38 */       Bukkit.getPluginManager().getPlugin("Minepacks") != null);
/*     */   }
/*     */ 
/*     */   
/*     */   private boolean shouldKeep(Player p) {
/*  43 */     Config.MinepacksOptions o = this.plugin.config().minepacks();
/*  44 */     String world = p.getWorld().getName();
/*  45 */     if (!this.plugin.worlds().isManaged(world)) {
/*  46 */       return false;
/*     */     }
/*     */ 
/*     */     
/*  50 */     if (this.plugin.arena() != null && this.plugin.arena().match() && 
/*  51 */       (this.plugin.config().arena()).inventoryDrop && this.plugin
/*  52 */       .arena().getRegion(p) != null) {
/*  53 */       return false;
/*     */     }
/*  55 */     Phase ph = this.plugin.worlds().phase(world);
/*  56 */     if (ph == Phase.PVE) {
/*  57 */       if (!o.keepInPve) {
/*  58 */         return false;
/*     */       }
/*  60 */       Config.KeepInvOptions ki = this.plugin.config().keepInv();
/*  61 */       return "GAMERULE".equals(ki.method) ? ki.gamerulePveValue : ki.eventKeepInPve;
/*     */     } 
/*  63 */     return (ph == Phase.PVP && o.keepInPvp);
/*     */   }
/*     */   
/*     */   private void grant(Player p) {
/*  67 */     UUID id = p.getUniqueId();
/*  68 */     String perm = (this.plugin.config().minepacks()).keepPermission;
/*  69 */     if (this.attachments.containsKey(id) || p.hasPermission(perm)) {
/*     */       return;
/*     */     }
/*  72 */     this.attachments.put(id, p.addAttachment((Plugin)this.plugin, perm, true));
/*  73 */     this.plugin.dbg("Minepacks: выдано " + perm + " игроку " + p.getName() + " на момент смерти.");
/*     */     
/*  75 */     this.plugin.getServer().getScheduler().runTask((Plugin)this.plugin, () -> revoke(p));
/*     */   }
/*     */   
/*     */   private void revoke(Player p) {
/*  79 */     PermissionAttachment a = this.attachments.remove(p.getUniqueId());
/*  80 */     if (a != null) {
/*     */       try {
/*  82 */         p.removeAttachment(a);
/*  83 */       } catch (IllegalArgumentException illegalArgumentException) {}
/*     */     }
/*     */   }
/*     */ 
/*     */ 
/*     */ 
/*     */   
/*     */   @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
/*     */   public void onFatalDamage(EntityDamageEvent e) {
/*  92 */     Entity entity = e.getEntity(); if (entity instanceof Player) { Player p = (Player)entity; if (available()) {
/*     */ 
/*     */         
/*  95 */         if (p.getHealth() - e.getFinalDamage() > 0.0D) {
/*     */           return;
/*     */         }
/*  98 */         if (shouldKeep(p))
/*  99 */           grant(p); 
/*     */         return;
/*     */       }  }
/*     */   
/*     */   } @EventHandler(priority = EventPriority.LOWEST)
/*     */   public void onDeathEarly(PlayerDeathEvent e) {
/* 105 */     Player p = e.getEntity();
/* 106 */     if (available() && shouldKeep(p)) {
/* 107 */       grant(p);
/*     */     }
/*     */   }
/*     */   
/*     */   @EventHandler(priority = EventPriority.MONITOR)
/*     */   public void onDeathLate(PlayerDeathEvent e) {
/* 113 */     revoke(e.getEntity());
/*     */   }
/*     */ }


/* Location:              C:\Users\LQDFIRE\Desktop\QQShield-1.0.0.jar!\dev\qqshield\hook\MinepacksHook.class
 * Java compiler version: 21 (65.0)
 * JD-Core Version:       1.1.3
 */