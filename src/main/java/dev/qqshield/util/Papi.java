/*    */ package dev.qqshield.util;
/*    */ 
/*    */ import me.clip.placeholderapi.PlaceholderAPI;
/*    */ import org.bukkit.OfflinePlayer;
/*    */ 
/*    */ 
/*    */ 
/*    */ 
/*    */ 
/*    */ 
/*    */ 
/*    */ public final class Papi
/*    */ {
/*    */   private static boolean enabled = false;
/*    */   
/*    */   public static boolean isEnabled() {
/* 17 */     return enabled;
/*    */   }
/*    */   
/*    */   public static void setEnabled(boolean value) {
/* 21 */     enabled = value;
/*    */   }
/*    */ 
/*    */   
/*    */   public static String set(OfflinePlayer player, String text) {
/* 26 */     if (text == null) {
/* 27 */       return "";
/*    */     }
/* 29 */     if (enabled && player != null) {
/*    */       try {
/* 31 */         return PlaceholderAPI.setPlaceholders(player, text);
/* 32 */       } catch (Throwable throwable) {}
/*    */     }
/*    */     
/* 35 */     return text;
/*    */   }
/*    */ }


/* Location:              C:\Users\LQDFIRE\Desktop\QQShield-1.0.0.jar!\dev\qqshiel\\util\Papi.class
 * Java compiler version: 21 (65.0)
 * JD-Core Version:       1.1.3
 */