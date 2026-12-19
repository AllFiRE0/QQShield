/*     */ package dev.qqshield.hook;
/*     */ 
/*     */ import com.sk89q.worldedit.bukkit.BukkitAdapter;
/*     */ import com.sk89q.worldedit.math.BlockVector3;
/*     */ import com.sk89q.worldguard.WorldGuard;
/*     */ import com.sk89q.worldguard.protection.flags.BooleanFlag;
/*     */ import com.sk89q.worldguard.protection.flags.Flag;
/*     */ import com.sk89q.worldguard.protection.flags.registry.FlagRegistry;
/*     */ import com.sk89q.worldguard.protection.managers.RegionManager;
/*     */ import com.sk89q.worldguard.protection.regions.ProtectedRegion;
/*     */ import com.sk89q.worldguard.protection.regions.RegionContainer;
/*     */ import dev.qqshield.QQShield;
/*     */ import java.util.ArrayList;
/*     */ import java.util.List;
/*     */ import java.util.Map;
/*     */ import org.bukkit.Bukkit;
/*     */ import org.bukkit.Location;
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
/*     */ public final class WorldGuardHook
/*     */ {
/*     */   private static boolean available;
/*     */   private static long lastTryMs;
/*     */   
/*     */   public static void registerFlag(QQShield plugin) {
/*  36 */     registerFlag(plugin, "pvp-phase");
/*     */   }
/*     */ 
/*     */   
/*     */   public static void registerFlag(QQShield plugin, String name) {
/*  41 */     if (plugin == null || name == null || name.isBlank()) {
/*     */       return;
/*     */     }
/*     */     try {
/*  45 */       if (Bukkit.getPluginManager().getPlugin("WorldGuard") == null) {
/*     */         return;
/*     */       }
/*     */       
/*  49 */       FlagRegistry registry = WorldGuard.getInstance().getFlagRegistry();
/*  50 */       if (registry == null) {
/*     */         return;
/*     */       }
/*  53 */       if (registry.get(name) == null) {
/*  54 */         registry.register((Flag)new BooleanFlag(name));
/*  55 */         plugin.getLogger().info("WorldGuard: зарегистрирован флаг " + name + ".");
/*     */       } 
/*  57 */     } catch (Throwable t) {
/*  58 */       plugin.getLogger().warning("Не удалось зарегистрировать флаг WorldGuard " + name + ": " + t
/*  59 */           .getMessage());
/*  60 */       plugin.getLogger().warning("Флаги WorldGuard можно регистрировать только при старте сервера. Если плагин загружался через PlugMan — перезапустите сервер, иначе зоны с флагом " + name + " работать не будут (арена по списку регионов продолжит работать).");
/*     */     } 
/*     */   }
/*     */ 
/*     */ 
/*     */   
/*     */   public static void init(QQShield plugin) {
/*  67 */     if (Bukkit.getPluginManager().getPlugin("WorldGuard") == null) {
/*  68 */       available = false;
/*  69 */       plugin.getLogger().warning("WorldGuard не найден — регионы арены и PvP-зон работать не будут.");
/*     */       return;
/*     */     } 
/*  72 */     if (tryConnect()) {
/*  73 */       plugin.getLogger().info("WorldGuard: интеграция включена (без флагов).");
/*     */     } else {
/*  75 */       plugin.getLogger().warning("WorldGuard: API пока недоступен, будет повторная попытка при первом обращении к регионам.");
/*     */     } 
/*     */   }
/*     */ 
/*     */ 
/*     */   
/*     */   private static synchronized boolean tryConnect() {
/*     */     try {
/*  83 */       if (Bukkit.getPluginManager().getPlugin("WorldGuard") == null) {
/*  84 */         available = false;
/*  85 */         return false;
/*     */       } 
/*  87 */       WorldGuard.getInstance().getPlatform().getRegionContainer();
/*  88 */       available = true;
/*  89 */       return true;
/*  90 */     } catch (Throwable t) {
/*  91 */       available = false;
/*  92 */       return false;
/*     */     } 
/*     */   }
/*     */ 
/*     */   
/*     */   public static boolean available() {
/*  98 */     if (available) {
/*  99 */       return true;
/*     */     }
/* 101 */     long now = System.currentTimeMillis();
/* 102 */     if (now - lastTryMs < 5000L) {
/* 103 */       return false;
/*     */     }
/* 105 */     lastTryMs = now;
/* 106 */     return tryConnect();
/*     */   }
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */   
/*     */   public static boolean isPvpAllowed(Location loc, String flagName) {
/* 114 */     if (loc == null || loc.getWorld() == null || flagName == null || flagName.isBlank()) {
/* 115 */       return false;
/*     */     }
/* 117 */     if (!available()) {
/* 118 */       return false;
/*     */     }
/*     */     try {
/* 121 */       RegionContainer container = WorldGuard.getInstance().getPlatform().getRegionContainer();
/* 122 */       RegionManager rm = container.get(BukkitAdapter.adapt(loc.getWorld()));
/* 123 */       if (rm == null) {
/* 124 */         return false;
/*     */       }
/* 126 */       BlockVector3 pt = BlockVector3.at(loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
/* 127 */       for (ProtectedRegion r : rm.getRegions().values()) {
/* 128 */         if (!r.contains(pt)) {
/*     */           continue;
/*     */         }
/*     */         
/* 132 */         for (Map.Entry<Flag<?>, Object> e : (Iterable<Map.Entry<Flag<?>, Object>>)r.getFlags().entrySet()) {
/* 133 */           Flag<?> flag = e.getKey();
/* 134 */           if (flag == null || flag.getName() == null) {
/*     */             continue;
/*     */           }
/* 137 */           if (!flag.getName().equalsIgnoreCase(flagName)) {
/*     */             continue;
/*     */           }
/* 140 */           Object value = e.getValue();
/* 141 */           if (value instanceof Boolean) { Boolean b = (Boolean)value;
/* 142 */             return b.booleanValue(); }
/*     */           
/* 144 */           return true;
/*     */         } 
/*     */       } 
/* 147 */     } catch (Throwable throwable) {}
/*     */     
/* 149 */     return false;
/*     */   }
/*     */ 
/*     */   
/*     */   public static String regionFrom(Location loc, List<String> names) {
/* 154 */     if (loc == null || names == null || names.isEmpty() || !available()) {
/* 155 */       return null;
/*     */     }
/*     */     try {
/* 158 */       String worldName = loc.getWorld().getName();
/* 159 */       RegionContainer container = WorldGuard.getInstance().getPlatform().getRegionContainer();
/* 160 */       RegionManager rm = container.get(BukkitAdapter.adapt(loc.getWorld()));
/* 161 */       if (rm == null) {
/* 162 */         return null;
/*     */       }
/*     */       
/* 165 */       BlockVector3 pt = BlockVector3.at(loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
/* 166 */       for (ProtectedRegion r : rm.getRegions().values()) {
/* 167 */         if (r.contains(pt)) {
/* 168 */           for (String entry : names) {
/* 169 */             if (entry.contains(":")) {
/* 170 */               String[] parts = entry.split(":", 2);
/* 171 */               if (parts[0].equalsIgnoreCase(worldName) && parts[1].equalsIgnoreCase(r.getId()))
/* 172 */                 return r.getId();  continue;
/*     */             } 
/* 174 */             if (entry.equalsIgnoreCase(r.getId())) {
/* 175 */               return r.getId();
/*     */             }
/*     */           } 
/*     */         }
/*     */       } 
/* 180 */     } catch (Throwable throwable) {}
/*     */     
/* 182 */     return null;
/*     */   }
/*     */ 
/*     */   
/*     */   public static Location regionCenter(Location loc, List<String> names) {
/* 187 */     if (loc == null || loc.getWorld() == null || names == null || names.isEmpty() || !available()) {
/* 188 */       return null;
/*     */     }
/*     */     try {
/* 191 */       RegionContainer container = WorldGuard.getInstance().getPlatform().getRegionContainer();
/* 192 */       RegionManager rm = container.get(BukkitAdapter.adapt(loc.getWorld()));
/* 193 */       if (rm == null) {
/* 194 */         return null;
/*     */       }
/* 196 */       BlockVector3 pt = BlockVector3.at(loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
/* 197 */       for (ProtectedRegion r : rm.getRegions().values()) {
/* 198 */         if (!r.contains(pt)) {
/*     */           continue;
/*     */         }
/* 201 */         for (String entry : names) {
/*     */           boolean match;
/* 203 */           if (entry.contains(":")) {
/* 204 */             match = entry.split(":", 2)[1].equalsIgnoreCase(r.getId());
/*     */           } else {
/* 206 */             match = entry.equalsIgnoreCase(r.getId());
/*     */           } 
/* 208 */           if (!match) {
/*     */             continue;
/*     */           }
/* 211 */           BlockVector3 min = r.getMinimumPoint();
/* 212 */           BlockVector3 max = r.getMaximumPoint();
/* 213 */           return new Location(loc.getWorld(), (min
/* 214 */               .x() + max.x()) / 2.0D, (min
/* 215 */               .y() + max.y()) / 2.0D, (min
/* 216 */               .z() + max.z()) / 2.0D);
/*     */         } 
/*     */       } 
/* 219 */     } catch (Throwable throwable) {}
/*     */     
/* 221 */     return null;
/*     */   }
/*     */   
/*     */   public static List<String> getAllRegions(Location loc) {
/* 225 */     List<String> out = new ArrayList<>();
/* 226 */     if (loc == null || !available()) {
/* 227 */       return out;
/*     */     }
/*     */     try {
/* 230 */       RegionContainer container = WorldGuard.getInstance().getPlatform().getRegionContainer();
/* 231 */       RegionManager rm = container.get(BukkitAdapter.adapt(loc.getWorld()));
/* 232 */       if (rm == null) {
/* 233 */         return out;
/*     */       }
/* 235 */       BlockVector3 pt = BlockVector3.at(loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
/* 236 */       for (ProtectedRegion r : rm.getRegions().values()) {
/* 237 */         if (r.contains(pt)) {
/* 238 */           out.add(r.getId());
/*     */         }
/*     */       } 
/* 241 */     } catch (Throwable throwable) {}
/*     */     
/* 243 */     return out;
/*     */   }
/*     */ }


/* Location:              C:\Users\LQDFIRE\Desktop\QQShield-1.0.0.jar!\dev\qqshield\hook\WorldGuardHook.class
 * Java compiler version: 21 (65.0)
 * JD-Core Version:       1.1.3
 */