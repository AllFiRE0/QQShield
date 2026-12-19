/*     */ package dev.qqshield.patch;
/*     */ 
/*     */ import com.sk89q.worldedit.bukkit.BukkitAdapter;
/*     */ import com.sk89q.worldguard.WorldGuard;
/*     */ import com.sk89q.worldguard.protection.flags.Flag;
/*     */ import com.sk89q.worldguard.protection.flags.Flags;
/*     */ import com.sk89q.worldguard.protection.flags.RegionGroup;
/*     */ import com.sk89q.worldguard.protection.flags.StateFlag;
/*     */ import com.sk89q.worldguard.protection.managers.RegionManager;
/*     */ import com.sk89q.worldguard.protection.regions.ProtectedRegion;
/*     */ import dev.qqshield.QQShield;
/*     */ import dev.qqshield.config.Config;
/*     */ import java.nio.file.Files;
/*     */ import java.nio.file.Path;
/*     */ import java.util.Collection;
/*     */ import java.util.HashMap;
/*     */ import java.util.Map;
/*     */ import org.bukkit.Bukkit;
/*     */ import org.bukkit.World;
/*     */ import org.bukkit.configuration.file.YamlConfiguration;
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ 
/*     */ public final class ContinuousPvp
/*     */ {
/*     */   public static boolean enabled(QQShield plugin) {
/*  33 */     if (plugin == null || plugin.config() == null) return false; 
/*  34 */     Config.ArenaOptions arena = plugin.config().arena();
/*  35 */     return (arena != null && arena.enabled && arena.rounds != null && !arena.rounds.enabled);
/*     */   }
/*     */ 
/*     */ 
/*     */ 
/*     */   
/*     */   public static void setupSpawnRegion(QQShield plugin) {
/*  42 */     if (!enabled(plugin) || (plugin.config().arena()).regions == null || 
/*  43 */       (plugin.config().arena()).regions.stream().noneMatch(value -> 
/*  44 */         (value.equalsIgnoreCase("world:spawn-pvp") || value.equalsIgnoreCase("spawn-pvp")))) {
/*     */       return;
/*     */     }
/*  47 */     Path marker = plugin.getDataFolder().toPath().resolve("continuous-spawn-pvp.applied");
/*  48 */     if (Files.exists(marker, new java.nio.file.LinkOption[0]))
/*     */       return;  try {
/*  50 */       setup(plugin, marker);
/*  51 */     } catch (Exception|LinkageError failure) {
/*  52 */       plugin.getLogger().severe("Continuous spawn-pvp setup failed; WorldGuard protection was not bypassed: " + String.valueOf(failure));
/*     */     } 
/*     */   }
/*     */ 
/*     */   
/*     */   private static void setup(QQShield plugin, Path marker) throws Exception {
/*  58 */     if (!Bukkit.getPluginManager().isPluginEnabled("WorldGuard"))
/*  59 */       throw new IllegalStateException("WorldGuard is not enabled"); 
/*  60 */     World world = Bukkit.getWorld("world");
/*  61 */     if (world == null) throw new IllegalStateException("World 'world' is not loaded");
/*     */     
/*  63 */     RegionManager manager = WorldGuard.getInstance().getPlatform().getRegionContainer().get(BukkitAdapter.adapt(world));
/*  64 */     if (manager == null) throw new IllegalStateException("WorldGuard region manager is unavailable"); 
/*  65 */     ProtectedRegion region = manager.getRegion("spawn-pvp");
/*  66 */     if (region == null) throw new IllegalStateException("Region spawn-pvp does not exist");
/*     */     
/*  68 */     int previousPriority = region.getPriority();
/*  69 */     Map<Flag<?>, Object> previousFlags = new HashMap<>(region.getFlags());
/*  70 */     YamlConfiguration backup = new YamlConfiguration();
/*  71 */     backup.set("world", world.getName());
/*  72 */     backup.set("region", region.getId());
/*  73 */     backup.set("priority", Integer.valueOf(previousPriority));
/*  74 */     previousFlags.forEach((flag, value) -> backup.set("flags." + flag.getName(), value.toString()));
/*  75 */     Path backupFile = marker.resolveSibling("continuous-spawn-pvp.before.yml");
/*  76 */     if (!Files.exists(backupFile, new java.nio.file.LinkOption[0])) backup.save(backupFile.toFile());
/*     */     
/*     */     try {
/*  79 */       applyFlags(region, manager.getApplicableRegions(region).getRegions());
/*  80 */       manager.saveChanges();
/*  81 */     } catch (Exception failure) {
/*  82 */       region.setPriority(previousPriority);
/*  83 */       region.setFlags(previousFlags); 
/*  84 */       try { manager.saveChanges(); } catch (Exception rollback) { failure.addSuppressed(rollback); }
/*  85 */        throw failure;
/*     */     } 
/*  87 */     Files.writeString(marker, "world:spawn-pvp\npriority=" + region.getPriority() + "\npvp=allow\ninvincible=deny\n", new java.nio.file.OpenOption[0]);
/*     */     
/*  89 */     plugin.getLogger().info("Continuous spawn-pvp enabled: no rounds or player limit; WorldGuard PvP allowed, invincibility denied, priority=" + region
/*  90 */         .getPriority());
/*     */   }
/*     */   
/*     */   static void applyFlags(ProtectedRegion region, Collection<ProtectedRegion> overlaps) {
/*  94 */     int priority = region.getPriority();
/*  95 */     for (ProtectedRegion other : overlaps) {
/*  96 */       if (other == region || other.getId().equals("__global__"))
/*  97 */         continue;  if (other.getPriority() == Integer.MAX_VALUE)
/*  98 */         throw new IllegalStateException("Cannot override maximum-priority region " + other.getId()); 
/*  99 */       priority = Math.max(priority, other.getPriority() + 1);
/*     */     } 
/* 101 */     region.setPriority(priority);
/* 102 */     region.setFlag((Flag)Flags.PVP, StateFlag.State.ALLOW);
/* 103 */     region.setFlag((Flag)Flags.PVP.getRegionGroupFlag(), RegionGroup.ALL);
/* 104 */     region.setFlag((Flag)Flags.INVINCIBILITY, StateFlag.State.DENY);
/* 105 */     region.setFlag((Flag)Flags.INVINCIBILITY.getRegionGroupFlag(), RegionGroup.ALL);
/*     */   }
/*     */ }


/* Location:              C:\Users\LQDFIRE\Desktop\QQShield-1.0.0.jar!\dev\qqshield\patch\ContinuousPvp.class
 * Java compiler version: 21 (65.0)
 * JD-Core Version:       1.1.3
 */