/*    */ package dev.qqshield.listener;
/*    */ 
/*    */ import dev.qqshield.QQShield;
/*    */ import dev.qqshield.model.Phase;
/*    */ import dev.qqshield.util.DeathInventory;
/*    */ import org.bukkit.entity.Player;
/*    */ import org.bukkit.event.EventHandler;
/*    */ import org.bukkit.event.EventPriority;
/*    */ import org.bukkit.event.Listener;
/*    */ import org.bukkit.event.entity.PlayerDeathEvent;
/*    */ 
/*    */ 
/*    */ 
/*    */ 
/*    */ 
/*    */ 
/*    */ 
/*    */ 
/*    */ 
/*    */ 
/*    */ 
/*    */ 
/*    */ 
/*    */ 
/*    */ public class DeathListener
/*    */   implements Listener
/*    */ {
/*    */   private final QQShield plugin;
/*    */   
/*    */   public DeathListener(QQShield plugin) {
/* 31 */     this.plugin = plugin;
/*    */   }
/*    */   
/*    */   @EventHandler(priority = EventPriority.HIGH)
/*    */   public void onDeath(PlayerDeathEvent e) {
/* 36 */     Player p = e.getEntity();
/* 37 */     String world = p.getWorld().getName();
/*    */     
/* 39 */     if (this.plugin.arena() != null && this.plugin.arena().match() && this.plugin
/* 40 */       .config().arena() != null && 
/* 41 */       (this.plugin.config().arena()).inventoryDrop && this.plugin
/* 42 */       .arena().getRegion(p) != null) {
/* 43 */       DeathInventory.apply(this.plugin, e, DeathInventory.Mode.DROP);
/* 44 */       e.setKeepLevel(false);
/* 45 */       this.plugin.dbg("Death: " + p.getName() + " умер на арене — инвентарь выброшен на землю.");
/*    */       
/*    */       return;
/*    */     } 
/* 49 */     if (!"EVENT".equals((this.plugin.config().keepInv()).method)) {
/*    */       return;
/*    */     }
/* 52 */     if (!this.plugin.worlds().isManaged(world)) {
/*    */       return;
/*    */     }
/* 55 */     boolean pve = (this.plugin.worlds().phase(world) == Phase.PVE);
/* 56 */     boolean keep = (pve && (this.plugin.config().keepInv()).eventKeepInPve);
/* 57 */     if (keep) {
/* 58 */       DeathInventory.apply(this.plugin, e, DeathInventory.Mode.KEEP);
/* 59 */       e.setKeepLevel((this.plugin.config().keepInv()).eventKeepLevel);
/* 60 */       if ((this.plugin.config().keepInv()).eventKeepLevel) {
/* 61 */         e.setDroppedExp(0);
/*    */       }
/* 63 */       this.plugin.dbg("Death: " + p.getName() + " умер в PVE (" + world + ") — инвентарь сохранён.");
/*    */       
/*    */       return;
/*    */     } 
/* 67 */     DeathInventory.apply(this.plugin, e, DeathInventory.Mode.DROP);
/* 68 */     e.setKeepLevel(false);
/* 69 */     this.plugin.dbg("Death: " + p.getName() + " умер в PVP (" + world + ") — инвентарь выпадает.");
/*    */   }
/*    */ }


/* Location:              C:\Users\LQDFIRE\Desktop\QQShield-1.0.0.jar!\dev\qqshield\listener\DeathListener.class
 * Java compiler version: 21 (65.0)
 * JD-Core Version:       1.1.3
 */