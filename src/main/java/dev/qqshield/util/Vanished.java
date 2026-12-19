/*     */ package dev.qqshield.util;
/*     */ 
/*     */ import java.lang.reflect.Method;
/*     */ import java.util.HashMap;
/*     */ import java.util.Map;
/*     */ import java.util.UUID;
/*     */ import org.bukkit.Bukkit;
/*     */ import org.bukkit.OfflinePlayer;
/*     */ import org.bukkit.entity.Player;
/*     */ import org.bukkit.metadata.MetadataValue;
/*     */ import org.bukkit.plugin.Plugin;
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ public final class Vanished
/*     */ {
/*     */   private static boolean detected;
/*     */   private static Method nativeIsVanished;
/*     */   private static boolean hasEssentials;
/*     */   private static Object essentialsApi;
/*     */   private static Method essIsVanishedPlayer;
/*     */   private static Method essGetUser;
/*     */   private static Method essUserHidden;
/*     */   private static Method essUserVanished;
/*     */   private static boolean hasCmi;
/*     */   private static Object cmiPlayerManager;
/*     */   private static Method cmiGetUser;
/*     */   private static Method cmiUserHidden;
/*     */   private static Method cmiUserVanished;
/*     */   private static boolean hasSunLight;
/*     */   private static Object sunApiHandle;
/*     */   private static Method sunGetUser;
/*     */   private static Method sunUserVanished;
/*  46 */   private static final Map<UUID, Entry> cache = new HashMap<>();
/*     */ 
/*     */   
/*     */   private static final class Entry
/*     */   {
/*     */     final long at;
/*     */     
/*     */     final boolean value;
/*     */     
/*     */     Entry(long at, boolean value) {
/*  56 */       this.at = at;
/*  57 */       this.value = value;
/*     */     }
/*     */   }
/*     */   
/*     */   public static boolean is(Player p) {
/*  62 */     if (p == null) {
/*  63 */       return false;
/*     */     }
/*  65 */     long now = System.currentTimeMillis();
/*  66 */     UUID id = p.getUniqueId();
/*  67 */     Entry e = cache.get(id);
/*  68 */     if (e != null) {
/*  69 */       if (now - e.at < 500L) {
/*  70 */         return e.value;
/*     */       }
/*  72 */       cache.remove(id);
/*     */     } 
/*  74 */     boolean v = compute(p);
/*  75 */     if (cache.size() > 512) {
/*  76 */       cache.clear();
/*     */     }
/*  78 */     cache.put(id, new Entry(now, v));
/*  79 */     return v;
/*     */   }
/*     */   
/*     */   private static boolean compute(Player p) {
/*  83 */     detect();
/*     */     
/*  85 */     if (nativeIsVanished != null) {
/*     */       try {
/*  87 */         if (Boolean.TRUE.equals(nativeIsVanished.invoke(p, new Object[0]))) {
/*  88 */           return true;
/*     */         }
/*  90 */       } catch (Throwable throwable) {}
/*     */     }
/*     */ 
/*     */     
/*  94 */     if (hasEssentials && essVanished(p)) {
/*  95 */       return true;
/*     */     }
/*  97 */     if (hasCmi && cmiVanished(p)) {
/*  98 */       return true;
/*     */     }
/* 100 */     if (hasSunLight && sunLightVanished(p)) {
/* 101 */       return true;
/*     */     }
/*     */ 
/*     */     
/* 105 */     if (p.hasMetadata("vanished")) {
/* 106 */       for (MetadataValue v : p.getMetadata("vanished")) {
/*     */         try {
/* 108 */           Object object = v.value(); if (object instanceof Boolean) { Boolean b = (Boolean)object; if (b.booleanValue())
/* 109 */               return true;  }
/*     */         
/* 111 */         } catch (Throwable throwable) {}
/*     */       } 
/*     */     }
/*     */     
/* 115 */     return false;
/*     */   }
/*     */ 
/*     */ 
/*     */   
/*     */   private static boolean essVanished(Player p) {
/* 121 */     if (essIsVanishedPlayer != null) {
/*     */       try {
/* 123 */         if (Boolean.TRUE.equals(essIsVanishedPlayer.invoke(essentialsApi, new Object[] { p }))) {
/* 124 */           return true;
/*     */         }
/* 126 */       } catch (Throwable throwable) {}
/*     */     }
/*     */     
/* 129 */     if (essGetUser != null) {
/*     */       try {
/* 131 */         Object u = essGetUser.invoke(essentialsApi, new Object[] { p });
/* 132 */         if (u != null) {
/* 133 */           if (essUserHidden != null && Boolean.TRUE.equals(essUserHidden.invoke(u, new Object[0]))) {
/* 134 */             return true;
/*     */           }
/* 136 */           if (essUserVanished != null && Boolean.TRUE.equals(essUserVanished.invoke(u, new Object[0]))) {
/* 137 */             return true;
/*     */           }
/*     */         } 
/* 140 */       } catch (Throwable throwable) {}
/*     */     }
/*     */     
/* 143 */     return false;
/*     */   }
/*     */ 
/*     */ 
/*     */   
/*     */   private static boolean cmiVanished(Player p) {
/* 149 */     if (cmiGetUser == null || cmiPlayerManager == null) {
/* 150 */       return false;
/*     */     }
/*     */     try {
/* 153 */       Object u = cmiGetUser.invoke(cmiPlayerManager, new Object[] { p.getUniqueId() });
/* 154 */       if (u == null) {
/* 155 */         return false;
/*     */       }
/* 157 */       if (cmiUserHidden != null && Boolean.TRUE.equals(cmiUserHidden.invoke(u, new Object[0]))) {
/* 158 */         return true;
/*     */       }
/* 160 */       return (cmiUserVanished != null && Boolean.TRUE.equals(cmiUserVanished.invoke(u, new Object[0])));
/* 161 */     } catch (Throwable e) {
/* 162 */       return false;
/*     */     } 
/*     */   }
/*     */ 
/*     */ 
/*     */   
/*     */   private static boolean sunLightVanished(Player p) {
/* 169 */     if (sunGetUser == null || sunApiHandle == null) {
/* 170 */       return false;
/*     */     }
/*     */     try {
/* 173 */       Object u = sunGetUser.invoke(sunApiHandle, new Object[] { p });
/* 174 */       if (u == null) {
/* 175 */         return false;
/*     */       }
/* 177 */       return (sunUserVanished != null && Boolean.TRUE.equals(sunUserVanished.invoke(u, new Object[0])));
/* 178 */     } catch (Throwable e) {
/* 179 */       return false;
/*     */     } 
/*     */   }
/*     */ 
/*     */ 
/*     */   
/*     */   private static synchronized void detect() {
/* 186 */     if (detected) {
/*     */       return;
/*     */     }
/* 189 */     detected = true;
/*     */     
/*     */     try {
/* 192 */       nativeIsVanished = Player.class.getMethod("isVanished", new Class[0]);
/* 193 */     } catch (NoSuchMethodException noSuchMethodException) {}
/*     */ 
/*     */     
/* 196 */     detectEssentials();
/* 197 */     detectCmi();
/* 198 */     detectSunLight();
/*     */   }
/*     */   
/*     */   private static void detectEssentials() {
/* 202 */     Plugin ess = Bukkit.getPluginManager().getPlugin("Essentials");
/* 203 */     if (ess == null) {
/*     */       return;
/*     */     }
/*     */     try {
/* 207 */       Class<?> cls = ess.getClass();
/* 208 */       essIsVanishedPlayer = findMethod(cls, "isVanished", new Class[] { Player.class });
/* 209 */       essGetUser = findMethod(cls, "getUser", new Class[] { OfflinePlayer.class });
/* 210 */       if (essGetUser == null) {
/* 211 */         essGetUser = findMethod(cls, "getUser", new Class[] { Player.class });
/*     */       }
/* 213 */       if (essGetUser != null) {
/* 214 */         Class<?> uc = essGetUser.getReturnType();
/* 215 */         essUserHidden = findMethod(uc, "isHidden", new Class[0]);
/* 216 */         essUserVanished = findMethod(uc, "isVanished", new Class[0]);
/*     */       } 
/* 218 */       hasEssentials = true;
/* 219 */       essentialsApi = ess;
/* 220 */     } catch (Throwable throwable) {}
/*     */   }
/*     */ 
/*     */   
/*     */   private static void detectCmi() {
/* 225 */     Plugin cmi = Bukkit.getPluginManager().getPlugin("CMI");
/* 226 */     if (cmi == null) {
/*     */       return;
/*     */     }
/*     */     try {
/* 230 */       Class<?> cmiClass = Class.forName("com.Zrips.CMI.CMI");
/* 231 */       Method inst = findMethod(cmiClass, "getInstance", new Class[0]);
/* 232 */       if (inst == null) {
/*     */         return;
/*     */       }
/* 235 */       Object instance = inst.invoke(null, new Object[0]);
/* 236 */       Method pm = findMethod(cmiClass, "getPlayerManager", new Class[0]);
/* 237 */       Object pman = (pm != null) ? pm.invoke(instance, new Object[0]) : instance;
/* 238 */       if (pman == null) {
/*     */         return;
/*     */       }
/* 241 */       cmiGetUser = findMethod(pman.getClass(), "getUser", new Class[] { UUID.class });
/* 242 */       if (cmiGetUser == null) {
/* 243 */         cmiGetUser = findMethod(pman.getClass(), "getUser", new Class[] { String.class });
/*     */       }
/* 245 */       if (cmiGetUser != null) {
/* 246 */         Class<?> uc = cmiGetUser.getReturnType();
/* 247 */         cmiUserHidden = findMethod(uc, "isHidden", new Class[0]);
/* 248 */         cmiUserVanished = findMethod(uc, "isVanished", new Class[0]);
/*     */       } 
/* 250 */       cmiPlayerManager = pman;
/* 251 */       hasCmi = true;
/* 252 */     } catch (Throwable throwable) {}
/*     */   }
/*     */ 
/*     */   
/*     */   private static void detectSunLight() {
/* 257 */     Plugin sun = Bukkit.getPluginManager().getPlugin("SunLight");
/* 258 */     if (sun == null) {
/*     */       return;
/*     */     }
/* 261 */     String[] apiClasses = { "su.nightexpress.sunlight.api.SunLightAPI", "su.nightexpress.sunlight.SunLightPlugin", "su.nightexpress.sunlight.engine.user.User", "su.nightexpress.sunlight.data.user.User" };
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */     
/* 267 */     for (String cn : apiClasses) {
/*     */       try {
/* 269 */         Class<?> c = Class.forName(cn);
/* 270 */         Method getUser = findMethod(c, "getUser", new Class[] { Player.class });
/* 271 */         if (getUser == null) {
/* 272 */           getUser = findMethod(c, "getUser", new Class[] { UUID.class });
/*     */         }
/* 274 */         if (getUser != null) {
/*     */           Object handle;
/*     */ 
/*     */           
/* 278 */           if (cn.endsWith("API") || cn.endsWith("Plugin")) {
/* 279 */             Method inst = findMethod(c, "getInstance", new Class[0]);
/* 280 */             handle = (inst != null) ? inst.invoke(null, new Object[0]) : sun;
/*     */           } else {
/* 282 */             handle = sun;
/*     */           } 
/* 284 */           if (handle != null)
/*     */           
/*     */           { 
/* 287 */             sunApiHandle = handle;
/* 288 */             sunGetUser = getUser;
/* 289 */             sunUserVanished = findMethod(getUser.getReturnType(), "isVanished", new Class[0]);
/* 290 */             hasSunLight = true; return; } 
/*     */         } 
/* 292 */       } catch (Throwable throwable) {}
/*     */     } 
/*     */   }
/*     */ 
/*     */   
/*     */   private static Method findMethod(Class<?> c, String name, Class<?>... params) {
/* 298 */     if (c == null) {
/* 299 */       return null;
/*     */     }
/*     */     try {
/* 302 */       return c.getMethod(name, params);
/* 303 */     } catch (NoSuchMethodException e) {
/* 304 */       return null;
/*     */     } 
/*     */   }
/*     */ }


/* Location:              C:\Users\LQDFIRE\Desktop\QQShield-1.0.0.jar!\dev\qqshiel\\util\Vanished.class
 * Java compiler version: 21 (65.0)
 * JD-Core Version:       1.1.3
 */