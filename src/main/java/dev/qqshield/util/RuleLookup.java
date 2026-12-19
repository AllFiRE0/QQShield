/*    */ package dev.qqshield.util;
/*    */ 
/*    */ import java.util.Locale;
/*    */ import org.bukkit.GameRule;
/*    */ import org.bukkit.Registry;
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
/*    */ public final class RuleLookup
/*    */ {
/*    */   private static GameRule<Boolean> keepInventory;
/*    */   private static GameRule<Integer> playersSleepingPercentage;
/*    */   private static boolean keepInventoryResolved;
/*    */   private static boolean sleepingResolved;
/*    */   
/*    */   public static synchronized GameRule<Boolean> keepInventory() {
/* 28 */     if (!keepInventoryResolved) {
/* 29 */       keepInventory = find("keepinventory", Boolean.class);
/* 30 */       keepInventoryResolved = true;
/*    */     } 
/* 32 */     return keepInventory;
/*    */   }
/*    */ 
/*    */   
/*    */   public static synchronized GameRule<Integer> playersSleepingPercentage() {
/* 37 */     if (!sleepingResolved) {
/* 38 */       playersSleepingPercentage = find("playerssleepingpercentage", Integer.class);
/* 39 */       sleepingResolved = true;
/*    */     } 
/* 41 */     return playersSleepingPercentage;
/*    */   }
/*    */ 
/*    */   
/*    */   public static synchronized void reset() {
/* 46 */     keepInventory = null;
/* 47 */     playersSleepingPercentage = null;
/* 48 */     keepInventoryResolved = false;
/* 49 */     sleepingResolved = false;
/*    */   }
/*    */ 
/*    */ 
/*    */ 
/*    */ 
/*    */ 
/*    */   
/*    */   private static <T> GameRule<T> find(String normalizedName, Class<T> type) {
/*    */     try {
/* 59 */       for (GameRule<?> rule : (Iterable<GameRule<?>>)Registry.GAME_RULE) {
/* 60 */         String key = rule.getKey().getKey().replace("_", "").toLowerCase(Locale.ROOT);
/* 61 */         if (key.equals(normalizedName) && rule.getType() == type) {
/* 62 */           return (GameRule)rule;
/*    */         }
/*    */       } 
/* 65 */     } catch (Throwable throwable) {}
/*    */ 
/*    */     
/* 68 */     return null;
/*    */   }
/*    */ }


/* Location:              C:\Users\LQDFIRE\Desktop\QQShield-1.0.0.jar!\dev\qqshiel\\util\RuleLookup.class
 * Java compiler version: 21 (65.0)
 * JD-Core Version:       1.1.3
 */