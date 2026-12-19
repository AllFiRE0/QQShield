/*    */ package dev.qqshield.hook;
/*    */ 
/*    */ import dev.qqshield.QQShield;
/*    */ import org.bukkit.Bukkit;
/*    */ import org.bukkit.event.Event;
/*    */ import org.bukkit.event.EventException;
/*    */ import org.bukkit.event.EventPriority;
/*    */ import org.bukkit.event.Listener;
/*    */ import org.bukkit.event.player.PlayerEvent;
/*    */ import org.bukkit.plugin.Plugin;
/*    */ 
/*    */ 
/*    */ 
/*    */ public final class GsitHook
/*    */ {
/*    */   public static boolean tryRegister(QQShield plugin) {
/* 17 */     if (!(plugin.config().vote()).gsitHook) {
/* 18 */       return false;
/*    */     }
/* 20 */     if (Bukkit.getPluginManager().getPlugin("GSit") == null) {
/* 21 */       return false;
/*    */     }
/*    */     
/*    */     try {
/* 25 */       Class<?> clazz = Bukkit.getPluginManager().getPlugin("GSit").getClass().getClassLoader().loadClass("dev.geco.gsit.api.event.PlayerPoseEvent");
/* 26 */       Class<? extends Event> eventClass = clazz.asSubclass(Event.class);
/* 27 */       Bukkit.getPluginManager().registerEvent(eventClass, new Listener() {  }, EventPriority.NORMAL, (registered, event) -> { if (event instanceof PlayerEvent) { PlayerEvent pe = (PlayerEvent)event; if (plugin.votes().canVoteHere(pe.getPlayer()) && plugin.votes().active()) plugin.votes().addVote(pe.getPlayer(), false);  }  }, (Plugin)plugin);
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
/* 38 */       plugin.dbg("GSit hook подключён — /lay и позы автоматически голосуют.");
/* 39 */       return true;
/* 40 */     } catch (Throwable t) {
/* 41 */       plugin.getLogger().warning("GSit hook не подключён: " + t.getMessage());
/* 42 */       return false;
/*    */     } 
/*    */   }
/*    */ }


/* Location:              C:\Users\LQDFIRE\Desktop\QQShield-1.0.0.jar!\dev\qqshield\hook\GsitHook.class
 * Java compiler version: 21 (65.0)
 * JD-Core Version:       1.1.3
 */