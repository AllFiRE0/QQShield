/*    */ package dev.qqshield.listener;
/*    */ 
/*    */ import dev.qqshield.QQShield;
/*    */ import dev.qqshield.model.Phase;
/*    */ import org.bukkit.entity.Player;
/*    */ import org.bukkit.event.EventHandler;
/*    */ import org.bukkit.event.Listener;
/*    */ import org.bukkit.event.player.PlayerBedEnterEvent;
/*    */ 
/*    */ 
/*    */ 
/*    */ 
/*    */ 
/*    */ public class SleepListener
/*    */   implements Listener
/*    */ {
/*    */   private final QQShield plugin;
/*    */   
/*    */   public SleepListener(QQShield plugin) {
/* 20 */     this.plugin = plugin;
/*    */   }
/*    */   
/*    */   @EventHandler
/*    */   public void onBed(PlayerBedEnterEvent e) {
/* 25 */     Player p = e.getPlayer();
/* 26 */     String world = p.getWorld().getName();
/* 27 */     if (!this.plugin.worlds().isManaged(world)) {
/*    */       return;
/*    */     }
/* 30 */     Phase phase = this.plugin.worlds().phase(world);
/* 31 */     if (phase == Phase.PVE) {
/*    */ 
/*    */       
/* 34 */       if ((this.plugin.config().sleep()).blockDaySkip && e
/* 35 */         .getBedEnterResult() == PlayerBedEnterEvent.BedEnterResult.OK && 
/* 36 */         !p.hasPermission("qqshield.bypass.sleep")) {
/* 37 */         e.setCancelled(true);
/* 38 */         this.plugin.lang().send(p, "sleep.day-denied", new String[0]);
/* 39 */         this.plugin.dbg("Sleep: " + p.getName() + " - сон днём запрещён (PVE, " + world + ")");
/*    */       } 
/*    */       return;
/*    */     } 
/* 43 */     if (phase != Phase.PVP) {
/*    */       return;
/*    */     }
/*    */     
/* 47 */     if ((this.plugin.config().vote()).autoVoteOnBed && this.plugin.votes().active()) {
/* 48 */       this.plugin.votes().addVote(p, false);
/*    */     }
/* 50 */     if (p.hasPermission("qqshield.bypass.sleep")) {
/*    */       return;
/*    */     }
/* 53 */     if ((this.plugin.config().sleep()).blockBedEnter) {
/* 54 */       e.setCancelled(true);
/* 55 */       this.plugin.lang().send(p, "sleep.bed-denied", new String[0]);
/* 56 */       this.plugin.dbg("Sleep: " + p.getName() + " не может лечь спать в PVP (" + world + ")");
/*    */     } 
/*    */   }
/*    */ }


/* Location:              C:\Users\LQDFIRE\Desktop\QQShield-1.0.0.jar!\dev\qqshield\listener\SleepListener.class
 * Java compiler version: 21 (65.0)
 * JD-Core Version:       1.1.3
 */