/*    */ package dev.qqshield.listener;
/*    */ 
/*    */ import dev.qqshield.util.AfkStatus;
/*    */ import io.papermc.paper.event.player.AsyncChatEvent;
/*    */ import org.bukkit.Bukkit;
/*    */ import org.bukkit.Location;
/*    */ import org.bukkit.entity.HumanEntity;
/*    */ import org.bukkit.entity.Player;
/*    */ import org.bukkit.event.EventHandler;
/*    */ import org.bukkit.event.EventPriority;
/*    */ import org.bukkit.event.Listener;
/*    */ import org.bukkit.event.inventory.InventoryClickEvent;
/*    */ import org.bukkit.event.player.PlayerCommandPreprocessEvent;
/*    */ import org.bukkit.event.player.PlayerInteractEvent;
/*    */ import org.bukkit.event.player.PlayerItemHeldEvent;
/*    */ import org.bukkit.event.player.PlayerJoinEvent;
/*    */ import org.bukkit.event.player.PlayerMoveEvent;
/*    */ import org.bukkit.event.player.PlayerQuitEvent;
/*    */ import org.bukkit.event.player.PlayerToggleSneakEvent;
/*    */ 
/*    */ 
/*    */ 
/*    */ 
/*    */ 
/*    */ 
/*    */ 
/*    */ 
/*    */ 
/*    */ public class ActivityListener
/*    */   implements Listener
/*    */ {
/*    */   public ActivityListener() {
/* 33 */     for (Player p : Bukkit.getOnlinePlayers()) {
/* 34 */       AfkStatus.touch(p.getUniqueId());
/*    */     }
/*    */   }
/*    */   
/*    */   @EventHandler(priority = EventPriority.MONITOR)
/*    */   public void onJoin(PlayerJoinEvent e) {
/* 40 */     AfkStatus.touch(e.getPlayer().getUniqueId());
/*    */   }
/*    */   
/*    */   @EventHandler(priority = EventPriority.MONITOR)
/*    */   public void onQuit(PlayerQuitEvent e) {
/* 45 */     AfkStatus.forget(e.getPlayer().getUniqueId());
/*    */   }
/*    */   
/*    */   @EventHandler(priority = EventPriority.MONITOR)
/*    */   public void onMove(PlayerMoveEvent e) {
/* 50 */     Location to = e.getTo();
/* 51 */     if (to == null) {
/*    */       return;
/*    */     }
/* 54 */     Location from = e.getFrom();
/* 55 */     if (from.getYaw() != to.getYaw() || from.getPitch() != to.getPitch()) {
/* 56 */       AfkStatus.touch(e.getPlayer().getUniqueId());
/*    */     }
/*    */   }
/*    */   
/*    */   @EventHandler(priority = EventPriority.MONITOR)
/*    */   public void onInteract(PlayerInteractEvent e) {
/* 62 */     AfkStatus.touch(e.getPlayer().getUniqueId());
/*    */   }
/*    */   
/*    */   @EventHandler(priority = EventPriority.MONITOR)
/*    */   public void onChat(AsyncChatEvent e) {
/* 67 */     AfkStatus.touch(e.getPlayer().getUniqueId());
/*    */   }
/*    */   
/*    */   @EventHandler(priority = EventPriority.MONITOR)
/*    */   public void onCommand(PlayerCommandPreprocessEvent e) {
/*    */     // Command spam/autoclickers must not reset AFK (mob-farm exploit).
/*    */     // Real activity is tracked via movement look, interactions, chat, inventory, etc.
/*    */   }
/*    */   
/*    */   @EventHandler(priority = EventPriority.MONITOR)
/*    */   public void onInventoryClick(InventoryClickEvent e) {
/* 77 */     HumanEntity humanEntity = e.getWhoClicked(); if (humanEntity instanceof Player) { Player p = (Player)humanEntity;
/* 78 */       AfkStatus.touch(p.getUniqueId()); }
/*    */   
/*    */   }
/*    */   
/*    */   @EventHandler(priority = EventPriority.MONITOR)
/*    */   public void onSneak(PlayerToggleSneakEvent e) {
/* 84 */     AfkStatus.touch(e.getPlayer().getUniqueId());
/*    */   }
/*    */   
/*    */   @EventHandler(priority = EventPriority.MONITOR)
/*    */   public void onHeld(PlayerItemHeldEvent e) {
/* 89 */     AfkStatus.touch(e.getPlayer().getUniqueId());
/*    */   }
/*    */ }


/* Location:              C:\Users\LQDFIRE\Desktop\QQShield-1.0.0.jar!\dev\qqshield\listener\ActivityListener.class
 * Java compiler version: 21 (65.0)
 * JD-Core Version:       1.1.3
 */