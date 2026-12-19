/*    */ package dev.qqshield.util;
/*    */ 
/*    */ import dev.qqshield.config.Lang;
/*    */ 
/*    */ 
/*    */ 
/*    */ 
/*    */ 
/*    */ public final class TimeFmt
/*    */ {
/*    */   private final Lang lang;
/*    */   private final boolean twoUnits;
/*    */   
/*    */   public TimeFmt(Lang lang, boolean twoUnits) {
/* 15 */     this.lang = lang;
/* 16 */     this.twoUnits = twoUnits;
/*    */   }
/*    */   
/*    */   public String format(double seconds) {
/* 20 */     return format(Math.max(0L, Math.round(seconds)));
/*    */   }
/*    */ 
/*    */   
/*    */   public String format(long seconds) {
/* 25 */     String d = this.lang.get("time.short-day");
/* 26 */     String h = this.lang.get("time.short-hour");
/* 27 */     String m = this.lang.get("time.short-min");
/* 28 */     String s = this.lang.get("time.short-sec");
/* 29 */     if (seconds < 0L) {
/* 30 */       seconds = 0L;
/*    */     }
/* 32 */     long days = seconds / 86400L;
/* 33 */     long hrs = seconds % 86400L / 3600L;
/* 34 */     long mins = seconds % 3600L / 60L;
/* 35 */     long secs = seconds % 60L;
/* 36 */     if (days > 0L) {
/* 37 */       return (this.twoUnits && hrs > 0L) ? ("" + days + days + " " + d + hrs) : ("" + days + days);
/*    */     }
/* 39 */     if (hrs > 0L) {
/* 40 */       return (this.twoUnits && mins > 0L) ? ("" + hrs + hrs + " " + h + mins) : ("" + hrs + hrs);
/*    */     }
/* 42 */     if (mins > 0L) {
/* 43 */       return (this.twoUnits && secs > 0L) ? ("" + mins + mins + " " + m + secs) : ("" + mins + mins);
/*    */     }
/* 45 */     return "" + secs + secs;
/*    */   }
/*    */ }


/* Location:              C:\Users\LQDFIRE\Desktop\QQShield-1.0.0.jar!\dev\qqshiel\\util\TimeFmt.class
 * Java compiler version: 21 (65.0)
 * JD-Core Version:       1.1.3
 */