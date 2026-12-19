/*     */ package dev.qqshield.util;
/*     */ 
/*     */ import java.lang.reflect.Method;
/*     */ import java.util.HashMap;
/*     */ import java.util.Map;
/*     */ import java.util.UUID;
/*     */ import java.util.concurrent.ConcurrentHashMap;
/*     */ import org.bukkit.Bukkit;
/*     */ import org.bukkit.OfflinePlayer;
/*     */ import org.bukkit.entity.Player;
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
/*     */ public final class AfkStatus
/*     */ {
/*     */   private static boolean detected;
/*     */   private static boolean hasEssentials;
/*     */   private static Object essentialsApi;
/*     */   private static Method essGetUser;
/*     */   private static Method essUserIsAfk;
/*     */   private static boolean hasCmi;
/*     */   private static Object cmiPlayerManager;
/*     */   private static Method cmiGetUser;
/*     */   private static Method cmiUserIsAfk;
/*  33 */   private static final Map<UUID, Entry> cache = new HashMap<>();
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */   
/*  40 */   private static volatile long idleTimeoutMs = 0L;
/*  41 */   private static final Map<UUID, Long> lastActive = new ConcurrentHashMap<>();
/*     */   private static long lastDetectMs;
/*     */   
/*     */   public static void setIdleTimeoutSeconds(int seconds) {
/*  45 */     idleTimeoutMs = Math.max(0, seconds) * 1000L;
/*     */   }
/*     */ 
/*     */   
/*     */   public static void touch(UUID id) {
/*  50 */     if (id != null) {
/*  51 */       lastActive.put(id, Long.valueOf(System.currentTimeMillis()));
/*     */     }
/*     */   }
/*     */   
/*     */   public static void forget(UUID id) {
/*  56 */     if (id != null) {
/*  57 */       lastActive.remove(id);
/*     */     }
/*     */   }
/*     */   
/*     */   private static boolean idleByActivity(Player p) {
/*  62 */     long timeout = idleTimeoutMs;
/*  63 */     if (timeout <= 0L) {
/*  64 */       return false;
/*     */     }
/*  66 */     UUID id = p.getUniqueId();
/*  67 */     Long last = lastActive.get(id);
/*  68 */     if (last == null) {
/*  69 */       lastActive.put(id, Long.valueOf(System.currentTimeMillis()));
/*  70 */       return false;
/*     */     } 
/*  72 */     return (System.currentTimeMillis() - last.longValue() >= timeout);
/*     */   }
/*     */   
/*     */   private static final class Entry {
/*     */     final long at;
/*     */     final boolean value;
/*     */     
/*     */     Entry(long at, boolean value) {
/*  80 */       this.at = at;
/*  81 */       this.value = value;
/*     */     }
/*     */   }
/*     */ 
/*     */   
/*     */   public static boolean is(Player p) {
/*  87 */     if (p == null) {
/*  88 */       return false;
/*     */     }
/*     */     
/*  91 */     if (p.isSleeping()) {
/*  92 */       return false;
/*     */     }
/*  94 */     if (idleByActivity(p)) {
/*  95 */       return true;
/*     */     }
/*  97 */     detect();
/*  98 */     if (!hasEssentials && !hasCmi) {
/*  99 */       return false;
/*     */     }
/* 101 */     long now = System.currentTimeMillis();
/* 102 */     UUID id = p.getUniqueId();
/* 103 */     Entry e = cache.get(id);
/* 104 */     if (e != null) {
/* 105 */       if (now - e.at < 500L) {
/* 106 */         return e.value;
/*     */       }
/* 108 */       cache.remove(id);
/*     */     } 
/* 110 */     boolean v = ((hasEssentials && essAfk(p)) || (hasCmi && cmiAfk(p)));
/* 111 */     if (cache.size() > 512) {
/* 112 */       cache.clear();
/*     */     }
/* 114 */     cache.put(id, new Entry(now, v));
/* 115 */     return v;
/*     */   }
/*     */   
/*     */   private static boolean essAfk(Player p) {
/* 119 */     if (essGetUser == null || essUserIsAfk == null || essentialsApi == null) {
/* 120 */       return false;
/*     */     }
/*     */     try {
/* 123 */       Object u = essGetUser.invoke(essentialsApi, new Object[] { p });
/* 124 */       return (u != null && Boolean.TRUE.equals(essUserIsAfk.invoke(u, new Object[0])));
/* 125 */     } catch (Throwable e) {
/* 126 */       return false;
/*     */     } 
/*     */   }
/*     */   
/*     */   private static boolean cmiAfk(Player p) {
/* 131 */     if (cmiGetUser == null || cmiUserIsAfk == null || cmiPlayerManager == null) {
/* 132 */       return false;
/*     */     }
/*     */     try {
/* 135 */       Object u = cmiGetUser.invoke(cmiPlayerManager, new Object[] { p.getUniqueId() });
/* 136 */       return (u != null && Boolean.TRUE.equals(cmiUserIsAfk.invoke(u, new Object[0])));
/* 137 */     } catch (Throwable e) {
/* 138 */       return false;
/*     */     } 
/*     */   }
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */   
/*     */   private static synchronized void detect() {
/* 147 */     if (hasEssentials || hasCmi) {
/*     */       return;
/*     */     }
/* 150 */     long now = System.currentTimeMillis();
/* 151 */     if (detected && now - lastDetectMs < 10000L) {
/*     */       return;
/*     */     }
/* 154 */     detected = true;
/* 155 */     lastDetectMs = now;
/* 156 */     detectEssentials();
/* 157 */     detectCmi();
/*     */   }
/*     */   
/*     */   private static void detectEssentials() {
/* 161 */     Plugin ess = Bukkit.getPluginManager().getPlugin("Essentials");
/* 162 */     if (ess == null) {
/*     */       return;
/*     */     }
/*     */     try {
/* 166 */       Class<?> cls = ess.getClass();
/* 167 */       essGetUser = findMethod(cls, "getUser", new Class[] { OfflinePlayer.class });
/* 168 */       if (essGetUser == null) {
/* 169 */         essGetUser = findMethod(cls, "getUser", new Class[] { Player.class });
/*     */       }
/* 171 */       if (essGetUser != null) {
/* 172 */         essUserIsAfk = findMethod(essGetUser.getReturnType(), "isAfk", new Class[0]);
/*     */       }
/* 174 */       essentialsApi = ess;
/* 175 */       hasEssentials = (essGetUser != null && essUserIsAfk != null);
/* 176 */     } catch (Throwable throwable) {}
/*     */   }
/*     */ 
/*     */   
/*     */   private static void detectCmi() {
/* 181 */     Plugin cmi = Bukkit.getPluginManager().getPlugin("CMI");
/* 182 */     if (cmi == null) {
/*     */       return;
/*     */     }
/*     */     try {
/* 186 */       Class<?> cmiClass = Class.forName("com.Zrips.CMI.CMI");
/* 187 */       Method inst = findMethod(cmiClass, "getInstance", new Class[0]);
/* 188 */       if (inst == null) {
/*     */         return;
/*     */       }
/* 191 */       Object instance = inst.invoke(null, new Object[0]);
/* 192 */       Method pm = findMethod(cmiClass, "getPlayerManager", new Class[0]);
/* 193 */       Object pman = (pm != null) ? pm.invoke(instance, new Object[0]) : instance;
/* 194 */       if (pman == null) {
/*     */         return;
/*     */       }
/* 197 */       cmiGetUser = findMethod(pman.getClass(), "getUser", new Class[] { UUID.class });
/* 198 */       if (cmiGetUser == null) {
/* 199 */         cmiGetUser = findMethod(pman.getClass(), "getUser", new Class[] { String.class });
/*     */       }
/* 201 */       if (cmiGetUser != null) {
/* 202 */         cmiUserIsAfk = findMethod(cmiGetUser.getReturnType(), "isAfk", new Class[0]);
/*     */       }
/* 204 */       cmiPlayerManager = pman;
/* 205 */       hasCmi = (cmiGetUser != null && cmiUserIsAfk != null);
/* 206 */     } catch (Throwable throwable) {}
/*     */   }
/*     */ 
/*     */   
/*     */   private static Method findMethod(Class<?> c, String name, Class<?>... params) {
/* 211 */     if (c == null) {
/* 212 */       return null;
/*     */     }
/*     */     try {
/* 215 */       return c.getMethod(name, params);
/* 216 */     } catch (NoSuchMethodException e) {
/* 217 */       return null;
/*     */     } 
/*     */   }
/*     */ }


/* Location:              C:\Users\LQDFIRE\Desktop\QQShield-1.0.0.jar!\dev\qqshiel\\util\AfkStatus.class
 * Java compiler version: 21 (65.0)
 * JD-Core Version:       1.1.3
 */